package io.github.isaacrecomp;

import in.dragonbra.javasteam.enums.EDepotFileFlag;
import in.dragonbra.javasteam.enums.EResult;
import in.dragonbra.javasteam.steam.cdn.Client;
import in.dragonbra.javasteam.steam.cdn.DepotChunk;
import in.dragonbra.javasteam.steam.cdn.Server;
import in.dragonbra.javasteam.steam.handlers.steamapps.PICSProductInfo;
import in.dragonbra.javasteam.steam.handlers.steamapps.PICSRequest;
import in.dragonbra.javasteam.steam.handlers.steamapps.callback.DepotKeyCallback;
import in.dragonbra.javasteam.steam.handlers.steamapps.callback.PICSProductInfoCallback;
import in.dragonbra.javasteam.steam.handlers.steamapps.callback.PICSTokensCallback;
import in.dragonbra.javasteam.steam.handlers.steamcontent.CDNAuthToken;
import in.dragonbra.javasteam.steam.handlers.steamcontent.SteamContent;
import in.dragonbra.javasteam.types.ChunkData;
import in.dragonbra.javasteam.types.DepotManifest;
import in.dragonbra.javasteam.types.FileData;
import in.dragonbra.javasteam.types.KeyValue;
import in.dragonbra.javasteam.util.SteamKitWebRequestException;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.function.Predicate;

import static io.github.isaacrecomp.DsGameInstall.Problem;
import static io.github.isaacrecomp.DsSteamSession.APP;
import static kotlinx.coroutines.future.FutureKt.asCompletableFuture;

/** Resolve current public SteamPipe metadata under the signed-in player's account. */
final class DsSteamContent {
    private final DsSteamSession session;
    private final Client cdn;
    private final SteamContent content;
    private final List<Server> servers = new ArrayList<>();
    private int serverIndex;
    private String token;

    DsSteamContent(DsSteamSession session, Client cdn) {
        this.session = session;
        this.cdn = cdn;
        content = session.client.getHandler(SteamContent.class);
    }

    static final class Depot {
        final int id;
        final long gid;
        final DsEdition edition;
        Depot(DsEdition edition, long gid) {
            this.id = edition.depot;
            this.gid = gid;
            this.edition = edition;
        }
    }

    static List<Depot> depots(KeyValue metadata) {
        List<Depot> result = new ArrayList<>();
        for (KeyValue entry : metadata.get("depots").getChildren()) {
            String name = entry.getName();
            if (name == null || !name.matches("[0-9]+") || entry.get("depotfromapp").getValue() != null) continue;
            String dlc = entry.get("dlcappid").getValue();
            String os = entry.get("config").get("oslist").getValue();
            if (os != null && !os.isEmpty() && !Arrays.asList(os.split(",")).contains("windows")) continue;
            KeyValue branch = entry.get("manifests").get("public");
            String gid = branch.get("gid").getValue();
            if (gid == null) gid = branch.getValue();
            if (gid == null) continue;
            try {
                int id = Integer.parseInt(name);
                long manifest = Long.parseLong(gid);
                DsEdition edition = DsEdition.match(id, dlc);
                if (edition != null && manifest > 0) result.add(new Depot(edition, manifest));
            } catch (NumberFormatException ignored) { /* Not a usable public manifest. */ }
        }
        result.sort(Comparator.comparing(d -> d.edition));
        return result;
    }

    static FileData select(Depot depot, DepotManifest manifest) throws Problem {
        if (manifest.getDepotID() != depot.id || manifest.getManifestGID() != depot.gid ||
                manifest.getFilenamesEncrypted()) throw new Problem("Steam’s game manifest could not be verified.");
        FileData selected = null;
        for (FileData file : manifest.getFiles()) {
            if (!DsGameInstall.NAME.equalsIgnoreCase(file.getFileName())) continue;
            if (selected != null || file.getFlags().contains(EDepotFileFlag.Directory) ||
                    file.getFlags().contains(EDepotFileFlag.Symlink) ||
                    (file.getLinkTarget() != null && !file.getLinkTarget().isEmpty()))
                throw new Problem("Unexpected Isaac.exe entry in the Steam manifest.");
            selected = file;
        }
        return selected;
    }

    private List<Depot> catalog() throws Exception {
        PICSTokensCallback access = session.await(session.apps.picsGetAccessTokens(APP).toFuture());
        if (access.getAppTokensDenied().contains(APP)) throw new Problem("Steam denied access to The Binding of Isaac.");
        PICSRequest request = new PICSRequest(APP, access.getAppTokens().getOrDefault(APP, 0L));
        for (PICSProductInfoCallback page : session.await(session.apps.picsGetProductInfo(request).toFuture()).getResults()) {
            PICSProductInfo info = page.getApps().get(APP);
            if (info != null && !info.isMissingToken()) return depots(info.getKeyValues());
        }
        throw new Problem("Steam didn’t return the game catalog. Try again.");
    }

    void download(File root, Predicate<File> supported) throws Exception {
        List<Depot> choices = catalog();
        List<Server> alternatives = new ArrayList<>();
        for (Server server : session.await(asCompletableFuture(content.getServersForSteamPipe(null, 40, session.scope)))) {
            if (server.getUseAsProxy() || server.getHost() == null || server.getSteamChinaOnly()) continue;
            if (!"CDN".equals(server.getType()) && !"SteamCache".equals(server.getType())) continue;
            if (server.getAllowedAppIds().length > 0 && Arrays.stream(server.getAllowedAppIds()).noneMatch(id -> id == APP)) continue;
            String host = server.getVHost();
            if (host == null || host.isEmpty()) host = server.getHost();
            if (host.isEmpty()) continue;
            // JavaSteam maps optional TLS to HTTP. Keep these servers as HTTPS-only fallbacks.
            if (server.getProtocol() == Server.ConnectionProtocol.HTTPS && host.equals(server.getVHost()))
                servers.add(server);
            else alternatives.add(Server.fromHostAndPort(host, 443));
        }
        servers.addAll(alternatives);
        if (servers.isEmpty()) throw new Problem("No secure Steam download server is available. Try again.");
        EnumMap<DsEdition, FileData> available = new EnumMap<>(DsEdition.class);
        EnumMap<DsEdition, Depot> sources = new EnumMap<>(DsEdition.class);
        for (Depot depot : choices) {
            session.checkActive();
            DepotKeyCallback grant = session.await(session.apps.getDepotDecryptionKey(depot.id, APP).toFuture());
            if (grant.getResult() != EResult.OK || grant.getDepotID() != depot.id || grant.getDepotKey().length != 32)
                continue; // Missing DLC, or no permission for this depot.
            byte[] key = grant.getDepotKey();
            try {
                long code = session.await(asCompletableFuture(content.getManifestRequestCode(
                        depot.id, APP, depot.gid, "public", null, session.scope)));
                if (code == 0) continue;
                token = null;
                DepotManifest manifest = fetch(depot, (server, auth) ->
                        cdn.downloadManifestFuture(depot.id, depot.gid, code, server, key, null, auth));
                FileData file = select(depot, manifest);
                if (file == null) continue;
                chunks(file);
                available.put(depot.edition, file);
                sources.put(depot.edition, depot);
            } finally {
                Arrays.fill(key, (byte)0);
                token = null;
            }
        }
        if (available.isEmpty())
            throw new Problem("Steam didn’t offer a licensed Windows copy of Isaac.exe for this account.");
        // Hold only metadata during the decision. Reauthorize the selected depot before transfer.
        session.checkActive();
        DsEdition choice = session.view.chooseEdition(new ArrayList<>(available.keySet()));
        session.checkActive();
        Depot selected = sources.get(choice);
        if (selected == null) throw new Problem("That edition is unavailable.");
        DepotKeyCallback grant = session.await(session.apps.getDepotDecryptionKey(selected.id, APP).toFuture());
        if (grant.getResult() != EResult.OK || grant.getDepotID() != selected.id || grant.getDepotKey().length != 32)
            throw new Problem("Steam could not confirm access to that edition.");
        byte[] key = grant.getDepotKey();
        try {
            installFile(root, supported, selected, available.get(choice), key);
        } finally {
            Arrays.fill(key, (byte)0);
            token = null;
        }
    }

    // Validate coverage before contacting the CDN or touching the resume cache.
    static List<ChunkData> chunks(FileData file) throws Problem {
        long size = file.getTotalSize();
        if (size <= 0 || size > DsGameInstall.MAX_FILE || file.getFileHash().length != 20 ||
                file.getChunks().isEmpty() || file.getChunks().size() > 4096)
            throw new Problem("Steam returned unexpected game metadata.");
        List<ChunkData> chunks = new ArrayList<>(file.getChunks());
        chunks.sort(Comparator.comparingLong(ChunkData::getOffset));
        long offset = 0;
        for (ChunkData chunk : chunks) {
            if (chunk.getOffset() != offset || chunk.getUncompressedLength() > size - offset ||
                    chunk.getCompressedLength() <= 16 || chunk.getCompressedLength() > DsGameInstall.MAX_CHUNK ||
                    chunk.getUncompressedLength() <= 0 || chunk.getUncompressedLength() > DsGameInstall.MAX_CHUNK ||
                    chunk.getChunkID() == null || chunk.getChunkID().length != 20)
                throw new Problem("Steam returned an inconsistent game file list.");
            offset += chunk.getUncompressedLength();
        }
        if (offset != size) throw new Problem("Steam returned an incomplete game file list.");
        return chunks;
    }

    private void installFile(File root, Predicate<File> supported, Depot depot, FileData file,
                             byte[] key) throws Exception {
        List<ChunkData> ordered = chunks(file);
        // Share the staging lock across the complete cache lifetime. A cancelled
        // attempt must not discard a newer attempt's cache during its cleanup.
        synchronized (DsGameInstall.class) {
            session.checkActive();
            session.view.status("Downloading Isaac.exe…", 0);
            try (DsDownloadCache cache = new DsDownloadCache(root, file.getTotalSize())) {
                try {
                    DsGameInstall.install(root, file.getTotalSize(), file.getFileHash(), writer -> {
                        for (ChunkData chunk : ordered) {
                            session.checkActive();
                            byte[] bytes = readChunk(depot, chunk, key, cache);
                            int percent = writer.append(chunk.getOffset(), bytes);
                            session.view.status("Downloading Isaac.exe…", percent);
                        }
                        session.view.stage(DsSetupTimer.Stage.VERIFY, "Checking Isaac.exe…");
                    }, fileOnDisk -> {
                        // Protect any supported existing install. The staged copy must match the choice.
                        if (DsGameInstall.NAME.equals(fileOnDisk.getName())) return supported.test(fileOnDisk);
                        return depot.edition.tag.equals(DsSetupActivity.editionTag(fileOnDisk.getAbsolutePath()));
                    }, session.view::active);
                    cache.discard();
                } catch (InterruptedException e) {
                    cache.discard();
                    throw e;
                }
            }
        }
    }

    private byte[] readChunk(Depot depot, ChunkData chunk, byte[] key, DsDownloadCache cache) throws Exception {
        byte[] bytes = new byte[chunk.getUncompressedLength()];
        byte[] cached = new byte[chunk.getCompressedLength()];
        if (cache.read(chunk.getChunkID(), cached)) {
            try {
                if (DepotChunk.process(chunk, cached, bytes, key) == bytes.length) return bytes;
            } catch (Exception ignored) { session.checkActive(); }
            cache.discard();
        }
        // Each attempt owns its buffer even if a timed-out future is still winding down.
        byte[] encrypted = fetch(depot, (server, auth) -> {
            byte[] buffer = new byte[chunk.getCompressedLength()];
            return cdn.downloadDepotChunkFuture(depot.id, chunk, server, buffer, null, null, auth)
                    .thenApply(n -> {
                        if (n != buffer.length) throw new IllegalStateException("Incomplete download");
                        return buffer;
                    });
        });
        if (DepotChunk.process(chunk, encrypted.clone(), bytes, key) != bytes.length)
            throw new Problem("Steam sent incomplete data. Try again.");
        cache.append(chunk.getChunkID(), encrypted);
        return bytes;
    }

    private interface Request<T> {
        CompletableFuture<T> start(Server server, String auth);
    }

    private <T> T fetch(Depot depot, Request<T> request) throws Exception {
        return DsDownloadRetry.fetch(() -> {
            Server server = servers.get(serverIndex);
            try {
                return session.await(request.start(server, token));
            } catch (ExecutionException failed) {
                if (failed.getCause() instanceof SteamKitWebRequestException) {
                    int status = ((SteamKitWebRequestException)failed.getCause()).getStatusCode();
                    if (status == 401 || status == 403) {
                        if (token != null) throw denied();
                        CDNAuthToken auth = session.await(asCompletableFuture(content.getCDNAuthToken(
                                APP, depot.id, server.getHost(), session.scope)));
                        if (auth.getResult() != EResult.OK || auth.getToken().isEmpty()) throw denied();
                        token = auth.getToken();
                        try { return session.await(request.start(server, token)); }
                        catch (ExecutionException retry) {
                            if (retry.getCause() instanceof SteamKitWebRequestException) {
                                int code = ((SteamKitWebRequestException)retry.getCause()).getStatusCode();
                                if (code == 401 || code == 403) throw denied();
                            }
                            throw retry;
                        }
                    }
                }
                throw failed;
            }
        }, attempt -> {
            token = null;
            serverIndex = (serverIndex + 1) % servers.size();
            session.view.status("Retrying Steam download (" + attempt + "/2)…", -1);
            Thread.sleep(500L * attempt);
        });
    }

    private static Problem denied() {
        return new Problem("Steam denied this download. Check the account and sign in again.");
    }
}
