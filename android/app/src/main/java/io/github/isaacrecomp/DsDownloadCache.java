package io.github.isaacrecomp;

import java.io.*;
import java.security.MessageDigest;
import java.util.Arrays;

/** Sequential prefix of encrypted CDN responses. Never store the key or authentication data.
 * Only used after a fresh license, depot key and manifest have been obtained. */
final class DsDownloadCache implements Closeable {
    private final File file;
    private RandomAccessFile data;
    private long cursor;
    private final long limit;

    DsDownloadCache(File root, long size) {
        file = new File(root, ".steam-cdn");
        limit = Math.min(size + 1024 * 1024, DsGameInstall.MAX_FILE);
        if (size <= 0 || size > DsGameInstall.MAX_FILE ||
                root.getUsableSpace() < size + limit + 16 * 1024 * 1024) {
            discard();
            return;
        }
        try { data = new RandomAccessFile(file, "rw"); }
        catch (IOException ignored) { discard(); }
    }

    private static byte[] digest(byte[] bytes) {
        try { return MessageDigest.getInstance("SHA-256").digest(bytes); }
        catch (java.security.NoSuchAlgorithmException e) { throw new AssertionError(e); }
    }

    // Never allocate from untrusted cache metadata. The manifest supplies both lengths.
    boolean read(byte[] id, byte[] encrypted) {
        if (data == null) return false;
        try {
            if (cursor + 56 + encrypted.length > data.length()) return false;
            data.seek(cursor);
            byte[] stored = new byte[20], hash = new byte[32];
            data.readFully(stored);
            if (!Arrays.equals(stored, id) || data.readInt() != encrypted.length) return false;
            data.readFully(hash);
            data.readFully(encrypted);
            if (!MessageDigest.isEqual(digest(encrypted), hash)) return false;
            cursor = data.getFilePointer();
            return true;
        } catch (IOException e) { discard(); return false; }
    }

    void append(byte[] id, byte[] encrypted) {
        if (data == null) return;
        if (cursor + 56 + encrypted.length > limit) { close(); return; }
        try {
            data.setLength(cursor);
            data.seek(cursor);
            data.write(id);
            data.writeInt(encrypted.length);
            data.write(digest(encrypted));
            data.write(encrypted);
            cursor = data.getFilePointer();
        } catch (IOException e) { discard(); }
    }
    public void close() {
        if (data != null) try { data.close(); } catch (IOException ignored) {}
        data = null;
    }
    void discard() { close(); file.delete(); }
}
