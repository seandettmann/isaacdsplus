package io.github.isaacrecomp;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.Arrays;

public final class DsGameInstallTest {
    private static final byte[] SAMPLE = {1, 2, 3, 4};
    private static final DsGameInstall.Transfer GOOD = writer -> {
        if (writer.append(0, new byte[]{1, 2}) != 50 || writer.append(2, new byte[]{3, 4}) != 100)
            throw new AssertionError();
    };

    static void reject(File root, long size, byte[] digest, DsGameInstall.Transfer transfer,
                       boolean recognized) throws Exception {
        try {
            DsGameInstall.install(root, size, digest, transfer, f -> recognized);
            throw new AssertionError("Invalid transfer accepted");
        } catch (DsGameInstall.Problem | IOException | InterruptedException expected) {
            Thread.interrupted();
            if (root.listFiles().length != 1) throw new AssertionError("Left partial data");
        }
    }

    public static void main(String[] args) throws Exception {
        File root = Files.createTempDirectory("ds-install").toFile();
        Path save = new File(root, "save").toPath();
        Path target = new File(root, DsGameInstall.NAME).toPath();
        Files.write(save, new byte[]{7});
        byte[] hash = MessageDigest.getInstance("SHA-1").digest(SAMPLE);
        boolean[] active = {true};
        try {
            DsGameInstall.install(root,4,hash,w->{ GOOD.download(w); active[0]=false; },f->true,()->active[0]);
            throw new AssertionError("Cancelled generation installed the executable");
        } catch (InterruptedException expected) {
            if(root.listFiles().length!=1) throw new AssertionError();
        }
        reject(root, 4, new byte[20], GOOD, true);
        reject(root, 4, hash, GOOD, false);
        reject(root, 4, hash, w -> w.append(1, SAMPLE), true);
        reject(root, 4, hash, w -> w.append(0, new byte[0]), true);
        reject(root, 4, hash, w -> w.append(0, new byte[6]), true);
        reject(root, 4, hash, w -> w.append(0, new byte[2]), true);
        reject(root, 4, hash, w -> { throw new IOException(); }, true);
        reject(root, 4, hash, w -> { GOOD.download(w); Thread.currentThread().interrupt(); }, true);
        reject(root, DsGameInstall.MAX_FILE + 1, hash, GOOD, true);
        Files.write(root.toPath().resolve(".steam-isaac.part"), new byte[]{0});
        DsGameInstall.install(root, 4, hash, GOOD, f -> true);
        if (!Arrays.equals(Files.readAllBytes(target), SAMPLE)) throw new AssertionError();
        Files.write(target, new byte[]{5});
        DsGameInstall.install(root, 4, hash, GOOD, f -> true);
        if (Files.readAllBytes(target)[0] != 5 || Files.readAllBytes(save)[0] != 7 || root.listFiles().length != 2)
            throw new AssertionError("Overwrote an existing installation or save");
        Files.delete(target);
        Files.delete(save);
        Files.delete(root.toPath());
        System.out.println("PASS: Steam staging, length, digest, edition, cancellation, cleanup and existing files");
    }
}
