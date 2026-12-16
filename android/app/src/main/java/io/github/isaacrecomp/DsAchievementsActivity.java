package io.github.isaacrecomp;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.View;
import android.widget.*;
import java.io.File;
import java.util.BitSet;
import java.util.Map;
import java.util.Collections;

/** Separate offline progress screen; never starts or controls SDL gameplay. */
public final class DsAchievementsActivity extends Activity {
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
        LinearLayout page=new LinearLayout(this);page.setOrientation(LinearLayout.VERTICAL);
        page.setBackgroundColor(Color.BLACK);page.setPadding(dp(16),dp(12),dp(16),dp(12));
        TextView title=text("LOCAL ACHIEVEMENTS",22);title.setTypeface(Typeface.DEFAULT,Typeface.BOLD);page.addView(title);
        page.addView(text(getString(R.string.ds_build_identity),12));
        Spinner spin=new Spinner(this);ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,DsProgress.TITLES);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);spin.setAdapter(adapter);
        page.addView(spin);spin.setSelection(edition);
        summary=text("",15);page.addView(summary);
        progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);page.addView(progress);
        reveal=new CheckBox(this);reveal.setText("Reveal unearned identifiers");page.addView(reveal);
        onlySaved=new CheckBox(this);onlySaved.setText("Show saved unlocks only");page.addView(onlySaved);
        Button refresh=new Button(this);refresh.setText("Refresh from save");page.addView(refresh);
        Button saves=new Button(this);saves.setText("Save management");page.addView(saves);
        saves.setOnClickListener(v->startActivity(new android.content.Intent(this,DsSaveActivity.class)));
        Button settings=new Button(this);settings.setText("Display settings");page.addView(settings);settings.setOnClickListener(v->startActivity(new android.content.Intent(this,DsSettingsActivity.class)));
        Button diagnostics=new Button(this);diagnostics.setText("Display diagnostics");page.addView(diagnostics);diagnostics.setOnClickListener(v->startActivity(new android.content.Intent(this,DsDiagnosticsActivity.class)));
        ScrollView scroll=new ScrollView(this);rows=new LinearLayout(this);rows.setOrientation(LinearLayout.VERTICAL);scroll.addView(rows);
        page.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));setContentView(page);
        spin.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){
            public void onItemSelected(AdapterView<?> p,View v,int pos,long id){edition=pos;load();}
            public void onNothingSelected(AdapterView<?> p){}
        });
        reveal.setOnCheckedChangeListener((b,c)->redraw());onlySaved.setOnCheckedChangeListener((b,c)->redraw());refresh.setOnClickListener(v->load());
        load();
    }
    @Override protected void onDestroy(){closed=true;request++;reader.shutdownNow();super.onDestroy();}
    private int dp(int v){return Math.round(v*getResources().getDisplayMetrics().density);}
    private TextView text(String s,int sp){TextView v=new TextView(this);v.setText(s);v.setTextSize(sp);v.setTextColor(0xffeeeeee);v.setPadding(0,dp(5),0,dp(5));return v;}
    private void redraw(){
        if(lastEdition!=edition)return;
        rows.removeAllViews();display(lastEdition,lastFlags,lastLedger,lastError,lastNote,lastMetadata,lastArtwork,reveal.isChecked(),onlySaved.isChecked());
    }
    private void load(){
        final int token=++request, selected=edition;lastEdition=-1;
        if(pending!=null)pending.cancel(false);
        rows.removeAllViews();progress.setVisibility(View.INVISIBLE);summary.setText("Reading committed local save…");
        pending=reader.submit(()->{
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
                if(l.isFile())try{ledger=DsProgress.ledger(DsProgress.read(l,256),DsProgress.TAGS[selected],DsCatalog.IDS[selected].length);}
                catch(Exception e){ledgerNote+=" Candidate history unreadable.";}
            }catch(Exception e){error="Save unavailable or unsupported. Progress is unknown.";}
            final Map<String,DsMetadata.Entry> meta=metadata;
            final Map<String,android.graphics.Bitmap> art=artwork;
            final BitSet f=flags,g=ledger;final String err=error,note=ledgerNote;
            runOnUiThread(()->{if(!closed&&token==request){lastEdition=selected;lastFlags=f;lastLedger=g;lastError=err;lastNote=note;lastMetadata=meta;lastArtwork=art;redraw();}});
        });
    }
    private void display(int ed,BitSet flags,BitSet ledger,String error,String note,Map<String,DsMetadata.Entry> metadata,Map<String,android.graphics.Bitmap> artwork,boolean show,boolean filter){
        String[] ids=DsCatalog.IDS[ed];int total=0;for(String id:ids)if(id!=null)total++;
        summary.setText((error!=null?error:DsProgress.namedCount(ids,flags)+" / "+total+" named save flags set")+
                "\nLocal evidence only • Steam not connected."+(metadata.isEmpty()?"":" • Imported schema labels")+note);
        progress.setVisibility(flags==null?View.INVISIBLE:View.VISIBLE);
        if(flags==null)return;
        progress.setMax(total);progress.setProgress(DsProgress.namedCount(ids,flags));
        for(int i=0;i<ids.length;i++){
            if(ids[i]==null || (filter&&!flags.get(i)))continue;
            boolean set=flags.get(i);DsMetadata.Entry meta=metadata.get(ids[i]);
            String label=set||show?(meta==null?ids[i]:meta.title):"Hidden identifier";
            String status=set?"Saved unlock":"Not set in save";
            if(ledger!=null&&ledger.get(i))status+=" • local candidate history";
            String description=(set||show)&&meta!=null&&!meta.description.isEmpty()?"\n"+meta.description:"";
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
