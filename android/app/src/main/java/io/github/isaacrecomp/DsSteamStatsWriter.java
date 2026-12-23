package io.github.isaacrecomp;

import in.dragonbra.javasteam.base.ClientMsgProtobuf;
import in.dragonbra.javasteam.base.IPacketMsg;
import in.dragonbra.javasteam.enums.EMsg;
import in.dragonbra.javasteam.protobufs.steamclient.SteammessagesClientserverUserstats.CMsgClientStoreUserStats2;
import in.dragonbra.javasteam.protobufs.steamclient.SteammessagesClientserverUserstats.CMsgClientStoreUserStatsResponse;
import in.dragonbra.javasteam.steam.handlers.ClientMsgHandler;
import in.dragonbra.javasteam.steam.handlers.steamuser.SteamUser;
import java.io.IOException;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/** One submission per authenticated client. Never retry a timed-out write here. */
final class DsSteamStatsWriter extends ClientMsgHandler {
    private final CompletableFuture<Boolean> accepted=new CompletableFuture<>();
    private volatile Long job;

    void store(DsSteamSession session,int crc,Map<Integer,Integer> changes) throws Exception {
        long id=session.client.getHandler(SteamUser.class).getSteamID().convertToUInt64();
        if(!Long.toString(id).equals(session.verifiedId))throw new IllegalStateException();
        ClientMsgProtobuf<CMsgClientStoreUserStats2.Builder> message=begin(id,crc,changes,session.client.getNextJobID());
        session.checkActive();
        session.client.send(message);
        if(!session.await(response()))throw new IOException("Steam did not confirm stats");
    }

    CompletableFuture<Boolean> response(){return accepted;}

    ClientMsgProtobuf<CMsgClientStoreUserStats2.Builder> begin(long id,int crc,Map<Integer,Integer> changes,
            in.dragonbra.javasteam.types.JobID source){
        if(job!=null || changes.isEmpty() || crc==0)throw new IllegalStateException();
        ClientMsgProtobuf<CMsgClientStoreUserStats2.Builder> message=request(id,crc,changes);
        message.setSourceJobID(source);
        job=message.getSourceJobID().getValue();
        return message;
    }

    static ClientMsgProtobuf<CMsgClientStoreUserStats2.Builder> request(long id,int crc,Map<Integer,Integer> changes){
        ClientMsgProtobuf<CMsgClientStoreUserStats2.Builder> message=
                new ClientMsgProtobuf<>(CMsgClientStoreUserStats2.class,EMsg.ClientStoreUserStats2);
        CMsgClientStoreUserStats2.Builder body=message.getBody();
        body.setGameId(DsSteamSession.APP).setSettorSteamId(id).setSetteeSteamId(id)
                .setCrcStats(crc).setExplicitReset(false);
        for(Map.Entry<Integer,Integer> change:changes.entrySet())
            body.addStats(CMsgClientStoreUserStats2.Stats.newBuilder()
                    .setStatId(change.getKey()).setStatValue(change.getValue()));
        return message;
    }

    static boolean confirmed(CMsgClientStoreUserStatsResponse.Builder body){
        return body.getGameId()==DsSteamSession.APP && body.hasEresult() &&
                body.getEresult()==1 && !body.getStatsOutOfDate() && body.getStatsFailedValidationCount()==0;
    }

    @Override public void handleMsg(IPacketMsg packet){
        if(job==null || packet.getMsgType()!=EMsg.ClientStoreUserStatsResponse ||
                packet.getTargetJobID()!=job || accepted.isDone())return;
        try{
            ClientMsgProtobuf<CMsgClientStoreUserStatsResponse.Builder> reply=
                    new ClientMsgProtobuf<>(CMsgClientStoreUserStatsResponse.class,packet);
            accepted.complete(confirmed(reply.getBody()));
        }catch(RuntimeException invalid){
            accepted.completeExceptionally(invalid);
        }
    }
}
