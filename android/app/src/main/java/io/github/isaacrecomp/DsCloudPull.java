package io.github.isaacrecomp;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.BitSet;

/** Account-, storage- and edition-scoped pull. Never opens a network connection. */
final class DsCloudPull {
    enum Decision { CURRENT, KEEP_LOCAL, REVIEW, INSTALL }
    final DsRestore plan;
    final Decision decision;

    static String storageKey(File root,int edition)throws IOException {
        return DsSaveInventory.hash((DsProgress.TAGS[edition]+"\n"+root.getCanonicalPath())
                .getBytes(StandardCharsets.UTF_8));
    }

    static String scope(String account,File root,int edition) throws IOException {
        if(account==null || !account.matches("[0-9]{17}") || edition<0 || edition>=DsProgress.TAGS.length)
            throw new IOException("Missing verified account or edition");
        return DsSaveInventory.hash((account+"\n"+DsProgress.TAGS[edition]+"\n"+root.getCanonicalPath())
                .getBytes(StandardCharsets.UTF_8));
    }

    DsCloudPull(File root,int edition,byte[] serial,String baseline) throws IOException {
        byte[] incoming=DsCloudSave.verifiedImport(serial,edition);
        synchronized(DsRestore.class){
            if(DsRestore.playing())throw new IOException("Game active");
            File dir=new File(root,"saves");
            if(!dir.getCanonicalFile().equals(dir))throw new IOException("Unexpected save location");
            if(!dir.exists()){
                // Creating saves/ changes legacy lookup for every edition.
                // Refuse to shadow any existing save, backup, or interrupted write.
                File[] entries=root.listFiles();
                if(entries==null)throw new IOException("Cannot inspect storage");
                for(File file:entries){
                    String name=file.getName();
                    for(String base:DsProgress.FILES)
                        if(name.startsWith(base))throw new IOException("Legacy saves require migration");
                    if(name.startsWith("continuum_") || name.startsWith("thegone_") ||
                            name.startsWith("bumba_") || name.startsWith(".ds-cloud-") || name.equals(".ds-group"))
                        throw new IOException("Legacy progress requires migration");
                }
                if(!dir.mkdir())throw new IOException("Cannot create save directory");
            }
            plan=new DsRestore(root,edition,incoming);
        }
        if(plan.fingerprint.equals(plan.previous.sha256) ||
                (plan.previous.status==DsSaveInventory.Status.PARSEABLE &&
                 DsCloudSave.sameProgress(DsSaveInventory.snapshot(root,plan.previous),incoming,edition)))
            decision=Decision.CURRENT;
        else if(plan.fingerprint.equals(baseline)) decision=Decision.KEEP_LOCAL;
        else if(hasSuspension(root,edition)) decision=Decision.REVIEW;
        else if(plan.previous.status==DsSaveInventory.Status.MISSING) {
            // A deleted active save with recovery history is not a fresh install.
            boolean history=baseline!=null || DsRestore.undo(root,edition).exists();
            File[] files=DsProgress.saveDirectory(root).listFiles();
            if(files==null)throw new IOException("Cannot inspect recovery history");
            for(File file:files)
                history|=file.getName().startsWith(".ds-cloud-"+DsProgress.TAGS[edition]+"-") ||
                        file.getName().startsWith(DsProgress.FILES[edition]+".");
            for(int i=1;i<DsSaveInventory.SLOTS;i++)
                history|=DsSaveInventory.inspectOne(root,edition,i).status!=DsSaveInventory.Status.MISSING;
            decision=history ? Decision.REVIEW : Decision.INSTALL;
        } else if(!plan.previous.sha256.equals(baseline)) decision=Decision.REVIEW;
        else {
            byte[] local=DsSaveInventory.snapshot(root,plan.previous);
            int slots=DsCatalog.IDS[edition].length;
            BitSet lost=DsProgress.saved(local,slots);
            lost.andNot(DsProgress.saved(incoming,slots));
            // Only an exact Steam projection is replaceable. Native-only fields
            // (including future versions) must survive an automatic pull.
            decision=DsCloudSave.sameProgress(local,local,edition) && lost.isEmpty() && DsCloudSave.nonDecreasing(local,incoming,edition)
                    ? Decision.INSTALL : Decision.REVIEW;
        }
    }

    private static boolean hasSuspension(File root,int edition)throws IOException {
        String name="continuum_"+DsProgress.TAGS[edition]+".txt";
        File[] slots=DsProgress.saveDirectory(root).listFiles((d,n)->n.equals(name) || n.startsWith(name+"."));
        if(slots==null)throw new IOException("Cannot inspect suspended runs");
        return slots.length!=0;
    }
}
