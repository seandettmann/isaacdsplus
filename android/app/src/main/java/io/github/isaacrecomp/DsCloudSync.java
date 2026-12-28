package io.github.isaacrecomp;

import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.BitSet;

/** Compare the progress Steam can represent. Never install a reduced export over a native save. */
final class DsCloudSync {
    enum Action { SAME, REVIEW, HELD, UPLOAD }
    final Action action;
    final byte[] serial;
    final String fingerprint;

    DsCloudSync(byte[] local, byte[] remote, int edition, String baseline) throws IOException {
        this(local,remote,edition,baseline,false);
    }

    DsCloudSync(byte[] local,byte[] remote,int edition,String baseline,boolean syncNow)throws IOException {
        serial=DsCloudSave.verifiedExport(local,edition);
        byte[] projected=DsCloudSave.verifiedImport(serial,edition);
        byte[] steam=DsCloudSave.verifiedImport(remote,edition);
        fingerprint=DsSaveInventory.hash(projected);
        int slots=DsCatalog.IDS[edition].length;
        BitSet lost=DsProgress.saved(steam,slots);
        lost.andNot(DsProgress.saved(projected,slots));
        if(Arrays.equals(projected,steam)) action=Action.SAME;
        else if(DsSaveInventory.hash(steam).equals(baseline) && lost.isEmpty() &&
                DsCloudSave.nonDecreasing(steam,projected,edition)) action=syncNow?Action.UPLOAD:Action.HELD;
        else action=Action.REVIEW;
    }

    // Only the first re-list may observe the change number assigned to our
    // own batch. A second writer (even with identical bytes) invalidates it.
    static final class Remote {
        String path;
        long change,build;
        int platforms;
        byte[] bytes;

        void unchanged(Remote next,long allowedChange,byte[] local,byte[] now)throws IOException{
            if(!path.equals(next.path) || !Arrays.equals(bytes,next.bytes) ||
                    platforms!=next.platforms || build!=next.build ||
                    (next.change!=change && next.change!=allowedChange) ||
                    !Arrays.equals(local,now))throw new IOException("Save changed");
        }

        void verify(Remote after,byte[] sent)throws IOException{
            if(!path.equals(after.path) || build!=after.build || after.platforms!=platforms || !Arrays.equals(sent,after.bytes))
                throw new IOException("Upload not verified");
        }
    }

    interface Transfer {
        Remote read() throws Exception;
        byte[] local() throws Exception;
        void put() throws Exception;
        boolean commit() throws Exception;
    }

    // A lost PUT or commit acknowledgement must escape to the caller. Only
    // a new comparison can decide whether another attempt is appropriate.
    boolean transfer(Remote before,long batchChange,byte[] local,Transfer tx)throws Exception {
        if(action!=Action.UPLOAD)throw new IOException("Upload needs Sync now");
        Remote current=tx.read();
        before.unchanged(current,batchChange,local,tx.local());
        tx.put();
        Remote staged=tx.read();
        current.unchanged(staged,current.change,local,tx.local());
        return tx.commit();
    }

    static byte[] snapshot(File root,int edition)throws IOException {
        File dir=DsProgress.saveDirectory(root);
        File file=new File(dir,DsSaveInventory.filename(edition,0));
        if(!file.getCanonicalFile().equals(file) || new File(file+".tmp").exists() ||
                new File(file+".ds-candidates.pending").exists())
            throw new IOException("Save unavailable");
        return DsSaveInventory.snapshot(root,DsSaveInventory.inspectOne(root,edition,0));
    }
}
