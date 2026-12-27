package io.github.isaacrecomp;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.Toast;
import java.util.Date;

/** Only used in :setup. Credentials live exclusively in the Keystore-backed vault. */
final class DsCloudOptions {
    interface Start { void run(String account, boolean remember, boolean pull); }
    private final android.content.Context owner;
    private final SharedPreferences prefs;
    private final DsSteamTokenVault vault;
    private static final Object LOCK=new Object();
    private static long revision;

    DsCloudOptions(android.content.Context activity){
        owner=activity;
        prefs=owner.getSharedPreferences("steam-pull",Activity.MODE_PRIVATE);
        vault=new DsSteamTokenVault(owner);
    }
    String automatic(){
        return prefs.getBoolean("auto",false)?prefs.getString("account",null):null;
    }
    void checked(String summary){
        prefs.edit().putLong("checked",System.currentTimeMillis()).putString("summary",summary).apply();
    }
    DsSteamSession.Account session(String id,boolean automatic,DsSteamSession.View view){
        DsSteamSession.Account delegate=vault.session(id);
        final long start;
        synchronized(LOCK){start=revision;}
        return new DsSteamSession.Account(){
            public String expectedId(){return id;}
            public DsSteamLogin load() throws Exception {
                synchronized(LOCK){
                    if(start!=revision || !id.equals(prefs.getString("account",null)))throw new java.io.IOException();
                    return delegate.load();
                }
            }
            public void remember(String verified,DsSteamLogin login)throws Exception {
                synchronized(LOCK){
                    if(start!=revision || !view.active())throw new java.io.IOException();
                    delegate.remember(verified,login);
                    if(!view.active() || !prefs.edit().clear().putString("account",verified)
                            .putBoolean("auto",automatic).commit()){
                        vault.clear();
                        throw new java.io.IOException();
                    }
                    revision++;
                }
            }
        };
    }
    String account(){return prefs.getString("account",null);}
    String lastCheck(){
        long time=prefs.getLong("checked",0);
        return time==0?"No checks yet":"Checked "+java.text.DateFormat.getTimeInstance(
                java.text.DateFormat.SHORT).format(new Date(time));
    }
    String summary(){
        long time=prefs.getLong("checked",0);
        return time==0?"No checks yet":java.text.DateFormat.getDateTimeInstance().format(new Date(time))+
                "\n"+prefs.getString("summary","No details available");
    }
    // Separate consent per edition, cleared with the remembered account.
    String awards(int edition,String scope){
        String checkpoint=prefs.getString("awards-"+edition,null);
        return scope!=null && account()!=null && checkpoint!=null && checkpoint.startsWith(scope+"|")
                ? checkpoint : null;
    }
    boolean updateAwards(int edition,String expected,String previous,String next){
        synchronized(LOCK){
            if(expected==null || !expected.equals(account()))return false;
            String key="awards-"+edition;
            if(previous!=null && !previous.equals(prefs.getString(key,null)))return false;
            return prefs.edit().putString(key,next).commit();
        }
    }
    String awardStatus(int edition){return prefs.getString("award-status-"+edition,"");}
    void awardStatus(int edition,String message){
        prefs.edit().putString("award-status-"+edition,message).apply();
    }
    String uploadScope(){return automatic()==null?null:prefs.getString("upload",null);}
    long clientId(){return prefs.getLong("client",0);}
    boolean allowUploads(String scope){
        if(automatic()==null)return false;
        long client=clientId();
        if(client==0)client=new java.security.SecureRandom().nextLong() & Long.MAX_VALUE;
        return client!=0 && prefs.edit().putString("upload",scope).putLong("client",client).commit();
    }
    boolean setAuto(boolean on){
        SharedPreferences.Editor edit=prefs.edit().putBoolean("auto",on);
        if(!on)edit.remove("upload");
        return account()!=null && edit.commit();
    }
    boolean signOut(){
        synchronized(LOCK){
            revision++;
            boolean cleared=prefs.edit().clear().commit();
            try{vault.clear();}catch(Exception error){cleared=false;}
            return cleared;
        }
    }
    AlertDialog editionDialog(Start start,Runnable cancel){
        String id=account();
        CheckBox remember=new CheckBox(owner);
        remember.setText("Remember me on this device");
        AlertDialog.Builder dialog=DsType.dialog(owner).setTitle("Switch Edition")
                .setMessage("Choose an edition from Steam. It replaces the current download only after verification. Saves stay separate.")
                .setPositiveButton(id==null?"Sign in with Steam Guard":"Continue",
                        (d,w)->start.run(id,id!=null || remember.isChecked(),false))
                .setNegativeButton("Cancel",(d,w)->cancel.run()).setOnCancelListener(d->cancel.run());
        if(id==null)dialog.setView(remember);
        else dialog.setNeutralButton("Sign out",(d,w)->{
            if(!signOut())Toast.makeText(owner,"Could not verify session removal.",Toast.LENGTH_LONG).show();
            cancel.run();
        });
        return dialog.create();
    }
    AlertDialog dialog(boolean manual,Start start,Runnable cancel){
        String id=prefs.getString("account",null);
        LinearLayout options=new LinearLayout(owner);
        options.setOrientation(LinearLayout.VERTICAL);
        CheckBox remember=new CheckBox(owner), pull=new CheckBox(owner);
        remember.setText("Remember me on this device");
        pull.setText("Download Steam progress automatically");
        if(id==null)options.addView(remember);
        pull.setChecked(automatic()!=null);
        options.addView(pull);
        if(id==null){
            pull.setOnCheckedChangeListener((b,on)->{if(on)remember.setChecked(true);});
            remember.setOnCheckedChangeListener((b,on)->{if(!on)pull.setChecked(false);});
        }
        long time=prefs.getLong("checked",0);
        String last=time==0?"":("Last check • "+java.text.DateFormat.getDateTimeInstance().format(new Date(time))+
                "\n"+prefs.getString("summary","No details available")+"\n");
        AlertDialog.Builder dialog=DsType.dialog(owner).setTitle("Steam Cloud")
                .setMessage(last+(uploadScope()==null?"Downloads only.":"Uploads enabled in Save Management.")+" Play offline anytime. Local changes get a review before replacement.")
                .setView(options).setOnCancelListener(d->cancel.run())
                .setNegativeButton(id==null?"Cancel":"Done",(d,w)->{
                    if(id!=null)setAuto(pull.isChecked());
                    cancel.run();
                })
                .setPositiveButton(id==null?"Sign in with Steam Guard":manual?"Check now":"Continue",(d,w)->{
                    if(id!=null)setAuto(pull.isChecked());
                    start.run(id,id!=null || remember.isChecked(),pull.isChecked());
                });
        if(id!=null)dialog.setNeutralButton("Sign out",(d,w)->{
            if(!signOut())Toast.makeText(owner,"Could not verify session removal.",Toast.LENGTH_LONG).show();
            cancel.run();
        });
        return dialog.create();
    }
}
