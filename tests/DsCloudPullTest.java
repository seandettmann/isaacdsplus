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
            DsCloudPull init=new DsCloudPull(root,e,first,null);
            check(init.decision==INSTALL);
            init.plan.commit(root);
            String baseline=init.plan.fingerprint;
            check(new DsCloudPull(root,e,first,null).decision==CURRENT);
            check(new DsCloudPull(root,e,later,null).decision==REVIEW);
            check(new DsCloudPull(root,e,later,"different").decision==REVIEW);
            DsCloudPull next=new DsCloudPull(root,e,later,baseline);
            check(next.decision==INSTALL);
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
        System.out.println("PASS: account and edition isolation, remote advance, conflict, rollback, live game and undo");
    }
}
