package io.github.isaacrecomp;

import android.app.Presentation;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.hardware.display.DisplayManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.Display;
import android.view.Window;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.FrameLayout;
import android.content.SharedPreferences;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;

/** SDL owns gameplay. The title and Atlas overlays accept lower-display input. */
final class ThorPresentationController implements DisplayManager.DisplayListener {
    private static final String TAG = "IsaacFlashThor";
    private final IsaacActivity activity;
    // Shared across presentation reconnects. Never restart during gameplay gaps.
    private DsFlyMotion introFly = new DsFlyMotion();
    private final SharedPreferences titlePrefs;
    private final Random titleRandom = new Random();

    // Called only on the render thread, once per title visit. This preference
    // is independent of game saves, edition selection and gameplay RNG.
    int nextTitlePhoto() {
        if (titlePrefs == null) return 0;
        int state = DsTitlePhotos.next(titlePrefs.getInt("bag", 0), titleRandom);
        titlePrefs.edit().putInt("bag", state).apply();
        return 1 + DsTitlePhotos.index(state);
    }
    private final AtomicInteger titleAction = new AtomicInteger();
    private volatile DsTitleFocus titleFocus;
    int takeTitleAction(int optionsGeneration) {
        int action = titleAction.getAndSet(0);
        DsTitleFocus focus=titleFocus;
        if(!titleActive || focus==null)return 0;
        focus.options=optionsGeneration==generation;
        return action!=0 ? action : focus.lower() ? -1 : 0;
    }
    private volatile boolean titleActive;
    private int[] titleInk;
    private int titleEdition=-1, syncEdition=-1;

    void labels(int frameGeneration,int edition,int[] pixels){
        if(frameGeneration!=generation)return;
        if(edition<0) { titleActive=false; titleAction.set(0); }
        ui.post(()->{
            if(frameGeneration!=generation)return;
            titleActive=edition>=0;
            titleInk=pixels;
            if(edition>=0 && titleEdition!=edition){
                syncEdition=edition;
                DsCloudAuto.start(activity,edition);
            }
            titleEdition=edition;
            if(presentation!=null){
                if(edition<0)presentation.hideMenu();
                else presentation.showMenu();
            }
        });
    }
    boolean menuKey(android.view.KeyEvent event){
        event=DsThorKeys.translate(event);
        if(saves!=null)return saves.panel.key(event);
        return titleActive && presentation!=null && presentation.menu!=null && presentation.menu.key(event);
    }
    private DsSaveMenu saves;
    boolean picking(){return saves!=null && saves.picking();}
    boolean documentResult(int request,int result,android.content.Intent data){
        return saves!=null && saves.result(request,result,data);
    }
    private final DsMenuAxis menuAxis=new DsMenuAxis();
    private int returnToSettings;
    boolean menuMotion(android.view.MotionEvent event){
        if(!event.isFromSource(android.view.InputDevice.SOURCE_JOYSTICK))return false;
        float hat=event.getAxisValue(android.view.MotionEvent.AXIS_HAT_Y);
        float y=event.getAxisValue(android.view.MotionEvent.AXIS_Y);
        if(saves!=null){
            saves.panel.move(menuAxis.step(hat,y));
            return true;
        }
        if(!titleActive || presentation==null || presentation.menu==null)return false;
        float x=event.getAxisValue(android.view.MotionEvent.AXIS_X);
        DsTitleMenu menu=presentation.menu;
        int step=menu.focus.step(hat,x,y);
        boolean neutral=Math.abs(hat)<.35f && Math.abs(y)<.35f && Math.abs(x)<.35f;
        boolean taken=menu.motion(step,neutral);
        // Forward centered samples so SDL can release a previously held direction.
        return taken && !(neutral && Math.abs(event.getAxisValue(android.view.MotionEvent.AXIS_HAT_X))<.35f);
    }
    private void closeSaves(){
        if(saves==null)return;
        saves.panel.setVisibility(View.GONE);
        saves.panel.clear();
        if(presentation!=null && presentation.getWindow()!=null)
            presentation.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
        saves.close();
        saves=null;
    }
    private final DisplayManager manager;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private Preview presentation;
    private volatile int height;
    private static final AtomicInteger NEXT_GENERATION = new AtomicInteger();
    private volatile int generation = NEXT_GENERATION.incrementAndGet();
    private int acknowledgedToken;
    private long clearSerial; // invalidates an in-flight draw when a clear frame arrives
    private long acknowledgedAt;
    // Acknowledgement means the view drew the bitmap, not a compositor/scanout fence.
    private final Object lock = new Object();
    private Frame pending;
    private final DsFrameBuffer buffers = new DsFrameBuffer();
    private final DsDisplayRetry retry = new DsDisplayRetry();
    private final Runnable drainFrame = this::drain;
    private final Runnable reconnect = this::refresh;
    private void retryDisplay() {
        ui.removeCallbacks(reconnect);
        int delay = retry.nextDelayMs();
        if (delay > 0) ui.postDelayed(reconnect, delay);
    }
    int[] acquire(int expectedGeneration, int h) {
        synchronized(lock) {
            if (height != h || generation != expectedGeneration || posted || drawing) return null;
            return buffers.take(h);
        }
    }
    private boolean posted, drawing;
    boolean canAccept(int expectedGeneration){synchronized(lock){return height>0 && expectedGeneration==generation && !posted && !drawing;}}

    private static final class Frame {
        final int generation, token, w, h;
        final long clearSerial;
        final int[] pixels;
        Frame(int generation, int token, int w, int h, int[] pixels, long clearSerial) {
            this.clearSerial=clearSerial; this.generation=generation; this.token=token; this.w=w; this.h=h; this.pixels=pixels;
        }
    }
    ThorPresentationController(IsaacActivity activity) {
        this.activity=activity;
        titlePrefs = DsThorKeys.THOR ? activity.getSharedPreferences("ds_title_photos", Context.MODE_PRIVATE) : null;
        manager=(DisplayManager)activity.getSystemService(Context.DISPLAY_SERVICE);
    }
    private volatile AtomicInteger atlasTap = new AtomicInteger();

    // SDL polls without blocking the main thread. A negative reply requests a
    // fresh page for the new presentation. -1 means use upstream alone.
    int atlas(int op, int expected, int arrow, int[] pixels) {
        AtomicInteger taps=atlasTap;
        int current=generation;
        if (height==0) return -1;
        if (expected!=current) return -1-current;
        if (op==0) return taps.getAndSet(0);
        ui.post(() -> {
            if (generation!=expected || presentation==null) return;
            Window window=presentation.getWindow();
            if (window==null) return;
            presentation.atlasView.display(pixels,arrow);
            if (pixels!=null) window.clearFlags(WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE);
            else if (!titleActive) window.addFlags(WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE);
        });
        return 1;
    }

    int previewHeight() { return height; }
    int generation() { return generation; }
    boolean frameReady(int expectedGeneration, int token) {
        synchronized(lock) {
            long age=SystemClock.elapsedRealtime()-acknowledgedAt;
            return height>0 && expectedGeneration==generation && token>0 && acknowledgedToken==token && age>=0 && age<=350;
        }
    }
    private void invalidateFrames() {
        synchronized(lock) {
            ui.removeCallbacks(drainFrame);
            posted=false; height=0; generation=NEXT_GENERATION.incrementAndGet();
            pending=null; buffers.clear(); clearSerial++; acknowledgedToken=0; acknowledgedAt=0;
        }
    }
    void start() {
        if (retry.active() || manager == null) return;
        retry.start();
        manager.registerDisplayListener(this, ui);
        refresh();
    }
    void stop() {
        if(retry.active() && saves==null)DsCloudAuto.start(activity,syncEdition);
        if (retry.active() && manager != null) manager.unregisterDisplayListener(this);
        retry.stop(); ui.removeCallbacks(reconnect);
        close();
    }
    private void close() {
        closeSaves();
        titleActive=false;titleAction.set(0);titleInk=null;titleFocus=null;
        invalidateFrames();
        // Old views may receive a final ACTION_UP after a display swap.
        atlasTap=new AtomicInteger();
        Preview old=presentation;
        presentation=null;
        if(old!=null) {
            old.setOnDismissListener(null);
            try { old.dismiss(); }
            catch(IllegalArgumentException e) { Log.w(TAG,"Display already removed",e); }
        }
    }
    @Override public void onDisplayAdded(int id) { retry.attached(); refresh(); }
    @Override public void onDisplayRemoved(int id) { refresh(); }
    @Override public void onDisplayChanged(int id) { refresh(); }
    @SuppressWarnings("deprecation")
    private void refresh() {
        if(!retry.active()) return;
        ui.removeCallbacks(reconnect);
        int primary=activity.getWindowManager().getDefaultDisplay().getDisplayId();
        Display target=null;
        for(Display d:manager.getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION)) {
            if(!d.isValid() || d.getDisplayId()==primary || d.getState()!=Display.STATE_ON) continue;
            // Do not guess between multiple external displays.
            if(target!=null) { Log.w(TAG,"Multiple eligible displays; preview disabled"); close(); return; }
            target=d;
        }
        if(target==null) {
            // During wake the panel can lag the Activity without a second callback.
            boolean expected = DsThorKeys.THOR || presentation!=null;
            close();
            if(expected) retryDisplay();
            return;
        }
        DisplayMetrics metrics=new DisplayMetrics(); target.getRealMetrics(metrics);
        if(metrics.widthPixels<=0 || metrics.heightPixels<=0) { close(); retryDisplay(); return; }
        int h=Math.round(640f*metrics.heightPixels/metrics.widthPixels);
        if(h<240 || h>960) { Log.w(TAG,"Unsupported preview aspect ratio"); close(); return; }
        if(presentation!=null && presentation.getDisplay().getDisplayId()==target.getDisplayId() && height==h && presentation.isShowing()) return;
        close();
        try {
            Preview next=new Preview(activity,target);
            next.setOnDismissListener(dialog -> {
                if(presentation==next) { close(); retryDisplay(); }
            });
            next.show();
            presentation=next;
            height=h;
            Log.i(TAG,"Preview attached to display "+target.getDisplayId()+" at 640x"+h);
        } catch(RuntimeException e) { Log.w(TAG,"Presentation unavailable",e); close(); retryDisplay(); }
    }
    // Bounded latest-frame mailbox: never queue an unbounded stream of bitmap updates.
    void submit(int frameGeneration,int token,int w,int h,int[] pixels) {
        if(height==0) return;
        if(pixels!=null && (w!=640 || h!=height || pixels.length!=w*h)) return;
        synchronized(lock) {
            if(height==0 || frameGeneration!=generation || (pixels!=null && h!=height)) return;
            if(pixels==null || token<0) { clearSerial++; acknowledgedToken=0; acknowledgedAt=0; }
            pending=new Frame(frameGeneration,token,w,h,pixels,clearSerial);
            if(posted) return;
            posted=ui.post(drainFrame);
            if(!posted)pending=null;
        }
    }
    private void drain() {
        Frame f;
        synchronized(lock) { f=pending; pending=null; posted=false; drawing=true; }
        try {
            if(presentation==null || f==null || f.generation!=generation || (f.pixels!=null && f.h!=height)) return;
            if(!presentation.draw(f)) {
                synchronized(lock) { acknowledgedToken=0; acknowledgedAt=0; }
            }
        } catch(RuntimeException e) { Log.w(TAG,"Preview draw failed",e); close(); retryDisplay(); }
        finally {
            synchronized(lock) {
                if (f!=null && f.pixels!=null && f.generation==generation) buffers.release(f.pixels);
                drawing=false;
            }
        }
    }
    private final class Preview extends Presentation {
        private ImageView image, photo;
        private DsAtlasView atlasView;
        private DsTitleMenu menu;
        private DsSavePanel savePanel;
        private void hideMenu(){
            if(presentation==this)closeSaves();
            if(menu!=null && menu.getVisibility()==View.VISIBLE){
                titleFocus=null;
                menu.hide();
                if(getWindow()!=null)getWindow().addFlags(WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE);
            }
        }
        private boolean canOpen(){
            return presentation==this && showingPhoto && titleActive && titleEdition>=0 && !activity.isFinishing();
        }
        private boolean showingPhoto;
        private Bitmap bitmap;
        // Keep only the latest metadata. Never retain the submitted pixel array.
        private int drawGeneration, drawToken;
        private long drawSerial;
        private void acknowledgeDraw() {
            synchronized(lock) {
                if(presentation==this && drawGeneration==generation && drawSerial==clearSerial
                        && height>0 && drawToken>0) {
                    acknowledgedToken=drawToken;
                    acknowledgedAt=SystemClock.elapsedRealtime();
                }
                drawToken=0; // Unrelated redraws must not renew a stale frame.
            }
        }
        Preview(Context context,Display display) { super(context,display,android.R.style.Theme_Material_NoActionBar_Fullscreen); }
        @Override protected void onCreate(Bundle saved) {
            super.onCreate(saved);
            Window window=getWindow();
            if(window!=null) {
                window.addFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE | WindowManager.LayoutParams.FLAG_FULLSCREEN);
                window.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY |
                        View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION |
                        View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN |
                        View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
            }
            image=new ImageView(getContext()) {
                private final android.graphics.Paint ink =
                        new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
                private final Runnable tick = () -> {
                    if (introFly == null || !isShown()) return;
                    introFly.advance();
                    invalidate();
                };
                @Override protected void onDetachedFromWindow() {
                    removeCallbacks(tick);
                    super.onDetachedFromWindow();
                }
                @Override protected void onDraw(android.graphics.Canvas canvas) {
                    if (presentation==Preview.this && (introFly!=null || getDrawable()!=null)) retry.drawn();
                    if (introFly != null) {
                        DsSetupFly.drawFly(canvas, ink, introFly, getWidth(), getHeight());
                        removeCallbacks(tick);
                        postDelayed(tick, 100);
                        return;
                    }
                    super.onDraw(canvas);
                    if(getDrawable()!=null && photo.getVisibility()!=View.VISIBLE) acknowledgeDraw();
                }
            };
            image.setBackgroundColor(Color.BLACK); image.setScaleType(ImageView.ScaleType.FIT_CENTER);
            photo = new ImageView(getContext()) {
                @Override protected void onDraw(android.graphics.Canvas canvas) {
                    super.onDraw(canvas);
                    if (presentation==Preview.this && showingPhoto && getDrawable()!=null) retry.drawn();
                }
            };
            photo.setScaleType(ImageView.ScaleType.FIT_CENTER);
            photo.setVisibility(View.GONE);
            FrameLayout layers = new FrameLayout(getContext());
            layers.addView(image);
            layers.addView(photo);
            menu=new DsTitleMenu(getContext(),action->{
                if(canOpen() && saves==null)titleAction.compareAndSet(0,action);
            },this::openSaves,()->{
                if(canOpen()){
                    returnToSettings=1;
                    activity.startActivity(new android.content.Intent(activity,DsSettingsActivity.class));
                }
            },()->{
                if(canOpen()){
                    returnToSettings=3;
                    activity.startActivity(new android.content.Intent(activity,DsCocoonActivity.class));
                }
            });
            layers.addView(menu);
            savePanel=new DsSavePanel(getContext());
            savePanel.setVisibility(View.GONE);
            layers.addView(savePanel);
            atlasView=new DsAtlasView(getContext(),atlasTap);
            layers.addView(atlasView);
            setContentView(layers);
        }

        private void clearPhoto() {
            hideMenu();
            showingPhoto = false;
            photo.animate().cancel();
            photo.setVisibility(View.GONE);
            photo.setImageDrawable(null);
        }

        private void showPhoto(Frame f) {
            menu.photo(-1-f.token);
            clearPhoto();
            drawToken = 0;
            image.setImageDrawable(null);
            photo.setImageBitmap(Bitmap.createBitmap(f.pixels, f.w, f.h, Bitmap.Config.ARGB_8888));
            photo.setAlpha(0f);
            photo.setVisibility(View.VISIBLE);
            showingPhoto = true;
            showMenu();
            photo.animate().alpha(1f).setDuration(350).start();
        }
        private void openSaves(){
            if(!canOpen() || saves!=null)return;
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
            savePanel.setVisibility(View.VISIBLE);
            saves=new DsSaveMenu(activity,savePanel,titleEdition,()->{
                closeSaves();
                menu.settings();
            });
        }
        private void showMenu(){
            if(canOpen() && getWindow()!=null){
                savePanel.art(titleInk);
                menu.show();
                titleFocus=menu.focus;
                if(returnToSettings!=0){
                    menu.settings();
                    menu.move(returnToSettings);
                    returnToSettings=0;
                }
                if(activity.getIntent().getBooleanExtra("openSteamSettings",false) && saves==null){
                    activity.getIntent().removeExtra("openSteamSettings");
                    openSaves();
                    if(saves!=null)saves.openSteam();
                }
                titleInk=null;
                getWindow().clearFlags(WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE);
            }
        }
        boolean draw(Frame f) {
            if(image==null || !isShowing()) return false;
            if (f.pixels == null) {
                clearPhoto();
                drawToken = 0;
                image.setImageDrawable(null);
                return false;
            }
            if (introFly != null) {
                introFly = null;
                image.invalidate();
            }
            if (f.token < 0) {
                showPhoto(f);
                return false;
            }
            if(bitmap==null || bitmap.getWidth()!=f.w || bitmap.getHeight()!=f.h) {
                bitmap=Bitmap.createBitmap(f.w,f.h,Bitmap.Config.ARGB_8888);
            }
            bitmap.setPixels(f.pixels,0,f.w,0,0,f.w,f.h);
            if(image.getDrawable()==null || !(image.getDrawable() instanceof android.graphics.drawable.BitmapDrawable) || ((android.graphics.drawable.BitmapDrawable)image.getDrawable()).getBitmap()!=bitmap) image.setImageBitmap(bitmap);
            if (showingPhoto) {
                hideMenu();
                showingPhoto = false;
                photo.animate().cancel();
                photo.animate().alpha(0f).setDuration(300).withEndAction(() -> {
                    photo.setVisibility(View.GONE);
                    photo.setImageDrawable(null);
                    image.invalidate();
                }).start();
            }
            drawGeneration=f.generation;
            drawSerial=f.clearSerial;
            drawToken=f.token;
            image.invalidate();
            return true;
        }
    }
}
