package io.github.isaacrecomp;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.view.View;
import android.widget.*;
import java.io.File;
import java.util.BitSet;
import java.util.Map;
import java.util.Collections;

/** Local progress with optional, in-memory Steam comparison; never starts or controls SDL gameplay. */
public final class DsAchievementsActivity extends Activity {
    private static final int STEAM=1132;
    private byte[][] steam;
    private String[][] details;
    private boolean reviewing;
    private String verifiedAccount;
    private BitSet preview;
    private String checkpoint;
    private boolean verifiedSchema;
    private String previewNote="";
    private LinearLayout rows;
    private TextView summary;
    private ProgressBar progress;
    private CheckBox reveal, onlySaved;
    private int edition=2, request=0;
    private boolean closed=false;
    private final java.util.concurrent.ExecutorService reader=java.util.concurrent.Executors.newSingleThreadExecutor();
    private java.util.concurrent.Future<?> pending;
    private BitSet lastFlags,lastLedger;
    private Map<String,DsMetadata.Entry> lastMetadata=Collections.emptyMap();
    private Map<String,android.graphics.Bitmap> lastArtwork=Collections.emptyMap();
    private String lastError,lastNote="";
    private int lastEdition=-1;
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        int requested=getIntent().getIntExtra("edition",2);
        if(requested>=0 && requested<DsCatalog.IDS.length)edition=requested;
        LinearLayout page=new LinearLayout(this);page.setOrientation(LinearLayout.VERTICAL);
        page.setBackgroundColor(Color.BLACK);page.setPadding(dp(16),dp(12),dp(16),dp(12));
        TextView title=text("LOCAL ACHIEVEMENTS",22);title.setTypeface(DsType.face(this,true));page.addView(title);
        page.addView(text(getString(R.string.ds_build_identity),12));
        Spinner spin=new Spinner(this);ArrayAdapter<String> adapter=DsType.choices(this,DsProgress.TITLES);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);DsType.arrowFocus(spin);spin.setAdapter(adapter);
        page.addView(spin);spin.setSelection(edition);
        summary=text("",15);page.addView(summary);
        progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);page.addView(progress);
        reveal=DsType.style(new CheckBox(this));reveal.setText("Reveal unearned IDs and Steam mapping details");page.addView(reveal);
        onlySaved=DsType.style(new CheckBox(this));onlySaved.setText("Show saved unlocks only");page.addView(onlySaved);
        LinearLayout actions=new LinearLayout(this);page.addView(actions);
        Button compare=DsType.action(this);compare.setText("Check Steam");actions.addView(compare);
        compare.setOnClickListener(v->{
            steam=null;details=null;reviewing=false;verifiedAccount=null;redraw();
            startActivityForResult(new android.content.Intent(this,DsSetupActivity.Cloud.class)
                    .putExtra("achievements",true),STEAM);
        });
        Button refresh=DsType.action(this);refresh.setText("Refresh from save");actions.addView(refresh);
        Button saves=DsType.action(this);saves.setText("Save management");if(!getIntent().getBooleanExtra("fromSaves",false))actions.addView(saves);
        saves.setOnClickListener(v->startActivity(new android.content.Intent(this,DsSaveActivity.class)));
        Button settings=DsType.action(this);settings.setText("Display settings");page.addView(settings);settings.setOnClickListener(v->startActivity(new android.content.Intent(this,DsSettingsActivity.class)));
        Button diagnostics=DsType.action(this);diagnostics.setText("Display diagnostics");page.addView(diagnostics);diagnostics.setOnClickListener(v->startActivity(new android.content.Intent(this,DsDiagnosticsActivity.class)));
        rows=new LinearLayout(this);rows.setOrientation(LinearLayout.VERTICAL);page.addView(rows);
        ScrollView scroll=new ScrollView(this);scroll.addView(page);setContentView(scroll);
        spin.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){
            public void onItemSelected(AdapterView<?> p,View v,int pos,long id){edition=pos;load();}
            public void onNothingSelected(AdapterView<?> p){}
        });
        reveal.setOnCheckedChangeListener((b,c)->redraw());onlySaved.setOnCheckedChangeListener((b,c)->redraw());refresh.setOnClickListener(v->load());
        load();
    }
    @Override protected void onActivityResult(int code,int result,android.content.Intent data){
        super.onActivityResult(code,result,data);
        if(code!=STEAM || result!=RESULT_OK || data==null)return;
        String[][] labels=new String[DsCatalog.IDS.length][];
        byte[][] next=new byte[DsCatalog.IDS.length][];
        for(int i=0;i<next.length;i++){
            labels[i]=data.getStringArrayExtra("details"+i);
            if(labels[i]==null || labels[i].length!=DsCatalog.IDS[i].length)return;
            next[i]=data.getByteArrayExtra("states"+i);
            if(next[i]==null || next[i].length!=DsCatalog.IDS[i].length)return;
        }
        verifiedAccount=data.getStringExtra("verifiedAccount");
        verifiedSchema=data.getBooleanExtra("verifiedSchema",false);
        long[] sent=data.getLongArrayExtra("requested");
        if(sent!=null){
            BitSet batch=BitSet.valueOf(sent);
            int confirmed=0;
            int selected=data.getIntExtra("edition",-1);
            if(selected<0 || selected>=next.length || batch.length()>next[selected].length)return;
            for(int i=batch.nextSetBit(0);i>=0;i=batch.nextSetBit(i+1))
                if(verifiedSchema && next[selected][i]==DsSteamAchievements.EARNED)confirmed++;
            Toast.makeText(this,"Steam confirmed "+confirmed+" of "+batch.cardinality()+
                    (confirmed==batch.cardinality()?" achievements.":" achievements. Check Steam again."),Toast.LENGTH_LONG).show();
        }
        details=labels;
        steam=next;
        load();
    }
    @Override protected void onStop(){
        super.onStop();
        steam=null;details=null;reviewing=false;
        verifiedAccount=null;
        redraw();
    }
    @Override protected void onDestroy(){closed=true;request++;reader.shutdownNow();super.onDestroy();}
    private int dp(int v){return Math.round(v*getResources().getDisplayMetrics().density);}
    private TextView text(String s,int sp){TextView v=DsType.style(new TextView(this));v.setText(s);v.setTextSize(sp);v.setTextColor(0xffeeeeee);v.setPadding(0,dp(5),0,dp(5));return v;}
    private void redraw(){
        if(lastEdition!=edition)return;
        rows.removeAllViews();display(lastEdition,lastFlags,lastLedger,lastError,lastNote,lastMetadata,lastArtwork,reveal.isChecked(),onlySaved.isChecked());
    }
    private void compareHistory(int selected,String storage,String scope,BitSet flags,BitSet ledger){
        preview=null;
        checkpoint=null;
        if(!verifiedSchema){previewNote=" • Steam mapping changed. Uploads paused.";return;}
        previewNote=" • Preview unavailable";
        if(storage==null || scope==null || flags==null || ledger==null)return;
        try {
            android.content.SharedPreferences prefs=getSharedPreferences("achievement-review-v2",MODE_PRIVATE);
            DsAchievementQueue queue=new DsAchievementQueue(prefs.getString(storage,null),scope,
                    DsCatalog.IDS[selected],flags,ledger,steam[selected]);
            prefs.edit().putString(storage,queue.checkpoint).apply();
            checkpoint=queue.checkpoint;
            preview=queue.review;
            previewNote=queue.reset?" • Baseline set. Check again after playing.":
                    " • "+preview.cardinality()+" for review, "+
                    (queue.pending.cardinality()-preview.cardinality()-queue.missingHistory.cardinality())+
                    " awaiting Steam data.";
            if(!queue.missingHistory.isEmpty())
                previewNote+=" "+queue.missingHistory.cardinality()+" awaiting local history.";
        } catch(RuntimeException unavailable){
            // An unreadable baseline must never default to an empty history.
        }
    }
    private void load(){
        reviewing=false;
        final String account=verifiedAccount;
        final int token=++request, selected=edition;lastEdition=-1;
        if(pending!=null)pending.cancel(false);
        rows.removeAllViews();progress.setVisibility(View.INVISIBLE);summary.setText("Reading committed local save…");
        pending=reader.submit(()->{
            String scope=null, storage=null;
            BitSet flags=null, ledger=null;String error=null, ledgerNote="";
            Map<String,DsMetadata.Entry> metadata=Collections.emptyMap();
            Map<String,android.graphics.Bitmap> artwork=Collections.emptyMap();
            try {
                File root=DsStorage.resolveRootDir(this,false);
                File dir=DsProgress.saveDirectory(root);
                File m=new File(root,"ds-steam-metadata.tsv");
                if(m.isFile())try{metadata=DsMetadata.parse(DsProgress.read(m,DsMetadata.MAX_BYTES));}
                catch(Exception e){ledgerNote+=" Metadata unreadable; using local IDs.";}
                File save=new File(dir,DsProgress.FILES[selected]);
                if(!save.isFile())error="No readable committed save for this edition. Progress is unknown.";
                else flags=DsProgress.saved(DsProgress.read(save,DsProgress.MAX_SAVE),DsCatalog.IDS[selected].length);
                artwork=DsArtwork.load(root,DsCatalog.IDS[selected],flags);
                File l=new File(dir,DsProgress.FILES[selected]+".ds-candidates");
                if(account!=null)try{
                    storage=DsCloudPull.storageKey(root,selected);
                    scope=DsCloudPull.scope(account,root,selected);
                }
                catch(java.io.IOException unavailable){scope=null;}
                if(!l.exists() && dir.canRead())ledger=new BitSet();
                if(l.isFile())try{ledger=DsProgress.ledger(DsProgress.read(l,256),DsProgress.TAGS[selected],DsCatalog.IDS[selected].length);}
                catch(Exception e){ledgerNote+=" Candidate history unreadable.";}
            }catch(Exception e){error="Save unavailable or unsupported. Progress is unknown.";}
            final Map<String,DsMetadata.Entry> meta=metadata;
            final Map<String,android.graphics.Bitmap> art=artwork;
            final BitSet f=flags,g=ledger;final String err=error,note=ledgerNote;
            final String key=scope, location=storage;
            runOnUiThread(()->{
                if(closed || token!=request)return;
                lastEdition=selected;lastFlags=f;lastLedger=g;lastError=err;lastNote=note;
                lastMetadata=meta;lastArtwork=art;
                if(steam!=null && account!=null && account.equals(verifiedAccount))
                    compareHistory(selected,location,key,err==null?f:null,g);
                redraw();
            });
        });
    }
    private void display(int ed,BitSet flags,BitSet ledger,String error,String note,Map<String,DsMetadata.Entry> metadata,Map<String,android.graphics.Bitmap> artwork,boolean show,boolean filter){
        String[] ids=DsCatalog.IDS[ed];int total=0;for(String id:ids)if(id!=null)total++;
        byte[] states=steam==null?null:steam[ed];
        int mapped=0,earned=0,known=0;
        if(states!=null)for(byte state:states){
            if(state!=DsSteamAchievements.UNMAPPED)mapped++;
            if(state==DsSteamAchievements.EARNED)earned++;
            if(state==DsSteamAchievements.LOCKED || state==DsSteamAchievements.EARNED)known++;
        }
        String comparison=states==null?"Steam not checked":("Steam • "+mapped+"/"+total+" IDs matched • "+earned+" earned • "+(known-earned)+" locked • "+(mapped-known)+" unknown");
        BitSet gaps=DsSteamAchievements.savedGaps(ids,error==null?flags:null,states);
        if(states!=null && flags!=null && error==null){
            Button history=DsType.action(this);
            history.setText(reviewing?"Back to all achievements":"Review saved unlocks missing on Steam");
            history.setOnClickListener(v->{reviewing=!reviewing;redraw();});
            rows.addView(history);
        }
        if(states!=null && !reviewing && checkpoint!=null && preview!=null && !preview.isEmpty()){
            Button send=DsType.action(this);
            send.setText("Send earned achievements to Steam ("+preview.cardinality()+")");
            send.setOnClickListener(v->{
                if(verifiedAccount==null || lastEdition!=edition || checkpoint==null)return;
                startActivityForResult(new android.content.Intent(this,DsSetupActivity.Cloud.class)
                        .putExtra("achievements",true).putExtra("edition",edition)
                        .putExtra("expected",verifiedAccount).putExtra("checkpoint",checkpoint)
                        .putExtra("labels",details[edition]).putExtra("requested",preview.toLongArray()),STEAM);
            });
            rows.addView(send);
        }
        if(reviewing){
            comparison+="\n"+gaps.cardinality()+" saved and Steam-locked. Includes imported progress. No uploads.";
            if(known<total)comparison+=" "+(total-known)+" IDs unresolved for this edition.";
        }else if(states!=null)comparison+=previewNote;
        summary.setText((error!=null?error:DsProgress.namedCount(ids,flags)+" / "+total+" named save flags set")+
                "\n"+comparison+(metadata.isEmpty()?"":" • Imported schema labels")+note);
        progress.setVisibility(flags==null?View.INVISIBLE:View.VISIBLE);
        if(flags==null && states==null)return;
        if(flags==null)flags=new BitSet();
        progress.setMax(total);progress.setProgress(DsProgress.namedCount(ids,flags));
        for(int i=0;i<ids.length;i++){
            if(ids[i]==null)continue;
            if(reviewing && !gaps.get(i))continue;
            if(!reviewing && filter && !flags.get(i))continue;
            boolean set=flags.get(i);DsMetadata.Entry meta=metadata.get(ids[i]);
            boolean earnedOnSteam=states!=null && states[i]==DsSteamAchievements.EARNED;
            String label=set||show||earnedOnSteam?(meta==null?ids[i]:meta.title):"Hidden identifier";
            boolean mapping=states!=null && (reviewing || show);
            if(mapping)label="Slot "+i+" • "+(details[ed][i]==null?ids[i]:details[ed][i]);
            String status=error!=null?"Local unknown":set?"Saved unlock":"Not set in save";
            if(ledger!=null&&ledger.get(i))status+=" • local candidate history";
            if(states!=null)status+=" • Steam "+(earnedOnSteam?"earned":
                    states[i]==DsSteamAchievements.LOCKED?"locked":
                    states[i]==DsSteamAchievements.UNKNOWN?"unknown":"ID unmatched");
            if(states!=null && preview!=null && preview.get(i))status+=" • Eligible to send";
            String description=!mapping&&(set||show)&&meta!=null&&!meta.description.isEmpty()?"\n"+meta.description:"";
            TextView row=text(label+description+"\n"+status,15);row.setTextColor(set?0xffeeeeee:0xffaaaaaa);
            android.graphics.Bitmap icon=set?artwork.get(ids[i]):null;
            if(icon==null)rows.addView(row);else{
                LinearLayout item=new LinearLayout(this);item.setGravity(android.view.Gravity.CENTER_VERTICAL);
                ImageView image=new ImageView(this);image.setImageBitmap(icon);image.setScaleType(ImageView.ScaleType.FIT_CENTER);
                LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(dp(44),dp(44));ip.setMarginEnd(dp(8));item.addView(image,ip);
                item.addView(row,new LinearLayout.LayoutParams(0,-2,1));rows.addView(item);
            }
            View line=new View(this);line.setBackgroundColor(0xff333333);rows.addView(line,new LinearLayout.LayoutParams(-1,dp(1)));
        }
    }
}
