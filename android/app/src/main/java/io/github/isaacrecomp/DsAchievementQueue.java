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
    static final boolean UPLOADS_ENABLED=false;
    private final String scope;
    private final String[] catalog;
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
        this.scope=scope;
        catalog=ids.clone();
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
                    (reset && (local || observed)) || (state==OPEN && local!=observed) ||
                    (state==WAITING && !local))state=EXCLUDED;
            else if(state==OPEN && local && observed)state=WAITING;
            if(state==WAITING){
                pending.set(i);
                if(!observed)missingHistory.set(i);
                else if(steam[i]==DsSteamAchievements.LOCKED)review.set(i);
            }
            next.append(state);
        }
        checkpoint=seal(next.toString());
    }

    // A schema name is not proof of a gameplay event. No slot is approved yet.
    // Never retire a request on send. Only a subsequent Steam read can confirm it.
    interface Sender { void submit(int slot) throws Exception; }

    boolean matches(String accountScope,String[] ids){
        return scope.equals(accountScope) && java.util.Arrays.equals(catalog,ids);
    }

    void dispatch(Sender sender) throws Exception {
        if(!UPLOADS_ENABLED)return;
        submitVerified(review,new BitSet(),sender);
    }

    static void submitVerified(BitSet locked,BitSet verified,Sender sender) throws Exception {
        BitSet batch=(BitSet)locked.clone();
        batch.and(verified);
        for(int i=batch.nextSetBit(0);i>=0;i=batch.nextSetBit(i+1))sender.submit(i);
    }
}
