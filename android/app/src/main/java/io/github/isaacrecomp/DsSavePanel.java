package io.github.isaacrecomp;

import android.content.Context;
import android.graphics.*;
import android.view.*;
import java.util.Locale;

/** B1. Game artwork and Upheaval outlines arrive with the settings strips. */
final class DsSavePanel extends View {
    static final class Row {
        final String label;
        final Runnable action;
        Row(String label,Runnable action){this.label=label;this.action=action;}
    }
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final DsSaveNavigation nav=new DsSaveNavigation();
    private final Rect[] glyphs=new Rect[64];
    private Bitmap sheet, background, qr;
    private String title="", edition="", detail="";
    private Row[] rows={};
    private Runnable back;
    private int held=-1;
    DsSavePanel(Context context){
        super(context);
        paint.setColor(0xff342e2e);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTypeface(DsType.face(context,false));
        setBackgroundColor(0xffe0dad1);
        setClickable(true);
    }
    void art(int[] pixels){
        if(pixels==null || pixels.length!=640*1390)return;
        background=Bitmap.createBitmap(pixels,640*832,640,640,558,Bitmap.Config.ARGB_8888);
        sheet=Bitmap.createBitmap(pixels,640*384,640,640,448,Bitmap.Config.ARGB_8888);
        for(int i=0;i<64;i++){
            int x=i%10*64,y=i/10*64;
            Rect r=new Rect();
            for(int b=y;b<y+64;b++)for(int a=x;a<x+64;a++)
                if((pixels[(384+b)*640+a]>>>24)>16)r.union(a,b,a+1,b+1);
            glyphs[i]=r;
        }
    }
    // A late Steam status reply must not reset controller focus or an in-progress tap.
    void status(String text){
        detail=text;
        invalidate();
    }
    void clear(){
        rows=new Row[0];
        back=null;
        qr=null;
        nav.reset(0);
    }
    void page(String heading,String game,String status,Bitmap code,Runnable cancel,Row... actions){
        title=heading;edition=game;detail=status;qr=code;back=cancel;rows=actions;
        nav.reset(rows.length);
        held=-1;
        invalidate();
    }
    private void select(int i){
        if(i==rows.length && back!=null)back.run();
        else if(i>=0 && i<rows.length)rows[i].action.run();
    }
    boolean key(KeyEvent e){
        int k=e.getKeyCode();
        if(k==KeyEvent.KEYCODE_VOLUME_DOWN || k==KeyEvent.KEYCODE_VOLUME_UP || k==KeyEvent.KEYCODE_VOLUME_MUTE)return false;
        if(e.getAction()==KeyEvent.ACTION_DOWN){if(e.getRepeatCount()==0)held=k;return true;}
        if(k!=held || e.getAction()!=KeyEvent.ACTION_UP)return true;
        held=-1;
        if(e.isCanceled())return true;
        switch(k){
            case KeyEvent.KEYCODE_DPAD_UP: nav.move(-1);break;
            case KeyEvent.KEYCODE_DPAD_DOWN: nav.move(1);break;
            case KeyEvent.KEYCODE_ENTER: case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_BUTTON_A: if(rows.length>0)select(nav.selected);break;
            case KeyEvent.KEYCODE_BUTTON_B: case KeyEvent.KEYCODE_BACK: case KeyEvent.KEYCODE_MENU: if(back!=null)back.run();break;
            default:break;
        }
        invalidate();
        return true;
    }
    void move(int step){
        if(step!=0){nav.move(step);invalidate();}
    }
    @Override public boolean onTouchEvent(MotionEvent e){
        float x=e.getX()*640/getWidth(),y=e.getY()*558/getHeight();
        switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN: nav.down(x,y);break;
            case MotionEvent.ACTION_UP: select(nav.up(x,y));break;
            case MotionEvent.ACTION_CANCEL: case MotionEvent.ACTION_POINTER_DOWN: nav.down(-1,-1);break;
            default:break;
        }
        return true;
    }
    private void line(Canvas c,String value,float x,float y,float height,float max){
        String text=value.toUpperCase(Locale.ROOT);
        float width=0;
        boolean valid=sheet!=null;
        for(int i=0;valid && i<text.length();i++){
            int n=text.charAt(i)-32;
            if(n==0){width+=.55f;continue;}
            if(n<0 || n>=64 || glyphs[n].isEmpty()){valid=false;break;}
            width+=glyphs[n].width()/(float)glyphs[n].height()+.08f;
        }
        if(!valid){
            paint.setTextSize(height*1.3f);
            paint.setTextSize(paint.getTextSize()*Math.min(1,max/Math.max(1,paint.measureText(text))));
            c.drawText(text,x,y-(paint.ascent()+paint.descent())/2,paint);
            return;
        }
        float h=Math.min(height,max/Math.max(1,width));
        float left=x-width*h/2;
        for(int i=0;i<text.length();i++){
            int n=text.charAt(i)-32;
            if(n==0){left+=h*.55f;continue;}
            Rect r=glyphs[n];
            float w=h*r.width()/r.height();
            c.drawBitmap(sheet,r,new RectF(left,y-h/2,left+w,y+h/2),paint);
            left+=w+h*.08f;
        }
    }
    private void details(Canvas c){
        // Keep long diagnostics and filenames legible without changing the hit targets.
        for(int size=19;size>=9;size--){
            paint.setTextSize(size);
            java.util.ArrayList<String> lines=new java.util.ArrayList<>();
            for(String part:detail.split("\n")){
                while(!part.isEmpty()){
                    int n=Math.max(1,paint.breakText(part,true,220,null));
                    int space=part.lastIndexOf(' ',n);
                    if(n<part.length() && space>0)n=space;
                    lines.add(part.substring(0,n));
                    part=part.substring(n).trim();
                }
            }
            if(lines.size()*size*1.25>142 && size>9)continue;
            float y=422-(lines.size()-1)*size*.625f;
            for(String s:lines){c.drawText(s,130,y,paint);y+=size*1.25f;}
            break;
        }
    }
    @Override protected void onDraw(Canvas c){
        super.onDraw(c);
        c.save();
        c.scale(getWidth()/640f,getHeight()/558f);
        if(background!=null)c.drawBitmap(background,null,new Rect(0,0,640,558),paint);
        else {
            paint.setColor(0xffefe5df);
            c.drawRect(266,44,607,473,paint);
            paint.setColor(0xff342e2e);
        }
        line(c,title,130,103,39,217);
        line(c,edition,130,151,14,214);
        if(qr!=null){
            paint.setFilterBitmap(false);
            c.drawBitmap(qr,null,new Rect(20,166,240,386),paint);
            paint.setFilterBitmap(true);
        }
        if("Saves".equals(title)){
            String[] summary=detail.split("\n");
            for(int i=0;i<summary.length;i++)line(c,summary[i],130,399+i*30,i==0?17:13,212);
        }else details(c);
        for(int i=0;i<rows.length;i++){
            int y=nav.center(i);
            if(i==nav.selected){
                Path arrow=new Path();
                arrow.moveTo(284,y-12);arrow.lineTo(305,y);arrow.lineTo(284,y+12);
                arrow.lineTo(290,y);arrow.close();c.drawPath(arrow,paint);
            }
            String label=rows[i].label.toUpperCase(Locale.ROOT);
            paint.setTypeface(DsType.face(getContext(),true));
            paint.setTextSize(27);
            paint.setTextSize(27*Math.min(1,263/Math.max(1,paint.measureText(label))));
            c.drawText(label,446,y-(paint.ascent()+paint.descent())/2,paint);
            paint.setTypeface(DsType.face(getContext(),false));
        }
        if(back!=null)line(c,"B  Back",70,530,16,120);
        if(rows.length>0)line(c,"A  Select",548,530,16,154);
        c.restore();
    }
}
