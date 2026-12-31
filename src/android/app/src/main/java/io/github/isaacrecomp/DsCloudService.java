package io.github.isaacrecomp;

import android.app.Service;
import android.content.Intent;
import android.os.*;
import java.io.File;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Private bound endpoint in :setup. Only the setup process opens the credential vault. */
public final class DsCloudService extends Service {
    static final int STATUS=1, CHECK=2, AUTO=3, SIGN_OUT=4, CANCEL=5, QR=6, RESULT=7, ERROR=8, ENABLE=9, DISABLE=10, SYNC=11, SYNCED=12;
    static final int AWARD_ON=13, AWARD_OFF=14, AWARD_CHECK=15;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private volatile int revision;
    private final Messenger endpoint=new Messenger(new Handler(Looper.getMainLooper(),m->{
        int request=m.what==STATUS || m.getData().getBoolean("background") ? revision : ++revision;
        if(m.what!=CANCEL && m.replyTo!=null){
            Messenger target=m.replyTo;
            int command=m.what, token=m.arg1;
            Bundle args=m.getData();
            worker.execute(()->run(target,command,args,request,token));
        }
        return true;
    }));
    @Override public IBinder onBind(Intent intent){return endpoint.getBinder();}
    @Override public boolean onUnbind(Intent intent){revision++;return false;}
    @Override public void onDestroy(){revision++;worker.shutdownNow();super.onDestroy();}

    private void reply(Messenger client,int kind,int token,Bundle data){
        Message response=Message.obtain(null,kind,token,0);
        response.setData(data);
        try{client.send(response);}catch(RemoteException ignored){}
    }
    private void syncAwards(DsCloudOptions options,String id,File root,int edition,
            String scope,String checkpoint,int request) throws Exception {
        DsAchievementSync sync=new DsAchievementSync(root,edition,id);
        if(!root.equals(DsStorage.steamRoot(this)) || !scope.equals(sync.scope) || checkpoint==null)throw new java.io.IOException();
        DsAchievementQueue queue=sync.capture(checkpoint);
        if(!checkpoint.equals(queue.checkpoint) &&
                !options.updateAwards(edition,id,checkpoint,queue.checkpoint))throw new java.io.IOException();
        final String durable=queue.checkpoint;
        if(queue.pending.isEmpty()){
            options.awardStatus(edition,"No new local achievements.");
            return;
        }
        DsSetupActivity.prepareSteamCrypto();
        okhttp3.OkHttp.INSTANCE.initialize(getApplicationContext());
        DsSteamSession session=new DsSteamSession(new DsSteamSession.View(){
            public boolean active(){
                return revision==request && id.equals(options.account()) &&
                        root.equals(DsStorage.resolveRootDir(DsCloudService.this,false)) &&
                        durable.equals(options.awards(edition,scope));
            }
            public void status(String text,int percent){}
            public void challenge(String url){throw new IllegalStateException();}
        });
        session.account=options.session(id,false,session.view);
        DsAchievementSync.Result result=session.syncAchievements(root,edition,durable,null,id);
        session.checkActive();
        if(!options.updateAwards(edition,id,durable,result.checkpoint))throw new java.io.IOException();
        options.awardStatus(edition,result.pending==0 ? "Steam confirmed all queued achievements." :
                result.pending+" pending. Will check Steam again.");
    }

    private void run(Messenger client,int command,Bundle args,int request,int token){
        if(request!=revision)return;
        DsCloudOptions options=new DsCloudOptions(this);
        DsCloudReport report=new DsCloudReport();
        Bundle out=new Bundle();
        int kind=STATUS;
        int selected=args.getInt("edition",-1);
        boolean awards=command==AWARD_ON || command==AWARD_OFF || command==AWARD_CHECK;
        try{
            if(command==SIGN_OUT && !options.signOut())throw new java.io.IOException();

            String account=options.account();
            if(account!=null && selected>=0 && selected<DsProgress.TAGS.length){
                File location=DsStorage.resolveRootDir(this,false);
                String scope=DsCloudPull.scope(account,location,selected);
                out.putString("scope",scope);
                out.putString("accountLabel","Steam ID …"+account.substring(13));
                out.putBoolean("privateAwards",location.equals(DsStorage.steamRoot(this)));
                if((command==AUTO || command==DISABLE) && !scope.equals(args.getString("scope")))
                    throw new java.io.IOException();
                if(command==AUTO){
                    if(!options.setAuto(args.getBoolean("auto"),scope))throw new java.io.IOException();
                    kind=AUTO;
                }
                if(command==ENABLE && (!scope.equals(args.getString("scope")) || !options.allowUploads(scope)))
                    throw new java.io.IOException();
                if(command==ENABLE)kind=ENABLE;
                if(command==DISABLE){
                    if(!scope.equals(options.uploadScope()) || !options.allowUploads(null))throw new java.io.IOException();
                    kind=DISABLE;
                }
                out.putBoolean("twoWay",scope.equals(options.uploadScope()));
                String checkpoint=options.awards(selected,scope);
                if(awards){
                    if(!scope.equals(args.getString("scope")) || (command==AWARD_CHECK && checkpoint==null)){
                        if(args.getBoolean("background")){reply(client,STATUS,token,out);return;}
                        throw new java.io.IOException();
                    }
                    if(command==AWARD_CHECK){
                        syncAwards(options,account,location,selected,scope,checkpoint,request);
                    }else{
                        if(command==AWARD_ON && (checkpoint!=null || !location.equals(DsStorage.steamRoot(this))))throw new java.io.IOException();
                        if(command==AWARD_OFF && checkpoint==null)throw new java.io.IOException();
                        String next=command==AWARD_ON ? new DsAchievementSync(location,selected,account)
                                .baseline(options.held(scope)) : null;
                        if(request!=revision || !options.updateAwards(selected,account,checkpoint,next))
                            throw new java.io.IOException();
                        options.awardStatus(selected,next==null ? "" : "Watching for new unlocks.");
                    }
                    kind=command;
                }
            }else if(awards){
                if(args.getBoolean("background")){reply(client,STATUS,token,out);return;}
                throw new java.io.IOException();
            }
            if(command==SYNC && args.getBoolean("background") && !out.getBoolean("twoWay")){
                reply(client,STATUS,token,out);
                return;
            }
            if(command==SYNC && (!out.getBoolean("twoWay") ||
                    !out.getString("scope").equals(args.getString("scope"))))throw new java.io.IOException();
            if(command==CHECK || command==SYNC){
                int edition=args.getInt("edition",-1);
                File root=DsStorage.resolveRootDir(this,false);
                DsSetupActivity.prepareSteamCrypto();
                okhttp3.OkHttp.INSTANCE.initialize(getApplicationContext());
                DsSteamSession session=new DsSteamSession(new DsSteamSession.View(){
                    public boolean active(){
                        return revision==request && (command!=SYNC ||
                                (out.getString("scope").equals(options.uploadScope()) &&
                                root.equals(DsStorage.resolveRootDir(DsCloudService.this,false))));
                    }
                    public void status(String text,int percent){}
                    public void challenge(String url){
                        if(!active())return;
                        Bundle qr=new Bundle();
                        qr.putString("qr",url);
                        reply(client,QR,token,qr);
                    }
                });
                session.report=report;
                String id=options.account();
                if(id!=null || args.getBoolean("remember"))
                    session.account=options.session(id,options.automatic()!=null,session.view);
                if(command==SYNC){
                    String scope=out.getString("scope");
                    DsCloudSync sync=session.syncCloud(root,edition,scope,args.getString("baseline"),options.clientId(),
                            args.getBoolean("syncNow") && !args.getBoolean("background"));
                    session.checkActive();
                    if(sync.action==DsCloudSync.Action.HELD){
                        options.checked("Local progress waiting. Close Isaac on PC and choose Sync now.");
                    }else if(sync.action==DsCloudSync.Action.REVIEW){
                        options.checked("Saves differ. Check Steam in Save Management. Nothing uploaded.");
                    }else{
                        out.putString("verified",sync.fingerprint);
                        options.checked(sync.action==DsCloudSync.Action.SAME?"Progress matches Steam.":"Upload verified.");
                    }
                    kind=SYNCED;
                }else{
                    byte[] serial;
                    try{serial=session.readCloud();}
                    finally{
                        // Remembering can succeed even when Cloud is empty or offline.
                        // Refresh the menu identity before returning either outcome.
                        String remembered=options.account();
                        if(remembered!=null && remembered.equals(session.verifiedId)){
                            out.putString("scope",DsCloudPull.scope(remembered,root,edition));
                            out.putString("accountLabel","Steam ID …"+remembered.substring(13));
                            out.putBoolean("privateAwards",root.equals(DsStorage.steamRoot(this)));
                        }
                    }
                    session.checkActive();
                    if(serial==null)throw new java.io.IOException();
                    report.step=DsCloudReport.Step.EDITION;
                    DsCloudSave.verifiedImport(serial,edition);
                    report.step=DsCloudReport.Step.STORAGE;
                    out.putString("storage",DsCloudPull.storageKey(root,edition));
                    out.putString("scope",DsCloudPull.scope(session.verifiedId,root,edition));
                    out.putByteArray("serial",serial);
                    report.step=DsCloudReport.Step.VERIFIED;
                    options.checked(report.describe(false)+(session.rememberFailed?" • Could not remember login":""));
                    kind=RESULT;
                }
            }
        }catch(Exception | LinkageError error){
            if(request!=revision)return;
            kind=ERROR;
            if(command==CHECK)options.checked(report.describe(false));
            if(command==SYNC)options.checked("Sync unverified. "+report.describe(false));
            out.remove("serial");
            if(command==AWARD_CHECK)options.awardStatus(selected,"Unconfirmed. Will retry at title or pause.");
            out.putString("error",awards?"Achievement sync could not be confirmed. Check settings.":command==SYNC?options.summary():command==CHECK?report.describe(false):"Could not update Steam settings.");
        }
        if(request!=revision)return;
        out.putBoolean("awards",options.awards(selected,out.getString("scope"))!=null);
        out.putString("awardStatus",options.awardStatus(selected));
        out.putString("last",options.lastCheck());
        out.putString("summary",options.summary());
        out.putBoolean("signed",options.account()!=null);
        out.putBoolean("auto",options.canPull(options.account(),selected));
        reply(client,kind,token,out);
    }
}
