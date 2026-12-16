package io.github.isaacrecomp;

import android.app.Activity;
import android.content.Intent;
import android.os.Binder;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.RemoteException;

/** Lives in :restart. SDL flushes the save then calls _exit, bypassing onDestroy. */
public final class DsSaveHandoff extends Activity {
    private static final Binder LIFE=new Binder();
    private final Handler main=new Handler(android.os.Looper.getMainLooper());
    private final IBinder.DeathRecipient death=()->main.post(this::open);
    private IBinder game;
    private boolean resumed, launched;

    static void begin(IsaacActivity activity,int edition){
        Bundle args=new Bundle();
        args.putBinder("game",LIFE);
        args.putInt("edition",edition);
        activity.startActivity(new Intent(activity,DsSaveHandoff.class).putExtras(args));
        activity.finish();
    }

    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        Bundle args=getIntent().getExtras();
        game=args==null?null:args.getBinder("game");
        if(game==null || game==LIFE){finish();return;}
        try{game.linkToDeath(death,0);}
        catch(RemoteException alreadyExited){open();}
    }
    @Override protected void onResume(){super.onResume();resumed=true;open();}
    @Override protected void onPause(){resumed=false;super.onPause();}
    private void open(){
        if(!resumed || launched || isFinishing() || game==null || game.isBinderAlive())return;
        launched=true;
        startActivity(new Intent(this,DsSaveActivity.class)
                .putExtra("edition",getIntent().getIntExtra("edition",2))
                .putExtra("returnToGame",true));
        finish();
    }
    @Override protected void onDestroy(){
        if(game!=null && game!=LIFE && game.isBinderAlive())game.unlinkToDeath(death,0);
        super.onDestroy();
    }
}
