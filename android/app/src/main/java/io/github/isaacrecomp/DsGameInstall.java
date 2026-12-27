package io.github.isaacrecomp;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.security.MessageDigest;
import java.util.function.Predicate;

/** A single fixed destination. Steam manifest paths never become filesystem paths. */
final class DsGameInstall {
    static final String NAME = "Isaac.exe";
    static final int MAX_CHUNK = 8 * 1024 * 1024;
    static final long MAX_FILE = 128L * 1024 * 1024;
    private static final String PART = ".steam-isaac.part";

    static final class Problem extends Exception {
        Problem(String message) { super(message); }
    }

    interface Transfer {
        void download(DsGameInstall out) throws Exception;
    }

    private final FileOutputStream stream;
    private final MessageDigest digest;
    private final long size;
    private long written;

    private DsGameInstall(FileOutputStream stream, long size) throws Exception {
        this.stream = stream;
        this.size = size;
        digest = MessageDigest.getInstance("SHA-1"); // Steam's file digest
    }

    int append(long offset, byte[] bytes) throws Exception {
        checkCancelled();
        if (offset != written || bytes.length == 0 || bytes.length > MAX_CHUNK || bytes.length > size - written)
            throw new Problem("Steam returned an inconsistent file. Try again.");
        stream.write(bytes);
        digest.update(bytes);
        written += bytes.length;
        return (int)(100 * written / size);
    }

    static void checkCancelled() throws InterruptedException {
        if (Thread.currentThread().isInterrupted()) throw new InterruptedException();
    }

    // Single writer, including during a rapid cancel/retry. Only remove our own private staging file.
    static void install(File root, long size, byte[] hash, Transfer transfer, Predicate<File> supported) throws Exception {
        install(root, size, hash, transfer, supported, supported, () -> true);
    }

    static synchronized void install(File root, long size, byte[] hash, Transfer transfer,
                                     Predicate<File> supported, Predicate<File> keepExisting,
                                     java.util.function.BooleanSupplier active) throws Exception {
        if (!active.getAsBoolean()) throw new InterruptedException();
        checkCancelled();
        if (size <= 0 || size > MAX_FILE || hash.length != 20)
            throw new Problem("Steam returned unexpected game metadata.");
        if (!root.isDirectory() && !root.mkdirs()) throw new IOException();
        File target = new File(root, NAME);
        File part = new File(root, PART);
        if (part.exists() && !part.delete()) throw new IOException();
        if (root.getUsableSpace() < size + 16 * 1024 * 1024)
            throw new Problem("Free up some space on this device and try again.");
        if (!part.createNewFile()) throw new IOException();
        try {
            try (FileOutputStream stream = new FileOutputStream(part)) {
                DsGameInstall writer = new DsGameInstall(stream, size);
                transfer.download(writer);
                checkCancelled();
                if (writer.written != size || !MessageDigest.isEqual(hash, writer.digest.digest()))
                    throw new Problem("Isaac.exe failed Steam’s file check. Try again.");
                stream.getFD().sync();
            }
            if (!supported.test(part)) throw new Problem("This version of Isaac.exe is unsupported by DS+.");
            checkCancelled();
            if (target.exists() && keepExisting.test(target)) return;
            if (!active.getAsBoolean()) throw new InterruptedException();
            if (!part.renameTo(target)) throw new IOException();
        } finally {
            if (part.exists()) part.delete();
        }
    }
}
