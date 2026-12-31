package io.github.isaacrecomp;

import java.io.*;
import java.util.BitSet;

/** Immutable preview in memory. The only write entry point is commit after confirmation. */
final class DsRestore {
    private static Object game;
    private static long epoch;
    static synchronized void started(Object activity) { game = activity; epoch++; }
    static synchronized void stopped(Object activity) { if (game == activity) game = null; }
    static synchronized boolean playing() { return game != null; }
    static synchronized long idleEpoch() throws IOException { check(game == null); return epoch; }

    private final File root, target;
    private final byte[] incoming;
    private final long previewEpoch;
    private final boolean displayOnly;
    final DsSaveInventory.Entry previous;
    final int edition, gained, lost;
    private final String beforeWins,afterWins;
    final String fingerprint;

    static File undo(File root, int edition) {
        return new File(new File(root, "saves"), DsSaveInventory.filename(edition, 0) + ".ds-before-import");
    }
    // The old undo remains live until the primary rename succeeds. A process
    // death between renames leaves a pinned, self-identifying pending backup.
    static synchronized String readyRoot(File root)throws IOException {
        for(int e=0;e<DsProgress.TAGS.length;e++)recoverUndo(root,e);
        return root.getAbsolutePath();
    }
    static synchronized void recoverUndo(File root,int edition)throws IOException {
        File rollback=undo(root,edition), dir=rollback.getParentFile();
        if(!dir.exists())return;
        check(dir.equals(dir.getCanonicalFile()));
        String prefix=rollback.getName()+".pending-";
        File[] found=dir.listFiles((d,n)->n.startsWith(prefix));
        check(found!=null && found.length<=1);
        if(found.length==0)return;
        File staged=found[0];
        safe(staged);
        safe(rollback);
        File active=new File(dir,DsProgress.FILES[edition]);
        safe(active);
        DsProgress.requireStable(dir);
        String pair=staged.getName().substring(prefix.length());
        check(pair.matches("[a-f0-9]{64}-[a-f0-9]{64}"));
        String before=pair.substring(0,64),after=pair.substring(65);
        check(before.equals(DsSaveInventory.hash(DsProgress.read(staged,DsProgress.MAX_SAVE))));
        String current=DsSaveInventory.hash(DsProgress.read(active,DsProgress.MAX_SAVE));
        if(before.equals(current))check(staged.delete());
        else check(after.equals(current) && staged.renameTo(rollback));
    }

    private static void check(boolean ok) throws IOException {
        if (!ok) throw new IOException("Storage unavailable, save changed, or game running");
    }
    private static void safe(File file) throws IOException {
        check(file.getCanonicalFile().equals(file) && (!file.exists() || file.isFile()));
    }
    static byte[] document(InputStream stream) throws IOException {
        check(stream != null);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] block = new byte[8192];
        int n;
        while ((n = stream.read(block)) != -1) {
            check(n > 0 && n <= DsProgress.MAX_SAVE - out.size());
            out.write(block, 0, n);
        }
        return out.toByteArray();
    }
    static byte[] fromDocument(String name, byte[] bytes, int edition) throws IOException {
        if ("so.sol".equalsIgnoreCase(name)) return DsFlashSave.convert(bytes);
        String base = DsSaveInventory.filename(edition,0);
        if (!base.equals(name)) {
            check(DsSaveInventory.isRecoveryName(name));
            boolean match = false;
            String suffix = "-" + DsSaveInventory.hash(bytes).substring(0,12) + ".recovery";
            for (int i=0; i<DsSaveInventory.SLOTS; i++)
                if ((DsSaveInventory.filename(edition,i) + suffix).equals(name)) match = true;
            check(match);
        }
        return bytes;
    }

    DsRestore(File root, int edition, byte[] bytes) throws IOException {
        this(root,edition,bytes,false);
    }

    static DsRestore preview(File root,int edition,byte[] bytes) throws IOException {
        return new DsRestore(root,edition,bytes,true);
    }

    private DsRestore(File root,int edition,byte[] bytes,boolean displayOnly) throws IOException {
        this.displayOnly=displayOnly;
        synchronized (DsRestore.class) { check(displayOnly || game == null); previewEpoch = epoch; }
        this.root = root;
        this.edition = edition;
        File dir = new File(root,"saves");
        check(dir.isDirectory() && dir.canRead() && dir.canWrite());
        recoverUndo(root,edition);
        target = new File(dir, DsSaveInventory.filename(edition,0));
        safe(target);
        DsProgress.requireStable(target.getParentFile());
        check(!new File(target + ".ds-candidates.pending").exists());
        check(!new File(target + ".tmp").exists());
        previous = DsSaveInventory.inspectOne(root,edition,0);
        check(previous.status == DsSaveInventory.Status.PARSEABLE ||
                (previous.status == DsSaveInventory.Status.MISSING && !target.exists() &&
                 !new File(root, target.getName()).exists()));
        incoming = bytes.clone();
        fingerprint = DsSaveInventory.hash(incoming);
        String[] ids = DsCatalog.IDS[edition];
        BitSet next = DsProgress.saved(incoming, ids.length);
        byte[] prior=previous.status==DsSaveInventory.Status.MISSING?null:DsSaveInventory.snapshot(root,previous);
        beforeWins=wins(prior);
        afterWins=wins(incoming);
        BitSet current = prior==null?new BitSet():DsProgress.saved(prior,ids.length);
        BitSet extra = (BitSet)next.clone();
        extra.andNot(current);
        current.andNot(next);
        gained = DsProgress.namedCount(ids,extra);
        lost = DsProgress.namedCount(ids,current);
    }

    private static String wins(byte[] data){
        if(data==null)return "no save";
        DsProgress.Reader r=new DsProgress.Reader(data);
        r.p="ISAACSO1o".length();
        int fields=r.size();
        for(int i=0;i<fields;i++){
            if("wins".equals(r.text())){
                if(r.get()!='n')break;
                double value=r.number();
                if(value>=0 && value<=Integer.MAX_VALUE && value==(int)value)return (int)value+" wins";
                break;
            }
            r.skip(1);
        }
        return "wins unknown";
    }
    String comparison(){
        return "Local "+beforeWins+"    Steam "+afterWins+"\nUnlocks gained "+gained+"    Lost "+lost;
    }

    static File stage(File dir, byte[] bytes) throws IOException {
        check(dir.getUsableSpace() >= bytes.length);
        File temp = File.createTempFile(".ds-import-", ".part", dir);
        boolean complete = false;
        try {
            try (FileOutputStream out = new FileOutputStream(temp)) {
                out.write(bytes);
                out.getFD().sync();
            }
            check(java.util.Arrays.equals(bytes,DsProgress.read(temp,DsProgress.MAX_SAVE)));
            complete = true;
            return temp;
        } finally { if (!complete) temp.delete(); }
    }

    // Only a confirmed selection crosses process death. Keep large saves out of Binder.
    File prepare(File cache) throws IOException {
        check(displayOnly && !fingerprint.equals(previous.sha256));
        recheck();
        return stage(cache,incoming);
    }

    String location() throws IOException {
        return DsSaveInventory.hash((edition+"\n"+root.getCanonicalPath())
                .getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    static DsRestore resume(File cache,String name,File root,int edition,String location,
                            String before,String after) throws IOException {
        check(name!=null && name.matches("[.]ds-import-[0-9]+[.]part"));
        File file=new File(cache,name);
        safe(file);
        byte[] bytes;
        try { bytes=DsProgress.read(file,DsProgress.MAX_SAVE); }
        finally { check(file.delete()); }
        DsRestore plan=new DsRestore(root,edition,bytes);
        check(plan.location().equals(location) && plan.previous.sha256.equals(before)
                && plan.fingerprint.equals(after));
        return plan;
    }

    private void recheck() throws IOException {
        safe(target);
        DsProgress.requireStable(target.getParentFile());
        check(!new File(target + ".ds-candidates.pending").exists());
        check(!new File(target + ".tmp").exists());
        if (previous.status == DsSaveInventory.Status.MISSING)
            check(!target.exists() && !new File(root,target.getName()).exists());
        else DsSaveInventory.snapshot(root, previous);
    }

    void commit(File currentRoot) throws IOException {
        check(!displayOnly && currentRoot.equals(root) && !fingerprint.equals(previous.sha256));
        File dir = target.getParentFile();
        recheck();
        File replacement = stage(dir,incoming);
        File backup = null;
        try {
            if (previous.status == DsSaveInventory.Status.PARSEABLE)
                backup = stage(dir,DsSaveInventory.snapshot(root,previous));
            recheck();
            // Don't block activity startup for staging or hashing. A game starting
            // even briefly since preview invalidates this transaction.
            synchronized (DsRestore.class) {
                check(game == null && epoch == previewEpoch);
                File pending=null;
                File rollback=undo(root,edition);
                if (backup != null) {
                    safe(rollback);
                    pending=new File(rollback+".pending-"+previous.sha256+"-"+fingerprint);
                    check(!pending.exists() && backup.renameTo(pending));
                }
                if(!replacement.renameTo(target)){
                    if(pending!=null)pending.delete(); // active still contains these bytes
                    throw new IOException("Save replacement failed");
                }
                epoch++;
                if(pending!=null)check(pending.renameTo(rollback));
            }
        } finally {
            if (backup != null) backup.delete();
            replacement.delete();
        }
    }
}
