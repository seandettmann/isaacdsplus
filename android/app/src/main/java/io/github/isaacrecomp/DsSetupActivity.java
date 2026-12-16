package io.github.isaacrecomp;

import io.github.isaacrecomp.DsMenuArt.Label;
import io.github.isaacrecomp.DsMenuArt.Scene;
import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.os.Bundle;
import android.provider.Settings;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.security.Provider;
import java.security.Security;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.SynchronousQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.TimeoutException;

/** The launcher runs before SDL. Only a user-initiated Steam installation opens the network. */
public class DsSetupActivity extends Activity {
    // Only the non-exported activity may return save bytes to its caller.
    public static final class Cloud extends DsSetupActivity {}
    private final boolean cloud = this instanceof Cloud;
    // One active attempt and room for one cancelled library call winding down.
    // Never put Retry behind a blocking network operation.
    private final ExecutorService worker = new ThreadPoolExecutor(0, 2, 15, TimeUnit.SECONDS,
            new SynchronousQueue<>());
    private Future<?> job;
    private volatile int generation;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final DsSetupTimer timer = new DsSetupTimer();
    private final Runnable timeout = this::updateClock;
    private void updateClock() {
        if (!timer.running()) return;
        long now = SystemClock.elapsedRealtime();
        long left = timer.remainingMillis(now);
        if (left == 0) { timedOut(); return; }
        String text = timer.countdown(now);
        menu.countdown(text.isEmpty() ? -1 : (int) timer.remaining(now));
        main.postDelayed(timeout, text.isEmpty() ? left : 1 + (left - 1) % 1000);
    }
    private void stopTimer() {
        main.removeCallbacks(timeout);
        timer.clear();
        menu.countdown(-1);
    }
    private void watch(DsSetupTimer.Stage stage) {
        main.removeCallbacks(timeout);
        long now = SystemClock.elapsedRealtime();
        timer.enter(stage, now);
        // Update after the current screen change, even on a deadline boundary.
        main.post(timeout);
    }
    private void timedOut() {
        String error = timer.error();
        generation++;
        if (job != null) job.cancel(true);
        failed(DsSetupTimer.Result.TIMEOUT, error);
    }
    private void submit(Runnable task) {
        try { job = worker.submit(task); }
        catch (RejectedExecutionException e) {
            failed(DsSetupTimer.Result.UNAVAILABLE, "A previous connection is still closing. Wait a moment and retry.");
        }
    }
    private boolean resumed, ready, busy, checkingLocal;
    private DsSetupMenu menu;
    private DsSetupFly fly;
    private boolean downloading;

    private static native boolean supported(String path);
    static native String editionTag(String path);

    private static boolean game(File file) {
        return file.isFile() && supported(file.getAbsolutePath());
    }

    private boolean localGame() {
        if (DsStorage.hasChoice(this)) DsStorage.resolveRootDir(this, true);
        if (game(DsStorage.steamFile(this))) return true;
        if (!DsStorage.sharedAccess(this)) return false;
        File root = DsStorage.resolveRootDir(this, false);
        if (!root.isDirectory()) return false;
        File ini = new File(root, "isaac.ini");
        if (ini.isFile() && ini.length() < 1024 * 1024) {
            try (BufferedReader input = new BufferedReader(new FileReader(ini))) {
                String line;
                while ((line = input.readLine()) != null) {
                    int eq = line.indexOf('=');
                    if (eq > 0 && line.substring(0, eq).trim().equals("swf")
                            && game(new File(line.substring(eq + 1).trim()))) return true;
                }
            } catch (IOException ignored) { /* Check the folder as the runtime does. */ }
        }
        File[] files = root.listFiles();
        if (files != null) for (File file : files) {
            String name = file.getName().toLowerCase(Locale.ROOT);
            if ((name.endsWith(".exe") || name.endsWith(".swf")) && !name.equals("isaacrecomp.exe")
                    && game(file)) return true;
        }
        return false;
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        getWindow().setBackgroundDrawableResource(android.R.color.black);
        setContentView(R.layout.ds_launcher_setup);
        menu = findViewById(R.id.setup_menu);
        if (DsThorKeys.THOR) fly = new DsSetupFly(this, menu);
        if (cloud) signIn(); else check(false);
    }

    private void check(boolean manual) {
        int id = ++generation;
        show(Scene.CHECK, "Checking for Isaac.exe", "", null, true);
        if (!manual) {
            // Avoid flashing the progress layout during a fast cold start or a cancelled sign-in.
            menu.setVisibility(View.INVISIBLE);
            main.postDelayed(() -> {
                if (generation == id && busy && !ready && !isFinishing()) menu.setVisibility(View.VISIBLE);
            }, 250);
        }
        watch(DsSetupTimer.Stage.LOCAL);
        submit(() -> {
            try {
                System.loadLibrary("SDL2");
                System.loadLibrary("main");
                boolean found = localGame();
                if (found) DsStorage.resolveRootDir(this, true);
                post(id, () -> {
                    if (found) launch();
                    else prompt(manual ? "No compatible game found in IsaacFlash. Check storage access or use Steam." : null);
                });
            } catch (DsStorage.Unavailable e) {
                post(id, this::storagePaused);
            } catch (LinkageError | RuntimeException error) {
                post(id, () -> {
                    show(Scene.UNSUPPORTED, "Can’t open DS+", "Check that this device supports the ARM64 build.", null, false);
                });
            }
        });
    }

    private void storagePaused() {
        show(Scene.STORAGE, "Save folder unavailable",
                "Reconnect the original storage and check write access. DS+ will wait for your saves.", null, false);
        boolean access = DsStorage.sharedAccess(this);
        menu.action(access ? Label.AGAIN : Label.ACCESS, access ? "Check again" : "Check storage access", this::useLocal);
    }

    // Only sanitized code identifiers, build metadata, stages and timings belong in reports.
    // Never copy text from an exception, the sign-in screen or a QR challenge.
    private void failed(DsSetupTimer.Result reason, String message) {
        failed(reason, message, "");
    }

    private void failed(DsSetupTimer.Result reason, String message, String details) {
        String report = getString(R.string.ds_build_identity) + "\n" +
                timer.report(reason, SystemClock.elapsedRealtime(), Build.VERSION.SDK_INT) + timer.startupDetails(details);
        prompt(message);
        menu.action(Label.DETAILS, "Setup details", () -> new AlertDialog.Builder(this)
                .setTitle("Setup details")
                .setMessage(report)
                .setNegativeButton("Close", null)
                .setPositiveButton("Copy", (d, which) -> {
                    ClipboardManager clipboard = getSystemService(ClipboardManager.class);
                    if (clipboard != null) clipboard.setPrimaryClip(ClipData.newPlainText("DS+ setup", report));
                }).show());
    }

    private void prompt(String error) {
        boolean home = error == null;
        boolean startup = DsSetupTimer.START_ERROR.equals(error);
        Scene scene = home ? Scene.HOME : startup ? Scene.START_FAILED : Scene.PAUSED;
        show(scene, home ? "Setup" : startup ? "Steam couldn’t start" : "Setup paused",
                home || startup ? "" : error, null, false);
        menu.action(home ? Label.STEAM : Label.RETRY,
                home ? getString(R.string.setup_steam) : getString(R.string.setup_retry), this::signIn);
        if (cloud) { menu.action(Label.CANCEL, getString(android.R.string.cancel), this::cancel); return; }
        menu.action(Label.LOCAL, getString(R.string.menu_local), this::useLocal);
    }

    private void show(Scene scene, String heading, String detail, Bitmap qr, boolean working) {
        if (!working) stopTimer();
        busy = working;
        downloading = false;
        menu.show(scene, heading, detail, qr);
        if (working && scene != Scene.CHECK && scene != Scene.EDITION)
            menu.action(Label.CANCEL, getString(android.R.string.cancel), this::cancel);
        if (working) getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }

    // Only the isolated setup process needs JavaSteam's full BC provider.
    private static synchronized void prepareSteamCrypto() throws java.security.KeyStoreException {
        Provider existing = Security.getProvider("BC");
        if (existing == null || existing.getClass().getName().startsWith("com.android.")) {
            // Construct first. OkHttp needs the default keystore before SteamClient exists.
            Provider full = new org.bouncycastle.jce.provider.BouncyCastleProvider();
            if (existing != null) Security.removeProvider("BC");
            try {
                if (Security.addProvider(full) == -1) {
                    throw new java.security.KeyStoreException("Cannot register Steam crypto provider");
                }
                java.security.KeyStore.getInstance(java.security.KeyStore.getDefaultType());
            } catch (java.security.KeyStoreException | RuntimeException | LinkageError failure) {
                if (Security.getProvider("BC") == full) Security.removeProvider("BC");
                if (existing != null) Security.addProvider(existing);
                throw failure;
            }
        } else {
            java.security.KeyStore.getInstance(java.security.KeyStore.getDefaultType());
        }
    }

    private DsEdition chooseEdition(int id, java.util.List<DsEdition> choices) throws Exception {
        java.util.concurrent.CompletableFuture<DsEdition> selected = new java.util.concurrent.CompletableFuture<>();
        post(id, () -> {
            stopTimer();
            show(Scene.EDITION, "Choose an edition", "", null, true);
            for (DsEdition edition : choices) {
                menu.action(null, edition.title, () -> {
                    if (generation != id || !selected.complete(edition)) return;
                    watch(DsSetupTimer.Stage.DOWNLOAD);
                    show(Scene.DOWNLOAD, "Downloading " + edition.title, "", null, true);
                });
            }
            menu.action(Label.CANCEL, getString(android.R.string.cancel), this::cancel);
        });
        try {
            return selected.get(3, TimeUnit.MINUTES);
        } catch (TimeoutException expired) {
            throw new DsGameInstall.Problem("Edition selection expired. Sign in again.");
        } finally {
            selected.cancel(false);
        }
    }

    private void signIn() {
        int id = ++generation;
        show(Scene.CONNECT, "Starting Steam", "", null, true);
        watch(DsSetupTimer.Stage.START);
        submit(() -> {
            DsSetupTimer.Startup step = DsSetupTimer.Startup.PROVIDER;
            try {
                prepareSteamCrypto();
                // AndroidX Startup runs in the game process, not this secondary process.
                step = DsSetupTimer.Startup.HTTP;
                okhttp3.OkHttp.INSTANCE.initialize(getApplicationContext());
                step = DsSetupTimer.Startup.STORAGE;
                if (!cloud) DsStorage.prepareSteamRoot(this);
                if (generation != id) return;
                step = DsSetupTimer.Startup.CLIENT;
                DsSteamSession session = new DsSteamSession(new DsSteamSession.View() {
                    @Override public DsEdition chooseEdition(java.util.List<DsEdition> editions) throws Exception {
                        return DsSetupActivity.this.chooseEdition(id, editions);
                    }
                    @Override public boolean active() { return generation == id; }
                    @Override public void stage(DsSetupTimer.Stage stage, String message) {
                        post(id, () -> {
                            watch(stage);
                            show(Scene.forStage(stage), message, "", null, true);
                        });
                    }
                    @Override public void challenge(String url) {
                        Bitmap bitmap = qrCode(url);
                        post(id, () -> {
                            watch(DsSetupTimer.Stage.SCAN);
                            show(Scene.SCAN, getString(R.string.setup_scan), "", bitmap, true);
                        });
                    }
                    @Override public void status(String message, int percent) {
                        post(id, () -> {
                            watch(DsSetupTimer.Stage.DOWNLOAD);
                            if (percent < 0) {
                                show(Scene.RECONNECT, message, "", null, true);
                            } else {
                                if (!downloading) show(Scene.DOWNLOAD, message, "", null, true);
                                downloading = true;
                                menu.progress(percent);
                            }
                        });
                    }
                });
                step = DsSetupTimer.Startup.INSTALL;
                if (cloud) {
                    byte[] serial = session.readCloud();
                    post(id, () -> {
                        stopTimer();
                        setResult(RESULT_OK, new Intent().putExtra("serial", serial));
                        finish();
                    });
                    return;
                }
                session.install(DsStorage.steamRoot(this), DsSetupActivity::game);
                DsStorage.resolveRootDir(this, true);
                post(id, this::launch);
            } catch (DsStorage.Unavailable e) {
                post(id, this::storagePaused);
            } catch (DsGameInstall.Problem e) {
                post(id, () -> failed(DsSetupTimer.Result.STEAM, e.getMessage()));
            } catch (TimeoutException e) {
                post(id, () -> failed(DsSetupTimer.Result.TIMEOUT, timer.error()));
            } catch (IOException e) {
                post(id, () -> failed(DsSetupTimer.Result.STORAGE, cloud ? "Couldn’t read or verify the Steam Cloud save." : "Couldn’t save or verify Isaac.exe. Check available space and retry."));
            } catch (Exception | LinkageError | AssertionError e) {
                // Protocol exceptions may contain tokens, URLs or account names.
                String details = DsSetupTimer.describe(step, e);
                post(id, () -> failed(DsSetupTimer.Result.ERROR, timer.failure(), details));
            }
        });
    }

    private static Bitmap qrCode(String url) {
        try {
            int side = 600;
            BitMatrix bits = new QRCodeWriter().encode(url, BarcodeFormat.QR_CODE, side, side);
            int[] pixels = new int[side * side];
            for (int y = 0; y < side; y++) for (int x = 0; x < side; x++)
                pixels[y * side + x] = bits.get(x, y) ? 0xff000000 : 0xffffffff;
            return Bitmap.createBitmap(pixels, side, side, Bitmap.Config.ARGB_8888);
        } catch (WriterException e) {
            throw new IllegalStateException();
        }
    }

    private void post(int id, Runnable update) {
        runOnUiThread(() -> {
            if (generation != id || isFinishing() || isDestroyed()) return;
            if (timer.running() && timer.remainingMillis(SystemClock.elapsedRealtime()) == 0) {
                timedOut();
                return;
            }
            update.run();
        });
    }

    private void useLocal() {
        if (DsStorage.sharedAccess(this)) { check(true); return; }
        checkingLocal = true;
        if (Build.VERSION.SDK_INT >= 30) {
            try {
                startActivity(new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                        Uri.parse("package:" + getPackageName())));
            } catch (RuntimeException e) {
                checkingLocal = false;
                prompt("Android couldn’t open storage settings. You can still install through Steam.");
            }
        } else {
            requestPermissions(new String[]{Manifest.permission.READ_EXTERNAL_STORAGE,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE}, 1);
        }
    }

    private void launch() {
        stopTimer();
        ready = true;
        if (!resumed) return;
        ready = false;
        startActivity(new Intent(this, IsaacActivity.class));
        finish();
    }

    private void cancel() {
        generation++;
        ready = false;
        if (job != null) job.cancel(true);
        stopTimer();
        if (cloud) finish(); else check(false);
    }

    @Override public boolean dispatchKeyEvent(KeyEvent event) {
        event = DsThorKeys.translate(event);
        // After a touch there may be no focused child to receive the first controller press.
        if (menu != null && menu.isShown() && menu.handleKey(event)) return true;
        return super.dispatchKeyEvent(event);
    }

    @Override public void onBackPressed() {
        if (busy && menu.canCancel()) cancel();
        else super.onBackPressed();
    }

    @Override protected void onResume() {
        super.onResume();
        resumed = true;
        if (fly != null) fly.start();
        if (timer.running()) {
            main.removeCallbacks(timeout);
            updateClock();
        }
        if (ready) launch();
        else if (checkingLocal) { checkingLocal = false; check(true); }
    }

    @Override protected void onPause() {
        resumed = false;
        if (fly != null) fly.stop();
        super.onPause();
    }

    @Override protected void onDestroy() {
        generation++;
        if (job != null) job.cancel(true);
        stopTimer();
        worker.shutdownNow();
        super.onDestroy();
    }
}
