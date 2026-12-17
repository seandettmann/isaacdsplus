package io.github.isaacrecomp;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Lower-display touch layer. Hidden and non-interactive outside the title. */
final class DsTitleMenu extends FrameLayout {
    private static final String[] LABELS={"Settings","Save Management","Display & Map","Back"};
    private final TextView gear;
    private final LinearLayout panel;
    private final Runnable saves, display;
    private int selection;
    private boolean open;

    DsTitleMenu(Context context,Runnable saves,Runnable display){
        super(context);
        this.saves=saves;
        this.display=display;
        gear=text("⚙︎");
        gear.setContentDescription("Settings");
        gear.setOnClickListener(v->toggle(!open));
        addView(gear,new LayoutParams(1,1,Gravity.BOTTOM|Gravity.RIGHT));
        panel=new LinearLayout(context);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setBackgroundColor(0xfff2e6d5);
        addView(panel,new LayoutParams(1,1,Gravity.CENTER));
        setOnClickListener(v->toggle(false));
        setVisibility(GONE);
    }
    private TextView text(String value){
        TextView view=new TextView(getContext());
        view.setGravity(Gravity.CENTER);
        view.setTextColor(0xff453736);
        view.setText(value);
        return view;
    }
    @Override protected void onMeasure(int ws,int hs){
        int w=MeasureSpec.getSize(ws),h=MeasureSpec.getSize(hs);
        int side=Math.min(w,h);
        int size=Math.max(side/6,Math.round(48*getResources().getDisplayMetrics().density));
        gear.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX,size*.55f);
        gear.getLayoutParams().width=gear.getLayoutParams().height=size;
        int width=Math.min(w*9/10,h*4/5);
        panel.getLayoutParams().width=width;
        panel.getLayoutParams().height=width*4/5;
        panel.setPadding(width/25,width/25,width/25,width/25);
        super.onMeasure(ws,hs);
    }
    void show(int[] pixels){
        panel.removeAllViews();
        for(int i=0;i<LABELS.length;i++){
            View row;
            if(pixels!=null && pixels.length>=640*384){
                ImageView image=new ImageView(getContext());
                image.setScaleType(ImageView.ScaleType.FIT_CENTER);
                image.setImageBitmap(Bitmap.createBitmap(pixels,i*640*96,640,640,96,Bitmap.Config.ARGB_8888));
                row=image;
            }else{
                TextView label=text(LABELS[i]);
                label.setSingleLine();
                if(android.os.Build.VERSION.SDK_INT>=26)label.setAutoSizeTextTypeWithDefaults(TextView.AUTO_SIZE_TEXT_TYPE_UNIFORM);
                row=label;
            }
            row.setContentDescription(LABELS[i]);
            final int index=i;
            if(i>0)row.setOnClickListener(v->activate(index));
            panel.addView(row,new LinearLayout.LayoutParams(-1,0,1));
        }
        toggle(false);
        setVisibility(VISIBLE);
    }
    void settings(){toggle(true);}
    void hide(){toggle(false);setVisibility(GONE);panel.removeAllViews();}
    private void toggle(boolean value){
        open=value;
        panel.setVisibility(open?VISIBLE:GONE);
        setBackgroundColor(open?0x60261b18:Color.TRANSPARENT);
        if(open)select(1);
    }
    private void select(int index){
        selection=index;
        for(int i=1;i<=3;i++)panel.getChildAt(i).setBackgroundColor(i==index?0x19453736:Color.TRANSPARENT);
    }
    private void activate(int index){
        if(!open)return;
        toggle(false);
        if(index==1)saves.run();
        if(index==2)display.run();
    }
    boolean key(KeyEvent e){
        if(getVisibility()!=VISIBLE)return false;
        int code=e.getKeyCode();
        if(!open && code!=KeyEvent.KEYCODE_MENU)return false;
        if(code==KeyEvent.KEYCODE_VOLUME_UP || code==KeyEvent.KEYCODE_VOLUME_DOWN ||
                code==KeyEvent.KEYCODE_VOLUME_MUTE)return false;
        if(e.getAction()!=KeyEvent.ACTION_UP)return true;
        switch(code){
            case KeyEvent.KEYCODE_MENU: toggle(!open);break;
            case KeyEvent.KEYCODE_DPAD_UP: select(selection==1?3:selection-1);break;
            case KeyEvent.KEYCODE_DPAD_DOWN: select(selection==3?1:selection+1);break;
            case KeyEvent.KEYCODE_BUTTON_A: case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER: activate(selection);break;
            case KeyEvent.KEYCODE_BACK: case KeyEvent.KEYCODE_BUTTON_B: toggle(false);break;
            default: break;
        }
        return true;
    }
}
