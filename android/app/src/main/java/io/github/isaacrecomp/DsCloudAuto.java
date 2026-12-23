package io.github.isaacrecomp;

import android.content.*;
import android.os.*;
import static io.github.isaacrecomp.DsCloudService.*;

/** Game process owns save baselines and caches scheduling hints. The setup service independently checks consent and identity. */
final class DsCloudAuto implements ServiceConnection {
    private static DsCloudAuto running;
    private final Context app;
    private final String scope,awards;
    private final int edition;
    private final Handler ui=new Handler(Looper.getMainLooper());
    private boolean bound;

    static SharedPreferences prefs(Context context){
        return context.getSharedPreferences("steam-pull-baselines",Context.MODE_PRIVATE);
    }
    static void record(Context context,String scope,Bundle result){
        String verified=result.getString("verified");
        if(scope!=null && scope.equals(result.getString("scope")) && verified!=null)
            prefs(context).edit().putString(scope,verified).remove("keep-"+scope).apply();
    }
    static void start(Context context,int edition){
        if(edition<0 || running!=null)return;
        String scope=prefs(context).getString("upload-"+edition,null);
        String awards=prefs(context).getString("awards-"+edition,null);
        if(scope!=null || awards!=null)new DsCloudAuto(context.getApplicationContext(),edition,scope,awards);
    }
    private DsCloudAuto(Context context,int selected,String target,String awardScope){
        app=context;edition=selected;scope=target;awards=awardScope;
        try{
            bound=app.bindService(new Intent(app,DsCloudService.class),this,Context.BIND_AUTO_CREATE);
            if(bound){
                running=this;
                ui.postDelayed(this::finish,90000);
            }
        }catch(RuntimeException ignored){finish();}
    }
    private void finish(){
        if(!bound)return;
        bound=false;
        running=null;
        ui.removeCallbacksAndMessages(null);
        app.unbindService(this);
    }
    public void onServiceDisconnected(ComponentName name){finish();}
    public void onServiceConnected(ComponentName name,IBinder binder){
        if(!bound)return;
        send(binder,scope==null ? AWARD_CHECK : SYNC);
    }
    private void send(IBinder binder,int command){
        boolean cloud=command==SYNC;
        String target=cloud?scope:awards;
        String key=(cloud?"upload-":"awards-")+edition;
        Message request=Message.obtain(null,command);
        request.replyTo=new Messenger(new Handler(Looper.getMainLooper(),result->{
            if(!bound)return true;
            if(cloud && result.what==SYNCED)record(app,scope,result.getData());
            if(result.what==STATUS && target.equals(prefs(app).getString(key,null)))
                prefs(app).edit().remove(key).apply();
            if(cloud && awards!=null){
                ui.removeCallbacksAndMessages(null);
                ui.postDelayed(this::finish,90000);
                send(binder,AWARD_CHECK);
            }else finish();
            return true;
        }));
        Bundle data=request.getData();
        data.putBoolean("background",true);
        data.putInt("edition",edition);
        data.putString("scope",target);
        if(cloud)data.putString("baseline",prefs(app).getString(scope,null));
        try{new Messenger(binder).send(request);}
        catch(RemoteException unavailable){finish();}
    }
}
