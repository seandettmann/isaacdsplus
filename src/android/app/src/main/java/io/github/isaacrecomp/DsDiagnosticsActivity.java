package io.github.isaacrecomp;
import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.*;
import android.graphics.Color;
import java.io.File;
import java.util.concurrent.*;

/** Explicit share of a displayed, filtered report; no network code. */
public final class DsDiagnosticsActivity extends Activity {
    private final ExecutorService worker=Executors.newSingleThreadExecutor();private boolean closed;private int generation;private String report;
    @Override public void onCreate(Bundle b){super.onCreate(b);LinearLayout p=new LinearLayout(this);p.setOrientation(LinearLayout.VERTICAL);p.setPadding(24,24,24,24);p.setBackgroundColor(Color.BLACK);ScrollView s=new ScrollView(this);s.addView(p);setContentView(s);
        TextView t=DsType.style(new TextView(this));t.setTextColor(Color.WHITE);p.addView(t);Button refresh=DsType.action(this);refresh.setText("Refresh diagnostic summary");p.addView(refresh);Button share=DsType.action(this);share.setText("Share displayed summary");share.setEnabled(false);p.addView(share);
        Runnable load=()->{int token=++generation;report=null;share.setEnabled(false);t.setText("Reading recent display diagnostics…");worker.submit(()->{String out;try{out=getString(R.string.ds_build_identity)+"\n"+DsDiagnostics.summarize(DsDiagnostics.tail(new File(DsStorage.resolveRootDir(this,false),"log.txt")));}catch(Exception e){out=null;}final String result=out;runOnUiThread(()->{if(closed||token!=generation)return;report=result;t.setText(result==null?"No readable diagnostic log. Check storage permissions or run the game first.":result);share.setEnabled(result!=null);});});};
        refresh.setOnClickListener(v->load.run());share.setOnClickListener(v->{if(report!=null)startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,report),"Share DS+ diagnostics"));});load.run();}
    @Override protected void onDestroy(){closed=true;generation++;worker.shutdownNow();super.onDestroy();}
}
