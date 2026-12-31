package io.github.isaacrecomp;

import in.dragonbra.javasteam.base.ClientMsgProtobuf;
import in.dragonbra.javasteam.enums.EMsg;
import in.dragonbra.javasteam.protobufs.steamclient.SteammessagesClientserverUserstats.CMsgClientStoreUserStats2;
import in.dragonbra.javasteam.protobufs.steamclient.SteammessagesClientserverUserstats.CMsgClientStoreUserStatsResponse;
import in.dragonbra.javasteam.steam.CMClient;
import in.dragonbra.javasteam.types.KeyValue;
import java.util.Map;
import org.junit.Test;
import static org.junit.Assert.*;

public final class DsAchievementProtocolTest {
    @Test public void numericKeysAndMissingBit(){
        KeyValue root=new KeyValue("113200"), stats=new KeyValue("stats"), block=new KeyValue("3");
        KeyValue bits=new KeyValue("bits"), entry=new KeyValue("21");
        root.getChildren().add(stats);
        stats.getChildren().add(block);
        block.getChildren().add(bits);
        bits.getChildren().add(entry);
        entry.getChildren().add(new KeyValue("name","emom"));
        DsSteamAchievements snapshot=new DsSteamAchievements();
        DsSteamSession.readSchema(snapshot,root);
        snapshot.stat(3,1<<21);
        assertEquals(DsSteamAchievements.EARNED,snapshot.match(DsCatalog.IDS[2])[99]);
        assertFalse(snapshot.verifiedSchema());
    }

    @Test public void roundTripWithoutNetwork() throws Exception {
        long id=76561198000000000L;
        int mask=Integer.MIN_VALUE | (1<<20);
        byte[] bytes=DsSteamStatsWriter.request(id,123,Map.of(3,mask)).serialize();
        in.dragonbra.javasteam.base.IPacketMsg packet=CMClient.getPacketMsg(bytes);
        assertEquals(EMsg.ClientStoreUserStats2,packet.getMsgType());
        ClientMsgProtobuf<CMsgClientStoreUserStats2.Builder> msg=
                new ClientMsgProtobuf<>(CMsgClientStoreUserStats2.class,packet);
        CMsgClientStoreUserStats2.Builder body=msg.getBody();
        assertEquals(113200,body.getGameId());
        assertEquals(id,body.getSettorSteamId());
        assertEquals(id,body.getSetteeSteamId());
        assertEquals(123,body.getCrcStats());
        assertFalse(body.getExplicitReset());
        assertEquals(1,body.getStatsCount());
        assertEquals(3,body.getStats(0).getStatId());
        assertEquals(mask,body.getStats(0).getStatValue());
    }

    @Test public void rejectStaleOrUnrelatedReplies(){
        CMsgClientStoreUserStatsResponse.Builder reply=CMsgClientStoreUserStatsResponse.newBuilder().setGameId(113200);
        assertFalse(DsSteamStatsWriter.confirmed(reply));
        assertTrue(DsSteamStatsWriter.confirmed(reply.setEresult(1)));
        assertFalse(DsSteamStatsWriter.confirmed(reply.setStatsOutOfDate(true)));
        assertFalse(DsSteamStatsWriter.confirmed(reply.setStatsOutOfDate(false).setGameId(1)));
        assertFalse(DsSteamStatsWriter.confirmed(reply.setGameId(113200).setEresult(2)));
    }
}
