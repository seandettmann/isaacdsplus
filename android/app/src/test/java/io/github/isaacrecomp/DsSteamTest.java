package io.github.isaacrecomp;

import in.dragonbra.javasteam.enums.EDepotFileFlag;
import in.dragonbra.javasteam.enums.EResult;
import in.dragonbra.javasteam.steam.cdn.DepotChunk;
import in.dragonbra.javasteam.types.ChunkData;
import in.dragonbra.javasteam.types.DepotManifest;
import in.dragonbra.javasteam.types.FileData;
import in.dragonbra.javasteam.types.KeyValue;
import in.dragonbra.javasteam.util.Adler32;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.List;
import java.net.InetSocketAddress;
import java.net.InetAddress;
import in.dragonbra.javasteam.networking.steam3.ProtocolTypes;
import in.dragonbra.javasteam.steam.discovery.ServerRecord;
import in.dragonbra.javasteam.steam.steamclient.callbacks.ConnectedCallback;
import in.dragonbra.javasteam.steam.steamclient.callbacks.DisconnectedCallback;
import java.util.zip.CRC32;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import static org.junit.Assert.*;

/** Synthetic Steam records and bytes only. No account, game files, or network. */
public class DsSteamTest {
    @Rule public TemporaryFolder temp = new TemporaryFolder();

    @Test public void clientCanInitializeWithoutSigningIn() {
        DsSteamSession session = new DsSteamSession(new DsSteamSession.View() {
            @Override public void challenge(String url) { fail(); }
            @Override public void status(String message, int percent) { fail(); }
        });
        assertFalse(session.client.isConnected());
        assertNotNull(session.apps);
        assertNotNull(session.client.getAuthentication());
        kotlinx.coroutines.CoroutineScopeKt.cancel(session.scope, null);
    }

    @Test public void discoverySelectsOnlyResolvedSecureWebSockets() {
        InetSocketAddress local = new InetSocketAddress(InetAddress.getLoopbackAddress(),443);
        ServerRecord tcp = new ServerRecord(local,ProtocolTypes.TCP);
        ServerRecord missing = new ServerRecord(InetSocketAddress.createUnresolved("offline.invalid",443),ProtocolTypes.WEB_SOCKET);
        ServerRecord wrongPort = new ServerRecord(new InetSocketAddress(InetAddress.getLoopbackAddress(),80),ProtocolTypes.WEB_SOCKET);
        ServerRecord socket = new ServerRecord(local,ProtocolTypes.WEB_SOCKET);
        assertTrue(DsSteamSession.candidates(List.of(tcp,missing,wrongPort)).isEmpty());
        assertEquals(List.of(socket), DsSteamSession.candidates(List.of(tcp,missing,wrongPort,socket,socket)));
    }

    @Test(timeout=5000) public void callbackStopsOnDisconnectExpiryAndCancellation() throws Exception {
        boolean[] active = {true};
        DsSteamSession session = new DsSteamSession(new DsSteamSession.View() {
            @Override public boolean active() { return active[0]; }
            @Override public void challenge(String url) { fail(); }
            @Override public void status(String message, int percent) { fail(); }
        });
        try {
            assertFalse(session.client.getConfiguration().isAllowDirectoryFetch());
            session.client.postCallback(new ConnectedCallback());
            assertNotNull(session.callback(ConnectedCallback.class,1));
            session.client.postCallback(new DisconnectedCallback(false));
            try { session.callback(ConnectedCallback.class,1); fail(); }
            catch (DsGameInstall.Problem expected) {}
            try { session.callback(ConnectedCallback.class,1); fail(); }
            catch (java.util.concurrent.TimeoutException expected) {}
            active[0] = false;
            session.client.postCallback(new ConnectedCallback());
            try { session.callback(ConnectedCallback.class,1); fail(); }
            catch (InterruptedException expected) {}
        } finally { kotlinx.coroutines.CoroutineScopeKt.cancel(session.scope, null); }
    }

    @Test public void requiresSuccessfulTicketForOriginalApp() {
        byte[] synthetic = {1};
        assertTrue(DsSteamSession.licensed(EResult.OK, 113200, synthetic));
        assertFalse(DsSteamSession.licensed(EResult.AccessDenied, 113200, synthetic));
        assertFalse(DsSteamSession.licensed(EResult.OK, 250900, synthetic));
        assertFalse(DsSteamSession.licensed(EResult.OK, 113200, new byte[0]));
        assertFalse(DsSteamSession.licensed(EResult.OK, 113200, null));
    }

    private static KeyValue node(KeyValue parent, String key, String value) {
        KeyValue child = new KeyValue(key, value);
        parent.getChildren().add(child);
        return child;
    }

    private static KeyValue depot(KeyValue root, String name, String os, String branch, String gid) {
        KeyValue entry = node(root, name, null);
        node(node(entry, "config", null), "oslist", os);
        node(node(node(entry, "manifests", null), branch, null), "gid", gid);
        return entry;
    }

    @Test public void onlyKnownWindowsEditionsInMenuOrder() {
        KeyValue app = new KeyValue();
        KeyValue root = node(app, "depots", null);
        node(depot(root, "368010", "windows", "public", "700"), "dlcappid", "368010");
        node(depot(root, "113204", "windows,linux", "public", "123456789123456789"), "dlcappid", "113204");
        depot(root, "113201", "windows", "public", "200");
        depot(root, "113201", "macos", "public", "300");
        depot(root, "113201", "windows", "beta", "400");
        depot(root, "113201", null, "public", "0");
        node(depot(root, "113201", "windows", "public", "500"), "dlcappid", "888");
        node(depot(root, "113204", "windows", "public", "501"), "dlcappid", "368010");
        node(depot(root, "113201", "windows", "public", "600"), "depotfromapp", "999");
        depot(root, "8", null, "public", "700");
        depot(root, "branches", null, "public", "23");
        List<DsSteamContent.Depot> result = DsSteamContent.depots(app);
        assertEquals(3, result.size());
        assertEquals(DsEdition.ORIGINAL, result.get(0).edition);
        assertEquals(DsEdition.WRATH, result.get(1).edition);
        assertEquals(123456789123456789L, result.get(1).gid);
        assertEquals(DsEdition.ETERNAL, result.get(2).edition);
    }

    private static FileData add(DepotManifest m, String name) {
        FileData f = new FileData();
        f.setFileName(name);
        m.getFiles().add(f);
        return f;
    }

    @Test public void onlyUniqueRootExecutableInExpectedManifest() throws Exception {
        DsSteamContent.Depot expected = new DsSteamContent.Depot(DsEdition.ORIGINAL, 2);
        DepotManifest m = new DepotManifest();
        m.setDepotID(DsEdition.ORIGINAL.depot);
        m.setManifestGID(2);
        for (String other : new String[]{"Binding_of_Isaac.exe", "../Isaac.exe", "data/Isaac.exe", "Isaac.exe.bak"})
            add(m, other);
        assertNull(DsSteamContent.select(expected, m));
        FileData f = add(m, "ISAAC.EXE");
        assertSame(f, DsSteamContent.select(expected, m));
        f.getFlags().add(EDepotFileFlag.Symlink);
        assertThrows(DsGameInstall.Problem.class, () -> DsSteamContent.select(expected, m));
        f.getFlags().clear();
        m.setManifestGID(3);
        assertThrows(DsGameInstall.Problem.class, () -> DsSteamContent.select(expected, m));
        m.setManifestGID(2);
        m.setFilenamesEncrypted(true);
        assertThrows(DsGameInstall.Problem.class, () -> DsSteamContent.select(expected, m));
        m.setFilenamesEncrypted(false);
        add(m, "Isaac.exe");
        assertThrows(DsGameInstall.Problem.class, () -> DsSteamContent.select(expected, m));
    }

    @Test public void verifyEntireChunkLayoutBeforeDownload() throws Exception {
        FileData file = new FileData();
        file.setTotalSize(10);
        file.setFileHash(new byte[20]);
        ChunkData a = new ChunkData(new byte[20], 0, 0L, 64, 5);
        ChunkData b = new ChunkData(new byte[20], 0, 5L, 64, 5);
        file.setChunks(List.of(b,a));
        assertEquals(List.of(a,b), DsSteamContent.chunks(file));
        assertSame(b, file.getChunks().get(0));
        for (long offset : new long[]{-1, 0, 4, 6, Long.MAX_VALUE}) {
            b.setOffset(offset);
            assertThrows(DsGameInstall.Problem.class, () -> DsSteamContent.chunks(file));
        }
        b.setOffset(5);
        b.setUncompressedLength(4);
        assertThrows(DsGameInstall.Problem.class, () -> DsSteamContent.chunks(file));
        b.setUncompressedLength(5);
        b.setCompressedLength(DsGameInstall.MAX_CHUNK + 1);
        assertThrows(DsGameInstall.Problem.class, () -> DsSteamContent.chunks(file));
        file.setChunks(List.of());
        assertThrows(DsGameInstall.Problem.class, () -> DsSteamContent.chunks(file));
    }

    @Test public void libraryRoundTripWithSyntheticChunkAndManifest() throws Exception {
        byte[] plain = new byte[]{1, 3, 5, 7, 9};
        byte[] sha = MessageDigest.getInstance("SHA-1").digest(plain);
        ByteArrayOutputStream archive = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(archive)) {
            ZipEntry entry = new ZipEntry("test");
            CRC32 crc = new CRC32();
            crc.update(plain);
            entry.setCrc(crc.getValue());
            entry.setMethod(ZipEntry.STORED);
            entry.setSize(plain.length);
            zip.putNextEntry(entry);
            zip.write(plain);
        }
        byte[] key = new byte[32], iv = new byte[16];
        SecretKeySpec spec = new SecretKeySpec(key, "AES");
        Cipher block = Cipher.getInstance("AES/ECB/NoPadding");
        block.init(Cipher.ENCRYPT_MODE, spec);
        Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
        cipher.init(Cipher.ENCRYPT_MODE, spec, new IvParameterSpec(iv));
        ByteArrayOutputStream wire = new ByteArrayOutputStream();
        wire.write(block.doFinal(iv));
        wire.write(cipher.doFinal(archive.toByteArray()));
        DepotManifest m = new DepotManifest();
        m.setDepotID(DsEdition.ORIGINAL.depot);
        m.setManifestGID(42);
        FileData game = add(m, "Isaac.exe");
        game.setFileHash(sha);
        game.setTotalSize(plain.length);
        game.getChunks().add(new ChunkData(sha, Adler32.calculate(plain), 0L, wire.size(), plain.length));
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        m.serialize(bytes);
        FileData file = DsSteamContent.select(new DsSteamContent.Depot(DsEdition.ORIGINAL, 42),
                DepotManifest.deserialize(bytes.toByteArray()));
        assertNotNull(file);
        ChunkData chunk = file.getChunks().get(0);
        File folder = temp.newFolder();
        DsGameInstall.install(folder, file.getTotalSize(), file.getFileHash(), out -> {
            byte[] buf = new byte[chunk.getUncompressedLength()];
            assertEquals(buf.length, DepotChunk.process(chunk, wire.toByteArray(), buf, key));
            out.append(chunk.getOffset(), buf);
        }, f -> true);
        assertArrayEquals(plain, Files.readAllBytes(new File(folder, "Isaac.exe").toPath()));
        chunk.setChecksum(12345);
        assertThrows(java.io.IOException.class, () -> DepotChunk.process(chunk, wire.toByteArray(),
                new byte[plain.length], key));
    }
}
