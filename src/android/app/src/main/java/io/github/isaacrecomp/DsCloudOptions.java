package io.github.isaacrecomp;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.widget.CheckBox;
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
    boolean canPull(String id,int edition){
        if(id==null || !id.equals(automatic()) || edition<0 || edition>=DsProgress.TAGS.length)return false;
        String target=prefs.getString("pull-scope",uploadScope());
        if(target==null)return true; // legacy explicitly enabled downloads
        try{return target.equals(DsCloudPull.scope(id,DsStorage.resolveRootDir(owner,false),edition));}
        catch(java.io.IOException | DsStorage.Unavailable unavailable){return false;}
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
                    if(!view.active() || !clearSession().putString("account",verified)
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
    // Remove credentials and consent without erasing offline work. Checkpoints
    // contain scope hashes, never tokens. Preserve even an unreadable checkpoint.
    private SharedPreferences.Editor clearSession(){
        SharedPreferences.Editor edit=prefs.edit();
        for(String key:prefs.getAll().keySet())if(!key.startsWith("held-"))edit.remove(key);
        for(int i=0;i<DsProgress.TAGS.length;i++){
            String previous=prefs.getString("awards-"+i,null);
            if(previous==null)continue;
            hold(edit,capture(i,previous));
        }
        return edit;
    }
    private String capture(int edition,String previous){
        try {
            DsAchievementSync sync=new DsAchievementSync(DsStorage.resolveRootDir(owner,false),edition,account());
            return sync.capture(previous).checkpoint;
        }catch(Exception unavailable){return previous;}
    }
    private void hold(SharedPreferences.Editor edit,String checkpoint){
        if(checkpoint!=null && checkpoint.indexOf('|')==64)
            edit.putString("held-"+checkpoint.substring(0,64),checkpoint);
    }
    String held(String scope){return prefs.getString("held-"+scope,null);}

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
            String active=prefs.getString(key,null);
            if(previous!=null && !previous.equals(active))return false;
            SharedPreferences.Editor edit=prefs.edit();
            if(previous==null && active!=null && (next==null || active.startsWith(next.substring(0,65))))return false;
            if(active!=null && (next==null || previous==null))hold(edit,capture(edition,active));
            if(next!=null)edit.remove("held-"+next.substring(0,64));
            // SharedPreferences mutates its in-memory map even on a disk failure.
            // Never let a failed capture become permission on the next retry.
            String heldKey=next==null?null:"held-"+next.substring(0,64);
            String priorHeld=heldKey==null?null:prefs.getString(heldKey,null);
            if(edit.putString(key,next).commit())return true;
            if(next!=null)prefs.edit().putString(key,active).putString(heldKey,priorHeld).commit();
            return false;
        }
    }
    String awardStatus(int edition){return prefs.getString("award-status-"+edition,"");}
    void awardStatus(int edition,String message){
        prefs.edit().putString("award-status-"+edition,message).apply();
    }
    String uploadScope(){return automatic()==null?null:prefs.getString("upload",null);}
    long clientId(){return prefs.getLong("client",0);}
    DsSteamSession.Account renew(String expected,DsSteamSession.View view){
        final long start;
        synchronized(LOCK){start=revision;}
        return new DsSteamSession.Account(){
            public String expectedId(){return null;}
            public String requiredId(){return expected;}
            public DsSteamLogin load()throws Exception{throw new java.io.IOException();}
            public void remember(String verified,DsSteamLogin login)throws Exception{
                synchronized(LOCK){
                    if(start!=revision || !view.active() || !verified.equals(expected) || !verified.equals(account()))
                        throw new java.io.IOException();
                    vault.session(verified).remember(verified,login);
                    revision++;
                }
            }
        };
    }
    boolean newInstall(){
        if(account()!=null || DsStorage.hasChoice(owner) || !prefs.getAll().isEmpty())return false;
        try{
            android.content.pm.PackageInfo info=owner.getPackageManager().getPackageInfo(owner.getPackageName(),0);
            return info.firstInstallTime==info.lastUpdateTime;
        }catch(android.content.pm.PackageManager.NameNotFoundException unavailable){return false;}
    }

    DsSteamSession.Enrollment enrollment(DsSteamSession.View view,SetupChoice prompt){
        final long start;
        synchronized(LOCK){start=revision;}
        return new DsSteamSession.Enrollment(){
            public DsSyncConsent choose(String verified,DsEdition edition)throws Exception{
                return prompt.ask(verified,edition);
            }
            public boolean install(String verified,DsSteamLogin login,DsEdition edition,DsSyncConsent choice)throws Exception{
                java.io.File root=DsStorage.resolveRootDir(owner,true);
                String tag=DsSetupActivity.editionTag(DsStorage.steamFile(owner).getAbsolutePath());
                int selected=java.util.Arrays.asList(DsProgress.TAGS).indexOf(tag);
                if(!edition.tag.equals(tag) || selected<0 || !root.equals(DsStorage.steamRoot(owner)))return false;
                synchronized(LOCK){
                    if(start!=revision || !view.active() || account()!=null)return false;
                    return confirmSetup(verified,root,selected,choice,login,view);
                }
            }
        };
    }
    interface SetupChoice {DsSyncConsent ask(String verified,DsEdition edition)throws Exception;}

    // Only the new-install setup confirmation may call this, after the
    // download has identified the actual edition and account. Existing
    // settings and edition switches continue through their own controls.
    private boolean confirmSetup(String verified,java.io.File root,int edition,DsSyncConsent choice,
            DsSteamLogin login,DsSteamSession.View view)throws Exception {
        synchronized(LOCK){
            if(choice==null || !choice.confirmed || verified==null || account()!=null || login==null ||
                    !root.equals(DsStorage.steamRoot(owner)) || !root.equals(DsStorage.resolveRootDir(owner,false)) ||
                    prefs.contains("configured") || prefs.contains("upload") || prefs.contains("client"))return false;
            for(int i=0;i<DsProgress.TAGS.length;i++)if(prefs.contains("awards-"+i))return false;
            String scope=DsCloudPull.scope(verified,root,edition);
            SharedPreferences.Editor edit=prefs.edit().putBoolean("configured",true)
                    .putBoolean("auto",choice.saves);
            if(choice.saves){
                long client=new java.security.SecureRandom().nextLong() & Long.MAX_VALUE;
                if(client==0)return false;
                edit.putLong("client",client).putString("upload",scope).putString("pull-scope",scope);
            }
            if(choice.awards){
                String checkpoint=new DsAchievementSync(root,edition,verified).baseline(held(scope));
                edit.putString("awards-"+edition,checkpoint).remove("held-"+scope);
            }
            if(!view.active())return false;
            vault.session(null).remember(verified,login);
            revision++;
            if(!view.active() || !edit.putString("account",verified).commit()){
                prefs.edit().remove("account").remove("upload").remove("awards-"+edition).putBoolean("auto",false).commit();
                vault.clear();
                return false;
            }
            return true;
        }
    }
    boolean allowUploads(String scope){
        if(account()==null)return false;
        long client=clientId();
        if(client==0)client=new java.security.SecureRandom().nextLong() & Long.MAX_VALUE;
        SharedPreferences.Editor edit=prefs.edit().putString("upload",scope).putLong("client",client);
        if(scope!=null)edit.putString("pull-scope",scope).putBoolean("auto",true);
        return client!=0 && saveSettings(edit);
    }
    boolean setAuto(boolean on,String scope){
        SharedPreferences.Editor edit=prefs.edit().putBoolean("auto",on);
        if(!on)edit.remove("upload").remove("pull-scope");
        else if(scope!=null){
            edit.putString("pull-scope",scope);
            if(!scope.equals(uploadScope()))edit.remove("upload");
        }
        return account()!=null && saveSettings(edit);
    }
    private boolean saveSettings(SharedPreferences.Editor edit){
        if(edit.commit())return true;
        // Even an unsuccessful commit can expose an enabled toggle in memory.
        prefs.edit().putBoolean("auto",false).remove("upload").remove("pull-scope").commit();
        return false;
    }
    boolean signOut(){
        synchronized(LOCK){
            revision++;
            boolean cleared=clearSession().commit();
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
}
