package io.github.isaacrecomp;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Environment;
import java.io.*;
import java.nio.channels.FileLock;

final class DsStorage {
    private DsStorage() {}
    static final class Unavailable extends RuntimeException {}
    static File steamRoot(Context context) {
        try { return new File(context.getFilesDir().getCanonicalFile(), "IsaacFlash"); }
        catch (IOException e) { throw new Unavailable(); }
    }
    static File steamFile(Context context) {
        return new File(steamRoot(context), DsGameInstall.NAME);
    }
    static boolean sharedAccess(Context context) {
        if (Build.VERSION.SDK_INT >= 30) return Environment.isExternalStorageManager();
        return context.checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED;
    }

    static void prepareSteamRoot(Context context) throws IOException {
        File root = steamRoot(context);
        if (!root.isDirectory() && !root.mkdirs()) throw new IOException();
        // A cancelled first sign-in must not lock a new user into private storage.
        if (hasChoice(context) || (sharedAccess(context) && discover(context).isDirectory()))
            resolveRootDir(context, true);
    }

    private static File pin(Context context) {
        return new File(context.getFilesDir(), "save-root.v1");
    }
    private static boolean legacyShared(Context context) {
        return new File(steamRoot(context), ".shared-saves").exists();
    }
    static boolean hasChoice(Context context) {
        return pin(context).exists() || legacyShared(context) || steamFile(context).isFile();
    }
    static boolean privateStorage(Context context) {
        try { return hasChoice(context) && resolveRootDir(context, false).equals(steamRoot(context)); }
        catch (Unavailable e) { return false; }
    }

    // The launcher and SDL run in separate processes. Serialize initial selection
    // and never rediscover a different volume after a folder has been selected.
    static synchronized File resolveRootDir(Context context, boolean remember) {
        if (context == null) throw new Unavailable();
        File choice = pin(context);
        try (RandomAccessFile lock = new RandomAccessFile(new File(context.getFilesDir(), "save-root.lock"), "rw");
             FileLock held = lock.getChannel().lock()) {
            File root;
            if (choice.exists()) {
                try (DataInputStream in = new DataInputStream(new FileInputStream(choice))) {
                    String path = in.readUTF();
                    root = path.equals("private") ? steamRoot(context) : new File(path);
                    if (!root.isAbsolute() || in.read() != -1) throw new Unavailable();
                }
            } else if (!legacyShared(context) && steamFile(context).isFile()) {
                root = steamRoot(context);
            } else {
                if (!sharedAccess(context)) throw new Unavailable();
                root = discover(context);
                if (!remember && !legacyShared(context) && !root.exists()) return root;
            }
            boolean local = root.equals(steamRoot(context));
            if ((!local && !sharedAccess(context)) || !root.isDirectory() || !root.canRead() || !root.canWrite()
                    || !root.getCanonicalFile().equals(root)) throw new Unavailable();
            if (remember && !choice.exists()) {
                File tmp = new File(context.getFilesDir(), "save-root.tmp");
                try (FileOutputStream stream = new FileOutputStream(tmp);
                     DataOutputStream out = new DataOutputStream(stream)) {
                    out.writeUTF(local ? "private" : root.getAbsolutePath());
                    out.flush();
                    stream.getFD().sync();
                }
                if (!tmp.renameTo(choice)) throw new Unavailable();
            }
            return root;
        } catch (IOException | SecurityException e) { throw new Unavailable(); }
    }

    private static File discover(Context context) {
        File internal = new File(Environment.getExternalStorageDirectory(), "IsaacFlash");
        File config = new File(internal, "datadir.txt");
        try {
            if (config.exists()) {
                if (!config.isFile() || config.length() > 65536) throw new Unavailable();
                try (BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(config), "UTF-8"))) {
                    String line;
                    while ((line = r.readLine()) != null) {
                        line = line.replace("\uFEFF", "").trim();
                        if (line.isEmpty() || line.startsWith(";") || line.startsWith("#")) continue;
                        File dir = new File(line);
                        if (!dir.isAbsolute() || !dir.isDirectory()) throw new Unavailable();
                        return dir.getCanonicalFile();
                    }
                }
            }
            File[] dirs = context.getExternalFilesDirs(null);
            if (dirs != null) for (File f : dirs) {
                if (f == null) continue;
                String p = f.getAbsolutePath();
                int i = p.indexOf("/Android/");
                if (i <= 0) continue;
                File d = new File(p.substring(0, i), "IsaacFlash");
                if (!d.equals(internal) && d.isDirectory()) return d.getCanonicalFile();
            }
            return internal.getCanonicalFile();
        } catch (IOException | SecurityException e) { throw new Unavailable(); }
    }
}
