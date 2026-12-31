package io.github.isaacrecomp;

import java.util.BitSet;
import java.util.HashSet;
import java.util.Set;

/**
 * The native candidate ledger is the offline journal. Reconcile it only after
 * authentication. One checkpoint per storage location and edition prevents
 * a returning account from claiming another account's intervening progress.
 */
final class DsAchievementQueue {
    private static final char OPEN='0', EXCLUDED='1', WAITING='2';
    final String checkpoint;
    final boolean reset;
    final BitSet pending=new BitSet();
    final BitSet review=new BitSet();
    final BitSet missingHistory=new BitSet();

    // Detect accidental corruption even when a flipped digit remains a valid state.
    private static String seal(String payload){
        java.util.zip.CRC32 crc=new java.util.zip.CRC32();
        crc.update(payload.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        return payload+"|"+Long.toHexString(crc.getValue());
    }

    DsAchievementQueue(String previous,String scope,String[] ids,BitSet saved,BitSet history,byte[] steam){
        if(scope==null || scope.isEmpty() || saved==null || history==null ||
                steam==null || steam.length!=ids.length)throw new IllegalArgumentException();
        String prefix=scope+"|"+java.util.Arrays.hashCode(ids)+"|";
        int end=prefix.length()+ids.length;
        String old=previous!=null && previous.startsWith(prefix) && previous.length()>end
                ?previous.substring(prefix.length(),end):"";
        reset=!old.matches("[012]+") || !seal(prefix+old).equals(previous);
        StringBuilder next=new StringBuilder(prefix);
        Set<String> unique=new HashSet<>();
        for(int i=0;i<ids.length;i++){
            if(steam[i]<DsSteamAchievements.UNMAPPED || steam[i]>DsSteamAchievements.EARNED)
                throw new IllegalArgumentException();
            if(ids[i]!=null && !unique.add(ids[i]))throw new IllegalArgumentException();
            boolean local=saved.get(i), observed=history.get(i);
            char state=reset?OPEN:old.charAt(i);
            if(ids[i]==null || steam[i]==DsSteamAchievements.EARNED ||
                    (reset && (local || observed)) || (state==OPEN && local!=observed))state=EXCLUDED;
            else if(state==OPEN && local && observed)state=WAITING;
            if(state==WAITING){
                pending.set(i);
                if(!observed || !local)missingHistory.set(i);
                else if(steam[i]==DsSteamAchievements.LOCKED)review.set(i);
            }
            next.append(state);
        }
        checkpoint=seal(next.toString());
    }

    // Reconsent starts with today's baseline. Carry only outstanding requests
    // across the signed-out interval, never newly observed flags from that gap.
    static String resume(String held,String scope,String[] ids,BitSet local,BitSet history){
        DsAchievementQueue fresh=new DsAchievementQueue(null,scope,ids,local,history,new byte[ids.length]);
        if(held==null)return fresh.checkpoint;
        DsAchievementQueue old=new DsAchievementQueue(held,scope,ids,new BitSet(),new BitSet(),new byte[ids.length]);
        if(old.reset)throw new IllegalArgumentException("Invalid suspended queue");
        int end=fresh.checkpoint.lastIndexOf('|');
        StringBuilder payload=new StringBuilder(fresh.checkpoint.substring(0,end));
        for(int i=old.pending.nextSetBit(0);i>=0;i=old.pending.nextSetBit(i+1))
            payload.setCharAt(end-ids.length+i,WAITING);
        return seal(payload.toString());
    }

    // The checkpoint must already mark every requested slot WAITING.
    // A flag becoming eligible during authentication needs its own review.
    static BitSet revalidate(String checkpoint,String scope,String[] ids,BitSet requested,
            BitSet saved,BitSet observed,byte[] states){
        DsAchievementQueue fresh=new DsAchievementQueue(checkpoint,scope,ids,saved,observed,states);
        if(fresh.reset || requested.isEmpty() || requested.length()>ids.length)
            throw new IllegalArgumentException();
        int start=checkpoint.lastIndexOf('|')-ids.length;
        BitSet batch=new BitSet();
        for(int i=requested.nextSetBit(0);i>=0;i=requested.nextSetBit(i+1)){
            if(checkpoint.charAt(start+i)!=WAITING)throw new IllegalArgumentException();
            if(states[i]==DsSteamAchievements.EARNED)continue;
            if(!fresh.review.get(i))throw new IllegalArgumentException();
            batch.set(i);
        }
        return batch;
    }
}
