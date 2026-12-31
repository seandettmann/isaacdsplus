package io.github.isaacrecomp;

import java.io.File;
import java.nio.file.Files;
import java.util.Arrays;
import static io.github.isaacrecomp.DsRestoreTest.*;
import static io.github.isaacrecomp.DsCloudPull.Decision.*;
import static io.github.isaacrecomp.DsCloudSaveTest.*;

public class DsCloudPullTest {
    public static void main(String[] args)throws Exception{
        for(int i=0;i<3;i++){
            final int e=i;
            File root=new File(args[0],"edition"+i);
            check(root.mkdirs());
            String source=FLAGS.substring(0,e==2?400:200)+fields(e);
            byte[] first=ascii(source), later=ascii(source.replace(",2,",",25,"));
            String key=DsCloudPull.scope("10000000000000000",root,e);
            check(!key.equals(DsCloudPull.scope("10000000000000001",root,e)));
            check(!key.equals(DsCloudPull.scope("10000000000000000",root,(e+1)%3)));
            check(!DsCloudPull.storageKey(root,e).equals(DsCloudPull.storageKey(root,(e+1)%3)));
            check(!DsCloudPull.storageKey(root,e).equals(DsCloudPull.storageKey(root.getParentFile(),e)));
            reject(()->new DsCloudPull(root,(e+1)%3,first,null));
            File legacy=new File(root,DsProgress.FILES[(e+1)%3]);
            check(legacy.createNewFile());
            reject(()->new DsCloudPull(root,e,first,null));
            check(!new File(root,"saves").exists());
            check(legacy.delete());
            File suspended=new File(root,"continuum_"+DsProgress.TAGS[e]+".txt");
            check(suspended.createNewFile());
            reject(()->new DsCloudPull(root,e,first,null));
            check(!new File(root,"saves").exists() && suspended.delete());
            DsCloudPull init=new DsCloudPull(root,e,first,null);
            check(init.decision==INSTALL);
            init.plan.commit(root);
            String baseline=init.plan.fingerprint;
            check(new DsCloudPull(root,e,first,null).decision==CURRENT);
            byte[] current=DsCloudSync.snapshot(root,e);
            if(e==2){
                byte[] nativeSave=ascii(new String(current,java.nio.charset.StandardCharsets.US_ASCII)
                        .replace("o20:","o21:5:locala1:o1:1:xt"));
                check(!Arrays.equals(current,nativeSave));
                File active=new File(root,"saves/"+DsProgress.FILES[e]);
                Files.write(active.toPath(),nativeSave);
                check(new DsCloudPull(root,e,first,null).decision==CURRENT);
                check(new DsCloudSync(nativeSave,first,e,null).action==DsCloudSync.Action.SAME);
                check(Arrays.equals(nativeSave,DsCloudSync.snapshot(root,e)));
                Files.write(active.toPath(),current);
            }
            int slots=DsCatalog.IDS[e].length;
            String original=new String(current,java.nio.charset.StandardCharsets.US_ASCII);
            String keyLock="4:locka"+slots+":";
            int start=original.indexOf(keyLock)+keyLock.length();
            String prefix=original.substring(0,start), suffix=original.substring(start+slots);
            byte[] empty=ascii(prefix+"f".repeat(slots)+suffix);
            byte[] earned=ascii(prefix+"ft"+"f".repeat(slots-2)+suffix);
            byte[] emptySerial=DsCloudSave.verifiedExport(empty,e);
            byte[] earnedSerial=DsCloudSave.verifiedExport(earned,e);
            check(new DsCloudSync(earned,emptySerial,e,DsSaveInventory.hash(DsCloudSave.verifiedImport(emptySerial,e)),true).action==DsCloudSync.Action.UPLOAD);
            check(new DsCloudSync(empty,earnedSerial,e,DsSaveInventory.hash(DsCloudSave.verifiedImport(earnedSerial,e))).action==DsCloudSync.Action.REVIEW);
            byte[] advanced=DsCloudSave.verifiedImport(later,e);
            check(new DsCloudSync(current,first,e,null).action==DsCloudSync.Action.SAME);
            check(new DsCloudSync(advanced,first,e,null).action==DsCloudSync.Action.REVIEW);
            check(new DsCloudSync(advanced,first,e,"different").action==DsCloudSync.Action.REVIEW);
            DsCloudSync upload=new DsCloudSync(advanced,first,e,baseline,true);
            check(upload.action==DsCloudSync.Action.UPLOAD);
            check(new DsCloudSync(advanced,first,e,baseline,false).action==DsCloudSync.Action.HELD);
            check(new DsCloudSync(advanced,first,e,null,false).action==DsCloudSync.Action.REVIEW);
            check(new DsCloudSync(advanced,upload.serial,e,baseline,false).action==DsCloudSync.Action.SAME);
            check(Arrays.equals(DsCloudSave.verifiedImport(upload.serial,e),advanced));
            // If Steam accepted the bytes but its reply was lost, a fresh read
            // must suppress a second upload even with the old baseline.
            check(new DsCloudSync(advanced,upload.serial,e,baseline).action==DsCloudSync.Action.SAME);
            check(upload.fingerprint.equals(DsSaveInventory.hash(advanced)));
            check(new DsCloudSync(current,later,e,upload.fingerprint).action==DsCloudSync.Action.REVIEW);
            byte[] divergent=ascii(source.replace(",2,",",3,"));
            check(new DsCloudSync(advanced,divergent,e,baseline).action==DsCloudSync.Action.REVIEW);
            byte[] reset=DsCloudSave.verifiedImport(ascii(source.replace("0'1'0","0'0'0")),e);
            check(new DsCloudSync(reset,first,e,baseline).action==DsCloudSync.Action.REVIEW);
            reject(()->new DsCloudSync(advanced,first,(e+1)%3,baseline));
            reject(()->new DsCloudSync(advanced,new byte[0],e,baseline));
            reject(()->new DsCloudSync(new byte[0],first,e,baseline));
            File pending=new File(root,"saves/"+DsProgress.FILES[e]+".tmp");
            check(pending.createNewFile());
            reject(()->DsCloudSync.snapshot(root,e));
            check(pending.delete());
            File journal=new File(root,"saves/.ds-group");
            check(journal.createNewFile());
            reject(()->DsCloudSync.snapshot(root,e));
            reject(()->new DsCloudPull(root,e,later,baseline));
            check(journal.delete());
            check(new DsCloudPull(root,e,later,null).decision==REVIEW);
            check(new DsCloudPull(root,e,later,"different").decision==REVIEW);
            DsCloudPull next=new DsCloudPull(root,e,later,baseline);
            check(next.decision==INSTALL);
            // Progress changed after preview. A stale pull must preserve it.
            File target=new File(root,"saves/"+DsProgress.FILES[e]);
            Files.write(target.toPath(),earned);
            reject(()->next.plan.commit(root));
            check(Arrays.equals(earned,DsCloudSync.snapshot(root,e)));
            check(new DsCloudPull(root,e,later,baseline).decision==REVIEW);
            Files.write(target.toPath(),current);
            File undo=DsRestore.undo(root,e);
            check(undo.mkdir());
            reject(()->new DsCloudPull(root,e,later,baseline).plan.commit(root));
            check(Arrays.equals(current,DsCloudSync.snapshot(root,e)));
            check(undo.delete());
            Object game=new Object();
            DsRestore.started(game);
            reject(()->next.plan.commit(root));
            reject(()->new DsCloudPull(root,e,later,baseline));
            DsRestore.stopped(game);
            reject(()->next.plan.commit(root));
            new DsCloudPull(root,e,later,baseline).plan.commit(root);
            check(Arrays.equals(Files.readAllBytes(DsRestore.undo(root,e).toPath()),DsCloudSave.verifiedImport(first,e)));
            check(new DsCloudPull(root,e,first,baseline).decision==KEEP_LOCAL);
            check(new DsCloudPull(root,e,ascii(source.replace(",2,",",30,").replace("0'1'0","0'0'0")),
                    next.plan.fingerprint).decision==REVIEW);
            check(new DsCloudPull(root,e,first,next.plan.fingerprint).decision==REVIEW);
        }
        System.out.println("PASS: account and edition isolation, upload eligibility, remote advance, conflict, rollback, live game and undo");
    }
}
