package io.github.isaacrecomp;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Path;
import android.animation.ValueAnimator;
import android.view.animation.LinearInterpolator;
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


/** Lower-display touch layer. Hidden and non-interactive outside the title. */
final class DsTitleMenu extends FrameLayout {
    interface Launch { void request(int action); }
    private final Launch launch;
    final DsTitleFocus focus=new DsTitleFocus();
    private final Path noteArrow=new Path();
    private final DsPhotoLayout.Menu menu=new DsPhotoLayout.Menu();
    private final ImageView options;
    private final LinearLayout panel;
    private final Runnable saves, display, cocoon;
    private final Path outline=new Path(), pin=new Path();
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Bitmap[][] words=new Bitmap[DsPhotoLayout.PAGES.length][];
    private final ValueAnimator transition=ValueAnimator.ofFloat(0,1);
    private int photoIndex;
    private boolean open;
    private float progress;

    DsTitleMenu(Context context,Launch launch,Runnable saves,Runnable display,Runnable cocoon){
        super(context);
        this.launch=launch;
        this.saves=saves;
        this.display=display;
        this.cocoon=cocoon;
        Bitmap ink=BitmapFactory.decodeResource(getResources(),R.drawable.ds_setup_ink);
        if(ink!=null && (ink.getWidth()!=2048 || ink.getHeight()!=2048)) {
            ink.recycle();
            ink=null;
        }
        Bitmap more=optionsNote(ink),back=word(ink,"Back",1.53f,230);
        for(int page=0;page<words.length;page++){
            String[] labels=DsPhotoLayout.PAGES[page];
            words[page]=new Bitmap[labels.length];
            for(int i=0;i<labels.length;i++)words[page][i]=word(ink,labels[i],.96f,i==4?376:448);
        }
        if(ink!=null)ink.recycle();
        options=new ImageView(context){
            final android.graphics.drawable.Drawable paper=context.getDrawable(R.drawable.ds_options_paper);
            @Override protected void onDraw(Canvas canvas){
                canvas.save();
                canvas.translate(getPaddingLeft(),getPaddingTop());
                canvas.scale((getWidth()-getPaddingLeft()-getPaddingRight())/350f,
                        (getHeight()-getPaddingTop()-getPaddingBottom())/170f);
                paper.setBounds(0,0,350,170);
                paper.draw(canvas);
                paint.setAlpha(Math.round(255*Math.abs(1-2*progress)));
                if(progress<.5f)canvas.drawBitmap(more,0,0,paint);
                else{
                    canvas.rotate(-3.3f,175,85);
                    canvas.drawBitmap(back,(350-back.getWidth())/2f,88-back.getHeight()/2f,paint);
                }
                canvas.restore();
            }
        };
        options.setContentDescription("More Options");
        options.setOnClickListener(v->{if(open)back();else toggle(true,true);});
        addView(options,new LayoutParams(1,1,Gravity.BOTTOM|Gravity.RIGHT));
        panel=new LinearLayout(context);
        panel.setOrientation(LinearLayout.VERTICAL);
        addView(panel,new LayoutParams(1,1,Gravity.CENTER));
        setOnClickListener(v->{if(open)back();});
        transition.setInterpolator(new LinearInterpolator());
        transition.addUpdateListener(a->position((float)a.getAnimatedValue()));
        position(0);
        setVisibility(GONE);
    }

    private Bitmap word(Bitmap ink,String value,float scale,int limit){
        String text=value.toUpperCase(java.util.Locale.ROOT);
        int width=DsPhotoLayout.width(text);
        scale=Math.min(scale,limit/(float)width);
        Bitmap b=Bitmap.createBitmap(Math.round(width*scale)+2,Math.round(64*scale)+4,Bitmap.Config.ARGB_8888);
        Canvas canvas=new Canvas(b);
        Paint brush=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
        if(ink!=null){
            brush.setColorFilter(new PorterDuffColorFilter(0xff45332b,PorterDuff.Mode.SRC_IN));
            DsMenuArt.Sheet sheet=(sx,sy,sw,sh,x,y,w,h)->canvas.drawBitmap(ink,
                    new Rect(sx,sy,sx+sw,sy+sh),new Rect(x,y,x+w,y+h),brush);
            float left=1;
            for(int i=0;i<text.length();i++){
                char c=text.charAt(i);
                if(c=='X' || c=='&')symbol(canvas,c,left,scale);
                else DsMenuArt.lettering(sheet,String.valueOf(c),Math.round(left),b.getHeight()/2,scale,false);
                left+=DsPhotoLayout.advance(c)*scale;
            }
        }else{
            brush.setTypeface(DsType.face(getContext(),true));
            brush.setColor(0xff45332b);
            brush.setTextSize(b.getHeight()*.72f);
            brush.setTextScaleX(Math.min(1,(b.getWidth()-4)/brush.measureText(text)));
            canvas.drawText(text,2,b.getHeight()*.75f,brush);
        }
        return b;
    }

    private static void symbol(Canvas canvas,char c,float left,float scale){
        Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
        pen.setColor(0xff45332b);
        pen.setStyle(Paint.Style.STROKE);
        pen.setStrokeWidth(5);
        pen.setStrokeCap(Paint.Cap.ROUND);
        Path glyph=new Path();
        if(c=='X'){
            glyph.moveTo(3,13);glyph.lineTo(26,52);
            glyph.moveTo(26,12);glyph.lineTo(4,51);
        }else{
            glyph.moveTo(34,51);glyph.cubicTo(3,25,2,11,21,13);
            glyph.cubicTo(39,24,-3,33,5,47);
            glyph.quadTo(17,62,32,32);
        }
        canvas.save();
        canvas.translate(left,2);
        canvas.scale(scale,scale);
        canvas.drawPath(glyph,pen);
        canvas.restore();
    }

    private Bitmap optionsNote(Bitmap ink){
        Bitmap note=Bitmap.createBitmap(350,170,Bitmap.Config.ARGB_8888);
        Canvas canvas=new Canvas(note);
        canvas.rotate(-3.3f,175,85);
        Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        if(ink!=null){
            int[][] letters={{864,1454,39},{865,1646,39},{791,1646,39},{753,1390,13},
                             {864,1454,39},{797,1390,41},{712,1390,40}};
            paint.setColorFilter(new PorterDuffColorFilter(0xff45332b,PorterDuff.Mode.SRC_IN));
            DsMenuArt.lettering((sx,sy,sw,sh,x,y,w,h)->canvas.drawBitmap(ink,
                    new Rect(sx,sy,sx+sw,sy+sh),new Rect(x,y,x+w,y+h),paint),
                    "MORE",175,59,.85f,true);
            int left=50;
            for(int[] letter:letters){
                int x=letter[0],y=letter[1],width=letter[2];
                canvas.drawBitmap(ink,new Rect(x,y,x+width,y+48),
                        new Rect(left,85,left+width,133),paint);
                left+=width;
            }
        }else{
            paint.setColor(0xff45332b);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTypeface(DsType.face(getContext(),true));
            paint.setTextSize(40);
            canvas.drawText("MORE",175,73,paint);
            paint.setTextSize(48);
            canvas.drawText("OPTIONS",175,126,paint);
        }
        return note;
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
        DsPhotoLayout layout=new DsPhotoLayout(photoIndex,w,h);
        panel.getLayoutParams().width=Math.round(layout.width);
        panel.getLayoutParams().height=Math.round(layout.height);
        panel.setTranslationX(layout.cx-w*.5f);
        panel.setTranslationY(layout.cy-h*.5f);
        panel.setRotation(layout.angle);
        outline.reset();
        outline.moveTo(layout.edge[0],layout.edge[1]);
        for(int i=2;i<16;i+=2)outline.lineTo(layout.edge[i],layout.edge[i+1]);
        outline.close();
        pin.reset();
        if(photoIndex<8)pin.addOval(w*.5f-194*layout.fit,h*.5f-2260*layout.fit,
                w*.5f+194*layout.fit,h*.5f-1920*layout.fit,Path.Direction.CW);
        float x=w-inset-noteWidth-noteWidth*.04f,y=h-inset-noteHeight*.5f,r=noteHeight*.12f;
        noteArrow.reset();
        noteArrow.moveTo(x-2*r,y-r);noteArrow.lineTo(x,y);
        noteArrow.lineTo(x-2*r,y+r);noteArrow.lineTo(x-1.6f*r,y);noteArrow.close();
        super.onMeasure(ws,hs);
    }

    void photo(int index){
        photoIndex=index;
        requestLayout();
    }
    void show(){
        menu.page=0;
        menu.selected=1;
        rows();
        setVisibility(VISIBLE);
    }
    private void rows(){
        panel.removeAllViews();
        int count=words[menu.page].length;
        for(int i=0;i<count;i++){
            final int index=i+1;
            final Bitmap label=words[menu.page][i];
            View row=new View(getContext()){
                final Path arrow=new Path();
                @Override protected void onDraw(Canvas canvas){
                    float scale=Math.min(getWidth()/486f,getHeight()/76f);
                    scale=Math.min(scale,getWidth()/(label.getWidth()+80f));
                    canvas.save();
                    canvas.translate(getWidth()*.5f,getHeight()*.5f);
                    canvas.scale(scale,scale);
                    float left=-label.getWidth()*.5f;
                    paint.setAlpha(255);
                    canvas.drawBitmap(label,left,-label.getHeight()*.5f,paint);
                    if(index==menu.selected){
                        arrow.reset();
                        arrow.moveTo(left-38,-16);arrow.lineTo(left-8,0);
                        arrow.lineTo(left-38,16);arrow.lineTo(left-32,0);arrow.close();
                        paint.setColor(0xff45332b);
                        canvas.drawPath(arrow,paint);
                    }
                    canvas.restore();
                }
            };
            row.setContentDescription(DsPhotoLayout.PAGES[menu.page][i]);
            if(index>=menu.first()){
                row.setOnClickListener(v->activate(index));
            }else row.setOnClickListener(v->{}); // Consume taps on warning text.
            row.setFocusable(false);
            if(android.os.Build.VERSION.SDK_INT>=26)row.setDefaultFocusHighlightEnabled(false);
            panel.addView(row,new LinearLayout.LayoutParams(-1,0,1));
        }
    }
    private void back(){
        if(menu.back())rows();
        else toggle(false,true);
    }
    void settings(){toggle(true,false);}
    void hide(){focus.reset();toggle(false,false);setVisibility(GONE);panel.removeAllViews();}
    private void toggle(boolean value,boolean animate){
        transition.cancel();
        open=value;
        focus.panel(value);
        if(open){menu.page=0;menu.selected=1;rows();}
        options.setContentDescription(open?"Back":"More Options");
        float target=open?1:0;
        if(!animate || progress==target){position(target);return;}
        transition.setFloatValues(progress,target);
        transition.setDuration(Math.round(500*Math.abs(target-progress)));
        transition.start();
    }
    private void position(float t){
        progress=t;
        float alpha=DsPhotoLayout.fade(2*t-1);
        panel.setAlpha(alpha);
        panel.setVisibility(alpha>0?VISIBLE:INVISIBLE);
        options.invalidate();
        invalidate();
    }
    @Override protected void dispatchDraw(Canvas canvas){
        if(progress>0){
            canvas.save();
            canvas.clipPath(pin,android.graphics.Region.Op.DIFFERENCE);
            int alpha=Math.round(255*DsPhotoLayout.fade(2*progress));
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setStrokeWidth(panel.getWidth()*.023f);
            paint.setColor(0xff544c4c);paint.setAlpha(alpha);
            canvas.drawPath(outline,paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xfff7eddb);paint.setAlpha(alpha);
            canvas.drawPath(outline,paint);
            canvas.restore();
        }
        super.dispatchDraw(canvas);
        if(focus.note()){
            paint.setColor(0xff45332b);
            canvas.drawPath(noteArrow,paint);
        }
    }
    private void activate(int index){
        if(!open || progress<1)return;
        int action=menu.choose(index);
        if(action==0){rows();return;}
        toggle(false,false);
        if(action==DsPhotoLayout.SAVES)saves.run();
        else if(action==DsPhotoLayout.DISPLAY)display.run();
        else if(action==DsPhotoLayout.COCOON)cocoon.run();
        else launch.request(action);
    }
    boolean isOpen(){return open && getVisibility()==VISIBLE;}
    void move(int step){
        if(!isOpen() || step==0)return;
        menu.moveBy(step);
        for(int i=0;i<panel.getChildCount();i++)panel.getChildAt(i).invalidate();
    }
    boolean motion(int step,boolean neutral){
        if(getVisibility()!=VISIBLE)return false;
        boolean before=focus.note();
        boolean taken=focus.motion(step,neutral);
        if(before!=focus.note())invalidate();
        if(open)move(step);
        return taken;
    }
    boolean key(KeyEvent e){
        if(getVisibility()!=VISIBLE)return false;
        int code=e.getKeyCode();
        if(!open && !focus.note() && code!=KeyEvent.KEYCODE_MENU){
            if(code!=KeyEvent.KEYCODE_DPAD_DOWN || e.getAction()!=KeyEvent.ACTION_DOWN ||
                    e.getRepeatCount()!=0 || !focus.direction(1))return false;
            invalidate();
            return true;
        }
        if(code==KeyEvent.KEYCODE_VOLUME_UP || code==KeyEvent.KEYCODE_VOLUME_DOWN ||
                code==KeyEvent.KEYCODE_VOLUME_MUTE)return false;
        if(e.isCanceled() || e.getAction()!=KeyEvent.ACTION_UP)return true;
        switch(code){
            case KeyEvent.KEYCODE_MENU: if(open)back();else toggle(true,true);break;
            case KeyEvent.KEYCODE_DPAD_UP:
                if(open)move(-1);
                else{focus.direction(-1);invalidate();}
                break;
            case KeyEvent.KEYCODE_DPAD_DOWN: move(1);break;
            case KeyEvent.KEYCODE_BUTTON_A: case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER:
                if(open)activate(menu.selected);else toggle(true,true);
                break;
            case KeyEvent.KEYCODE_BACK: case KeyEvent.KEYCODE_BUTTON_B:
                if(open)back();
                else{focus.direction(-1);invalidate();}
                break;
            default: break;
        }
        return true;
    }
}
