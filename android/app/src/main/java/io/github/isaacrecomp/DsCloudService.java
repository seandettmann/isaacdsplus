package io.github.isaacrecomp;

import android.app.Service;
import android.content.Intent;
import android.os.*;
import java.io.File;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Private bound endpoint in :setup. Only the setup process opens the credential vault. */
public final class DsCloudService extends Service {
    static final int STATUS=1, CHECK=2, AUTO=3, SIGN_OUT=4, CANCEL=5, QR=6, RESULT=7, ERROR=8;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private volatile int revision;
    private final Messenger endpoint=new Messenger(new Handler(Looper.getMainLooper(),m->{
        int request=++revision;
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
            if(command==CHECK){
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
        }catch(Exception | LinkageError error){
            if(request!=revision)return;
            kind=ERROR;
            if(command==CHECK)options.checked(report.describe(false));
            out.clear();
            out.putString("error",command==CHECK?report.describe(false):"Could not update Steam settings.");
        }
        if(request!=revision)return;
        out.putString("last",options.lastCheck());
        out.putString("summary",options.summary());
        out.putBoolean("signed",options.account()!=null);
        out.putBoolean("auto",options.automatic()!=null);
        reply(client,kind,token,out);
    }
}
