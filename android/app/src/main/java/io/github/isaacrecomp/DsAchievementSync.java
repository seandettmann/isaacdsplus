package io.github.isaacrecomp;

import java.io.File;
import java.io.IOException;
import java.util.BitSet;
import java.util.Map;

/** One authenticated attempt. The save and candidate ledger stay read-only. */
final class DsAchievementSync {
    interface Remote {
        DsSteamAchievements read() throws Exception;
        void store(int crc,Map<Integer,Integer> changes) throws Exception;
    }

    final String scope;
    private final File save,ledger;
    private final int edition;
    private final String[] ids;

    DsAchievementSync(File root,int edition,String account) throws IOException {
        scope=DsCloudPull.scope(account,root,edition);
        this.edition=edition;
        ids=DsCatalog.IDS[edition];
        File dir=DsProgress.saveDirectory(root);
        DsProgress.requireStable(dir);
        save=new File(dir,DsProgress.FILES[edition]);
        ledger=new File(dir,save.getName()+".ds-candidates");
    }

    private void stable() throws IOException {
        DsProgress.requireStable(save.getParentFile());
        if(new File(ledger+".pending").exists())throw new IOException("Achievement commit in progress");
        for(File f:new File[]{save,ledger})
            if(!f.equals(f.getCanonicalFile()) || new File(f+".tmp").exists())
                throw new IOException("Achievement evidence unavailable");
    }

    private BitSet history() throws IOException {
        stable();
        if(!ledger.exists() && ledger.getParentFile().canRead())return new BitSet();
        return DsProgress.ledger(DsProgress.read(ledger,256),DsProgress.TAGS[edition],ids.length);
    }

    private BitSet saved() throws IOException {
        stable();
        return DsProgress.saved(DsProgress.read(save,DsProgress.MAX_SAVE),ids.length);
    }

    // Establish consent from current progress. No historical awards, even if
    // they were already pending in the separate manual review queue.
    String baseline() throws IOException {return baseline(null);}
    String baseline(String held) throws IOException {
        BitSet observed=history();
        BitSet local=!save.exists() && save.getParentFile().canRead() ? new BitSet() : saved();
        return DsAchievementQueue.resume(held,scope,ids,local,observed);
    }

    DsAchievementQueue capture(String checkpoint) throws IOException {
        BitSet observed=history();
        BitSet local=!save.exists() && save.getParentFile().canRead() ? new BitSet() : saved();
        if(!observed.equals(history()))throw new IOException("Achievement evidence changed");
        DsAchievementQueue q=new DsAchievementQueue(checkpoint,scope,ids,local,observed,new byte[ids.length]);
        if(q.reset)throw new IOException("Achievement baseline changed");
        return q;
    }
    boolean needsCheck(String checkpoint) throws IOException {
        return !capture(checkpoint).pending.isEmpty();
    }

    static final class Result {
        final DsSteamAchievements snapshot;
        final String checkpoint;
        final int pending;
        Result(DsSteamAchievements snapshot,DsAchievementQueue queue){
            this.snapshot=snapshot;
            checkpoint=queue.checkpoint;
            pending=queue.pending.cardinality();
        }
    }

    // Null selection is reserved for the consent-checked automatic path.
    Result run(String checkpoint,BitSet selection,Remote remote) throws Exception {
        if(checkpoint==null || !checkpoint.startsWith(scope+"|"))
            throw new IOException("Achievement account, edition or storage changed");
        DsSteamAchievements current=remote.read();
        if(!current.verifiedSchema())throw new IOException("Steam schema changed");
        BitSet local=saved(), observed=history();
        byte[] states=current.match(ids);
        DsAchievementQueue before=new DsAchievementQueue(checkpoint,scope,ids,local,observed,states);
        if(before.reset)throw new IOException("Achievement baseline changed");
        BitSet batch=selection==null ? (BitSet)before.review.clone() :
                DsAchievementQueue.revalidate(checkpoint,scope,ids,selection,local,observed,states);
        // Authentication may span another save. Only send slots that were
        // already waiting in the committed checkpoint supplied by the service.
        if(selection==null){
            DsAchievementQueue durable=new DsAchievementQueue(checkpoint,scope,ids,
                    new BitSet(),new BitSet(),new byte[ids.length]);
            batch.and(durable.pending);
        }
        if(batch.isEmpty())return new Result(current,before);
        Map<Integer,Integer> changes=current.verifiedChanges(ids,batch);
        if(!local.equals(saved()) || !observed.equals(history()))
            throw new IOException("Achievement evidence changed");
        remote.store(current.crc,changes);
        DsSteamAchievements after=remote.read();
        if(!after.verifiedSchema())throw new IOException("Steam schema changed");
        return new Result(after,new DsAchievementQueue(before.checkpoint,scope,ids,local,observed,after.match(ids)));
    }
}
