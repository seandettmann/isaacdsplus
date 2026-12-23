package io.github.isaacrecomp;

import java.util.BitSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** One response only. A missing stat is unknown, even if the schema names it. */
final class DsSteamAchievements {
    static final byte UNMAPPED=0, UNKNOWN=1, LOCKED=2, EARNED=3;
    int crc;
    private final Map<Integer,Integer> masks=new HashMap<>();
    private final Map<Integer,Integer> timestampMasks=new HashMap<>();
    private final Map<String,Long> names=new HashMap<>();
    private final Map<String,String> titles=new HashMap<>();
    private final Set<Long> positions=new HashSet<>();

    void stat(int id,int value) {
        if(masks.put(id,value)!=null)throw new IllegalArgumentException();
    }

    // Missing timestamps are common for old unlocks. A positive timestamp
    // contradicting a clear bit must never turn into an upload candidate.
    void timestamps(int id,java.util.List<Integer> times){
        if(times==null || times.size()>32 || timestampMasks.containsKey(id))
            throw new IllegalArgumentException();
        int mask=0;
        for(int bit=0;bit<times.size();bit++){
            Integer timestamp=times.get(bit);
            if(timestamp==null)throw new IllegalArgumentException();
            if(timestamp!=0)mask|=1<<bit;
        }
        timestampMasks.put(id,mask);
    }

    void bit(int id,int index,String name,String title) {
        if(index<0 || index>31 || name==null || name.isEmpty() || !name.equals(name.trim()))throw new IllegalArgumentException();
        long position=((long)id<<5)|index;
        if(!positions.add(position) || names.put(name,position)!=null)throw new IllegalArgumentException();
        if(title!=null && title.length()<=160 && !title.trim().isEmpty())
            titles.put(name,title.replace('\n',' ').replace('\r',' ').trim());
    }

    // Compare the complete live schema with the original helper inputs.
    // Titles can disagree with gameplay, especially in chapter 11.
    boolean verifiedSchema(){
        String[] ids=DsCatalog.IDS[2];
        if(names.size()!=99 || ids.length!=DsCatalog.POSITIONS.length)return false;
        for(int i=0;i<ids.length;i++){
            int expected=DsCatalog.POSITIONS[i];
            if(ids[i]==null ? expected!=-1 : expected<0 || !Long.valueOf(expected).equals(names.get(ids[i])))
                return false;
        }
        return true;
    }

    Map<Integer,Integer> verifiedChanges(String[] ids,BitSet batch){
        if(!verifiedSchema() || crc==0 || ids.length>DsCatalog.POSITIONS.length)
            throw new IllegalArgumentException();
        for(int i=0;i<ids.length;i++)
            if(!java.util.Objects.equals(ids[i],DsCatalog.IDS[2][i]))throw new IllegalArgumentException();
        Map<Integer,Integer> result=changes(ids,batch);
        for(int block:result.keySet())
            if((timestampMasks.getOrDefault(block,0)&~masks.get(block))!=0)
                throw new IllegalArgumentException();
        return result;
    }

    // A display title is evidence for review only. Never use it as a lookup key.
    String[] details(String[] ids){
        String[] result=new String[ids.length];
        for(int i=0;i<ids.length;i++){
            String id=ids[i];
            Long position=names.get(id);
            if(position==null)continue;
            String title=titles.get(id);
            result[i]=(title==null?"":title+" • ")+id+" • stat "+(position>>5)+" bit "+(position&31);
        }
        return result;
    }

    // Deliberately independent of the offline queue. Includes imported saves.
    static BitSet savedGaps(String[] ids,BitSet saved,byte[] states){
        BitSet gaps=new BitSet();
        if(saved==null || states==null || states.length!=ids.length)return gaps;
        for(int i=0;i<ids.length;i++)
            if(ids[i]!=null && saved.get(i) && states[i]==LOCKED)gaps.set(i);
        return gaps;
    }

    // Steam stores a whole stat at once. Preserve every unrelated bit, even
    // ones with no known name. Never synthesize a missing stat from zero.
    Map<Integer,Integer> changes(String[] ids,BitSet requested){
        if(requested.length()>ids.length)throw new IllegalArgumentException();
        byte[] states=match(ids);
        Map<Integer,Integer> result=new java.util.TreeMap<>();
        for(int i=requested.nextSetBit(0);i>=0;i=requested.nextSetBit(i+1)){
            if(states[i]==EARNED)continue;
            if(states[i]!=LOCKED)throw new IllegalArgumentException();
            long position=names.get(ids[i]);
            int block=(int)(position>>5);
            result.put(block,result.getOrDefault(block,masks.get(block)) | (1<<(position&31)));
        }
        return result;
    }

    byte[] match(String[] ids) {
        byte[] result=new byte[ids.length];
        for(int i=0;i<ids.length;i++){
            Long position=names.get(ids[i]);
            if(position==null)continue;
            int block=(int)(position>>5), bit=1<<(position.intValue()&31);
            Integer mask=masks.get(block);
            if(mask==null)result[i]=UNKNOWN;
            else if((mask&bit)!=0)result[i]=EARNED;
            else if((timestampMasks.getOrDefault(block,0)&bit)!=0)result[i]=UNKNOWN;
            else result[i]=LOCKED;
        }
        return result;
    }
}
