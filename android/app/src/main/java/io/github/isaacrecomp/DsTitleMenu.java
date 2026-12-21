package io.github.isaacrecomp;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.Rect;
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
    private final ImageView options;
    private final LinearLayout panel;
    private final Runnable saves, display;
    private int selection;
    private boolean open;

    DsTitleMenu(Context context,Runnable saves,Runnable display){
        super(context);
        this.saves=saves;
        this.display=display;
        options=new ImageView(context);
        options.setScaleType(ImageView.ScaleType.FIT_CENTER);
        options.setImageBitmap(optionsNote());
        options.setContentDescription("Options");
        options.setOnClickListener(v->toggle(!open));
        addView(options,new LayoutParams(1,1,Gravity.BOTTOM|Gravity.RIGHT));
        panel=new LinearLayout(context);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setBackgroundColor(0xfff2e6d5);
        addView(panel,new LayoutParams(1,1,Gravity.CENTER));
        setOnClickListener(v->toggle(false));
        setVisibility(GONE);
    }
    // Compose once per presentation from the pinned setup sheet (LOCAL, DETAILS, STEAM).
    private Bitmap optionsNote(){
        Bitmap note=Bitmap.createBitmap(350,170,Bitmap.Config.ARGB_8888);
        Canvas canvas=new Canvas(note);
        android.graphics.drawable.Drawable paper=getContext().getDrawable(R.drawable.ds_options_paper);
        paper.setBounds(0,0,350,170);
        paper.draw(canvas);
        canvas.rotate(-3.3f,175,85);
        Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        Bitmap ink=BitmapFactory.decodeResource(getResources(),R.drawable.ds_setup_ink);
        if(ink!=null && ink.getWidth()==2048 && ink.getHeight()==2048){
            int[][] letters={{864,1454,39},{865,1646,39},{791,1646,39},{753,1390,13},
                             {864,1454,39},{797,1390,41},{712,1390,40}};
            paint.setColorFilter(new PorterDuffColorFilter(0xff45332b,PorterDuff.Mode.SRC_IN));
            int left=50;
            for(int[] letter:letters){
                int x=letter[0],y=letter[1],width=letter[2];
                canvas.drawBitmap(ink,new Rect(x,y,x+width,y+48),
                        new Rect(left,61,left+width,109),paint);
                left+=width;
            }
        }else{
            paint.setColor(0xff45332b);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTextSize(48);
            canvas.drawText("OPTIONS",175,102,paint);
        }
        if(ink!=null)ink.recycle();
        return note;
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
        int minTouch=Math.round(48*getResources().getDisplayMetrics().density);
        int noteWidth=Math.min(w/3,side*350/1173);
        int noteHeight=noteWidth*170/350;
        int inset=side/45;
        int targetHeight=Math.max(Math.max(minTouch,side/6),noteHeight+inset);
        options.getLayoutParams().width=Math.max(minTouch,noteWidth+inset);
        options.getLayoutParams().height=targetHeight;
        options.setPadding(0,targetHeight-noteHeight-inset,inset,inset);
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
        toggle(open);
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
    boolean isOpen(){return open && getVisibility()==VISIBLE;}
    void move(int step){
        if(isOpen())select(1+(selection-1+step+3)%3);
    }
    boolean key(KeyEvent e){
        if(getVisibility()!=VISIBLE)return false;
        int code=e.getKeyCode();
        if(!open && code!=KeyEvent.KEYCODE_MENU)return false;
        if(code==KeyEvent.KEYCODE_VOLUME_UP || code==KeyEvent.KEYCODE_VOLUME_DOWN ||
                code==KeyEvent.KEYCODE_VOLUME_MUTE)return false;
        if(e.isCanceled() || e.getAction()!=KeyEvent.ACTION_UP)return true;
        switch(code){
            case KeyEvent.KEYCODE_MENU: toggle(!open);break;
            case KeyEvent.KEYCODE_DPAD_UP: move(-1);break;
            case KeyEvent.KEYCODE_DPAD_DOWN: move(1);break;
            case KeyEvent.KEYCODE_BUTTON_A: case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER: activate(selection);break;
            case KeyEvent.KEYCODE_BACK: case KeyEvent.KEYCODE_BUTTON_B: toggle(false);break;
            default: break;
        }
        return true;
    }
}
