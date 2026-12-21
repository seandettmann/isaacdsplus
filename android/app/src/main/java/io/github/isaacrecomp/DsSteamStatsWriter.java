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
        if(!DsAchievementQueue.UPLOADS_ENABLED || job!=null || changes.isEmpty() || crc==0)
            throw new IllegalStateException();
        long id=session.client.getHandler(SteamUser.class).getSteamID().convertToUInt64();
        if(!Long.toString(id).equals(session.verifiedId))throw new IllegalStateException();
        ClientMsgProtobuf<CMsgClientStoreUserStats2.Builder> message=
                new ClientMsgProtobuf<>(CMsgClientStoreUserStats2.class,EMsg.ClientStoreUserStats2);
        message.setSourceJobID(session.client.getNextJobID());
        CMsgClientStoreUserStats2.Builder body=message.getBody();
        body.setGameId(DsSteamSession.APP).setSettorSteamId(id).setSetteeSteamId(id)
                .setCrcStats(crc).setExplicitReset(false);
        for(Map.Entry<Integer,Integer> change:changes.entrySet())
            body.addStats(CMsgClientStoreUserStats2.Stats.newBuilder()
                    .setStatId(change.getKey()).setStatValue(change.getValue()));
        session.checkActive();
        job=message.getSourceJobID().getValue();
        session.client.send(message);
        if(!session.await(accepted))throw new IOException("Steam did not confirm stats");
    }

    @Override public void handleMsg(IPacketMsg packet){
        if(job==null || packet.getMsgType()!=EMsg.ClientStoreUserStatsResponse ||
                packet.getTargetJobID()!=job || accepted.isDone())return;
        try{
            ClientMsgProtobuf<CMsgClientStoreUserStatsResponse.Builder> reply=
                    new ClientMsgProtobuf<>(CMsgClientStoreUserStatsResponse.class,packet);
            CMsgClientStoreUserStatsResponse.Builder body=reply.getBody();
            accepted.complete(body.getGameId()==DsSteamSession.APP && body.hasEresult() &&
                    body.getEresult()==1 && !body.getStatsOutOfDate() && body.getStatsFailedValidationCount()==0);
        }catch(RuntimeException invalid){
            accepted.completeExceptionally(invalid);
        }
    }
}
