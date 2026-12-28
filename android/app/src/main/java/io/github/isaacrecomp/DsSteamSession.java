package io.github.isaacrecomp;

import in.dragonbra.javasteam.enums.EResult;
import in.dragonbra.javasteam.types.KeyValue;
import in.dragonbra.javasteam.steam.handlers.steamuserstats.SteamUserStats;
import in.dragonbra.javasteam.steam.handlers.steamuserstats.Stats;
import in.dragonbra.javasteam.steam.handlers.steamuserstats.AchievementBlocks;
import in.dragonbra.javasteam.steam.handlers.steamuserstats.callback.UserStatsCallback;
import in.dragonbra.javasteam.networking.steam3.ProtocolTypes;
import in.dragonbra.javasteam.networking.steam3.IConnectionFactory;
import in.dragonbra.javasteam.steam.authentication.AuthPollResult;
import in.dragonbra.javasteam.steam.authentication.AuthSessionDetails;
import in.dragonbra.javasteam.steam.authentication.AuthenticationException;
import in.dragonbra.javasteam.steam.authentication.QrAuthSession;
import in.dragonbra.javasteam.steam.cdn.Client;
import in.dragonbra.javasteam.steam.handlers.steamapps.SteamApps;
import in.dragonbra.javasteam.steam.handlers.steamapps.callback.AppOwnershipTicketCallback;
import in.dragonbra.javasteam.steam.handlers.steamuser.LogOnDetails;
import in.dragonbra.javasteam.steam.handlers.steamuser.SteamUser;
import in.dragonbra.javasteam.steam.handlers.steamuser.callback.LoggedOffCallback;
import in.dragonbra.javasteam.steam.handlers.steamuser.callback.LoggedOnCallback;
import in.dragonbra.javasteam.steam.steamclient.SteamClient;
import in.dragonbra.javasteam.steam.steamclient.callbackmgr.CallbackMsg;
import in.dragonbra.javasteam.steam.steamclient.callbacks.ConnectedCallback;
import in.dragonbra.javasteam.steam.steamclient.callbacks.DisconnectedCallback;
import in.dragonbra.javasteam.steam.steamclient.configuration.SteamConfiguration;
import in.dragonbra.javasteam.steam.discovery.ServerRecord;
import in.dragonbra.javasteam.steam.discovery.SmartCMServerList;
import in.dragonbra.javasteam.steam.webapi.SteamDirectory;
import java.io.File;
import java.util.List;
import java.util.ArrayList;
import java.util.Collections;
import java.util.concurrent.FutureTask;
import java.security.SecureRandom;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Predicate;
import kotlinx.coroutines.CoroutineScope;
import kotlinx.coroutines.CoroutineScopeKt;
import kotlinx.coroutines.Dispatchers;
import kotlinx.coroutines.SupervisorKt;
import okhttp3.OkHttpClient;

import static io.github.isaacrecomp.DsGameInstall.Problem;

/** A single QR approval and installation. No Steam credentials in UI, preferences or logs. */
final class DsSteamSession {
    static final int APP = 113200;
    private static final String DEVICE = "Isaac DS+ on Android";
    interface View {
        default boolean active() { return true; }
        default void stage(DsSetupTimer.Stage stage, String message) { status(message, -1); }
        default DsEdition chooseEdition(List<DsEdition> editions) throws Exception {
            throw new Problem("Choose an edition before downloading.");
        }
        void challenge(String url);
        void status(String message, int percent);
    }

    final View view;
    interface Account {
        String expectedId();
        default String requiredId(){return expectedId();}
        DsSteamLogin load() throws Exception;
        void remember(String id,DsSteamLogin login) throws Exception;
    }
    // Null keeps the original ephemeral QR flow. A remembered login must
    // never silently fall through to a QR prompt during offline startup.
    Account account;
    // Worker-only temporary login. It is never passed through an Intent or stored
    // while the player is choosing an edition or reviewing the consent page.
    interface Enrollment {
        DsSyncConsent choose(String verified,DsEdition edition)throws Exception;
        boolean install(String verified,DsSteamLogin login,DsEdition edition,DsSyncConsent choice)throws Exception;
    }
    Enrollment enrollment;
    private DsSteamLogin temporary;
    private DsEdition chosen;
    DsSyncConsent consent;
    boolean enrolled,loginRejected;
    DsEdition selectEdition(List<DsEdition> editions)throws Exception{
        chosen=view.chooseEdition(editions);
        checkActive();
        if(enrollment!=null)consent=enrollment.choose(verifiedId,chosen);
        return chosen;
    }
    DsCloudReport report=new DsCloudReport();
    String verifiedId;
    boolean rememberFailed;
    // Only the installer worker changes these, before requesting any QR code.
    SteamClient client;
    private final IConnectionFactory transport;
    private final OkHttpClient http;
    SteamApps apps;
    final CoroutineScope scope = CoroutineScopeKt.CoroutineScope(
            Dispatchers.getIO().plus(SupervisorKt.SupervisorJob(null)));

    DsSteamSession(View view) {
        this(view, IConnectionFactory.DEFAULT, new OkHttpClient.Builder()
                .callTimeout(30, TimeUnit.SECONDS).connectTimeout(8, TimeUnit.SECONDS)
                .followSslRedirects(false).build());
    }

    DsSteamSession(View view, IConnectionFactory transport, OkHttpClient http) {
        this.view = view;
        this.transport = transport;
        this.http = http;
        newClient();
    }

    private void newClient() {
        client = new SteamClient(SteamConfiguration.create(builder -> builder
                .withConnectionFactory(transport).withProtocolTypes(ProtocolTypes.WEB_SOCKET)
                .withDirectoryFetch(false).withHttpClient(http)), scope);
        // Register before connection so packet dispatch never races a handler change.
        client.addHandler(new DsSteamStatsWriter());
        apps = client.getHandler(SteamApps.class);
    }

    void checkActive() throws InterruptedException {
        DsGameInstall.checkCancelled();
        if (!view.active()) throw new InterruptedException();
    }

    // Discovery constructs InetSocketAddresses synchronously, including DNS for
    // each entry. Bound both the list size and the time before the WSS fallback.
    private List<ServerRecord> servers() throws Exception {
        checkActive();
        view.stage(DsSetupTimer.Stage.DIRECTORY, "Finding Steam servers…");
        FutureTask<List<ServerRecord>> lookup = new FutureTask<>(() ->
                SteamDirectory.load(client.getConfiguration(), 4));
        Thread thread = new Thread(lookup, "DS-Steam-directory");
        thread.setDaemon(true);
        thread.start();
        try {
            return candidates(lookup.get(8, TimeUnit.SECONDS));
        } catch (ExecutionException | TimeoutException ignored) {
            // A directory outage can still leave the built-in Steam endpoint available.
        } finally {
            if (!lookup.isDone()) {
                lookup.cancel(true);
                http.dispatcher().cancelAll();
            }
        }
        return Collections.emptyList();
    }

    static List<ServerRecord> candidates(List<ServerRecord> records) {
        List<ServerRecord> result = new ArrayList<>(2);
        for (ServerRecord r : records) {
            if (!r.getProtocolTypes().contains(ProtocolTypes.WEB_SOCKET) ||
                    r.getEndpoint().isUnresolved() || r.getPort() != 443) continue;
            if (!result.isEmpty() && result.get(0).getEndpoint().equals(r.getEndpoint())) continue;
            result.add(r);
            if (result.size() == 2) break;
        }
        return result;
    }

    // Each attempt has its own callback queue. Never reuse a client after a
    // timed-out connection or switch endpoints after starting authentication.
    private void connect(List<ServerRecord> choices, int seconds) throws Exception {
        for (int attempt = 0; attempt < 2; attempt++) {
            checkActive();
            boolean fallback = attempt >= choices.size();
            view.stage(fallback || attempt > 0 ? DsSetupTimer.Stage.BACKUP : DsSetupTimer.Stage.SOCKET,
                    fallback ? "Trying the backup Steam server…" :
                    attempt == 0 ? "Opening a secure Steam connection…" : "Trying another Steam server…");
            ServerRecord selected = fallback ?
                    ServerRecord.createWebSocketServer(SmartCMServerList.getDefaultServerWebSocket()) :
                    choices.get(attempt);
            checkActive();
            if (selected.getEndpoint().isUnresolved())
                throw new Problem("Couldn’t find a Steam server. Check your internet connection and DNS settings.");
            if (attempt > 0 && selected.getEndpoint().equals(choices.get(0).getEndpoint()))
                throw new Problem("Steam’s server didn’t respond. Check your connection and retry.");
            client.getServers().replaceList(Collections.singletonList(selected), false);
            client.connect(selected);
            try {
                callback(ConnectedCallback.class, seconds);
                if (!client.isConnected()) throw new Problem("The Steam connection ended. Please retry.");
                return;
            } catch (TimeoutException | Problem failed) {
                checkActive();
                if (fallback || attempt > 0) throw failed;
                client.disconnect();
                newClient();
            }
        }
    }

    private void authenticate() throws Exception {
        connect(servers(), 7);
        SteamUser user = client.getHandler(SteamUser.class);
        report.step=DsCloudReport.Step.LOGIN;
        String expected=account==null?null:account.expectedId();
        DsSteamLogin login;
        if(expected!=null){
            view.stage(DsSetupTimer.Stage.LOGIN,"Checking Steam account…");
            try{login=account.load();}
            catch(Exception expired){loginRejected=true;throw expired;}
        }else{
            view.stage(DsSetupTimer.Stage.REQUEST, "Requesting a Steam Guard QR code…");
            login=signIn();
        }
        logOn(user,login);
        String id=Long.toString(user.getSteamID().convertToUInt64());
        if(!id.matches("[0-9]{17}") || (expected!=null && !expected.equals(id)))
            throw new Problem("Steam account changed. Sign in again.");
        if(account!=null && account.requiredId()!=null && !account.requiredId().equals(id))
            throw new Problem("Steam account changed. Sign in again.");
        report.step=DsCloudReport.Step.LICENSE;
        view.stage(DsSetupTimer.Stage.LICENSE, "Checking your Steam license…");
        AppOwnershipTicketCallback ticket = await(apps.getAppOwnershipTicket(APP).toFuture());
        if (!licensed(ticket.getResult(), ticket.getAppID(), ticket.getTicket()))
            throw new Problem("Steam couldn’t verify ownership. Sign in with an account that owns the original The Binding of Isaac (2011).");
        checkActive();
        verifiedId=id;
        if(enrollment!=null)temporary=login;
        if(account!=null && expected==null){
            try{account.remember(id,login);}
            catch(Exception unavailable){rememberFailed=true;}
        }
    }

    DsSteamAchievements readAchievements() throws Exception {
        try {
            authenticate();
            return fetchAchievements();
        } finally {
            close();
        }
    }

    private DsSteamAchievements fetchAchievements() throws Exception {
        view.stage(DsSetupTimer.Stage.CLOUD,"Reading Steam achievements…");
        SteamUser user=client.getHandler(SteamUser.class);
        SteamUserStats handler=client.getHandler(SteamUserStats.class);
        UserStatsCallback data=await(handler.getUserStats(APP,user.getSteamID()).toFuture());
        if(data.getResult()!=EResult.OK || data.getGameId()!=APP || data.getSchema().isEmpty())
            throw new Problem("Steam achievement data unavailable.");
        DsSteamAchievements snapshot=new DsSteamAchievements();
        snapshot.crc=data.getCrcStats();
        for(Stats stat:data.getStats())snapshot.stat(stat.getStatId(),stat.getStatValue());
        for(AchievementBlocks block:data.getAchievementBlocks())
            snapshot.timestamps(block.getAchievementId(),block.getUnlockTime());
        readSchema(snapshot,data.getSchemaKeyValues());
        checkActive();
        return snapshot;
    }

    static void readSchema(DsSteamAchievements snapshot,KeyValue schema){
        if(!Integer.toString(APP).equals(schema.getName()))throw new IllegalArgumentException();
        for(KeyValue block:schema.get("stats").getChildren()){
            for(KeyValue bit:block.get("bits").getChildren()){
                snapshot.bit(Integer.parseInt(block.getName()),Integer.parseInt(bit.getName()),
                        bit.get("name").getValue(),
                        bit.get("display").get("name").get("english").getValue());
            }
        }
    }

    // Manual and background requests share the same read/merge/store/readback transaction.
    private static final Object AWARDS=new Object();
    DsSteamAchievements submitAchievements(File root,int edition,String checkpoint,
            java.util.BitSet requested,String expected) throws Exception {
        return syncAchievements(root,edition,checkpoint,java.util.Objects.requireNonNull(requested),expected).snapshot;
    }

    DsAchievementSync.Result syncAchievements(File root,int edition,String checkpoint,
            java.util.BitSet selection,String expected) throws Exception {
        try {
            if(selection==null && (account==null || !expected.equals(account.expectedId())))
                throw new IllegalStateException();
            authenticate();
            if(!verifiedId.equals(expected))throw new IllegalStateException();
            synchronized(AWARDS){
                checkActive();
                return new DsAchievementSync(root,edition,verifiedId).run(checkpoint,selection,new DsAchievementSync.Remote(){
                    public DsSteamAchievements read() throws Exception {return fetchAchievements();}
                    public void store(int crc,java.util.Map<Integer,Integer> changes) throws Exception {
                        view.stage(DsSetupTimer.Stage.CLOUD,"Sending earned achievements…");
                        client.getHandler(DsSteamStatsWriter.class).store(DsSteamSession.this,crc,changes);
                    }
                });
            }
        } finally {
            close();
        }
    }

    DsCloudSync syncCloud(File root,int edition,String expectedScope,String baseline,long clientId,boolean syncNow)throws Exception {
        try {
            if(account==null || account.expectedId()==null)throw new IllegalStateException();
            authenticate();
            if(!DsCloudPull.scope(verifiedId,root,edition).equals(expectedScope))throw new IllegalStateException();
            return DsSteamCloud.sync(this,http,root,edition,baseline,clientId,syncNow);
        } finally {
            close();
        }
    }

    byte[] readCloud() throws Exception {
        try {
            authenticate();
            view.stage(DsSetupTimer.Stage.CLOUD, "Reading Steam Cloud…");
            return DsSteamCloud.download(this, http);
        } finally {
            close();
        }
    }

    void install(File root, Predicate<File> keepExisting) throws Exception {
        install(root,keepExisting,false);
    }

    byte[] install(File root, Predicate<File> keepExisting, boolean pull) throws Exception {
        try {
            authenticate();
            try (Client cdn = new Client(client)) {
                view.stage(DsSetupTimer.Stage.CATALOG, "Finding the Windows edition…");
                new DsSteamContent(this, cdn).download(root, keepExisting);
            }
            checkActive();
            if(enrollment!=null){
                pull=false;
                if(consent!=null && consent.confirmed){
                    try{
                        enrolled=enrollment.install(verifiedId,temporary,chosen,consent);
                        rememberFailed=!enrolled;
                        pull=enrolled && consent.saves;
                    }catch(InterruptedException cancelled){throw cancelled;}
                    catch(Exception unavailable){rememberFailed=true;}
                }
                temporary=null;
            }
            if(!pull)return null;
            checkActive();
            view.stage(DsSetupTimer.Stage.CLOUD,"Checking Steam progress…");
            try{return DsSteamCloud.download(this,http);}
            catch(InterruptedException cancelled){throw cancelled;}
            catch(Exception unavailable){
                // A failed optional pull must never turn a complete installation into a retry.
                checkActive();
                return null;
            }
        } finally {
            close();
        }
    }

    private void close() {
        temporary=null;
        try {
            SteamUser user = client.getHandler(SteamUser.class);
            if (client.isConnected() && user.getSteamID() != null) user.logOff();
        } finally {
            try { client.disconnect(); }
            finally { CoroutineScopeKt.cancel(scope, null); }
        }
    }

    static boolean licensed(EResult result, int appId, byte[] ticket) {
        return result == EResult.OK && appId == APP && ticket != null && ticket.length > 0;
    }

    private DsSteamLogin signIn() throws Exception {
        checkActive();
        AuthSessionDetails request = new AuthSessionDetails();
        request.deviceFriendlyName = DEVICE;
        request.persistentSession=account!=null;
        QrAuthSession qr = await(client.getAuthentication().beginAuthSessionViaQR(request, scope));
        long expires = System.nanoTime() + TimeUnit.MINUTES.toNanos(3);
        long interval = Math.max(2000, (long)Math.ceil(qr.getPollingInterval() * 1000.0));
        String last = null;
        while (true) {
            String challenge = qr.getChallengeUrl();
            if (!challenge.startsWith("https://s.team/q/") || challenge.length() > 1024)
                throw new Problem("Steam sent an unrecognized sign-in code.");
            checkActive();
            if (!challenge.equals(last)) view.challenge(challenge);
            checkActive();
            last = challenge;
            if (expires - System.nanoTime() < TimeUnit.MILLISECONDS.toNanos(interval))
                throw new Problem("This QR code expired. Try again for a new one.");
            // Steam supplies seconds. Poll serially, including when the challenge rotates.
            Thread.sleep(interval);
            checkActive();
            AuthPollResult result = await(qr.pollAuthSessionStatus(scope));
            if (result == null) continue;
            view.stage(DsSetupTimer.Stage.LOGIN, "Signing in to Steam…");
            return new DsSteamLogin(result.getAccountName(),result.getRefreshToken());
        }
    }

    private void logOn(SteamUser user,DsSteamLogin credentials) throws Exception {
        LogOnDetails login=new LogOnDetails();
        login.setMachineName(DEVICE);
        login.setLoginID(new SecureRandom().nextInt());
        login.setUsername(credentials.username);
        login.setAccessToken(credentials.refresh);
        checkActive();
        user.logOn(login);
        if(callback(LoggedOnCallback.class,30).getResult()!=EResult.OK || user.getSteamID()==null){
            loginRejected=true;
            throw new Problem("Steam declined this session. Sign in again with Steam Guard.");
        }
    }

    private void checkConnection(CallbackMsg msg) throws Problem {
        if (msg instanceof DisconnectedCallback || msg instanceof LoggedOffCallback)
            throw new Problem("The Steam connection ended. Check your connection and try again.");
    }

    <T extends CallbackMsg> T callback(Class<T> type, int seconds) throws Exception {
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(seconds);
        while (System.nanoTime() < end) {
            checkActive();
            CallbackMsg msg = client.getCallback();
            if (msg == null) { Thread.sleep(100); continue; }
            checkConnection(msg);
            if (type.isInstance(msg)) return type.cast(msg);
        }
        throw new TimeoutException();
    }

    // JavaSteam completes protocol jobs independent of the callback queue.
    <T> T await(CompletableFuture<T> future) throws Exception {
        try {
            checkActive();
            long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(40);
            while (true) {
                checkActive();
                CallbackMsg msg;
                while ((msg = client.getCallback()) != null) checkConnection(msg);
                if (!client.isConnected()) throw new Problem("Disconnected from Steam. Try again.");
                if (System.nanoTime() >= end) throw new TimeoutException();
                try { return future.get(250, TimeUnit.MILLISECONDS); }
                catch (TimeoutException pending) { /* Check disconnects while the job is pending. */ }
            }
        } catch (ExecutionException failed) {
            if (failed.getCause() instanceof AuthenticationException)
                throw new Problem("Steam didn’t approve the sign-in or the code expired. Try a new code.");
            throw failed;
        } finally {
            if (!future.isDone()) future.cancel(true);
        }
    }
}
