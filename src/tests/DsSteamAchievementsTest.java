package io.github.isaacrecomp;

import java.util.Arrays;
import java.util.BitSet;
import java.util.HashSet;

public class DsSteamAchievementsTest {
    static void reject(Runnable invalid){
        try { invalid.run(); throw new AssertionError(); }
        catch(IllegalArgumentException expected){}
    }
    public static void main(String[] args) throws Exception {
        DsSteamAchievements data=new DsSteamAchievements();
        data.stat(42,Integer.MIN_VALUE);
        data.bit(42,31,"Maggy",null);
        data.bit(42,0,"Cain",null);
        data.bit(43,0,"Judas",null);
        byte[] states=data.match(new String[]{null,"maggy","Judas","Cain","Maggy"});
        if(!Arrays.equals(states,new byte[]{0,0,1,2,3}))throw new AssertionError();
        data.bit(42,3,"Eve",null);
        String[] names={"Cain","Eve","Maggy","Judas",null};
        BitSet batch=new BitSet();
        batch.set(0,3);
        require(data.changes(names,batch).equals(java.util.Map.of(42,Integer.MIN_VALUE|9)));
        batch.set(3);
        reject(()->data.changes(names,batch));
        batch.clear(3);
        batch.set(4);
        reject(()->data.changes(names,batch));
        data.timestamps(42,java.util.List.of(1));
        reject(()->data.changes(names,BitSet.valueOf(new long[]{1})));
        checkConflicts();
        checkHistory();
        checkQueue();
        checkVerifiedSchema();
        checkInterruptedBatch();
        // Atlas edits save flags directly. Neither auto nor manual review may
        // infer an award from those flags without a native stock transition.
        for(String[] ids:DsCatalog.IDS){
            BitSet edited=new BitSet(),none=new BitSet();
            byte[] locked=new byte[ids.length];
            Arrays.fill(locked,DsSteamAchievements.LOCKED);
            String baseline=new DsAchievementQueue(null,"atlas",ids,none,none,locked).checkpoint;
            edited.set(0,ids.length);
            DsAchievementQueue after=new DsAchievementQueue(baseline,"atlas",ids,edited,none,locked);
            require(after.pending.isEmpty() && after.review.isEmpty());
            reject(()->DsAchievementQueue.revalidate(baseline,"atlas",ids,edited,edited,none,locked));
            require(new DsAchievementQueue(after.checkpoint,"atlas",ids,edited,edited,locked).review.isEmpty());
        }
        // IsaacRecomp fb611815, gen/{og,wotl,eternal}/gen_0.cpp. Hash the
        // acnam initializer and pushes in slot order, including zero placeholders.
        // These are helper inputs, not evidence of the remote award semantics.
        String[] fingerprints={
            "15c3e1b0e090e81abeec2fad532d97f94bf4f7202ee3c56e84c8c5833014bcf0",
            "f412f9fd78e1ba6cead94fd7e217084297e11a9afeb662f40533bd409cf77932",
            "429cd6b31c7c78c81952c74fe18afda7ce6d712035138d32f99cd5cfecc34e66"
        };
        require(DsCatalog.IDS.length==fingerprints.length);
        int[] totals={52,84,99};
        for(int i=0;i<totals.length;i++){
            String[] ids=DsCatalog.IDS[i];
            java.security.MessageDigest digest=java.security.MessageDigest.getInstance("SHA-256");
            for(String id:ids){
                if(id!=null)digest.update(id.getBytes(java.nio.charset.StandardCharsets.UTF_8));
                digest.update((byte)10);
            }
            if(!java.util.HexFormat.of().formatHex(digest.digest()).equals(fingerprints[i]))
                throw new AssertionError("Recheck upstream achievement slots for edition "+i);
            HashSet<String> unique=new HashSet<>(Arrays.asList(ids));
            unique.remove(null);
            if(unique.size()!=totals[i] || data.match(ids)[1]!=DsSteamAchievements.EARNED)
                throw new AssertionError();
        }
        reject(()->data.bit(42,32,"bad",null));
        reject(()->data.bit(42,-1,"bad",null));
        reject(()->data.bit(42,31,"other",null));
        reject(()->data.bit(50,1,"Cain",null));
        reject(()->data.stat(42,0));
    }
    static void require(boolean condition){if(!condition)throw new AssertionError();}

    static void checkConflicts(){
        DsSteamAchievements data=new DsSteamAchievements();
        String[] ids=new String[32];
        Integer[] times=new Integer[32];
        for(int i=0;i<32;i++){
            ids[i]="slot"+i;
            data.bit(10,i,ids[i],null);
            times[i]=i%2==0?0:12345;
        }
        data.timestamps(10,Arrays.asList(times));
        for(byte state:data.match(ids))require(state==DsSteamAchievements.UNKNOWN);
        data.stat(10,0x0f0f0f0f);
        byte[] states=data.match(ids);
        BitSet saved=new BitSet();
        saved.set(0,32);
        BitSet gaps=DsSteamAchievements.savedGaps(ids,saved,states);
        for(int i=0;i<32;i++){
            byte expected=i%8<4?DsSteamAchievements.EARNED:
                    i%2==0?DsSteamAchievements.LOCKED:DsSteamAchievements.UNKNOWN;
            require(states[i]==expected && gaps.get(i)==(expected==DsSteamAchievements.LOCKED));
        }
        reject(()->data.timestamps(10,Arrays.asList(times)));
        reject(()->data.timestamps(11,java.util.Collections.nCopies(33,0)));
        reject(()->data.timestamps(11,Arrays.asList(1,null)));
        reject(()->data.bit(11,0," slot0",null));
    }

    static void checkHistory(){
        DsSteamAchievements schema=new DsSteamAchievements();
        schema.stat(4,2);
        schema.bit(4,0,"bombs","Guppys Hairball");
        schema.bit(4,1,"_hairball","The Bomb Bag");
        schema.bit(5,2,"unknown",null);
        schema.bit(4,31,"noTitle",null);
        String[] ids={"bombs","_hairball","unknown","Guppys Hairball",null,"noTitle"};
        BitSet saved=new BitSet();
        saved.set(0,5);
        byte[] states=schema.match(ids);
        String[] details=schema.details(ids);
        require(details[0].equals("Guppys Hairball • bombs • stat 4 bit 0"));
        require(details[3]==null && details[5].equals("noTitle • stat 4 bit 31"));
        BitSet gaps=DsSteamAchievements.savedGaps(ids,saved,states);
        require(gaps.cardinality()==1 && gaps.get(0) && saved.cardinality()==5);
        require(DsSteamAchievements.savedGaps(ids,null,states).isEmpty());
        require(DsSteamAchievements.savedGaps(ids,saved,null).isEmpty());
        require(DsSteamAchievements.savedGaps(ids,saved,new byte[2]).isEmpty());
        // The same pre-existing progress must not enter the submission path.
        require(new DsAchievementQueue(null,"A",ids,saved,new BitSet(),states).pending.isEmpty());
    }

    static void checkInterruptedBatch() throws Exception {
        String[] ids={"one","two","three"};
        byte[] states={2,2,2};
        BitSet saved=new BitSet();
        DsAchievementQueue start=new DsAchievementQueue(null,"A",ids,saved,saved,states);
        saved.set(0,3);
        DsAchievementQueue queued=new DsAchievementQueue(start.checkpoint,"A",ids,saved,saved,states);
        BitSet batch=DsAchievementQueue.revalidate(queued.checkpoint,"A",ids,queued.review,saved,saved,states);
        require(batch.equals(saved) && queued.pending.cardinality()==3);
        reject(()->DsAchievementQueue.revalidate(queued.checkpoint,"A",new String[]{"one","two","changed"},
                batch,saved,saved,states));

        // First confirmed, second unresolved, third still locked.
        states[0]=3;states[1]=1;
        DsAchievementQueue retry=new DsAchievementQueue(queued.checkpoint,"A",ids,saved,saved,states);
        BitSet remaining=DsAchievementQueue.revalidate(retry.checkpoint,"A",ids,retry.review,saved,saved,states);
        require(remaining.cardinality()==1 && remaining.get(2) && retry.pending.cardinality()==2);

        // The lost acknowledgement was a success. Never replay that request.
        states[1]=3;states[2]=3;
        DsAchievementQueue done=new DsAchievementQueue(retry.checkpoint,"A",ids,saved,saved,states);
        require(done.review.isEmpty() && done.pending.isEmpty());
        Arrays.fill(states,DsSteamAchievements.LOCKED);
        require(new DsAchievementQueue(done.checkpoint,"A",ids,saved,saved,states).pending.isEmpty());
    }

    static void checkQueue() throws Exception {
        String[] ids={"prior","new","unknown","import","earned","unmapped",null};
        BitSet saved=new BitSet(),history=new BitSet();
        saved.set(0);history.set(0);
        byte[] states={2,2,1,2,3,0,0};
        DsAchievementQueue first=new DsAchievementQueue(null,"A",ids,saved,history,states);
        require(first.reset && first.pending.isEmpty());
        saved.set(1,7);history.set(1,7);history.clear(3);
        DsAchievementQueue offline=new DsAchievementQueue(first.checkpoint,"A",ids,saved,history,states);
        require(offline.pending.cardinality()==3 && offline.review.cardinality()==1 && offline.review.get(1));
        String disk=offline.checkpoint;
        int start=disk.lastIndexOf('|')-ids.length;
        for(int i=start;i<start+ids.length;i++){
            char[] damaged=disk.toCharArray();
            damaged[i]=damaged[i]=='0'?'2':'0';
            DsAchievementQueue rebuilt=new DsAchievementQueue(new String(damaged),"A",ids,saved,history,states);
            require(rebuilt.reset && rebuilt.pending.isEmpty());
        }
        BitSet missing=(BitSet)history.clone();
        missing.clear(1);
        DsAchievementQueue held=new DsAchievementQueue(disk,"A",ids,saved,missing,states);
        require(held.missingHistory.get(1) && held.pending.get(1) && !held.review.get(1));
        require(new DsAchievementQueue(held.checkpoint,"A",ids,saved,history,states).review.get(1));
        byte[] invalid=states.clone();invalid[1]=9;
        reject(()->new DsAchievementQueue(disk,"A",ids,saved,history,invalid));
        require(new DsAchievementQueue(disk,"A",ids,saved,history,states).checkpoint.equals(disk));
        require(new DsAchievementQueue(disk+"x","A",ids,saved,history,states).pending.isEmpty());
        DsAchievementQueue other=new DsAchievementQueue(disk,"B",ids,saved,history,states);
        require(other.reset && other.pending.isEmpty());
        require(new DsAchievementQueue(other.checkpoint,"A",ids,saved,history,states).pending.isEmpty());
        require(DsAchievementQueue.revalidate(disk,"A",ids,offline.review,saved,history,states).equals(offline.review));
        reject(()->DsAchievementQueue.revalidate(disk,"B",ids,offline.review,saved,history,states));
        reject(()->DsAchievementQueue.revalidate(first.checkpoint,"A",ids,offline.review,saved,history,states));
        reject(()->DsAchievementQueue.revalidate(disk,"A",ids,offline.review,saved,missing,states));
        reject(()->DsAchievementQueue.revalidate(disk,"A",ids,offline.review,new BitSet(),history,states));
        reject(()->DsAchievementQueue.revalidate(disk,"A",ids,offline.pending,saved,history,states));
        byte[] earned=states.clone();earned[1]=3;
        require(DsAchievementQueue.revalidate(disk,"A",ids,offline.review,saved,history,earned).isEmpty());
        states[2]=2;
        DsAchievementQueue retry=new DsAchievementQueue(disk,"A",ids,saved,history,states);
        BitSet sent=DsAchievementQueue.revalidate(disk,"A",ids,offline.review,saved,history,states);
        require(sent.cardinality()==1 && sent.get(1) && retry.pending.get(1));
        states[1]=3;
        DsAchievementQueue confirmed=new DsAchievementQueue(retry.checkpoint,"A",ids,saved,history,states);
        require(!confirmed.pending.get(1) && confirmed.review.get(2));
        saved.clear(2);
        require(new DsAchievementQueue(confirmed.checkpoint,"A",ids,saved,history,states).review.isEmpty());
        reject(()->new DsAchievementQueue(disk,"A",ids,saved,null,states));
        reject(()->new DsAchievementQueue(disk,"A",ids,saved,history,new byte[1]));
    }

    static void checkVerifiedSchema(){
        DsSteamAchievements data=new DsSteamAchievements();
        String[] all=DsCatalog.IDS[2];
        for(int i=0;i<all.length;i++){
            int position=DsCatalog.POSITIONS[i];
            if(all[i]==null){require(position==-1);continue;}
            require(position>=32 && position<=131 && position!=116);
            data.bit(position/32,position%32,all[i],"Untrusted title");
        }
        require(data.verifiedSchema());
        for(int block=1;block<=4;block++)data.stat(block,block==3?1<<20:0);
        BitSet one=new BitSet();one.set(1);
        reject(()->data.verifiedChanges(all,one));
        data.crc=1;
        for(String[] ids:DsCatalog.IDS){
            for(int i=0;i<ids.length;i++){
                BitSet bit=new BitSet();bit.set(i);
                if(ids[i]==null){reject(()->data.verifiedChanges(ids,bit));continue;}
                int pos=DsCatalog.POSITIONS[i],block=pos/32;
                int mask=(block==3?1<<20:0)|(1<<(pos%32));
                require(data.verifiedChanges(ids,bit).equals(java.util.Map.of(block,mask)));
            }
        }
        String[] swapped=all.clone();swapped[91]=all[92];swapped[92]=all[91];
        reject(()->data.verifiedChanges(swapped,one));
        data.timestamps(2,java.util.List.of(42));
        reject(()->data.verifiedChanges(all,one));
        data.bit(3,20,"unexpected",null);
        require(!data.verifiedSchema());
        reject(()->data.verifiedChanges(all,one));
    }
}
