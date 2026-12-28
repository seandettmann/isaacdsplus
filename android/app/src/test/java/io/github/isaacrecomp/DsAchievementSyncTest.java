package io.github.isaacrecomp;

import in.dragonbra.javasteam.base.ClientMsgProtobuf;
import in.dragonbra.javasteam.base.IPacketMsg;
import in.dragonbra.javasteam.enums.EMsg;
import in.dragonbra.javasteam.protobufs.steamclient.SteammessagesClientserverUserstats.CMsgClientStoreUserStats2;
import in.dragonbra.javasteam.protobufs.steamclient.SteammessagesClientserverUserstats.CMsgClientStoreUserStatsResponse;
import in.dragonbra.javasteam.steam.CMClient;
import in.dragonbra.javasteam.types.JobID;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import static org.junit.Assert.*;

/** Synthetic local files and Steam packets. No network, account or private schema required. */
public final class DsAchievementSyncTest {
    @Rule public TemporaryFolder temp=new TemporaryFolder();
    private static final String USER="76561198000000000";
    private static final int EDITION=2;

    private void progress(String slots,String history) throws Exception {
        File dir=temp.getRoot();
        String file=DsProgress.FILES[EDITION];
        Files.write(new File(dir,file).toPath(),
                ("ISAACSO1o1:4:locka"+slots.length()+":"+slots).getBytes(StandardCharsets.US_ASCII));
        String flags=new StringBuilder(history).reverse().toString();
        Files.write(new File(dir,file+".ds-candidates").toPath(),
                ("DSCAND1\neternal\n"+"0".repeat(114-flags.length())+flags+"\n").getBytes(StandardCharsets.US_ASCII));
    }
    private DsAchievementSync sync() throws Exception {
        return new DsAchievementSync(temp.getRoot(),EDITION,USER);
    }
    private static final class Steam implements DsAchievementSync.Remote {
        final Map<Integer,Integer> masks=new HashMap<>();
        int reads,writes;
        boolean offline,dropAck,dropReadback,ignoreWrite;
        public DsSteamAchievements read() throws IOException {
            reads++;
            if(offline || (dropReadback && writes>0))throw new IOException("offline");
            DsSteamAchievements s=new DsSteamAchievements();
            for(int i=0;i<DsCatalog.POSITIONS.length;i++){
                int p=DsCatalog.POSITIONS[i];
                if(p>=0)s.bit(p/32,p%32,DsCatalog.IDS[2][i],null);
            }
            masks.forEach(s::stat);
            s.crc=100+reads;
            return s;
        }
        public void store(int crc,Map<Integer,Integer> changes) throws Exception {
            writes++;
            DsSteamStatsWriter writer=new DsSteamStatsWriter();
            IPacketMsg packet=CMClient.getPacketMsg(writer.begin(Long.parseLong(USER),crc,changes,new JobID(72)).serialize());
            assertEquals(EMsg.ClientStoreUserStats2,packet.getMsgType());
            ClientMsgProtobuf<CMsgClientStoreUserStats2.Builder> request=
                    new ClientMsgProtobuf<>(CMsgClientStoreUserStats2.class,packet);
            CMsgClientStoreUserStats2.Builder body=request.getBody();
            assertEquals(100+reads,body.getCrcStats());
            assertEquals(113200,body.getGameId());
            assertEquals(Long.parseLong(USER),body.getSetteeSteamId());
            assertFalse(body.getExplicitReset());
            for(CMsgClientStoreUserStats2.Stats stat:body.getStatsList()){
                int before=masks.get(stat.getStatId());
                assertEquals(before,before & stat.getStatValue());
                if(!ignoreWrite)masks.put(stat.getStatId(),stat.getStatValue());
            }
            if(dropAck)throw new IOException("lost acknowledgement");
            ClientMsgProtobuf<CMsgClientStoreUserStatsResponse.Builder> ack=
                    new ClientMsgProtobuf<>(CMsgClientStoreUserStatsResponse.class,EMsg.ClientStoreUserStatsResponse);
            ack.getBody().setGameId(113200).setEresult(1);
            ack.getProtoHeader().setJobidTarget(packet.getSourceJobID()+1);
            writer.handleMsg(CMClient.getPacketMsg(ack.serialize()));
            assertFalse(writer.response().isDone());
            ack.getProtoHeader().setJobidTarget(packet.getSourceJobID());
            writer.handleMsg(CMClient.getPacketMsg(ack.serialize()));
            assertTrue(writer.response().getNow(false));
        }
    }

    @Test public void firstUnlockFromFreshSaveAndMissingBlock() throws Exception {
        Steam steam=new Steam();
        String start=sync().baseline();
        assertFalse(sync().needsCheck(start));
        progress("ft","01");
        assertTrue(sync().needsCheck(start));
        DsAchievementSync.Result missing=sync().run(sync().capture(start).checkpoint,null,steam);
        assertEquals(1,missing.pending);
        assertEquals(0,steam.writes);
        steam.masks.put(2,0);
        DsAchievementSync.Result result=sync().run(missing.checkpoint,null,steam);
        assertEquals(Integer.valueOf(16),steam.masks.get(2));
        assertEquals(1,steam.writes);
        assertEquals(3,steam.reads);
        assertEquals(0,result.pending);
        assertFalse(sync().needsCheck(result.checkpoint));
    }

    @Test public void offlineThenLostAckOrReadback() throws Exception {
        for(boolean ack:new boolean[]{true,false}){
            progress("ff","00");
            String start=sync().baseline();
            progress("ft","01");
            Steam steam=new Steam();
            steam.masks.put(2,Integer.MIN_VALUE);
            steam.offline=true;
            assertThrows(IOException.class,()->sync().run(sync().capture(start).checkpoint,null,steam));
            assertEquals(0,steam.writes);
            steam.offline=false;
            steam.dropAck=ack;
            steam.dropReadback=!ack;
            assertThrows(IOException.class,()->sync().run(sync().capture(start).checkpoint,null,steam));
            assertEquals(Integer.valueOf(Integer.MIN_VALUE|16),steam.masks.get(2));
            steam.dropAck=steam.dropReadback=false;
            assertEquals(0,sync().run(sync().capture(start).checkpoint,null,steam).pending);
            assertEquals(1,steam.writes);
        }
    }

    @Test public void accountEditionStorageAndImportIsolation() throws Exception {
        progress("ftff","0100");
        String start=sync().baseline();
        progress("fttf","0100"); // imported progress alone
        assertFalse(sync().needsCheck(start));
        progress("fttt","0101");
        Steam steam=new Steam();
        steam.masks.put(2,0);
        DsAchievementSync other=new DsAchievementSync(temp.getRoot(),EDITION,"76561198000000001");
        assertThrows(IOException.class,()->other.needsCheck(start));
        assertThrows(IOException.class,()->other.run(start,null,steam));
        assertEquals(0,steam.reads);
        assertFalse(other.needsCheck(other.baseline()));
        assertNotEquals(sync().scope,new DsAchievementSync(temp.getRoot(),1,USER).scope);
        assertNotEquals(sync().scope,new DsAchievementSync(temp.newFolder(),EDITION,USER).scope);
        assertEquals(0,steam.writes);
        assertEquals(0,sync().run(sync().capture(start).checkpoint,null,steam).pending);
        assertEquals(Integer.valueOf(32),steam.masks.get(2));
    }

    @Test public void onlyReportedBlocksCanBeUpdated() throws Exception {
        Steam steam=new Steam();
        steam.masks.put(1,0);
        String start=sync().baseline();
        progress("ftfft","01001");
        DsAchievementSync.Result partial=sync().run(sync().capture(start).checkpoint,null,steam);
        assertEquals(1,partial.pending);
        assertEquals(Map.of(1,1<<12),steam.masks);
        steam.masks.put(2,1);
        assertEquals(0,sync().run(partial.checkpoint,null,steam).pending);
        assertEquals(Map.of(1,1<<12,2,17),steam.masks);
    }

    @Test public void manualSelectionAndUnconfirmedReadback() throws Exception {
        String start=sync().baseline();
        progress("ftt","011");
        Steam steam=new Steam();
        steam.masks.put(2,0);
        steam.ignoreWrite=true;
        DsAchievementSync.Result pending=sync().run(sync().capture(start).checkpoint,null,steam);
        assertEquals(2,pending.pending);
        steam.ignoreWrite=false;
        BitSet approved=new BitSet();approved.set(1);
        DsAchievementSync.Result result=sync().run(pending.checkpoint,approved,steam);
        assertEquals(1,result.pending);
        assertEquals(Integer.valueOf(16),steam.masks.get(2));
        assertEquals(1,sync().run(pending.checkpoint,approved,steam).pending);
        assertEquals(2,steam.writes);
    }
}
