package io.github.isaacrecomp;

import com.google.protobuf.ByteString;
import in.dragonbra.javasteam.base.AClientMsgProtobuf;
import in.dragonbra.javasteam.base.ClientMsgProtobuf;
import in.dragonbra.javasteam.base.IPacketMsg;
import in.dragonbra.javasteam.enums.EMsg;
import in.dragonbra.javasteam.types.JobID;
import in.dragonbra.javasteam.enums.EResult;
import in.dragonbra.javasteam.networking.steam3.Connection;
import in.dragonbra.javasteam.networking.steam3.NetMsgEventArgs;
import in.dragonbra.javasteam.networking.steam3.ProtocolTypes;
import in.dragonbra.javasteam.protobufs.steamclient.SteammessagesAuthSteamclient.CAuthentication_BeginAuthSessionViaQR_Response;
import in.dragonbra.javasteam.steam.CMClient;
import okhttp3.OkHttpClient;
import okhttp3.Protocol;
import okhttp3.Response;
import okhttp3.ResponseBody;
import org.junit.Rule;
import org.junit.rules.TemporaryFolder;
import java.io.File;
import in.dragonbra.javasteam.steam.steamclient.SteamClient;
import in.dragonbra.javasteam.steam.steamclient.callbacks.DisconnectedCallback;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.util.concurrent.*;
import org.junit.Test;
import static org.junit.Assert.*;

/** Exercise JavaSteam's real callback and QR job dispatch on an in-memory connection.
 * No Steam network, login credentials, or authenticated operations. */
public final class DsSteamHandshakeTest {
    @Rule public TemporaryFolder temp = new TemporaryFolder();
    private static final String DEMO = "https://s.team/q/1/123456";
    private static final class Wire extends Connection {
        final BlockingQueue<IPacketMsg> sent = new LinkedBlockingQueue<>();
        InetSocketAddress address;
        boolean opens, closed, silent;
        final CountDownLatch ready = new CountDownLatch(1);
        @Override public void connect(InetSocketAddress addr, int ms) {
            address = addr;
            if (opens) onConnected();
            else if (!silent) disconnect(false);
            ready.countDown();
        }
        @Override public void disconnect(boolean requested) {
            if (closed) return;
            closed = true;
            onDisconnected(requested);
        }
        @Override public void send(byte[] data) { sent.add(CMClient.getPacketMsg(data)); }
        @Override public InetAddress getLocalIP() { return InetAddress.getLoopbackAddress(); }
        @Override public InetSocketAddress getCurrentEndPoint() { return address; }
        @Override public ProtocolTypes getProtocolTypes() { return ProtocolTypes.WEB_SOCKET; }
        void reply(SteamClient client, String challenge) throws Exception {
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(3);
            IPacketMsg msg = sent.poll(3, TimeUnit.SECONDS);
            assertNotNull(msg);
            assertEquals(EMsg.ServiceMethodCallFromClientNonAuthed, msg.getMsgType());
            String method = new AClientMsgProtobuf(msg).getProtoHeader().getTargetJobName();
            assertTrue(method.contains("BeginAuthSessionViaQR"));
            ClientMsgProtobuf<CAuthentication_BeginAuthSessionViaQR_Response.Builder> response =
                    new ClientMsgProtobuf<>(CAuthentication_BeginAuthSessionViaQR_Response.class, EMsg.ServiceMethodResponse);
            response.getProtoHeader().setJobidTarget(msg.getSourceJobID()).setTargetJobName(method)
                    .setEresult(EResult.OK.code());
            response.getBody().setClientId(42).setRequestId(ByteString.copyFrom(new byte[]{1,2,3}))
                    .setChallengeUrl(challenge).setInterval(5);
            // JavaSteam 1.8 calls send() before registering its AsyncJobSingle. The
            // in-memory wire can answer synchronously, losing a response before
            // there is a matching job. Wait for this exact request on this client.
            JobID id = new JobID(msg.getSourceJobID());
            while (!client.getJobManager$javasteam().getAsyncJobs().containsKey(id)) {
                if (System.nanoTime() >= deadline) fail("QR job was never registered");
                Thread.sleep(1);
            }
            onNetMsgReceived(new NetMsgEventArgs(response.serialize(), address));
        }
    }

    private static final class Screen implements DsSteamSession.View {
        volatile String code;
        volatile boolean active = true;
        @Override public boolean active() { return active; }
        @Override public void challenge(String url) { code = url; active = false; }
        @Override public void status(String text, int percent) {}
    }

    private static OkHttpClient directory() {
        // OkHttp application interceptor always terminates the request locally.
        return new OkHttpClient.Builder().addInterceptor(chain -> {
            assertTrue(chain.request().url().isHttps());
            assertTrue(chain.request().url().encodedPath().contains("GetCMListForConnect"));
            assertEquals("4",chain.request().url().queryParameter("maxcount"));
            String body = "\"response\" { \"success\" \"1\" \"serverlist\" { " +
                    "\"0\" { \"type\" \"websockets\" \"endpoint\" \"127.0.0.1:443\" } " +
                    "\"1\" { \"type\" \"websockets\" \"endpoint\" \"127.0.0.2:443\" } } }";
            return new Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1)
                    .code(200).message("OK").body(ResponseBody.create(body,null)).build();
        }).build();
    }

    @Test(timeout=12000) public void failedServerThenQrAndCancel() throws Exception {
        checkHandshake(DEMO, false);
    }

    @Test(timeout=22000) public void silentServerThenQrAndCancel() throws Exception {
        checkHandshake(DEMO, true);
    }

    @Test(timeout=12000) public void unrecognizedChallengeDoesNotReachScreen() throws Exception {
        checkHandshake("https://example.invalid/q/1/123456", false);
    }

    private void checkHandshake(String challenge, boolean silent) throws Exception {
        Screen screen = new Screen();
        BlockingQueue<Wire> wires = new LinkedBlockingQueue<>();
        Wire firstWire = new Wire();
        firstWire.silent = silent;
        DsSteamSession session = new DsSteamSession(screen, (config, types) -> {
            Wire wire;
            if (firstWire.address == null) wire = firstWire;
            else { wire = new Wire(); wire.opens = true; }
            wires.add(wire);
            return wire;
        }, directory());
        SteamClient first = session.client;
        ExecutorService worker = Executors.newSingleThreadExecutor();
        try {
            File root = temp.newFolder();
            Future<?> result = worker.submit(() -> {
                session.install(root, f -> { throw new AssertionError("unexpected game file"); });
                return null;
            });
            assertSame(firstWire, wires.poll(3,TimeUnit.SECONDS));
            Wire current = wires.poll(silent ? 10 : 3, TimeUnit.SECONDS);
            assertNotNull(current);
            assertTrue(current.ready.await(2,TimeUnit.SECONDS));
            assertTrue(firstWire.closed);
            assertEquals("127.0.0.2",current.address.getAddress().getHostAddress());
            assertNotSame(first, session.client);
            first.postCallback(new DisconnectedCallback(false));
            assertEquals(EMsg.ClientHello, current.sent.remove().getMsgType());
            current.reply(session.client, challenge);
            try { result.get(4,TimeUnit.SECONDS); fail("unexpected approval"); }
            catch (ExecutionException e) {
                if (DEMO.equals(challenge)) {
                    assertTrue(e.getCause() instanceof InterruptedException);
                    assertEquals(DEMO, screen.code);
                } else {
                    assertTrue(e.getCause() instanceof DsGameInstall.Problem);
                    assertNull(screen.code);
                }
            }
            assertTrue(current.closed);
            assertTrue(current.sent.isEmpty());
            assertEquals(0,root.list().length);
        } finally {
            worker.shutdownNow();
        }
    }
}
