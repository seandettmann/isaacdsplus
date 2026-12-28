package io.github.isaacrecomp;

import android.app.Activity;
import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.os.*;
import android.provider.DocumentsContract;
import android.provider.OpenableColumns;
import java.io.*;
import java.util.concurrent.*;
import static io.github.isaacrecomp.DsCloudService.*;
import static io.github.isaacrecomp.DsSavePanel.Row;

/** One title visit. All work returns to the same panel or is discarded on dismissal. */
final class DsSaveMenu implements ServiceConnection {
    private final IsaacActivity owner;
    final DsSavePanel panel;
    private final int edition;
    private final Runnable exit;
    private final Handler ui=new Handler(Looper.getMainLooper());
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final Messenger replies=new Messenger(new Handler(Looper.getMainLooper(),this::received));
    private Messenger service;
    private boolean closed,bound,signed,auto,known,home,openingCloud;
    private String summary="No checks yet",last="No checks yet";
    private int token,waiting;
    private String scope;
    private boolean twoWay,awards,privateAwards;
    private String accountLabel="";
    private String awardStatus="";
    private static final int OPEN=1701,CREATE=1702;
    private int picker;
    private DsPortableSave export;
    private Runnable returnPage;

    DsSaveMenu(IsaacActivity activity,DsSavePanel view,int selected,Runnable close){
        owner=activity;panel=view;edition=selected;exit=close;
        main();
        try{
            bound=owner.bindService(new Intent(owner,DsCloudService.class),this,Context.BIND_AUTO_CREATE);
        }catch(RuntimeException unavailable){bound=false;}
    }
    void close(){
        closed=true;
        cancel();
        ui.removeCallbacksAndMessages(null);
        if(bound)owner.unbindService(this);
        worker.shutdownNow();
        export=null;
    }
    private void page(String title,String detail,Runnable back,Row... rows){
        home=false;
        panel.page(title,DsProgress.TITLES[edition],detail,null,back,rows);
    }
    private String status(){
        return known?(twoWay?"Two-way sync":auto?"Auto download":"Auto off")+"\n"+last:"Local saves";
    }
    private void main(){
        openingCloud=false;
        page("Saves",status(),exit,
                new Row("Steam Cloud",this::cloud),new Row("Import save",this::imports),
                new Row("Export save",()->formats(null)),new Row("Backups",this::backups),
                new Row("Character recovery",this::modFiles));
        home=true;
    }
    private void modFiles(){
        page("Character recovery","Close the game to manage character backups. Back reopens it.",this::main,
                new Row("Open recovery",()->{
                    Bundle args=new Bundle();
                    args.putInt("edition",edition);
                    args.putBoolean("modFiles",true);
                    try{DsSaveHandoff.begin(owner,args);}
                    catch(RuntimeException failed){notice("Could not open recovery.",this::main);}
                }));
    }
    private void notice(String message,Runnable back){
        page("Saves info",message,back,new Row("Back",back));
    }
    private void busy(){
        page("Working","Checking save...",null);
    }
    private File root(){return DsStorage.resolveRootDir(owner,false);}
    private void work(Callable<Runnable> job,String failure,Runnable back){
        busy();
        worker.execute(()->{
            Runnable done;
            try{done=job.call();}
            catch(Exception error){done=()->notice(failure,back);}
            Runnable show=done;
            ui.post(()->{if(!closed && !owner.isFinishing())show.run();});
        });
    }

    private void imports(){
        page("Import","Review before replacing. Check the edition for Flash files.",this::main,
                new Row("Choose file",()->pick(null,this::imports)),
                new Row("Steam Cloud",this::cloud),new Row("Backups",this::backups));
    }
    private void formats(DsSaveInventory.Entry backup){
        Runnable back=backup==null?this::main:this::backups;
        DsPortableSave.Format[] formats=DsPortableSave.Format.values();
        Row[] rows=new Row[formats.length];
        for(int i=0;i<rows.length;i++){
            DsPortableSave.Format format=formats[i];
            rows[i]=new Row(format.label,()->work(()->{
                File root=root();
                DsSaveInventory.Entry e=backup==null?DsSaveInventory.inspectOne(root,edition,0):backup;
                DsPortableSave file=new DsPortableSave(e,DsSaveInventory.snapshot(root,e),format);
                return ()->pick(file,back);
            },"Save unavailable, changed or incompatible. Try a recovery copy.",back));
        }
        page("Export","Keep the suggested name. Character backups are separate. No Steam upload.",back,rows);
    }
    private void backups(){
        work(()->{
            File root=root();
            java.util.List<Row> rows=new java.util.ArrayList<>();
            for(DsSaveInventory.Entry e:DsSaveInventory.inspect(root,edition)){
                if(e.slot==0 || e.status!=DsSaveInventory.Status.PARSEABLE)continue;
                String title="Backup "+e.slot;
                rows.add(new Row(title+" / "+e.namedFlags+" unlocks",()->
                        page(title,e.namedFlags+" unlocks\n"+new java.util.Date(e.modified),this::backups,
                        new Row("Review restore",()->readBackup(e)),new Row("Export",()->formats(e)))));
            }
            if(DsRestore.undo(root,edition).isFile())rows.add(new Row("Before import",()->readBackup(null)));
            return ()->page("Backups",rows.isEmpty()?"No readable backups yet.":"Select a backup to review.",
                    this::main,rows.toArray(new Row[0]));
        },"Could not read backups.",this::main);
    }
    private void readBackup(DsSaveInventory.Entry e){
        work(()->{
            File root=root();
            byte[] bytes=e==null?DsProgress.read(DsRestore.undo(root,edition),DsProgress.MAX_SAVE):
                    DsSaveInventory.snapshot(root,e);
            return review(root,bytes,null,this::backups,"Backup");
        },"Backup changed or unreadable.",this::backups);
    }
    private Runnable review(File root,byte[] bytes,String scope,Runnable back,String source)throws IOException{
        DsRestore plan=DsRestore.preview(root,edition,bytes);
        boolean same=plan.previous.sha256.equals(plan.fingerprint) ||
                (scope!=null && plan.previous.status==DsSaveInventory.Status.PARSEABLE &&
                 DsCloudSave.sameProgress(DsSaveInventory.snapshot(root,plan.previous),bytes,edition));
        return ()->{
            SharedPreferences prefs=owner.getSharedPreferences("steam-pull-baselines",Context.MODE_PRIVATE);
            if(same){
                if(scope!=null)prefs.edit().putString("owner-"+edition,scope).putString(scope,plan.fingerprint).remove("keep-"+scope).apply();
                notice("Already using this save.",back);
                return;
            }
            if(scope!=null){
                paper("Compare saves",plan.comparison(),back,
                        new Row("Keep local",()->{
                            prefs.edit().putString("keep-"+scope,plan.fingerprint).apply();
                            back.run();
                        }),new Row("Review replacement",()->confirmCopy(plan,scope,back)));
                return;
            }
            page("Review",source+"\nUnlocks gained "+plan.gained+" / lost "+plan.lost+
                    "\nReload replaces local progress and updates undo.",back,
                    new Row("Keep local",()->{
                        if(scope!=null)prefs.edit().putString("keep-"+scope,plan.fingerprint).apply();
                        back.run();
                    }),new Row("Replace and reload",()->replace(plan,scope)));
        };
    }
    private void replace(DsRestore plan,String scope){
        work(()->{
            Bundle args=new Bundle();
            args.putInt("edition",edition);
            args.putString("before",plan.previous.sha256);
            args.putString("after",plan.fingerprint);
            args.putString("location",plan.location());
            args.putString("scope",scope);
            File ticket=plan.prepare(owner.getCacheDir());
            args.putString("ticket",ticket.getName());
            return ()->{
                try{DsSaveHandoff.begin(owner,args);}
                catch(RuntimeException failed){ticket.delete();notice("Could not reload.",this::main);}
            };
        },"Save changed or storage unavailable. Review again.",this::main);
    }

    boolean picking(){return picker!=0;}
    private void pick(DsPortableSave file,Runnable back){
        picker=file==null?OPEN:CREATE;
        export=file;returnPage=back;
        Intent intent=new Intent(file==null?Intent.ACTION_OPEN_DOCUMENT:Intent.ACTION_CREATE_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE).setType(file==null?"*/*":"application/octet-stream")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        if(file!=null)intent.putExtra(Intent.EXTRA_TITLE,file.name).addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        busy();
        try{owner.startActivityForResult(intent,picker);}
        catch(RuntimeException unavailable){picker=0;export=null;notice("No document picker available.",back);}
    }
    boolean result(int code,int result,Intent data){
        if(picker==0 || code!=picker)return false;
        picker=0;
        DsPortableSave file=export;export=null;
        Runnable back=returnPage;
        if(result!=Activity.RESULT_OK || data==null || data.getData()==null){back.run();return true;}
        Uri uri=data.getData();
        work(()->{
            if(!"content".equals(uri.getScheme()) || !DocumentsContract.isDocumentUri(owner,uri))throw new IOException();
            ContentResolver resolver=owner.getContentResolver();
            String name;
            try(Cursor c=resolver.query(uri,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){
                if(c==null || !c.moveToFirst())throw new IOException();
                name=DsPortableSave.canonical(c.getString(0));
            }
            if(code==OPEN){
                if(name!=null && name.startsWith("ds-mod-"))return this::modFiles;
                try(InputStream in=resolver.openInputStream(uri)){
                    return review(root(),DsPortableSave.decode(name,DsRestore.document(in),edition),
                            null,back,"Selected file");
                }
            }
            if(file==null || !file.name.equals(name))throw new IOException();
            try(OutputStream out=resolver.openOutputStream(uri,"w")){
                if(out==null)throw new IOException();
                out.write(file.bytes);
            }
            try(InputStream in=resolver.openInputStream(uri)){
                if(!file.matches(in))throw new IOException();
            }
            return ()->notice("Verified export. "+(file.format==DsPortableSave.Format.RECOVERY?
                    "Keep the filename.":"For game use rename to "+file.target),back);
        },code==OPEN?"Cannot import. Check format, name and edition.":
                "Export not verified. Discard incomplete copies. Keep the suggested filename.",back);
        return true;
    }

    @Override public void onServiceConnected(ComponentName name,IBinder binder){
        if(closed)return;
        service=new Messenger(binder);
        send(STATUS);
    }
    @Override public void onServiceDisconnected(ComponentName name){
        service=null;known=false;
        if(waiting!=0){cancel();notice("Steam unavailable. Local saves remain available.",this::main);}
        else if(home)panel.status(status());
    }
    void openSteam(){cloud();}
    private void cloud(){
        if(!known && bound){
            openingCloud=true;
            page("Steam","Reading settings...",this::main,new Row("Back",this::main));
            return;
        }
        openingCloud=false;
        if(service==null || !known){
            notice("Steam settings unavailable. Try again or keep playing offline.",this::main);return;
        }
        if(signed)paper("Steam sync",accountLabel+"    "+(twoWay?"Two way sync":auto?"Downloads only":"Save sync off"),this::main,
                new Row("Sync settings",this::syncSettings),new Row("Achievements",this::awardSettings),
                new Row("Recovery",this::recovery),new Row("Sign out",()->send(SIGN_OUT)),
                new Row("Back",this::main));
        else paper("Steam","Steam Guard    Downloads only",this::main,
                new Row("Sign in once",()->send(CHECK)),new Row("Remember me",()->send(CHECK,true)),
                new Row("Last check",this::details),new Row("Back",this::main));
    }
    private void paper(String title,String info,Runnable back,Row... rows){
        home=false;
        panel.paper(title,DsProgress.TITLES[edition],info,back,rows);
    }
    private void awardSettings(){
        if(awards){
            paper("Achievements",awardStatus.isEmpty()?"Waiting for Steam":awardStatus,this::cloud,
                    new Row("Check again",()->send(AWARD_CHECK)),new Row("Turn off",()->send(AWARD_OFF)),
                    new Row("Back",this::cloud));
        }else if(!privateAwards){
            paper("Achievements","Automatic unlocks need private storage",this::cloud,new Row("Back",this::cloud));
        }else{
            paper("Achievements","New eligible unlocks are permanent\nPending unlocks resume",this::cloud,
                    new Row("Keep off",this::cloud),new Row("Enable auto sync",()->send(AWARD_ON)));
        }
    }
    private void syncSettings(){
        paper("Sync settings",auto&&!twoWay?"Downloads only":"Pending unlocks stay here",this::cloud,
                new Row("Sync saves",twoWay,this::saveSettings),
                new Row("Sync achievements",awards,this::awardSettings),
                new Row("Check Steam",()->send(CHECK)),new Row("Last check",this::details),
                new Row("Back",this::cloud));
    }
    private void saveSettings(){
        if(twoWay){
            paper("Save sync","Close Isaac on PC before Sync now",this::syncSettings,
                    new Row("Sync now",()->send(SYNC)),new Row("Stop uploads",()->send(DISABLE)),
                    new Row("Stop save sync",()->send(AUTO)),new Row("Back",this::syncSettings));
        }else{
            paper("Save sync","Close Isaac on PC first\nAllow uploads and downloads",this::syncSettings,
                    new Row("Back",this::syncSettings),new Row("Enable both ways",()->send(ENABLE)),
                    new Row(auto?"Stop downloads":"Downloads only",()->send(AUTO)));
        }
    }
    private void recovery(){
        paper("Recovery","Choose a copy to review",this::cloud,
                new Row("Local copies",()->copies(true)),new Row("Steam copies",()->copies(false)),
                new Row("Game backups",this::backups),new Row("Back",this::cloud));
    }
    private void copies(boolean local){
        final String target=scope;
        work(()->{
            File[] files=DsCloudRecovery.list(root(),edition,target,local);
            java.util.ArrayList<Row> rows=new java.util.ArrayList<>();
            for(File f:files){
                String name=(rows.isEmpty()?"Latest   ":"Earlier   ")+
                        new java.text.SimpleDateFormat("MMM d  HH:mm:ss",java.util.Locale.US).format(new java.util.Date(f.lastModified()));
                rows.add(new Row(name,()->work(()->{
                    File location=root();
                    byte[] bytes=DsCloudRecovery.restore(location,edition,target,local,f);
                    DsRestore plan=DsRestore.preview(location,edition,bytes);
                    return ()->{
                        if(!target.equals(scope)){cloud();return;}
                        if(plan.previous.sha256.equals(plan.fingerprint)){
                            notice("Already using this save.",this::recovery);return;
                        }
                        confirmCopy(plan,null,this::recovery);
                    };
                },"Copy changed or unreadable. No changes made.",this::recovery)));
            }
            String info=rows.isEmpty()?"No copies yet":"Choose a copy to review";
            rows.add(new Row("Back",this::recovery));
            return ()->paper(local?"Local copies":"Steam copies",info,this::recovery,rows.toArray(new Row[0]));
        },"Cannot read recovery copies.",this::recovery);
    }
    private void confirmCopy(DsRestore plan,String target,Runnable back){
        paper("Restore save","Unlocks gained "+plan.gained+"    Lost "+plan.lost+"\nReplace local and keep undo    Steam unchanged",
                back,new Row("Cancel",back),new Row("Restore local copy",()->replace(plan,target)));
    }
    private void details(){notice(summary,this::cloud);}
    private void send(int command){send(command,false);}
    private void send(int command,boolean remember){
        if(service==null){notice("Steam unavailable.",this::main);return;}
        int id=++token;
        Message m=Message.obtain(null,command,id,0);
        m.replyTo=replies;
        Bundle b=new Bundle();
        b.putInt("edition",edition);b.putBoolean("auto",!auto);b.putBoolean("remember",remember);
        b.putString("scope",scope);
        if(command==SYNC && scope!=null){
            b.putString("baseline",DsCloudAuto.baseline(owner,edition,scope));
            b.putBoolean("syncNow",true);
        }
        m.setData(b);
        if(command!=STATUS){
            waiting=id;
            page("Steam","Contacting Steam...",this::cancelCheck,new Row("Cancel",this::cancelCheck));
            ui.postDelayed(()->{
                if(!closed && waiting==id){cancel();notice("Steam timed out. Local progress unchanged.",this::cloud);}
            },90000);
        }
        try{service.send(m);}
        catch(RemoteException lost){onServiceDisconnected(null);}
    }
    private void cancelCheck(){cancel();cloud();if(service!=null)send(STATUS);}
    private void cancel(){
        if(waiting!=0 && service!=null){
            try{service.send(Message.obtain(null,CANCEL));}catch(RemoteException ignored){}
        }
        waiting=0;token++;
    }
    private boolean received(Message m){
        if(closed || m.arg1!=token)return true;
        Bundle b=m.getData();
        if(m.what==QR){
            try{
                panel.page("Steam",DsProgress.TITLES[edition],"Scan in Steam Guard",
                        DsSetupActivity.qrCode(b.getString("qr")),this::cancelCheck,new Row("Cancel",this::cancelCheck));
            }catch(RuntimeException bad){cancel();notice("Could not display QR code.",this::cloud);}
            return true;
        }
        if(m.what==SYNCED)DsCloudAuto.record(owner,edition,scope,b);
        boolean requested=waiting!=0;
        token++;
        waiting=0;known=true;
        last=b.getString("last");
        signed=b.getBoolean("signed");auto=b.getBoolean("auto");summary=b.getString("summary");
        scope=b.getString("scope");
        twoWay=b.getBoolean("twoWay");
        accountLabel=b.getString("accountLabel","");
        privateAwards=b.getBoolean("privateAwards");
        awards=b.getBoolean("awards");
        awardStatus=b.getString("awardStatus","");
        if(m.what!=ERROR){
            DsCloudAuto.prefs(owner).edit().putString("awards-"+edition,awards?scope:null).apply();
            DsCloudAuto.prefs(owner).edit().putString("upload-"+edition,twoWay?scope:null).apply();
        }
        if(m.what==AWARD_ON || m.what==AWARD_OFF || m.what==AWARD_CHECK)awardSettings();
        else if(m.what==ENABLE)saveSettings();
        else if(requested && (m.what==DISABLE || m.what==AUTO))syncSettings();
        else if(m.what==SYNCED)details();
        else if(m.what==ERROR)notice(b.getString("error"),this::cloud);
        else if(m.what==RESULT){
            work(()->{
                File root=root();
                String scope=b.getString("scope");
                if(scope==null || !scope.matches("[a-f0-9]{64}") ||
                        !DsCloudPull.storageKey(root,edition).equals(b.getString("storage")))throw new IOException();
                byte[] remote=b.getByteArray("serial");
                DsSaveInventory.Entry active=DsSaveInventory.inspectOne(root,edition,0);
                if(active.status==DsSaveInventory.Status.PARSEABLE)
                    DsCloudRecovery.retain(root,edition,scope,DsSaveInventory.snapshot(root,active),remote);
                return review(root,DsCloudSave.verifiedImport(remote,edition),scope,this::cloud,"Steam Cloud");
            },"Cannot compare saves. Check storage and edition.",this::cloud);
        }else if(requested || openingCloud)cloud();
        else if(home)panel.status(status());
        return true;
    }
}
