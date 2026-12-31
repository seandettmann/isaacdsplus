package io.github.isaacrecomp;

import android.animation.ValueAnimator;
import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.SystemClock;
import android.provider.Settings;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.TextView;
import io.github.isaacrecomp.DsMenuArt.Label;
import io.github.isaacrecomp.DsMenuArt.Loop;
import io.github.isaacrecomp.DsMenuArt.Scene;
import java.io.IOException;
import java.io.InputStream;

/** Native focus and accessibility targets over the monochrome setup drawings. */
public final class DsSetupMenu extends ViewGroup {
    private final Button[] buttons = new Button[5];
    private final Label[] labels = new Label[5];
    private final View title;
    private final TextView detail;
    private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Paint sharp = new Paint();
    private final Rect source = new Rect(), dest = new Rect();
    private final DsMenuArt layout = new DsMenuArt();
    private Bitmap ink, qr, loops;
    private boolean triedLoops;
    private AlertDialog overlay;
    private Loop overlayLoop;
    private Scene scene = Scene.CHECK;
    private boolean paused, visible;
    private int frame, confirmKey, selected, rows, seconds = -1, percent = -1;
    private final Runnable tick = this::advance;

    public DsSetupMenu(Context context, AttributeSet attrs) {
        super(context, attrs);
        setWillNotDraw(false);
        setBackgroundColor(Color.BLACK);
        setLayoutDirection(LAYOUT_DIRECTION_LTR);
        sharp.setFilterBitmap(false);
        fallback.setTypeface(DsType.face(context,true));
        fallback.setColor(Color.WHITE);
        title = new View(context);
        title.setContentDescription(context.getString(R.string.menu_pause));
        title.setOnClickListener(v -> {
            paused = !paused;
            title.setContentDescription(getContext().getString(paused ? R.string.menu_play : R.string.menu_pause));
            schedule();
        });
        title.setFocusable(false);
        addView(title);
        detail = DsType.style(new TextView(context));
        detail.setGravity(Gravity.CENTER);
        detail.setTextColor(Color.WHITE);
        detail.setIncludeFontPadding(false);
        detail.setAccessibilityLiveRegion(ACCESSIBILITY_LIVE_REGION_POLITE);
        addView(detail);
        for (int i = 0; i < buttons.length; i++) {
            final int index = i;
            Button button = new Button(context, null, android.R.attr.borderlessButtonStyle);
            button.setBackground(null);
            button.setStateListAnimator(null);
            if (Build.VERSION.SDK_INT >= 26) button.setDefaultFocusHighlightEnabled(false);
            button.setOnFocusChangeListener((v, focused) -> { if (focused) select(index); });
            button.setOnHoverListener((v, event) -> {
                if (event.getActionMasked() == MotionEvent.ACTION_HOVER_ENTER) select(index);
                return false;
            });
            buttons[i] = button;
            addView(button);
        }
    }

    private DsSteamPage steam;
    private final DsMenuAxis axis=new DsMenuAxis();

    void steam(DsSteamPage page){steam(page,null);}
    void steam(DsSteamPage page,Bitmap code){
        show(code==null?Scene.CLOUD:Scene.SCAN,page.heading,"",code);
        steam=page;
        title.setVisibility(GONE);
        detail.setVisibility(GONE);
    }
    boolean steamBack(){
        if(steam==null)return false;
        if(steam.back!=null)steam.back.run();
        return true;
    }
    void focus(int index){
        select(index);
        buttons[index].requestFocus();
    }
    boolean joystick(MotionEvent event){
        if(!event.isFromSource(android.view.InputDevice.SOURCE_JOYSTICK) || rows==0)return false;
        int step=axis.step(event.getAxisValue(MotionEvent.AXIS_HAT_Y),event.getAxisValue(MotionEvent.AXIS_Y));
        if(step!=0)focus(Math.max(0,Math.min(rows-1,selected+step)));
        return true;
    }
    private void words(Canvas c,DsMenuArt.Sheet src,String text,int x,int y,float size){
        if(ink.getWidth()!=2048 || !DsMenuArt.lettering(src,text,x,y,size,false))
            line(c,text,x,y,Math.round(48*size),554,false);
    }
    private void drawSteam(Canvas c){
        DsMenuArt.Sheet src=(sx,sy,sw,sh,x,y,w,h)->{
            source.set(sx,sy,sx+sw,sy+sh);dest.set(x,y,x+w,y+h);
            c.drawBitmap(ink,source,dest,paint);
        };
        if(steam.figure!=null && loadLoops())drawLoop(c,steam.figure);
        if(qr!=null)c.drawBitmap(qr,null,new Rect(80,127,546,593),sharp);
        boolean consent=steam.checks!=null;
        words(c,src,steam.heading,620,consent?66:152,1.12f);
        for(int i=0;i<steam.details.length;i++){
            String text=steam.details[i];
            if(i==0 || !consent)words(c,src,text,620,consent?129:235+i*48,.55f);
            else words(c,src,text,674,steam.center(i-1,rows)+45,.46f);
        }
        if(percent>=0){
            paint.setColor(Color.DKGRAY);c.drawRect(621,316,1171,325,paint);
            paint.setColor(Color.WHITE);c.drawRect(621,316,621+Math.min(100,percent)*5.5f,325,paint);
        }
        for(int i=0;i<rows;i++){
            int y=center(i);
            if(i==selected){
                if(ink.getWidth()==2048)src.draw(frame*60,1700,60,60,554,y-25,50,50);
                else line(c,">",565,y,38,40,false);
            }
            boolean check=consent && i<steam.checks.length;
            if(check){
                paint.setColor(Color.WHITE);paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(4);paint.setStrokeCap(Paint.Cap.ROUND);
                android.graphics.Path path=new android.graphics.Path();
                path.moveTo(623,y-15);path.lineTo(652,y-16);path.lineTo(654,y+14);
                path.lineTo(624,y+16);path.close();
                if(steam.checks[i]){
                    path.moveTo(628,y-1);path.lineTo(637,y+8);path.lineTo(658,y-22);
                }
                c.drawPath(path,paint);paint.setStyle(Paint.Style.FILL);
            }
            words(c,src,buttons[i].getContentDescription().toString(),check?675:620,y,check?.65f:.78f);
        }
    }

    void show(Scene next, String description, String message, Bitmap code) {
        if (scene != next) seconds = -1;
        steam=null;
        title.setVisibility(VISIBLE);
        detail.setVisibility(VISIBLE);
        scene = next;
        qr = code;
        percent = -1;
        confirmKey = selected = rows = 0;
        for (Button button : buttons) {
            button.setOnClickListener(null);
            button.setVisibility(GONE);
        }
        detail.setText(message);
        detail.setMinimumHeight(1);
        detail.setContentDescription(message.isEmpty() ? description : description + ". " + message);
        setVisibility(VISIBLE);
        schedule();
        requestLayout();
        invalidate();
    }

    void action(Label label, String text, Runnable action) {
        int index = rows++;
        labels[index] = label;
        Button button = buttons[index];
        button.setContentDescription(text);
        button.setOnClickListener(v -> { if (isShown()) action.run(); });
        button.setVisibility(VISIBLE);
        if (index == 0) button.requestFocus();
    }

    void progress(int value) {
        percent = value;
        detail.setContentDescription("Downloading game files, " + value + "%");
        invalidate();
    }

    void countdown(int remaining) {
        if (seconds == remaining) return;
        seconds = remaining;
        invalidate();
    }

    @Override public boolean onInterceptTouchEvent(MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
            for (int i = 0; i < rows; i++) {
                buttons[i].getHitRect(dest);
                if (dest.contains((int) event.getX(), (int) event.getY())) select(i);
            }
        }
        return false;
    }

    private void select(int index) {
        if (selected != index) confirmKey = 0;
        selected = index;
        invalidate();
    }

    boolean canCancel() { return rows > 0 && labels[rows - 1] == Label.CANCEL; }

    boolean handleKey(KeyEvent event) {
        if(steam!=null && (event.getKeyCode()==KeyEvent.KEYCODE_BUTTON_B || event.getKeyCode()==KeyEvent.KEYCODE_BACK)){
            if(event.getAction()==KeyEvent.ACTION_UP && !event.isCanceled())steamBack();
            return true;
        }
        if (rows == 0) return false;
        int key = event.getKeyCode();
        if (key == KeyEvent.KEYCODE_DPAD_UP || key == KeyEvent.KEYCODE_DPAD_DOWN) {
            if (event.getAction() == KeyEvent.ACTION_DOWN) {
                int delta = key == KeyEvent.KEYCODE_DPAD_DOWN ? 1 : -1;
                select(Math.max(0, Math.min(rows - 1, selected + delta)));
                buttons[selected].requestFocus();
            }
            return true;
        }
        if (key == KeyEvent.KEYCODE_BUTTON_A || key == KeyEvent.KEYCODE_DPAD_CENTER
                || key == KeyEvent.KEYCODE_ENTER) {
            if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) {
                confirmKey = key;
            } else if (event.getAction() == KeyEvent.ACTION_UP && confirmKey == key) {
                confirmKey = 0;
                if (!event.isCanceled()) buttons[selected].performClick();
            }
            return true;
        }
        return false;
    }

    private int px(int units) { return Math.round(units * layout.scale); }
    private int headerY(int units) { return Math.round(layout.top + units * layout.scale * layout.headerScale); }
    private static int exact(int value) { return MeasureSpec.makeMeasureSpec(value, MeasureSpec.EXACTLY); }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        int w = MeasureSpec.getSize(widthSpec), h = MeasureSpec.getSize(heightSpec);
        setMeasuredDimension(w, h);
        layout.resize(w, h, getResources().getDisplayMetrics().density, scene, rows);
        if(steam!=null){
            for(int i=0;i<rows;i++)buttons[i].measure(exact(px(670)),exact(px(72)));
            return;
        }
        title.measure(exact(px(660)), exact(px(260)));
        int available = rows == 0 ? px(260) : layout.firstCenter - layout.rowHeight / 2 - headerY(388);
        int size = Math.max(1, px(28));
        do {
            detail.setTextSize(TypedValue.COMPLEX_UNIT_PX, size);
            detail.measure(exact(px(646)), MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
            size--;
        } while (detail.getMeasuredHeight() > available && size > px(14));
        for (int i = 0; i < rows; i++) buttons[i].measure(exact(px(668)), exact(layout.rowHeight));
    }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int left = Math.round(layout.left + 565 * layout.scale);
        if(steam!=null){
            for(int i=0;i<rows;i++){
                int y=Math.round(layout.top+layout.scale*center(i));
                buttons[i].layout(left,y-px(36),left+px(670),y+px(36));
            }
            return;
        }
        title.layout(left, headerY(62), left + title.getMeasuredWidth(), headerY(322));
        int top = headerY(388);
        detail.layout(left, top, left + detail.getMeasuredWidth(), top + detail.getMeasuredHeight());
        top = layout.firstCenter - layout.rowHeight / 2;
        for (int i = 0; i < rows; i++, top += layout.rowHeight)
            buttons[i].layout(left, top, left + buttons[i].getMeasuredWidth(), top + layout.rowHeight);
    }

    private int center(int row) {
        if(steam!=null)return steam.center(row,rows);
        return Math.round((layout.firstCenter + row * layout.rowHeight - layout.top) / layout.scale);
    }

    // The checked-in DS+ drawing is also usable without the optional local sheet.
    private final Paint fallback = new Paint(Paint.ANTI_ALIAS_FLAG);
    private void line(Canvas canvas, String text, int x, int y, int size, int width, boolean center) {
        fallback.setTextSize(size);
        fallback.setTextScaleX(1);
        fallback.setTextScaleX(Math.min(1, width / Math.max(1, fallback.measureText(text))));
        fallback.setTextAlign(center ? Paint.Align.CENTER : Paint.Align.LEFT);
        canvas.drawText(text, x, y + size * .32f, fallback);
    }

    private void drawBundled(Canvas canvas, DsMenuArt.Sheet sheet, boolean legacyFigures) {
        int strip = 684 + frame * 228;
        sheet.draw(600, 0, 624, 96, 675, 78, 432, 66);
        sheet.draw(0, strip, 768, 228, 608, 143, 480, 143);
        sheet.draw(768, strip, 180, 120, 1090, 180, 113, 75);
        if (legacyFigures && scene != Scene.SCAN) sheet.draw(0, 0, 600, 684, 105, 125, 410, 468);
        if (scene.heading != null) line(canvas, scene.heading.text, 894,
                Math.round(scene.headingY() * layout.headerScale), Math.round(48 * layout.headerScale), 605, true);
        if (scene == Scene.SCAN) {
            line(canvas, "Approve on your phone", 894, 443, 36, 580, true);
            if (seconds >= 0) line(canvas, "Code expires in " + seconds + "s", 894, 497, 34, 580, true);
        } else if (scene == Scene.CONNECT && seconds >= 0) {
            line(canvas, seconds + " seconds left", 894, 465, 38, 560, true);
        } else if (scene == Scene.DOWNLOAD && percent >= 0) {
            line(canvas, percent + "%", 1120, 478, 40, 140, true);
        }
        for (int i = 0; i < rows; i++) {
            int y = center(i);
            if (i == selected) sheet.draw(948, strip, 72, 84, 608, y - 28, 48, 56);
            if (scene == Scene.HOME)
                sheet.draw(600, 96 + 144 * i, 828, 144, 661, y - 48, 552, 96);
            else if (scene != Scene.EDITION) line(canvas, labels[i].text, 690, y, 48, 540, false);
        }
    }

    private boolean loadLoops() {
        if (!triedLoops) {
            triedLoops = true;
            try (InputStream stream = getContext().getAssets().open("ds_setup_loops.png")) {
                Bitmap sheet = BitmapFactory.decodeStream(stream);
                if (sheet != null && sheet.getWidth() == 2 * Loop.SIZE
                        && sheet.getHeight() == Loop.values().length * Loop.SIZE) loops = sheet;
            } catch (IOException absent) {
                // Source-only builds retain the bundled drawings.
            }
        }
        return loops != null;
    }

    // Keep native dialogs and their focus, account, consent and cancellation handling.
    void beside(AlertDialog dialog, Loop loop) {
        Window window = dialog.getWindow();
        if (window == null || !loadLoops()) {
            dialog.show();
            return;
        }
        android.util.DisplayMetrics metrics = getResources().getDisplayMetrics();
        int width = getWidth() > 0 ? getWidth() : metrics.widthPixels;
        int height = getHeight() > 0 ? getHeight() : metrics.heightPixels;
        if (width < height || width * .54f < 320 * metrics.density) {
            // Compact windows cannot fit a second column. Keep the full dialog width.
            LoopIcon icon = new LoopIcon(loop);
            dialog.setIcon(icon);
            dialog.setOnDismissListener(d -> icon.stop());
            dialog.show();
            return;
        }
        overlay = dialog;
        overlayLoop = loop;
        window.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        dialog.show();
        window.setLayout(Math.round(width * .54f), WindowManager.LayoutParams.WRAP_CONTENT);
        window.setDimAmount(0f);
        dialog.setOnDismissListener(d -> {
            if (overlay != dialog) return;
            overlay = null;
            overlayLoop = null;
            schedule();
            invalidate();
        });
        setVisibility(VISIBLE);
        schedule();
        invalidate();
    }

    // Use the same uptime phase in compact dialogs without allocating extra bitmaps.
    private final class LoopIcon extends Drawable {
        private final Loop loop;
        private final Paint brush = new Paint(Paint.FILTER_BITMAP_FLAG);
        private final Rect tile = new Rect();
        private final Runnable repaint = this::invalidateSelf;
        private boolean stopped;

        LoopIcon(Loop loop) { this.loop = loop; }
        @Override public int getIntrinsicWidth() { return Math.round(40 * DsSetupMenu.this.getResources().getDisplayMetrics().density); }
        @Override public int getIntrinsicHeight() { return getIntrinsicWidth(); }
        @Override public void setAlpha(int alpha) { brush.setAlpha(alpha); }
        @Override public void setColorFilter(ColorFilter filter) { brush.setColorFilter(filter); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
        @Override public void draw(Canvas canvas) {
            long now = SystemClock.uptimeMillis();
            boolean animate = !stopped && !paused && motionEnabled();
            int x = (animate ? Loop.frame(now) : frame) * Loop.SIZE;
            int y = loop.row * Loop.SIZE;
            tile.set(x, y, x + Loop.SIZE, y + Loop.SIZE);
            canvas.drawBitmap(loops, tile, getBounds(), brush);
            unscheduleSelf(repaint);
            if (animate) scheduleSelf(repaint, now + Loop.delay(now));
        }
        void stop() {
            stopped = true;
            unscheduleSelf(repaint);
        }
    }

    private void drawLoop(Canvas canvas, Loop loop) {
        int x = frame * Loop.SIZE, y = loop.row * Loop.SIZE;
        source.set(x, y, x + Loop.SIZE, y + Loop.SIZE);
        dest.set(30, 97, 556, 623);
        canvas.drawBitmap(loops, source, dest, paint);
    }

    @Override protected void onDraw(Canvas canvas) {
        if (layout.scale <= 0) return;
        if (ink == null) ink = BitmapFactory.decodeResource(getResources(), R.drawable.ds_setup_ink);
        canvas.save();
        canvas.translate(layout.left, layout.top);
        canvas.scale(layout.scale, layout.scale);
        if(steam!=null){drawSteam(canvas);canvas.restore();return;}
        if (overlayLoop != null) {
            drawLoop(canvas, overlayLoop);
            canvas.restore();
            return;
        }
        Loop loop = Loop.forScene(scene);
        boolean replaceFigure = loop != null && loadLoops();
        DsMenuArt.Sheet sheet = (sx, sy, sw, sh, x, y, w, h) -> {
            source.set(sx, sy, sx + sw, sy + sh);
            // Compress only the heading area, never the character, QR or action rows.
            if (layout.headerScale < 1 && x >= 565 && y + h <= 415 && w >= 100) {
                y = Math.round(y * layout.headerScale);
                h = Math.round(h * layout.headerScale);
            }
            dest.set(x, y, x + w, y + h);
            canvas.drawBitmap(ink, source, dest, paint);
        };
        if (ink.getWidth() == 2048) {
            DsMenuArt.draw(sheet, scene, frame, rows == 0 ? -1 : center(selected), seconds, percent, !replaceFigure);
            if (scene != Scene.EDITION) {
                for (int i = 0; i < rows; i++) DsMenuArt.label(sheet, labels[i], 654, center(i));
            }
        } else {
            drawBundled(canvas, sheet, !replaceFigure);
        }
        if (replaceFigure) drawLoop(canvas, loop);
        if (scene == Scene.CLOUD && (ink.getWidth() != 2048 ||
                !DsMenuArt.lettering(sheet, "Reading Steam Cloud…", 894, 380, 1f, true)))
            line(canvas, "Reading Steam Cloud…", 894, 380, 48, 605, true);
        if (scene == Scene.EDITION) {
            int heading = Math.round(353 * layout.headerScale);
            boolean originalInk = ink.getWidth() == 2048;
            if (!originalInk || !DsMenuArt.lettering(sheet, "Choose an edition", 894, heading,
                    layout.headerScale, true))
                line(canvas, "Choose an edition", 894, heading, Math.round(42 * layout.headerScale), 570, true);
            for (int i = 0; i < rows; i++) {
                String name = buttons[i].getContentDescription().toString();
                if (!originalInk || !DsMenuArt.lettering(sheet, name, 686, center(i), .94f, false))
                    line(canvas, name, 686, center(i), 43, 548, false);
            }
        }
        if (qr != null) {
            dest.set(76, 126, 544, 594);
            canvas.drawBitmap(qr, null, dest, sharp);
        }
        if (scene == Scene.DOWNLOAD && percent >= 0) {
            paint.setColor(Color.WHITE);
            if (ink.getWidth() == 2048) {
                int x = 1102 + Integer.toString(percent).length() * 16 + 19;
                paint.setStyle(Paint.Style.FILL);
                canvas.drawCircle(x - 9, 468, 5, paint);
                canvas.drawCircle(x + 9, 488, 5, paint);
                paint.setStrokeWidth(5);
                canvas.drawLine(x - 11, 491, x + 11, 465, paint);
            }
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(5);
            canvas.drawRoundRect(636, 460, 1020, 496, 6, 6, paint);
            canvas.save();
            canvas.clipRect(640, 464, 640 + 376 * percent / 100, 492);
            for (int x = 624; x < 1016; x += 11) canvas.drawLine(x, 492, x + 16, 464, paint);
            canvas.restore();
        }
        canvas.restore();
    }

    private boolean motionEnabled() {
        if (Build.VERSION.SDK_INT >= 26) return ValueAnimator.areAnimatorsEnabled();
        return Settings.Global.getFloat(getContext().getContentResolver(),
                Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0;
    }

    private void advance() {
        if (visible && !paused && motionEnabled()) {
            long now = SystemClock.uptimeMillis();
            frame = Loop.frame(now);
            invalidate();
            postDelayed(tick, Loop.delay(now));
        }
    }

    Runnable motionChanged;

    boolean flyMotionEnabled() {
        return visible && hasWindowFocus() && !paused && motionEnabled();
    }

    private void schedule() {
        if (motionChanged != null) motionChanged.run();
        removeCallbacks(tick);
        boolean active = overlay != null ? overlay.isShowing() : hasWindowFocus() && scene != Scene.SCAN;
        if (active) advance();
    }

    @Override public void onVisibilityAggregated(boolean isVisible) {
        super.onVisibilityAggregated(isVisible);
        visible = isVisible;
        schedule();
    }

    @Override public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (!hasFocus) confirmKey = 0;
        schedule();
    }

    @Override protected void onDetachedFromWindow() {
        removeCallbacks(tick);
        super.onDetachedFromWindow();
    }
}
