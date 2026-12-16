package io.github.isaacrecomp;

import android.app.Activity;
import android.os.Bundle;
import android.widget.*;
import android.graphics.Color;
import android.content.Context;
import android.content.SharedPreferences;

/** Private settings override, applied only at native startup. */
public final class DsSettingsActivity extends Activity {
    static final String PREF="ds_display_settings", KEY="startup", MAP_KEY="map_appearance";
    static int readMap(Context c){try{int p=c.getSharedPreferences(PREF,MODE_PRIVATE).getInt(MAP_KEY,0);return DsMapSettings.valid(p)?p:0;}catch(RuntimeException e){return 0;}}
    private static final int[] RATES={0,5,10,15,20,25,30};
    static int read(Context c){
        try {int p=c.getSharedPreferences(PREF,MODE_PRIVATE).getInt(KEY,DsDisplaySettings.defaultMode(DsThorKeys.THOR));return DsDisplaySettings.valid(p)?p:0;}
        catch(RuntimeException e){return 0;}
    }
    private TextView text(String s){TextView t=new TextView(this);t.setText(s);t.setTextColor(Color.WHITE);t.setPadding(0,8,0,8);return t;}
    private Spinner spinner(String[] values){Spinner s=new Spinner(this);ArrayAdapter<String> a=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,values);a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);s.setAdapter(a);return s;}
    @Override public void onCreate(Bundle b){super.onCreate(b);
        ScrollView scroll=new ScrollView(this);LinearLayout page=new LinearLayout(this);page.setOrientation(LinearLayout.VERTICAL);page.setPadding(24,24,24,24);page.setBackgroundColor(Color.BLACK);scroll.addView(page);setContentView(scroll);
        page.addView(text("DS+ DISPLAY SETTINGS"));page.addView(text(getString(R.string.ds_build_identity)));
        page.addView(text("Applies next time the native game starts. Finish your current run and exit normally first. Split is experimental and uses physical controls. Existing mod and display safety checks still apply."));
        int packed=read(this);Spinner mode=spinner(new String[]{"Use isaac.ini","Mirror HUD (safe preview)","Split HUD (controller only)"});mode.setSelection(DsDisplaySettings.mode(packed));page.addView(mode);
        page.addView(text("Lower-screen refresh cap (adaptive)"));Spinner rate=spinner(new String[]{"Use isaac.ini","5 Hz","10 Hz","15 Hz","20 Hz","25 Hz","30 Hz"});int current=DsDisplaySettings.rate(packed);for(int i=0;i<RATES.length;i++)if(RATES[i]==current)rate.setSelection(i);page.addView(rate);
        int appearance=readMap(this);page.addView(text("Map size"));Spinner size=spinner(new String[]{"Hybrid (default)","Compact", "Fit visible floor (bounded)"});size.setSelection(DsMapSettings.size(appearance));page.addView(size);
        page.addView(text("Map background"));Spinner background=spinner(new String[]{"Black", "Charcoal", "Warm brown"});background.setSelection(DsMapSettings.background(appearance));page.addView(background);
        TextView status=text("");Button save=new Button(this);save.setText("Save for next launch");page.addView(save);page.addView(status);
        save.setOnClickListener(v->{int p=DsDisplaySettings.pack(mode.getSelectedItemPosition(),RATES[rate.getSelectedItemPosition()]);boolean ok=getSharedPreferences(PREF,MODE_PRIVATE).edit().putInt(KEY,p).putInt(MAP_KEY,DsMapSettings.pack(size.getSelectedItemPosition(),background.getSelectedItemPosition())).commit();status.setText(ok?"Saved. Restart the game normally to apply.":"Settings write failed.");});
        Button reset=new Button(this);reset.setText("Use INI defaults");page.addView(reset);reset.setOnClickListener(v->{boolean ok=getSharedPreferences(PREF,MODE_PRIVATE).edit().putInt(KEY,DsDisplaySettings.INHERIT).remove(MAP_KEY).commit();if(ok){mode.setSelection(0);rate.setSelection(0);size.setSelection(0);background.setSelection(0);}status.setText(ok?"INI settings restored for next launch.":"Settings write failed.");});
    }
}
