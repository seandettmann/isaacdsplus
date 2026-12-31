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
        // A second unlock during login cannot bypass the durable checkpoint.
        check(sync.run(baseline,null,steam).pending==1 && steam.writes==0);
        Files.write(save.toPath(),ascii("ISAACSO1o1:4:locka3:ftt"));
        Files.writeString(ledger.toPath(),"DSCAND1\neternal\n"+"0".repeat(111)+"110\n");
        Steam racing=new Steam();
        check(sync.run(pending,null,racing).pending==1 && racing.writes==1 && racing.mask==17);
        Files.write(save.toPath(),earned);
        Files.writeString(ledger.toPath(),"DSCAND1\neternal\n"+"0".repeat(112)+"10\n");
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

    static void uploads()throws Exception{
        String source=FLAGS+fields(E);
        byte[] remote=ascii(source), local=DsCloudSave.verifiedImport(ascii(source.replace(",2,",",21,")),E);
        String baseline=DsSaveInventory.hash(DsCloudSave.verifiedImport(remote,E));
        DsCloudSync plan=new DsCloudSync(local,remote,E,baseline,true);
        DsCloudSync.Remote before=new DsCloudSync.Remote();
        before.path="serial.txt";before.bytes=remote;before.change=2;
        class Transfer implements DsCloudSync.Transfer {
            int reads,puts,commits;
            String fault="";
            byte[] live=remote;
            public DsCloudSync.Remote read()throws IOException{
                reads++;
                if(reads==2 && fault.equals("offline"))throw new IOException("lost connection");
                DsCloudSync.Remote r=new DsCloudSync.Remote();
                r.path=before.path;r.change=before.change;r.bytes=live;
                if(reads==2 && fault.equals("other device"))r.change++;
                return r;
            }
            public byte[] local(){return reads==2 && fault.equals("local edit")?new byte[0]:local;}
            public void put()throws IOException{
                puts++;
                if(fault.equals("put"))throw new IOException("interrupted PUT");
            }
            public boolean commit()throws IOException{
                commits++;
                live=plan.serial;
                if(fault.equals("ack"))throw new IOException("lost acknowledgement");
                return true;
            }
        }
        Transfer held=new Transfer();
        reject(()->new DsCloudSync(local,remote,E,baseline).transfer(before,2,local,held));
        check(held.puts==0 && held.commits==0);
        for(String fault:new String[]{"put","offline","other device","local edit","ack"}){
            Transfer tx=new Transfer();tx.fault=fault;
            reject(()->plan.transfer(before,2,local,tx));
            boolean accepted=fault.equals("ack");
            check(tx.puts==1 && tx.commits==(accepted?1:0));
            check(new DsCloudSync(local,tx.live,E,baseline).action==
                    (accepted?DsCloudSync.Action.SAME:DsCloudSync.Action.HELD));
        }
        Transfer ok=new Transfer();
        check(plan.transfer(before,2,local,ok) && ok.puts==1 && ok.commits==1);
        before.verify(ok.read(),plan.serial);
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
        File[] separate={new File(root,"saves/continuum_eternal.txt.bak"),
                new File(root,"saves/continuum_eternal.txt"),new File(root,"saves/thegone_eternal.txt"),
                new File(root,"saves/bumba_eternal.txt")};
        for(File f:separate){
            Files.writeString(f.toPath(),"untouched");
            check(new DsCloudPull(root,E,DsCloudRecovery.read(files[6]),DsSaveInventory.hash(local))
                    .decision==DsCloudPull.Decision.REVIEW);
        }
        DsRestore preview=DsRestore.preview(root,E,prior);
        File full=new File(root.getPath()){
            @Override public long getUsableSpace(){return 0;}
        };
        reject(()->preview.prepare(full));
        check(Arrays.equals(local,DsCloudSync.snapshot(root,E)) && !DsRestore.undo(root,E).exists());
        File ticket=preview.prepare(root);
        DsRestore.resume(root,ticket.getName(),root,E,preview.location(),preview.previous.sha256,preview.fingerprint).commit(root);
        check(Arrays.equals(prior,DsCloudSync.snapshot(root,E)));
        new DsRestore(root,E,Files.readAllBytes(DsRestore.undo(root,E).toPath())).commit(root);
        check(Arrays.equals(local,DsCloudSync.snapshot(root,E)));
        for(File f:separate)check(Files.readString(f.toPath()).equals("untouched"));
        // Simulate death either side of the primary rename. No old undo is
        // displaced until the replacement is proven to have happened.
        File undo=DsRestore.undo(root,E);
        File staged=new File(undo+".pending-"+DsSaveInventory.hash(local)+"-"+DsSaveInventory.hash(prior));
        Files.write(staged.toPath(),local);
        DsRestore.readyRoot(root);
        check(!staged.exists() && Arrays.equals(prior,Files.readAllBytes(undo.toPath())));
        Files.write(staged.toPath(),local);
        Files.write(active.toPath(),prior);
        DsRestore.readyRoot(root);
        check(!staged.exists() && Arrays.equals(local,Files.readAllBytes(undo.toPath())));
        Files.write(staged.toPath(),new byte[]{1});
        reject(()->DsRestore.readyRoot(root));
        check(staged.exists() && Arrays.equals(prior,DsCloudSync.snapshot(root,E)));
        check(staged.delete());
        Files.write(active.toPath(),local);
        File journal=new File(active+".ds-candidates.pending");
        check(journal.createNewFile());
        reject(()->DsCloudSync.snapshot(root,E));
        reject(()->DsRestore.preview(root,E,prior));
        check(journal.delete());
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
        b.build++;
        reject(()->a.verify(b,b.bytes));
        b.build--;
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
        uploads();
        awards(new File(args[0],"offline"));
        saves(new File(args[0],"recovery"));
        System.out.println("PASS: offline capture, reconsent, lost reply, concurrent edits, four recovery generations and rollback");
    }
}
