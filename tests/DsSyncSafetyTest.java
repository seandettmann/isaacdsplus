package io.github.isaacrecomp;

import java.io.*;
import java.nio.file.Files;
import java.util.*;
import static io.github.isaacrecomp.DsRestoreTest.*;
import static io.github.isaacrecomp.DsCloudSaveTest.*;

/** Offline only. Simulate restarting with just the files and durable checkpoint. */
public class DsSyncSafetyTest {
    static final String ACCOUNT="76561198000000000";
    static final int E=2;

    static class Steam implements DsAchievementSync.Remote {
        int mask=1, writes;
        boolean expired, loseReply;
        public DsSteamAchievements read()throws IOException{
            if(expired)throw new IOException("signed out");
            DsSteamAchievements state=new DsSteamAchievements();
            for(int i=0;i<DsCatalog.POSITIONS.length;i++){
                int p=DsCatalog.POSITIONS[i];
                if(p>=0)state.bit(p/32,p%32,DsCatalog.IDS[E][i],null);
            }
            state.stat(2,mask);
            state.crc=91;
            return state;
        }
        public void store(int crc,Map<Integer,Integer> changes)throws IOException{
            check(crc==91 && changes.equals(Map.of(2,17)));
            writes++;
            mask=changes.get(2);
            if(loseReply)throw new IOException("connection lost");
        }
    }

    static void awards(File root)throws Exception{
        check(root.mkdirs());
        DsAchievementSync sync=new DsAchievementSync(root,E,ACCOUNT);
        String baseline=sync.baseline();
        File save=new File(root,DsProgress.FILES[E]), ledger=new File(save+".ds-candidates");
        byte[] earned=ascii("ISAACSO1o1:4:locka3:ftf");
        Files.write(save.toPath(),earned);
        check(!sync.needsCheck(baseline)); // imported flag alone
        Files.writeString(ledger.toPath(),"DSCAND1\neternal\n"+"0".repeat(112)+"10\n");
        String pending=sync.capture(baseline).checkpoint;
        Steam steam=new Steam();
        steam.expired=true;
        reject(()->sync.run(pending,null,steam));
        check(steam.writes==0);
        Files.write(save.toPath(),ascii("ISAACSO1o1:4:locka3:fff"));
        steam.expired=false;
        check(sync.run(pending,null,steam).pending==1 && steam.writes==0);
        Files.write(save.toPath(),ascii("ISAACSO1o1:4:locka3:ftt"));
        Files.writeString(ledger.toPath(),"DSCAND1\neternal\n"+"0".repeat(111)+"110\n");
        String resumed=new DsAchievementSync(root,E,ACCOUNT).baseline(pending);
        check(sync.capture(resumed).pending.cardinality()==1);
        reject(()->new DsAchievementSync(root,E,"76561198000000001").baseline(pending));
        reject(()->new DsAchievementSync(root,1,ACCOUNT).baseline(pending));
        reject(()->sync.baseline(pending+"x"));
        File tmp=new File(ledger+".tmp");
        check(tmp.createNewFile());
        reject(()->sync.run(resumed,null,steam));
        check(tmp.delete());
        steam.loseReply=true;
        reject(()->sync.run(resumed,null,steam));
        check(steam.writes==1);
        check(new DsAchievementSync(root,E,ACCOUNT).run(resumed,null,steam).pending==0);
        check(steam.writes==1 && steam.mask==17);
    }

    static void saves(File root)throws Exception{
        check(new File(root,"saves").mkdirs());
        String scope=DsCloudPull.scope(ACCOUNT,root,E);
        String source=FLAGS+fields(E);
        byte[] remote=ascii(source), local=DsCloudSave.verifiedImport(remote,E);
        File active=new File(root,"saves/"+DsProgress.FILES[E]);
        Files.write(active.toPath(),local);
        File pending=new File(active+".ds-candidates.pending");
        check(pending.createNewFile());
        reject(()->new DsCloudPull(root,E,remote,null));
        check(pending.delete());
        byte[] extended=ascii(new String(local,java.nio.charset.StandardCharsets.US_ASCII)
                .replace("o20:","o21:5:locala1:o1:1:xt"));
        Files.write(active.toPath(),extended);
        check(new DsCloudPull(root,E,ascii(source.replace(",2,",",17,")),DsSaveInventory.hash(extended))
                .decision==DsCloudPull.Decision.REVIEW);
        check(Arrays.equals(extended,DsCloudSync.snapshot(root,E)));
        Files.write(active.toPath(),local);
        File folder=new File(root,"saves/.ds-cloud-eternal-"+scope);
        check(folder.createNewFile());
        reject(()->DsCloudRecovery.retain(root,E,scope,local,remote));
        check(folder.delete());
        for(int i=10;i<17;i++){
            byte[] data=ascii(source.replace(",2,",","+i+","));
            DsCloudRecovery.retain(root,E,scope,DsCloudSave.verifiedImport(data,E),data);
            DsCloudRecovery.retain(root,E,scope,DsCloudSave.verifiedImport(data,E),data);
        }
        check(folder.list().length==8);
        File[] files=folder.listFiles(); Arrays.sort(files);
        for(int i=0;i<4;i++)
            check(Arrays.equals(DsCloudRecovery.read(files[i]),DsCloudSave.verifiedImport(DsCloudRecovery.read(files[i+4]),E)));
        File[] versions=DsCloudRecovery.list(root,E,scope,true);
        check(versions.length==4 && versions[0].equals(files[3]));
        String other=DsCloudPull.scope("76561198000000001",root,E);
        reject(()->DsCloudRecovery.restore(root,E,other,true,files[2]));
        reject(()->DsCloudRecovery.restore(root,1,scope,true,files[2]));
        reject(()->DsCloudRecovery.restore(root,E,scope,false,files[2]));
        byte[] prior=DsCloudRecovery.restore(root,E,scope,true,files[2]);
        check(Arrays.equals(prior,DsCloudRecovery.restore(root,E,scope,false,files[6])));
        String review=new DsRestore(root,E,prior).comparison();
        check(review.contains("Local 2 wins") && review.contains("Steam 15 wins"));
        new DsRestore(root,E,prior).commit(root);
        check(Arrays.equals(prior,DsCloudSync.snapshot(root,E)));
        new DsRestore(root,E,Files.readAllBytes(DsRestore.undo(root,E).toPath())).commit(root);
        check(Arrays.equals(local,DsCloudSync.snapshot(root,E)));
        Files.write(files[3].toPath(),new byte[0]);
        reject(()->DsCloudRecovery.retain(root,E,scope,local,remote));
        check(Arrays.equals(local,DsCloudSync.snapshot(root,E)));
        DsCloudSync.Remote a=new DsCloudSync.Remote(),b=new DsCloudSync.Remote();
        a.path=b.path="serial.txt";a.bytes=b.bytes=remote;a.change=1;b.change=2;
        a.unchanged(b,2,local,local);
        reject(()->a.unchanged(b,1,local,local));
        reject(()->a.unchanged(b,2,local,prior));
        b.bytes=ascii(source.replace(",2,",",23,"));
        reject(()->a.unchanged(b,2,local,local));
        reject(()->a.verify(b,remote));
        a.verify(b,b.bytes);
        b.path="./serial.txt";
        reject(()->a.verify(b,b.bytes));
    }

    public static void main(String[] args)throws Exception{
        DsSyncConsent setup=DsSyncConsent.initial(true,false,false);
        check(setup.awards && setup.saves && !setup.confirmed);
        for(boolean a:new boolean[]{true,false})for(boolean b:new boolean[]{true,false}){
            DsSyncConsent upgrade=DsSyncConsent.initial(false,a,b);
            check(upgrade.saves==a && upgrade.awards==b && !upgrade.confirmed);
            try{upgrade.confirm(true,true,true);throw new AssertionError();}catch(IllegalStateException expected){}
            DsSyncConsent choice=setup.confirm(true,a,b);
            check(choice.saves==a && choice.awards==b && choice.confirmed);
        }
        try{setup.confirm(false,true,true);throw new AssertionError();}catch(IllegalStateException expected){}
        awards(new File(args[0],"offline"));
        saves(new File(args[0],"recovery"));
        System.out.println("PASS: offline capture, reconsent, lost reply, concurrent edits, four recovery generations and rollback");
    }
}
