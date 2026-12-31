package io.github.isaacrecomp;

import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import java.util.concurrent.atomic.AtomicInteger;

/** A letterboxed Atlas bitmap. Input stays in its 640 x 558 coordinate space. */
final class DsAtlasView extends View {
    private final AtomicInteger tap;
    private final Paint brush = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Rect src = new Rect(), dst = new Rect();
    private Bitmap page, ink;
    private int arrow = -1;
    private boolean touching;

    DsAtlasView(Context context, AtomicInteger tap) {
        super(context);
        this.tap=tap;
        setVisibility(GONE);
        setBackgroundColor(Color.BLACK);
        brush.setColor(Color.WHITE);
    }

    // The cursor uses only two 60 x 60 cells of a 2048-square sheet.
    @SuppressWarnings("deprecation")
    private Bitmap readArrow() {
        try (java.io.InputStream stream=getResources().openRawResource(R.drawable.ds_setup_ink)) {
            BitmapRegionDecoder decoder=BitmapRegionDecoder.newInstance(stream,false);
            if(decoder==null)return null;
            try {
                if(decoder.getWidth()!=2048 || decoder.getHeight()!=2048)return null;
                return decoder.decodeRegion(new Rect(0,1700,120,1760),null);
            } finally { decoder.recycle(); }
        } catch(java.io.IOException | android.content.res.Resources.NotFoundException | IllegalArgumentException e) {
            return null; // keep the drawn arrow when artwork is unavailable
        }
    }

    void display(int[] pixels, int position) {
        touching=false;
        tap.set(0);
        if (pixels==null) {
            setVisibility(GONE);
            page=null;
            ink=null;
            return;
        }
        if (page==null) {
            page=Bitmap.createBitmap(640,558,Bitmap.Config.ARGB_8888);
            ink=readArrow();
        }
        page.setPixels(pixels,0,640,0,0,640,558);
        arrow=position;
        setVisibility(VISIBLE);
        invalidate();
    }

    private float scale() { return Math.min(getWidth()/640f,getHeight()/558f); }

    @Override protected void onDraw(Canvas c) {
        if (page==null) return;
        float s=scale();
        c.save();
        c.translate((getWidth()-640*s)/2,(getHeight()-558*s)/2);
        c.scale(s,s);
        c.drawBitmap(page,0,0,brush);
        if (arrow>=0) {
            int x=arrow%640, y=arrow/640;
            long time=SystemClock.uptimeMillis();
            int frame=(int)(time/240%2);
            if (ink!=null) {
                src.set(60*frame,0,60*frame+60,60);
                dst.set(x-17,y-17,x+17,y+17);
                c.drawBitmap(ink,src,dst,brush);
            } else {
                brush.setStrokeWidth(6);
                brush.setStrokeCap(Paint.Cap.ROUND);
                c.drawLine(x-8+frame*3,y-10,x+7,y,brush);
                c.drawLine(x-8+frame*3,y+10,x+7,y,brush);
            }
            if (android.os.Build.VERSION.SDK_INT < 26 || android.animation.ValueAnimator.areAnimatorsEnabled()) postInvalidateDelayed(240-time%240);
        }
        c.restore();
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (e.getActionMasked()==MotionEvent.ACTION_DOWN) touching=true;
        if (e.getActionMasked()==MotionEvent.ACTION_CANCEL) touching=false;
        if (touching && e.getActionMasked()==MotionEvent.ACTION_UP) {
            touching=false;
            float s=scale();
            if(s<=0 || page==null || !isShown())return true;
            int x=(int)Math.floor((e.getX()-getWidth()/2f)/s+320);
            int y=(int)Math.floor((e.getY()-getHeight()/2f)/s+279);
            if (x>=0 && x<640 && y>=0 && y<558) tap.compareAndSet(0,1+y*640+x);
        }
        return true;
    }
}
