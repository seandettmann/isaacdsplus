package io.github.isaacrecomp;

import io.github.isaacrecomp.DsMenuArt.Label;
import io.github.isaacrecomp.DsMenuArt.Loop;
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

/** The launcher runs before SDL. Automatic reads require a remembered, opted-in account. */
public class DsSetupActivity extends Activity {
    // Only the non-exported activity may return save bytes to its caller.
    public static final class Cloud extends DsSetupActivity {}
    // Only the internal restart after SDL has flushed and exited may replace a working game.
    public static final class SwitchEdition extends DsSetupActivity {}
    private final boolean switching = this instanceof SwitchEdition;
    private String nextGame;
    private boolean achievements;
    private long[] achievementRequest;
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
        if(optionalRead){playOffline.run();return;}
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
    private DsCloudOptions options;
    private Intent pendingPull;
    private boolean optionalRead,openSync;
    private DsCloudReport currentReport=new DsCloudReport();
    private final Runnable playOffline=()->offline(currentReport.describe(true));
    private void offline(String summary){
        if(!optionalRead)return;
        optionalRead=false;
        generation++;
        if(job!=null)job.cancel(true);
        options.checked(summary);
        launch();
    }
    private void boundRead(){
        optionalRead=true;
        main.removeCallbacks(playOffline);
        main.postDelayed(playOffline,7000);
    }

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
        if(!cloud && Intent.ACTION_MAIN.equals(getIntent().getAction())){
            if(getIntent().hasExtra("app_id") && getIntent().getIntExtra("app_id",-1)!=DsSteamSession.APP){
                finish();
                return;
            }
            // SDL uses singleInstance. Resume its existing task before an automatic
            // Cloud check can run, even when a frontend launches setup explicitly.
            android.app.ActivityManager manager=getSystemService(android.app.ActivityManager.class);
            if(manager!=null)for(android.app.ActivityManager.AppTask task:manager.getAppTasks()){
                try{
                    android.app.ActivityManager.RecentTaskInfo info=task.getTaskInfo();
                    if(info!=null && info.numActivities>0 && new android.content.ComponentName(
                            this,IsaacActivity.class).equals(info.baseActivity)){
                        task.moveToFront();
                        finish();
                        return;
                    }
                }catch(IllegalArgumentException | SecurityException gone){
                    // A removed task can disappear between listing and resuming.
                }
            }
        }
        if (DsThorKeys.THOR) fly = new DsSetupFly(this, menu);
        options=new DsCloudOptions(this);
        achievements=cloud && getIntent().getBooleanExtra("achievements",false);
        if(achievements)achievementRequest=getIntent().getLongArrayExtra("requested");
        if (cloud) steamOptions(); else check(false);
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
                String idToUse=found && !manual && !switching ? options.automatic() : null;
                boolean pull=idToUse!=null && DsStorage.steamFile(this).isFile() &&
                        options.canPull(idToUse,java.util.Arrays.asList(DsProgress.TAGS)
                                .indexOf(editionTag(DsStorage.steamFile(this).getAbsolutePath())));
                post(id, () -> {
                    if (switching && !manual) {
                        stopTimer();
                        busy=false;
                        steamOptions();
                    } else if (found) {
                        if(pull && idToUse.equals(options.automatic()))signIn(idToUse,true,true,true);
                        else launch();
                    }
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
        String summary=currentReport.describe(reason==DsSetupTimer.Result.TIMEOUT);
        if(optionalRead){offline(summary);return;}
        if(achievements){
            stopTimer();
            if(achievementRequest!=null){
                DsType.dialog(this).setTitle("Steam confirmation unavailable")
                        .setMessage("Check Steam again before retrying. Some achievements may already be unlocked.")
                        .setPositiveButton("Back",(d,w)->finish()).setOnCancelListener(d->finish()).show();
                return;
            }
            DsType.dialog(this).setTitle("Steam achievements")
                    .setMessage("Couldn’t verify Steam achievements. No progress was changed.")
                    .setPositiveButton("Try again",(d,w)->steamOptions())
                    .setNegativeButton("Back",(d,w)->finish())
                    .setOnCancelListener(d->finish()).show();
            return;
        }
        if(cloud){
            options.checked(summary);
            show(Scene.CLOUD,"Steam Cloud","",null,false);
            menu.steam(new DsSteamPage("Steam Cloud",Loop.DAZED,this::finish,null,
                    summary,"Your local save is unchanged"));
            menu.action(null,"Try again",this::steamOptions);
            menu.action(Label.CANCEL,"Back",this::finish);
            return;
        }
        String report = getString(R.string.ds_build_identity) + "\n" +
                timer.report(reason, SystemClock.elapsedRealtime(), Build.VERSION.SDK_INT) + timer.startupDetails(details);
        prompt(message);
        menu.action(Label.DETAILS, "Setup details", () -> menu.beside(DsType.dialog(this)
                .setTitle("Setup details")
                .setMessage(report)
                .setNegativeButton("Close", null)
                .setPositiveButton("Copy", (d, which) -> {
                    ClipboardManager clipboard = getSystemService(ClipboardManager.class);
                    if (clipboard != null) clipboard.setPrimaryClip(ClipData.newPlainText("DS+ setup", report));
                }).create(), Loop.DAZED));
    }

    private void prompt(String error) {
        boolean home = error == null;
        boolean startup = DsSetupTimer.START_ERROR.equals(error);
        Scene scene = home ? Scene.HOME : startup ? Scene.START_FAILED : Scene.PAUSED;
        show(scene, home ? "Setup" : startup ? "Steam couldn’t start" : "Setup paused",
                home || startup ? "" : error, null, false);
        menu.action(home ? Label.STEAM : Label.RETRY,
                home ? getString(R.string.setup_steam) : getString(R.string.setup_retry), this::steamOptions);
        if (switching) menu.action(Label.CANCEL, getString(android.R.string.cancel), this::cancel);
        else menu.action(Label.LOCAL, getString(R.string.menu_local), this::useLocal);
    }

    private void show(Scene scene, String heading, String detail, Bitmap qr, boolean working) {
        if (!working) stopTimer();
        busy = working;
        downloading = false;
        menu.show(scene, heading, detail, qr);
        if(working && (scene==Scene.SCAN || scene==Scene.DOWNLOAD || scene==Scene.CLOUD)){
            if(scene==Scene.SCAN)menu.steam(new DsSteamPage("Steam Guard",null,this::cancel,null,
                    "Scan with the Steam app","Then approve sign in"),qr);
            else if(scene==Scene.DOWNLOAD)menu.steam(new DsSteamPage("Downloading",Loop.DRAWING,this::cancel,null));
            else menu.steam(new DsSteamPage("Steam Cloud",Loop.DRAWING,this::cancel,null,"Checking both saves"));
        }
        if (working && scene != Scene.CHECK && scene != Scene.EDITION)
            menu.action(Label.CANCEL, scene==Scene.CLOUD && optionalRead?"Play offline":getString(android.R.string.cancel), this::cancel);
        if (working) getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }

    // Only the isolated setup process needs JavaSteam's full BC provider.
    static synchronized void prepareSteamCrypto() throws java.security.KeyStoreException {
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
            menu.steam(new DsSteamPage("Pick an edition",Loop.LIGHT,this::cancel,null));
            for (DsEdition edition : choices) {
                menu.action(null, edition == DsEdition.ORIGINAL ? "The Binding of Isaac" : edition.title, () -> {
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

    private DsSyncConsent consent(int id,String verified,DsEdition edition)throws Exception{
        java.util.concurrent.CompletableFuture<DsSyncConsent> answer=new java.util.concurrent.CompletableFuture<>();
        post(id,()->{
            stopTimer();
            DsSyncConsent initial=DsSyncConsent.initial(true,false,false);
            boolean[] values={true,initial.saves,initial.awards};
            DsSteamPage page=new DsSteamPage("Steam sync",Loop.WARNING,this::cancel,values,
                    "Steam ID …"+verified.substring(13)+"    "+edition.title,
                    "Needed for automatic sync","Load on start   Send with Sync now",
                    "Eligible Steam unlocks are permanent");
            menu.steam(page);
            String[] labels={"Remember me here","Sync saves both ways","Sync new achievements"};
            for(int i=0;i<labels.length;i++){
                int row=i;
                menu.action(null,labels[i],()->{page.toggle(row);menu.invalidate();});
            }
            menu.action(null,"Agree and continue",()->{
                if(generation!=id || !answer.complete(values[0]?initial.confirm(true,values[1],values[2]):null))return;
                watch(DsSetupTimer.Stage.DOWNLOAD);
                show(Scene.DOWNLOAD,"Downloading "+edition.title,"",null,true);
            });
            menu.action(Label.CANCEL,"Back",this::cancel);
            menu.focus(3);
        });
        try{return answer.get(3,TimeUnit.MINUTES);}
        finally{answer.cancel(false);}
    }

    private void disconnected(String expected,boolean expired){
        optionalRead=false;
        main.removeCallbacks(playOffline);
        stopTimer();
        generation++;
        if(job!=null)job.cancel(true);
        busy=false;
        menu.steam(new DsSteamPage(expired?"Sign in again":"Offline",expired?Loop.WARNING:Loop.DAZED,
                this::launch,null,expired?"Steam sign in has ended":"Local progress stays here",
                expired?"Pending unlocks are safe":"We will retry later"));
        if(expired){
            menu.action(null,"Use Steam Guard",()->signIn(expected,true,true,false,true));
            menu.action(null,"Play offline",this::launch);
        }else{
            menu.action(null,"Keep playing",this::launch);
            menu.action(null,"Try again",()->signIn(expected,true,true,true));
        }
    }

    private void steamOptions(){
        if(cloud)menu.setVisibility(View.INVISIBLE);
        if(achievements){
            String account=options.account();
            if(achievementRequest!=null){
                int edition=getIntent().getIntExtra("edition",-1);
                String expected=getIntent().getStringExtra("expected");
                java.util.BitSet batch=java.util.BitSet.valueOf(achievementRequest);
                if(edition<0 || edition>=DsCatalog.IDS.length || batch.isEmpty() ||
                        batch.length()>DsCatalog.IDS[edition].length || expected==null ||
                        !expected.matches("[0-9]{17}") || (account!=null && !account.equals(expected))){
                    finish();
                    return;
                }
                String[] labels=getIntent().getStringArrayExtra("labels");
                if(labels==null || labels.length!=DsCatalog.IDS[edition].length){finish();return;}
                StringBuilder list=new StringBuilder();
                for(int i=batch.nextSetBit(0);i>=0;i=batch.nextSetBit(i+1))
                    list.append("\n").append(labels[i]);
                DsType.dialog(this).setTitle("Unlock on Steam?")
                        .setMessage(DsProgress.TITLES[edition]+" • Steam ID ending "+expected.substring(13)+
                                "\nThis will permanently unlock these achievements on your account. Close the PC game first.\n"+list)
                        .setPositiveButton("Send to Steam",(d,w)->signIn(account,account!=null,false,false))
                        .setNegativeButton("Cancel",(d,w)->finish()).setOnCancelListener(d->finish()).show();
                return;
            }
            DsType.dialog(this).setTitle("Steam achievements")
                    .setMessage("Read achievements for The Binding of Isaac (2011). No uploads or save changes.")
                    .setPositiveButton(account==null?"Sign in with Steam Guard":"Use remembered account",
                            (d,w)->signIn(account,account!=null,false,false))
                    .setNegativeButton("Back",(d,w)->finish())
                    .setOnCancelListener(d->finish()).show();
            return;
        }
        if (switching) {
            menu.beside(options.editionDialog((id,remember,pull)->signIn(id,remember,false,false),
                    this::cancel), Loop.account(false));
            return;
        }
        if(!cloud && options.newInstall()){
            signIn(null,false,false,false);
            return;
        }
        // Returning players and one-time Cloud checks never inherit fresh
        // install defaults. Opening this page or backing out writes nothing.
        String account=options.account();
        Runnable back=()->{if(cloud)finish();else prompt(null);};
        if(account!=null){
            menu.steam(new DsSteamPage("Steam Cloud",Loop.WARNING,back,null,
                    "Steam ID …"+account.substring(13),options.automatic()==null?
                    "Automatic downloads off":"Automatic downloads on"));
            menu.action(null,cloud?"Check now":"Continue",()->signIn(account,true,options.automatic()!=null,false));
            menu.action(null,"Sign out",()->{
                if(!options.signOut())android.widget.Toast.makeText(this,"Could not verify sign out.",android.widget.Toast.LENGTH_LONG).show();
                back.run();
            });
        }else{
            boolean[] choice={false,false};
            DsSteamPage page=new DsSteamPage("Steam Cloud",Loop.WARNING,back,choice,
                    "Downloads only","Needed for automatic downloads","Check Steam on launch");
            menu.steam(page);
            menu.action(null,"Remember me here",()->{page.toggle(0);menu.invalidate();});
            menu.action(null,"Auto download",()->{page.toggle(1);menu.invalidate();});
            menu.action(null,"Sign in with Steam Guard",()->signIn(null,choice[0],choice[1],false));
            menu.focus(2);
        }
        menu.action(Label.CANCEL,"Back",back);
    }
    private void signIn(String expected,boolean remember,boolean pull,boolean silent) {
        signIn(expected,remember,pull,silent,false);
    }
    private void signIn(String expected,boolean remember,boolean pull,boolean silent,boolean renew) {
        int id = ++generation;
        final DsCloudReport report=new DsCloudReport();
        currentReport=report;
        if(silent)boundRead();
        final boolean fresh=!cloud && !switching && !silent && !renew && !remember && options.newInstall();
        show(silent?Scene.CLOUD:Scene.CONNECT, silent?"Checking Steam progress…":"Starting Steam", "", null, true);
        watch(DsSetupTimer.Stage.START);
        submit(() -> {
            DsSetupTimer.Startup step = DsSetupTimer.Startup.PROVIDER;
            try {
                prepareSteamCrypto();
                // AndroidX Startup runs in the game process, not this secondary process.
                step = DsSetupTimer.Startup.HTTP;
                okhttp3.OkHttp.INSTANCE.initialize(getApplicationContext());
                step = DsSetupTimer.Startup.STORAGE;
                if (!cloud && !silent) DsStorage.prepareSteamRoot(this);
                if (generation != id) return;
                step = DsSetupTimer.Startup.CLIENT;
                DsSteamSession session = new DsSteamSession(new DsSteamSession.View() {
                    @Override public DsEdition chooseEdition(java.util.List<DsEdition> editions) throws Exception {
                        return DsSetupActivity.this.chooseEdition(id, editions);
                    }
                    @Override public boolean active() { return generation == id; }
                    @Override public void stage(DsSetupTimer.Stage stage, String message) {
                        post(id, () -> {
                            if(silent)return;
                            if(!cloud && stage==DsSetupTimer.Stage.CLOUD)boundRead();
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
                session.report=report;
                if(fresh && !DsStorage.hasChoice(this))
                    session.enrollment=options.enrollment(session.view,(verified,edition)->consent(id,verified,edition));
                if(remember)session.account=renew ? options.renew(expected,session.view) :
                        options.session(expected,pull,session.view);
                step = DsSetupTimer.Startup.INSTALL;
                if(achievements){
                    DsSteamAchievements snapshot=achievementRequest==null ? session.readAchievements() :
                            session.submitAchievements(DsStorage.resolveRootDir(this,false),
                                    getIntent().getIntExtra("edition",-1),getIntent().getStringExtra("checkpoint"),
                                    java.util.BitSet.valueOf(achievementRequest),getIntent().getStringExtra("expected"));
                    Intent comparison=new Intent().putExtra("verifiedAccount",session.verifiedId);
                    comparison.putExtra("verifiedSchema",snapshot.verifiedSchema());
                    if(achievementRequest!=null)comparison.putExtra("requested",achievementRequest)
                            .putExtra("edition",getIntent().getIntExtra("edition",-1));
                    boolean matched=false;
                    for(int i=0;i<DsCatalog.IDS.length;i++){
                        byte[] states=snapshot.match(DsCatalog.IDS[i]);
                        for(byte state:states)if(state!=DsSteamAchievements.UNMAPPED)matched=true;
                        comparison.putExtra("states"+i,states);
                        comparison.putExtra("details"+i,snapshot.details(DsCatalog.IDS[i]));
                    }
                    if(!matched)throw new DsGameInstall.Problem("No matching Steam achievement IDs.");
                    post(id,()->{
                        stopTimer();
                        if(expected==null || expected.equals(options.account()))setResult(RESULT_OK,comparison);
                        finish();
                    });
                    return;
                }
                byte[] serial;
                try{
                    serial=cloud || silent || renew ? session.readCloud()
                        : session.install(DsStorage.steamRoot(this),
                                existing -> !switching && game(existing),pull);
                }catch(Exception failure){
                    if(!silent && !renew)throw failure;
                    post(id,()->{
                        options.checked(report.describe(false));
                        if(session.loginRejected || (renew && session.verifiedId==null))disconnected(expected,true);
                        else if(report.step==DsCloudReport.Step.CONNECT || report.step==DsCloudReport.Step.LOGIN)
                            disconnected(expected,false);
                        else if(optionalRead)offline(report.describe(false));else launch();
                    });
                    return;
                }
                session.checkActive();
                if(serial!=null)report.step=DsCloudReport.Step.STORAGE;
                File root=DsStorage.resolveRootDir(this,true);
                int selected=cloud?getIntent().getIntExtra("edition",-1):-1;
                final String installed = switching ? editionTag(DsStorage.steamFile(this).getAbsolutePath()) : null;
                if(!cloud && serial!=null){
                    String tag=editionTag(DsStorage.steamFile(this).getAbsolutePath());
                    selected=java.util.Arrays.asList(DsProgress.TAGS).indexOf(tag);
                    // The installed edition or consent may have changed during login.
                    if(!options.canPull(session.verifiedId,selected))serial=null;
                }
                if(serial!=null){
                    report.step=DsCloudReport.Step.EDITION;
                    DsCloudSave.verifiedImport(serial,selected);
                    report.step=DsCloudReport.Step.STORAGE;
                }
                Intent result=serial!=null && selected>=0 && selected<DsProgress.TAGS.length
                        ? new Intent().putExtra("serial",serial).putExtra("edition",selected)
                          .putExtra("storage",DsCloudPull.storageKey(root,selected))
                          .putExtra("scope",DsCloudPull.scope(session.verifiedId,root,selected))
                        : null;
                post(id,()->{
                    if(session.rememberFailed)android.widget.Toast.makeText(this,
                            "Couldn’t remember Steam. Sign in again next time.",android.widget.Toast.LENGTH_LONG).show();
                    if(result!=null)report.step=DsCloudReport.Step.VERIFIED;
                    if(cloud || pull || session.enrolled && session.consent.saves)options.checked(report.describe(false));
                    if(result!=null && session.enrolled)result.putExtra("firstSync",true)
                            .putExtra("awardConsent",session.consent.awards);
                    if(!cloud && !silent && (pull || session.enrolled && session.consent.saves) && result==null)
                        android.widget.Toast.makeText(this,"Game installed. Steam progress unavailable. Check Save Management.",android.widget.Toast.LENGTH_LONG).show();
                    if(cloud){
                        stopTimer();
                        if(result!=null)setResult(RESULT_OK,result);
                        finish();
                    }else{
                        if (switching) nextGame="ds-installed:"+installed;
                        pendingPull=result;
                        if(session.enrolled && result==null){
                            optionalRead=false;
                            main.removeCallbacks(playOffline);
                            stopTimer();
                            busy=false;
                            menu.steam(new DsSteamPage("Ready to play",Loop.LIGHT,this::launch,null,
                                    session.consent.saves?"Steam save unavailable":"Save sync is off",
                                    session.consent.awards?"Achievement sync is on":"Achievement sync is off"));
                            menu.action(null,"Play",this::launch);
                            menu.action(null,"Sync settings",()->{openSync=true;launch();});
                        }else launch();
                    }
                });
            } catch (DsStorage.Unavailable e) {
                report.step=DsCloudReport.Step.STORAGE;
                post(id,()->{
                    if(cloud)failed(DsSetupTimer.Result.STORAGE,"Storage unavailable");
                    else {
                        if(optionalRead){
                            optionalRead=false;
                            main.removeCallbacks(playOffline);
                            options.checked(report.describe(false));
                        }
                        storagePaused();
                    }
                });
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

    static Bitmap qrCode(String url) {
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
        optionalRead=false;
        main.removeCallbacks(playOffline);
        stopTimer();
        ready = true;
        if (!resumed) return;
        ready = false;
        if(pendingPull==null) {
            Intent game=new Intent(this, IsaacActivity.class).putExtra("openSteamSettings",openSync);
            if(nextGame!=null)game.putExtra("args",new String[]{"--game",nextGame});
            startActivity(game);
        }
        else {
            // The non-exported save activity shares the game's process and restore lock.
            startActivity(pendingPull.setClass(this,DsSaveActivity.class).putExtra("automatic",true));
            pendingPull=null;
        }
        finish();
    }

    private void cancel() {
        if(optionalRead){offline(DsCloudReport.Step.CANCELLED.description);return;}
        generation++;
        ready = false;
        if (job != null) job.cancel(true);
        stopTimer();
        if (switching) launch();
        else if (cloud) finish(); else check(false);
    }

    @Override public boolean dispatchGenericMotionEvent(android.view.MotionEvent event){
        return menu!=null && menu.isShown() && menu.joystick(event) || super.dispatchGenericMotionEvent(event);
    }
    @Override public boolean dispatchKeyEvent(KeyEvent event) {
        event = DsThorKeys.translate(event);
        // After a touch there may be no focused child to receive the first controller press.
        if (menu != null && menu.isShown() && menu.handleKey(event)) return true;
        return super.dispatchKeyEvent(event);
    }

    @Override public void onBackPressed() {
        if(menu!=null && menu.steamBack())return;
        if (switching || (busy && menu.canCancel())) cancel();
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
        main.removeCallbacks(playOffline);
        generation++;
        if (job != null) job.cancel(true);
        stopTimer();
        worker.shutdownNow();
        super.onDestroy();
    }
}
