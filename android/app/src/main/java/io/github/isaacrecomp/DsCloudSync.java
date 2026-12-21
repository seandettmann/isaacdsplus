package io.github.isaacrecomp;

import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.BitSet;

/** Compare the progress Steam can represent. Never install a reduced export over a native save. */
final class DsCloudSync {
    enum Action { SAME, REVIEW, UPLOAD }
    final Action action;
    final byte[] serial;
    final String fingerprint;

    DsCloudSync(byte[] local, byte[] remote, int edition, String baseline) throws IOException {
        serial=DsCloudSave.verifiedExport(local,edition);
        byte[] projected=DsCloudSave.verifiedImport(serial,edition);
        byte[] steam=DsCloudSave.verifiedImport(remote,edition);
        fingerprint=DsSaveInventory.hash(projected);
        int slots=DsCatalog.IDS[edition].length;
        BitSet lost=DsProgress.saved(steam,slots);
        lost.andNot(DsProgress.saved(projected,slots));
        if(Arrays.equals(projected,steam)) action=Action.SAME;
        else if(DsSaveInventory.hash(steam).equals(baseline) && lost.isEmpty() &&
                DsCloudSave.nonDecreasing(steam,projected,edition)) action=Action.UPLOAD;
        else action=Action.REVIEW;
    }

    static byte[] snapshot(File root,int edition)throws IOException {
        File dir=DsProgress.saveDirectory(root);
        File file=new File(dir,DsSaveInventory.filename(edition,0));
        if(!file.getCanonicalFile().equals(file) || new File(file+".tmp").exists())
            throw new IOException("Save unavailable");
        return DsSaveInventory.snapshot(root,DsSaveInventory.inspectOne(root,edition,0));
    }
}
