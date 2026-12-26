package io.github.isaacrecomp;

import android.app.Activity;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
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
    private TextView text(String s){TextView t=DsType.style(new TextView(this));t.setText(s);t.setTextColor(Color.WHITE);t.setPadding(0,8,0,8);return t;}
    private Spinner spinner(String[] values){Spinner s=new Spinner(this);ArrayAdapter<String> a=DsType.choices(this,values);a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);DsType.arrowFocus(s);s.setAdapter(a);return s;}
    private final DsMenuAxis axis=new DsMenuAxis();
    private View[] controls;
    private int selected;

    private void navigate(int step){
        if(step==0)return;
        selected=(selected+step+controls.length)%controls.length;
        controls[selected].requestFocusFromTouch();
    }
    @Override public boolean dispatchGenericMotionEvent(MotionEvent event){
        if(!event.isFromSource(InputDevice.SOURCE_JOYSTICK))return super.dispatchGenericMotionEvent(event);
        navigate(axis.step(event.getAxisValue(MotionEvent.AXIS_HAT_Y),event.getAxisValue(MotionEvent.AXIS_Y)));
        return true;
    }
    @Override public boolean dispatchKeyEvent(KeyEvent event){
        int key=DsThorKeys.translate(event).getKeyCode();
        switch(key){
            case KeyEvent.KEYCODE_DPAD_UP: case KeyEvent.KEYCODE_DPAD_DOWN:
            case KeyEvent.KEYCODE_DPAD_CENTER: case KeyEvent.KEYCODE_BUTTON_A:
            case KeyEvent.KEYCODE_BUTTON_B: case KeyEvent.KEYCODE_ENTER:
                if(event.getAction()!=KeyEvent.ACTION_UP || event.isCanceled())return true;
                if(key==KeyEvent.KEYCODE_BUTTON_B)finish();
                else if(key==KeyEvent.KEYCODE_DPAD_UP)navigate(-1);
                else if(key==KeyEvent.KEYCODE_DPAD_DOWN)navigate(1);
                else controls[selected].performClick();
                return true;
            default:return super.dispatchKeyEvent(event);
        }
    }
    @Override public void onCreate(Bundle b){super.onCreate(b);
        ScrollView scroll=new ScrollView(this);LinearLayout page=new LinearLayout(this);page.setOrientation(LinearLayout.VERTICAL);page.setPadding(24,24,24,24);page.setBackgroundColor(Color.BLACK);scroll.addView(page);setContentView(scroll);
        TextView heading=text("DS+ DISPLAY SETTINGS");heading.setTextSize(22);heading.setTypeface(DsType.face(this,true));page.addView(heading);page.addView(text(getString(R.string.ds_build_identity)));
        page.addView(text("Applies next time the native game starts. Finish your current run and exit normally first. Split is experimental and uses physical controls. Existing mod and display safety checks still apply."));
        int packed=read(this);Spinner mode=spinner(new String[]{"Use isaac.ini","Mirror HUD (safe preview)","Split HUD (controller only)"});mode.setSelection(DsDisplaySettings.mode(packed));page.addView(mode);
        page.addView(text("Lower-screen refresh cap (adaptive)"));Spinner rate=spinner(new String[]{"Use isaac.ini","5 Hz","10 Hz","15 Hz","20 Hz","25 Hz","30 Hz"});int current=DsDisplaySettings.rate(packed);for(int i=0;i<RATES.length;i++)if(RATES[i]==current)rate.setSelection(i);page.addView(rate);
        int appearance=readMap(this);page.addView(text("Map size"));Spinner size=spinner(new String[]{"Hybrid (default)","Compact", "Fit visible floor (bounded)"});size.setSelection(DsMapSettings.size(appearance));page.addView(size);
        page.addView(text("Map background"));Spinner background=spinner(new String[]{"Black", "Charcoal", "Warm brown"});background.setSelection(DsMapSettings.background(appearance));page.addView(background);
        TextView status=text("");Button save=DsType.action(this);save.setText("Save for next launch");page.addView(save);page.addView(status);
        save.setOnClickListener(v->{int p=DsDisplaySettings.pack(mode.getSelectedItemPosition(),RATES[rate.getSelectedItemPosition()]);boolean ok=getSharedPreferences(PREF,MODE_PRIVATE).edit().putInt(KEY,p).putInt(MAP_KEY,DsMapSettings.pack(size.getSelectedItemPosition(),background.getSelectedItemPosition())).commit();status.setText(ok?"Saved. Restart the game normally to apply.":"Settings write failed.");});
        Button reset=DsType.action(this);reset.setText("Use INI defaults");page.addView(reset);reset.setOnClickListener(v->{boolean ok=getSharedPreferences(PREF,MODE_PRIVATE).edit().putInt(KEY,DsDisplaySettings.INHERIT).remove(MAP_KEY).commit();if(ok){mode.setSelection(0);rate.setSelection(0);size.setSelection(0);background.setSelection(0);}status.setText(ok?"INI settings restored for next launch.":"Settings write failed.");});

        controls=new View[]{mode,rate,size,background,save,reset};
        for(int i=0;i<controls.length;i++){
            final int index=i;
            controls[i].setOnFocusChangeListener((v,focused)->{if(focused)selected=index;});
        }
        mode.requestFocusFromTouch();
    }
}
