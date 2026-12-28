package io.github.isaacrecomp;

import android.content.*;
import android.os.*;
import static io.github.isaacrecomp.DsCloudService.*;

/** Game process owns save baselines and caches scheduling hints. The setup service independently checks consent and identity. */
final class DsCloudAuto implements ServiceConnection {
    private static DsCloudAuto running;
    private static final Handler retry=new Handler(Looper.getMainLooper());
    private static int failures;
    private boolean failed;
    private final Context app;
    private String scope,awards;
    private final int edition;
    private final Handler ui=new Handler(Looper.getMainLooper());
    private boolean bound;

    static SharedPreferences prefs(Context context){
        return context.getSharedPreferences("steam-pull-baselines",Context.MODE_PRIVATE);
    }
    // An account that returns after another account used this edition must
    // re-establish equality. Never reuse its old baseline for the other save.
    static String baseline(Context context,int edition,String scope){
        SharedPreferences values=prefs(context);
        return scope.equals(values.getString("owner-"+edition,scope)) ? values.getString(scope,null) : null;
    }
    static void record(Context context,int edition,String scope,Bundle result){
        String verified=result.getString("verified");
        if(scope!=null && scope.equals(result.getString("scope")) && verified!=null)
            prefs(context).edit().putString("owner-"+edition,scope).putString(scope,verified).remove("keep-"+scope).apply();
    }
    static void start(Context context,int edition){
        failures=0;
        attempt(context,edition);
    }
    private static void attempt(Context context,int edition){
        if(edition<0 || running!=null)return;
        retry.removeCallbacksAndMessages(null);
        String scope=prefs(context).getString("upload-"+edition,null);
        String awards=prefs(context).getString("awards-"+edition,null);
        if(scope!=null || awards!=null || DsStorage.steamFile(context).isFile())
            new DsCloudAuto(context.getApplicationContext(),edition);
    }
    private DsCloudAuto(Context context,int selected){
        app=context;edition=selected;
        try{
            bound=app.bindService(new Intent(app,DsCloudService.class),this,Context.BIND_AUTO_CREATE);
            if(bound){
                running=this;
                ui.postDelayed(this::timeout,90000);
            }
        }catch(RuntimeException ignored){finish();}
    }
    private void timeout(){failed=true;finish();}
    private void finish(){
        if(!bound)return;
        bound=false;
        running=null;
        ui.removeCallbacksAndMessages(null);
        app.unbindService(this);
        if(!failed)failures=0;
        else if(failures<3){
            // Retry only this edition and only while the original scheduling
            // hints survive. The service rechecks account and consent on every call.
            retry.postDelayed(()->{
                SharedPreferences p=prefs(app);
                if(java.util.Objects.equals(scope,p.getString("upload-"+edition,null)) &&
                        java.util.Objects.equals(awards,p.getString("awards-"+edition,null)))
                    attempt(app,edition);
            },30000L << failures++);
        }
    }
    public void onServiceDisconnected(ComponentName name){timeout();}
    public void onServiceConnected(ComponentName name,IBinder binder){
        if(!bound)return;
        // Setup and the game live in different processes. Recover consent
        // from the service even when Android killed us before caching hints.
        Message status=Message.obtain(null,STATUS);
        status.getData().putInt("edition",edition);
        status.replyTo=new Messenger(new Handler(Looper.getMainLooper(),result->{
            if(!bound)return true;
            if(result.what!=STATUS){timeout();return true;}
            Bundle data=result.getData();
            String key=data.getString("scope");
            scope=data.getBoolean("twoWay")?key:null;
            awards=data.getBoolean("awards")?key:null;
            prefs(app).edit().putString("upload-"+edition,scope).putString("awards-"+edition,awards).apply();
            if(scope==null && awards==null)finish();
            else send(binder,scope==null ? AWARD_CHECK : SYNC);
            return true;
        }));
        try{new Messenger(binder).send(status);}
        catch(RemoteException unavailable){timeout();}
    }
    private void send(IBinder binder,int command){
        boolean cloud=command==SYNC;
        String target=cloud?scope:awards;
        String key=(cloud?"upload-":"awards-")+edition;
        Message request=Message.obtain(null,command);
        request.replyTo=new Messenger(new Handler(Looper.getMainLooper(),result->{
            if(!bound)return true;
            if(result.what==ERROR)failed=true;
            if(cloud && result.what==SYNCED)record(app,edition,scope,result.getData());
            if(result.what==STATUS && target.equals(prefs(app).getString(key,null)))
                prefs(app).edit().remove(key).apply();
            if(cloud && awards!=null){
                ui.removeCallbacksAndMessages(null);
                ui.postDelayed(this::timeout,90000);
                send(binder,AWARD_CHECK);
            }else finish();
            return true;
        }));
        Bundle data=request.getData();
        data.putBoolean("background",true);
        data.putInt("edition",edition);
        data.putString("scope",target);
        if(cloud)data.putString("baseline",baseline(app,edition,scope));
        try{new Messenger(binder).send(request);}
        catch(RemoteException unavailable){timeout();}
    }
}
