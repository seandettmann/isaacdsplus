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
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private volatile int revision;
    private final Messenger endpoint=new Messenger(new Handler(Looper.getMainLooper(),m->{
        int request=m.what==STATUS?revision:++revision;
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
    private void run(Messenger client,int command,Bundle args,int request,int token){
        if(request!=revision)return;
        DsCloudOptions options=new DsCloudOptions(this);
        DsCloudReport report=new DsCloudReport();
        Bundle out=new Bundle();
        int kind=STATUS;
        try{
            if(command==SIGN_OUT && !options.signOut())throw new java.io.IOException();
            if(command==AUTO && !options.setAuto(args.getBoolean("auto")))throw new java.io.IOException();
            int selected=args.getInt("edition",-1);
            if(options.account()!=null && selected>=0 && selected<DsProgress.TAGS.length){
                String scope=DsCloudPull.scope(options.account(),DsStorage.resolveRootDir(this,false),selected);
                out.putString("scope",scope);
                if(command==ENABLE && (!scope.equals(args.getString("scope")) || !options.allowUploads(scope)))
                    throw new java.io.IOException();
                if(command==ENABLE)kind=ENABLE;
                if(command==DISABLE && !options.allowUploads(null))throw new java.io.IOException();
                out.putBoolean("twoWay",scope.equals(options.uploadScope()));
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
                    public boolean active(){return revision==request;}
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
                    DsCloudSync sync=session.syncCloud(root,edition,scope,args.getString("baseline"),options.clientId());
                    session.checkActive();
                    if(sync.action==DsCloudSync.Action.REVIEW){
                        options.checked("Saves differ. Check Steam in Save Management. Nothing uploaded.");
                    }else{
                        out.putString("verified",sync.fingerprint);
                        options.checked(sync.action==DsCloudSync.Action.SAME?"Progress matches Steam.":"Upload verified.");
                    }
                    kind=SYNCED;
                }else{
                    byte[] serial=session.readCloud();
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
            out.putString("error",command==SYNC?options.summary():command==CHECK?report.describe(false):"Could not update Steam settings.");
        }
        if(request!=revision)return;
        out.putString("last",options.lastCheck());
        out.putString("summary",options.summary());
        out.putBoolean("signed",options.account()!=null);
        out.putBoolean("auto",options.automatic()!=null);
        reply(client,kind,token,out);
    }
}
