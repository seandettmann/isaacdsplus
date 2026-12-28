package io.github.isaacrecomp;

import android.app.Activity;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.provider.DocumentsContract;
import android.view.View;
import android.widget.*;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.io.InputStream;
import java.text.DateFormat;
import java.util.Date;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/** Local save management. Only explicit Cloud imports launch Steam. */
public final class DsSaveActivity extends Activity {
    private static final int CREATE=701, OPEN=702, CLOUD=703, MUSIC=704;
    private boolean pickingMusic,modFiles;
    private int pendingEdition = -1;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private LinearLayout rows;
    private TextView status;
    private Spinner edition;
    private Button refresh;
    private int generation;
    private Future<?> pendingLoad;
    private volatile boolean closed;
    private boolean busy,automatic,resumed,ready;
    private String pendingScope;
    private DsPortableSave pendingExport;
    @Override public void onCreate(Bundle state) {
        modFiles=getIntent().getBooleanExtra("modFiles",false);
        automatic=getIntent().getBooleanExtra("automatic",false);
        boolean restoring=getIntent().hasExtra("ticket");
        if(automatic || restoring)setTheme(android.R.style.Theme_Translucent_NoTitleBar_Fullscreen);
        super.onCreate(state);
        if(restoring){
            if(state!=null){finish();return;}
            Bundle b=getIntent().getExtras();
            worker.submit(()->{
                String outcome;
                try{
                    DsRestore plan=DsRestore.resume(getCacheDir(),b.getString("ticket"),
                            DsStorage.resolveRootDir(this,false),b.getInt("edition"),
                            b.getString("location"),b.getString("before"),b.getString("after"));
                    install(plan,b.getString("scope"));
                    outcome="Save restored";
                }catch(Exception changed){outcome="Restore stopped. Check storage and review the save again.";}
                String message=outcome;
                runOnUiThread(()->{
                    if(closed)return;
                    Toast.makeText(this,message,Toast.LENGTH_LONG).show();
                    ready=true;
                    if(resumed)finish();
                });
            });
            return;
        }
        if(automatic){
            busy=true;
            if(state!=null){ready=true;return;}
            receiveCloud(getIntent(),getIntent().getIntExtra("edition",-1));
            return;
        }
        LinearLayout page=new LinearLayout(this);page.setOrientation(LinearLayout.VERTICAL);
        page.setBackgroundColor(Color.BLACK);page.setPadding(dp(16),dp(12),dp(16),dp(12));
        page.addView(text(modFiles?"CHARACTER RECOVERY":"SAVE MANAGEMENT",22));
        page.addView(text(getString(R.string.ds_build_identity),12));
        page.addView(text(getIntent().getBooleanExtra("returnToGame",false)
                ?"Choose the target edition. Back reopens the game."
                :"Choose the target edition. Close the game before importing or restoring.",14));
        edition=new Spinner(this);ArrayAdapter<String> a=DsType.choices(this,DsProgress.TITLES);
        a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);DsType.arrowFocus(edition);edition.setAdapter(a);
        page.addView(edition);edition.setSelection(state==null?getIntent().getIntExtra("edition",2):state.getInt("edition",2));
        refresh=DsType.action(this);refresh.setText("Refresh saves");page.addView(refresh);
        status=text("",14);page.addView(status);
        ScrollView scroll=new ScrollView(this);rows=new LinearLayout(this);rows.setOrientation(LinearLayout.VERTICAL);scroll.addView(rows);
        page.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));setContentView(page);
        refresh.setOnClickListener(v->load());
        edition.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){
            public void onItemSelected(AdapterView<?> p,View v,int pos,long id){if(!busy)load();}
            public void onNothingSelected(AdapterView<?> p){}
        });
        load();
    }
    @Override protected void onSaveInstanceState(Bundle b){
        if(edition!=null)b.putInt("edition",edition.getSelectedItemPosition());
        super.onSaveInstanceState(b);
    }
    @Override protected void onResume(){super.onResume();resumed=true;if(ready){if(getIntent().hasExtra("ticket"))finish();else play();}}
    @Override protected void onPause(){resumed=false;super.onPause();}
    private DsSetupMenu steamMenu;
    private boolean openSync;
    private void screen(DsSteamPage page){
        if(steamMenu==null){
            steamMenu=new DsSetupMenu(this,null);
            setContentView(steamMenu);
        }
        steamMenu.steam(page);
    }
    private void matched(){
        if(closed || isFinishing())return;
        if(!getIntent().getBooleanExtra("firstSync",false)){play();return;}
        screen(new DsSteamPage("Ready to play",DsMenuArt.Loop.LIGHT,this::play,null,
                "Both saves match",getIntent().getBooleanExtra("awardConsent",false)?
                "Achievement sync is on":"Achievement sync is off"));
        steamMenu.action(null,"Play",this::play);
        steamMenu.action(null,"Sync settings",()->{openSync=true;play();});
    }
    private void conflict(DsRestore plan,String scope){
        screen(new DsSteamPage("Saves differ",DsMenuArt.Loop.WARNING,this::play,null,
                "Local and Steam saves differ","Nothing was replaced"));
        steamMenu.action(null,"Keep local",()->{
            baselines().edit().putString("keep-"+scope,plan.fingerprint).apply();
            play();
        });
        steamMenu.action(null,"Review Steam save",()->{
            screen(new DsSteamPage("Compare saves",DsMenuArt.Loop.WARNING,this::play,null,
                    plan.comparison().split("\n")));
            steamMenu.action(null,"Keep local",this::play);
            steamMenu.action(null,"Review replacement",()->{
                screen(new DsSteamPage("Restore save",DsMenuArt.Loop.WARNING,this::play,null,
                        "Replace local progress and settings",
                        "Steam stays unchanged","Unlocks lost "+plan.lost+"    Gained "+plan.gained));
                steamMenu.action(null,"Cancel",this::play);
                steamMenu.action(null,"Restore local copy",()->{
                    screen(new DsSteamPage("Saving",DsMenuArt.Loop.DRAWING,null,null));
                    apply(plan);
                });
            });
        });
        steamMenu.action(null,"Back",this::play);
    }
    @Override public boolean dispatchKeyEvent(android.view.KeyEvent event){
        if(steamMenu!=null && steamMenu.handleKey(DsThorKeys.translate(event)))return true;
        return super.dispatchKeyEvent(event);
    }
    @Override public boolean dispatchGenericMotionEvent(android.view.MotionEvent event){
        return steamMenu!=null && steamMenu.joystick(event) || super.dispatchGenericMotionEvent(event);
    }
    private void play(){
        if(closed || isFinishing())return;
        ready=true;
        if(!resumed)return;
        ready=false;
        startActivity(new Intent(this,IsaacActivity.class).putExtra("openSteamSettings",openSync));
        finish();
    }
    @Override public void onBackPressed(){
        if(steamMenu!=null && steamMenu.steamBack())return;
        if(!automatic && !getIntent().hasExtra("ticket"))super.onBackPressed();
    }
    @Override public void finish(){
        if(getIntent().getBooleanExtra("returnToGame",false) && !isFinishing()){
            getIntent().removeExtra("returnToGame");
            int original=getIntent().getIntExtra("edition",2);
            startActivity(new Intent(this,IsaacActivity.class)
                    .putExtra("args",new String[]{"--game",DsProgress.TAGS[original]}));
        }
        super.finish();
    }
    @Override protected void onDestroy(){closed=true;generation++;if(pendingLoad!=null)pendingLoad.cancel(false);pendingExport=null;worker.shutdown();super.onDestroy();}
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private TextView text(String s,int sp){TextView t=DsType.style(new TextView(this));t.setText(s);t.setTextSize(sp);t.setTextColor(0xffeeeeee);t.setPadding(0,dp(4),0,dp(4));return t;}
    private void controls(boolean enabled){edition.setEnabled(enabled);refresh.setEnabled(enabled);for(int i=0;i<rows.getChildCount();i++)if(rows.getChildAt(i) instanceof Button)rows.getChildAt(i).setEnabled(enabled);}
    private void load(){
        if(busy||closed)return;
        final int selected=edition.getSelectedItemPosition(), token=++generation;
        if(selected<0)return;
        rows.removeAllViews();status.setText("Reading active save and backups…");
        if(pendingLoad!=null)pendingLoad.cancel(false);
        pendingLoad=worker.submit(()->{
            DsSaveInventory.Entry[] entries=null;
            boolean hasUndo=false;
            try{
                File root=DsStorage.resolveRootDir(this,false);
                entries=DsSaveInventory.inspect(root,selected);
                hasUndo=DsRestore.undo(root,selected).isFile();
            }catch(Exception ignored){}
            final boolean undo=hasUndo;
            final DsSaveInventory.Entry[] result=entries;
            runOnUiThread(()->{if(closed||generation!=token)return;
                if(result==null){status.setText("Storage unavailable. Check game storage permissions.");return;}
                status.setText(DsRestore.playing() ? "Game running. Close it, then refresh to restore." : "Imports replace this edition only. Steam achievements stay unchanged.");
                if(modFiles){
                    status.setText("Recovery files are edition-specific.");
                    modActions(selected);
                    return;
                }
                if(!DsRestore.playing()) {
                    action("Import file (.recovery, .sol or serial.txt)",()->choose(selected));
                    action("Steam Cloud",()->cloud(selected));
                    if(undo)action("Review previous save",()->preview(selected,null,null));
                }
                action("Achievements",()->startActivity(new Intent(this,DsAchievementsActivity.class)
                        .putExtra("fromSaves",true).putExtra("edition",selected)));
                modActions(selected);
                for(DsSaveInventory.Entry e:result)show(e);
            });
        });
    }
    private void show(DsSaveInventory.Entry e){
        String title=e.slot==0?"Active save":"Backup "+e.slot;
        String info;
        switch(e.status){
            case PARSEABLE:info="Parseable • "+e.bytes+" bytes • "+e.namedFlags+" named unlock flags\nSHA-256: "+e.sha256.substring(0,12)+"…"+(e.modified>0?"\nModified: "+DateFormat.getDateTimeInstance().format(new Date(e.modified)):"");break;
            case MISSING:info="Not found (or storage not accessible)";break;
            case INVALID:info="Unreadable or unsupported save structure";break;
            default:info="Unavailable (read error or size limit)";
        }
        rows.addView(text(title,18));rows.addView(text(info,14));
        if(e.status==DsSaveInventory.Status.PARSEABLE)
            action(e.slot==0?"Export active save":"Export backup "+e.slot,()->formats(e));
        if(e.slot>0 && e.status==DsSaveInventory.Status.PARSEABLE && !DsRestore.playing())
            action("Review backup "+e.slot,()->preview(e.edition,null,e));
        View line=new View(this);line.setBackgroundColor(0xff333333);rows.addView(line,new LinearLayout.LayoutParams(-1,dp(1)));
    }
    private void action(String label,Runnable run){
        Button button=DsType.action(this);
        button.setText(label);
        rows.addView(button);
        button.setOnClickListener(v->{if(!busy && !closed)run.run();});
    }
    private void cloud(int selected){
        busy=true;
        generation++;
        controls(false);
        pendingEdition=selected;
        try { startActivityForResult(new Intent(this,DsSetupActivity.Cloud.class).putExtra("edition",selected),CLOUD); }
        catch(RuntimeException e){pendingEdition=-1;finishAction("Cannot start Steam Cloud import.");}
    }
    private void choose(int selected){
        busy=true;
        generation++;
        controls(false);
        pendingEdition=selected;
        Intent pick=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                .setType("*/*").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try{startActivityForResult(pick,OPEN);}
        catch(Exception e){pendingEdition=-1;finishAction("No document picker available.");}
    }
    private void preview(int selected,Uri source,DsSaveInventory.Entry backup){
        busy=true;
        generation++;
        controls(false);
        status.setText("Checking save and comparing progress…");
        worker.submit(()->{
            try{
                File root=DsStorage.resolveRootDir(this,false);
                byte[] bytes;
                String label;
                if(source!=null){
                    if(!"content".equals(source.getScheme()) || !DocumentsContract.isDocumentUri(this,source))
                        throw new IOException();
                    String name=null;
                    try(Cursor c=getContentResolver().query(source,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){
                        if(c!=null && c.moveToFirst())name=c.getString(0);
                    }
                    try(InputStream in=getContentResolver().openInputStream(source)){
                        byte[] raw=DsRestore.document(in);
                        if(name!=null && name.startsWith("ds-mod-")){
                            DsModRecovery recovery=DsModRecovery.preview(root,selected,name,raw);
                            runOnUiThread(()->{if(!closed)confirmCharacter(recovery);});
                            return;
                        }
                        if(modFiles)throw new IOException("Choose a character recovery file");
                        bytes=DsPortableSave.decode(name,raw,selected);
                    }
                    name=DsPortableSave.canonical(name);
                    label=DsPortableSave.steam(name) ? "Steam file (local progress only)" :
                            ("so.sol".equalsIgnoreCase(name) || name.endsWith("-so.sol")) ?
                            "Flash so.sol. Check the edition carefully. Flash saves can be ambiguous." : "DS+ document";
                }else if(backup!=null){
                    bytes=DsSaveInventory.snapshot(root,backup);
                    label="Backup "+backup.slot;
                }else{
                    bytes=DsProgress.read(DsRestore.undo(root,selected),DsProgress.MAX_SAVE);
                    label="Previous save";
                }
                DsRestore plan=new DsRestore(root,selected,bytes);
                final String title=label;
                runOnUiThread(()->{if(!closed)confirm(title,plan);});
            }catch(Exception e){
                runOnUiThread(()->{if(!closed)finishAction("Cannot import. Check the edition, original filename and save format. Close the game and check storage.");});
            }
        });
    }
    private android.content.SharedPreferences baselines(){
        return getSharedPreferences("steam-pull-baselines",MODE_PRIVATE);
    }
    private void receiveCloud(Intent data,int selected){
        byte[] serial=data.getByteArrayExtra("serial");
        String scope=data.getStringExtra("scope");
        String storage=data.getStringExtra("storage");
        data.removeExtra("serial");
        if(selected<0 || selected>=DsProgress.TAGS.length || data.getIntExtra("edition",-1)!=selected ||
                serial==null || scope==null || !scope.matches("[a-f0-9]{64}")){
            finishAction("Steam check expired. No changes made.");return;
        }
        worker.submit(()->{
            try{
                File root=DsStorage.resolveRootDir(this,false);
                if(!DsCloudPull.storageKey(root,selected).equals(storage))throw new IOException("Storage changed");
                String baseline=DsCloudAuto.baseline(this,selected,scope);
                DsCloudPull pull=new DsCloudPull(root,selected,serial,baseline);
                DsRestore plan=pull.plan;
                DsCloudRecovery.retain(root,selected,scope,plan.previous.status==DsSaveInventory.Status.PARSEABLE
                        ?DsSaveInventory.snapshot(root,plan.previous):null,serial);
                if(closed)return;
                if(pull.decision==DsCloudPull.Decision.CURRENT){
                    baselines().edit().putString("owner-"+selected,scope).putString(scope,plan.fingerprint).remove("keep-"+scope).commit();
                    runOnUiThread(()->{if(automatic)matched();else if(!closed)finishAction("This save is already active.");});
                    return;
                }
                if(automatic){
                    if(pull.decision==DsCloudPull.Decision.KEEP_LOCAL ||
                            plan.fingerprint.equals(baselines().getString("keep-"+scope,null))){
                        runOnUiThread(this::play);return;
                    }
                    if(pull.decision==DsCloudPull.Decision.INSTALL){
                        install(plan,scope);
                        runOnUiThread(this::matched);return;
                    }
                }
                runOnUiThread(()->{
                    if(closed || isFinishing())return;
                    pendingScope=scope;
                    if(automatic)conflict(plan,scope);
                    else reviewCloud(plan);
                });
            }catch(Exception e){
                runOnUiThread(()->{if(!closed)finishAction("Cannot apply Steam progress. Check the edition and storage in Save Management.");});
            }
        });
    }
    private void reviewCloud(DsRestore plan){
        confirm("Steam Cloud • serial.txt. Verify the edition. Only progress in this file transfers. Steam stays unchanged.",plan);
    }
    private void install(DsRestore plan,String scope)throws IOException{
        String key="owner-"+plan.edition;
        // Invalidate before replacing the save. A crash between commits must
        // require a fresh comparison, including after a local import or undo.
        if(!baselines().edit().putString(key,"").commit())throw new IOException("Cannot invalidate baseline");
        plan.commit(DsStorage.resolveRootDir(this,true));
        if(scope!=null)baselines().edit().putString(key,scope).putString(scope,plan.fingerprint).remove("keep-"+scope).apply();
    }
    private void confirm(String source,DsRestore plan){
        if(plan.previous.sha256.equals(plan.fingerprint)){finishAction("This save is already active.");return;}
        boolean exists=plan.previous.status==DsSaveInventory.Status.PARSEABLE;
        String change=exists ? "Current save "+plan.previous.sha256.substring(0,12)+"… will become the previous save, replacing any older undo copy." :
                "This will create the first active save for this edition.";
        DsType.dialog(this)
                .setTitle((exists?"Replace ":"Import into ")+DsProgress.TITLES[plan.edition]+"?")
                .setMessage(source+"\nNew save "+plan.fingerprint.substring(0,12)+"…\n\nNamed unlocks gained "+plan.gained+
                        " • lost "+plan.lost+"\nOther progress and settings may change too. No merging.\n\n"+change+
                        "\n\nNo Steam achievements will be sent.")
                .setNegativeButton("Cancel",(d,w)->finishAction("No changes made."))
                .setOnCancelListener(d->finishAction("No changes made."))
                .setPositiveButton(exists?"Replace save":"Import save",(d,w)->apply(plan)).show();
    }
    private void apply(DsRestore plan){
        final String scope=pendingScope;
        pendingScope=null;
        if(!automatic)status.setText("Saving and checking the selected copy…");
        worker.submit(()->{
            try{
                install(plan,scope);
                runOnUiThread(()->{if(!closed){
                    if(automatic){play();return;}
                    Toast.makeText(this,"Save installed. Open the game to check progress.",Toast.LENGTH_LONG).show();
                    busy=false;controls(true);load();
                }});
            }catch(Exception e){
                runOnUiThread(()->{if(!closed)finishAction("Could not install the save. Close the game, check storage and refresh.");});
            }
        });
    }
    private void formats(DsSaveInventory.Entry e){
        DsPortableSave.Format[] formats=DsPortableSave.Format.values();
        String[] labels=new String[formats.length];
        for(int i=0;i<labels.length;i++)labels[i]=formats[i].label;
        DsType.dialog(this).setTitle("Export a copy")
                .setItems(labels,(dialog,index)->prepare(e,formats[index]))
                .setNegativeButton("Cancel",null).show();
    }
    private void prepare(DsSaveInventory.Entry e,DsPortableSave.Format format){
        if(busy||closed)return;busy=true;generation++;controls(false);status.setText("Checking selected save has not changed…");
        worker.submit(()->{
            final DsPortableSave file;
            try{
                file=new DsPortableSave(e,DsSaveInventory.snapshot(DsStorage.resolveRootDir(this,false),e),format);
            }catch(Exception ex){
                runOnUiThread(()->{if(!closed)finishAction("Save changed, unreadable or incompatible with this format. Refresh and try a recovery copy.");});
                return;
            }
            exportDocument(file);
        });
    }
    private void exportDocument(DsPortableSave file){
        runOnUiThread(()->{
            if(closed)return;
            pendingExport=file;
            Intent pick=new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                    .setType("application/octet-stream").putExtra(Intent.EXTRA_TITLE,file.name)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            try{startActivityForResult(pick,CREATE);}catch(Exception ex){finishAction("No document picker available.");}
        });
    }
    private void modActions(int selected){
        rows.addView(text("Character recovery • separate from the main save and Steam",16));
        for(DsModRecovery.Character c:DsModRecovery.Character.values()){
            if(selected==0 && c==DsModRecovery.Character.BUMBA)continue;
            action(c.title+" recovery",()->characterOptions(c,selected));
        }
        if(modFiles)action("Import character recovery",()->choose(selected));
    }
    private void characterOptions(DsModRecovery.Character c,int selected){
        DsType.dialog(this).setTitle(c.title+" • "+DsProgress.TITLES[selected])
                .setItems(new String[]{"Export current progress","Export previous backup","Review previous backup"},
                (d,index)->{
                    busy=true; generation++; controls(false);
                    worker.submit(()->{
                        try{
                            File root=DsStorage.resolveRootDir(this,false);
                            DsPortableSave file=DsModRecovery.export(root,c,selected,index!=0);
                            if(index!=2){exportDocument(file);return;}
                            DsModRecovery plan=DsModRecovery.preview(root,selected,file.name,file.bytes);
                            runOnUiThread(()->{if(!closed)confirmCharacter(plan);});
                        }catch(Exception ex){
                            done("No usable character file or distinct backup. Check the edition and close the game before restoring.");
                        }
                    });
                }).setNegativeButton("Cancel",null).show();
    }
    private void confirmCharacter(DsModRecovery plan){
        DsType.dialog(this)
                .setTitle(plan.character.title+" • "+DsProgress.TITLES[plan.edition])
                .setMessage((plan.before<0?"No local progress":plan.before+" local flags")+" → "+plan.after+
                        " recovered flags. Only this character changes. Current progress becomes the previous backup.")
                .setNegativeButton("Cancel",(d,i)->finishAction("No changes made."))
                .setOnCancelListener(d->finishAction("No changes made."))
                .setPositiveButton("Restore character",(d,i)->worker.submit(()->{
                    try{
                        plan.commit(DsStorage.resolveRootDir(this,false));
                        done(plan.character.title+" restored. Main save unchanged.");
                    }catch(Exception ex){done("Restore stopped. Close the game and check storage and local progress.");}
                })).show();
    }
    private void done(String message){
        runOnUiThread(()->{if(!closed)finishAction(message);});
    }
    private void chooseMusic(){
        busy=true; generation++; controls(false); pickingMusic=true;
        status.setText("Select your FLAC, WAV, Ogg Vorbis or MP3 tracks. Existing filenames are skipped.");
        Intent pick=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                .setType("*/*").putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try{startActivityForResult(pick,MUSIC);}
        catch(Exception e){pickingMusic=false;finishAction("No document picker available.");}
    }
    private void receiveMusic(int result,Intent data){
        boolean valid=pickingMusic;
        pickingMusic=false;
        if(!valid || result!=RESULT_OK || data==null){finishAction("Soundtrack import cancelled.");return;}
        android.content.ClipData clips=data.getClipData();
        int count=clips==null?1:clips.getItemCount();
        status.setText("Copying "+count+" selected tracks…");
        worker.submit(()->{
            int copied=0,existing=0,failed=0;
            final File root;
            try {root=DsStorage.resolveRootDir(this,false);}
            catch(Exception e){done("Game storage unavailable.");return;}
            for(int i=0;i<count && !closed;i++){
                try{
                    Uri uri=clips==null?data.getData():clips.getItemAt(i).getUri();
                    if(uri==null || !"content".equals(uri.getScheme()) ||
                            !DocumentsContract.isDocumentUri(this,uri))throw new IOException();
                    String name;
                    try(Cursor cursor=getContentResolver().query(uri,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){
                        if(cursor==null || !cursor.moveToFirst())throw new IOException();
                        name=cursor.getString(0);
                    }
                    try(InputStream in=getContentResolver().openInputStream(uri)){
                        if(DsSoundtrack.copy(root,name,in))copied++;else existing++;
                    }
                }catch(Exception ex){failed++;}
            }
            done("LAQ • "+copied+" copied, "+existing+" already present, "+failed+
                    " unsupported or failed.");
        });
    }
    @Override protected void onActivityResult(int code,int result,Intent data){
        super.onActivityResult(code,result,data);
        if(code==MUSIC){receiveMusic(result,data);return;}
        if(code==CLOUD){
            int selected=pendingEdition;
            pendingEdition=-1;
            if(selected<0 || result!=RESULT_OK || data==null){
                finishAction("No changes made.");return;
            }
            status.setText("Checking Steam Cloud progress…");
            receiveCloud(data,selected);
            return;
        }
        if(code==OPEN){
            int selected=pendingEdition;
            pendingEdition=-1;
            if(selected<0||result!=RESULT_OK||data==null||data.getData()==null){finishAction("Import cancelled or expired.");return;}
            preview(selected,data.getData(),null);
            return;
        }
        if(code!=CREATE)return;
        if(result!=RESULT_OK||data==null||data.getData()==null){finishAction("Export cancelled.");return;}
        final DsPortableSave file=pendingExport;final Uri target=data.getData();
        pendingExport=null;
        // Activity/process recreation loses the in-memory selection. Never guess.
        if(file==null){finishAction("Export selection expired. Choose the save again.");return;}
        status.setText("Writing export…");
        worker.submit(()->{
            String message;
            try{
                if(!"content".equals(target.getScheme())||!DocumentsContract.isDocumentUri(this,target))throw new IOException("Unsupported destination");
                String name=null;
                try(Cursor c=getContentResolver().query(target,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){
                    if(c!=null&&c.moveToFirst())name=c.getString(0);
                }
                // A normal CREATE_DOCUMENT picker creates a new document. Refuse any
                // filename that might be recognized by the game as an active save.
                if(!file.name.equals(DsPortableSave.canonical(name)))throw new IOException("Keep the suggested filename");
                try(OutputStream out=getContentResolver().openOutputStream(target,"w")){
                    if(out==null)throw new IOException("Cannot open destination");out.write(file.bytes);out.flush();
                }
                try(InputStream in=getContentResolver().openInputStream(target)){
                    message=file.matches(in) ? "Verified "+file.format.label+" • "+file.hash.substring(0,12)+
                            (file.format==DsPortableSave.Format.RECOVERY ? ". Keep the filename." :
                            ". For the game, rename the copy to "+file.target+". Steam Cloud unchanged.") :
                            "Verification failed. Do not use this copy.";
                }catch(Exception ex){message="Export written, but could not be verified. Check the copy before recovery.";}
            }catch(Exception e){message="Export failed. Keep the suggested filename. An empty or partial destination may remain. Live saves were not intentionally changed.";}
            final String m=message;runOnUiThread(()->{if(!closed)finishAction(m);});
        });
    }
    private void finishAction(String s){
        pendingScope=null;
        if(automatic){
            Toast.makeText(this,s,Toast.LENGTH_LONG).show();
            play();
            return;
        }
        pendingExport=null;busy=false;controls(true);status.setText(s);
    }
}
