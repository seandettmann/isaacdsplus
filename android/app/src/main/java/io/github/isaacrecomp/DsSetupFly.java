package io.github.isaacrecomp;

import android.app.Activity;
import android.app.Presentation;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.hardware.display.DisplayManager;
import android.view.Display;
import android.view.View;
import android.view.WindowManager;

/** Decorative Thor setup display. Never takes focus or handles input. */
final class DsSetupFly implements DisplayManager.DisplayListener {
    private final Activity host;
    private final DsSetupMenu menu;
    private final DisplayManager displays;
    private Presentation screen;
    private View view;
    private boolean active;
    private final DsFlyMotion motion = new DsFlyMotion();

    DsSetupFly(Activity host, DsSetupMenu menu) {
        this.host = host;
        this.menu = menu;
        displays = host.getSystemService(DisplayManager.class);
    }

    void start() {
        if (active || displays == null) return;
        active = true;
        displays.registerDisplayListener(this, null);
        menu.motionChanged = this::menuChanged;
        refresh();
    }

    void stop() {
        if (!active) return;
        active = false;
        menu.motionChanged = null;
        displays.unregisterDisplayListener(this);
        close();
    }

    @Override public void onDisplayAdded(int id) { refresh(); }
    @Override public void onDisplayRemoved(int id) { refresh(); }
    @Override public void onDisplayChanged(int id) { refresh(); }

    private void refresh() {
        if (!active) return;
        Display target = null;
        int primary = host.getWindowManager().getDefaultDisplay().getDisplayId();
        for (Display d : displays.getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION)) {
            if (!d.isValid() || d.getDisplayId() == primary || d.getState() != Display.STATE_ON) continue;
            if (target != null) { close(); return; }
            target = d;
        }
        if (target == null || !menu.isShown()) { close(); return; }
        if (screen != null && screen.getDisplay().getDisplayId() == target.getDisplayId()) return;
        close();
        try {
            Presentation next = new Presentation(host, target);
            next.getWindow().addFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                    | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                    | WindowManager.LayoutParams.FLAG_FULLSCREEN);
            view = new View(next.getContext()) {
                private final Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG);
                @Override protected void onDraw(Canvas canvas) {
                    canvas.drawColor(Color.BLACK);
                    float scale = Math.min(getWidth(), getHeight()) / 480f;
                    canvas.save();
                    canvas.translate(getWidth() / 2f + motion.x * scale, getHeight() / 2f + motion.y * scale);
                    canvas.scale(scale, scale);
                    canvas.rotate(motion.angle);
                    ink.setColor(Color.WHITE);
                    ink.setStyle(Paint.Style.STROKE);
                    ink.setStrokeWidth(3.2f);
                    canvas.scale(motion.wings, 1f);
                    canvas.drawOval(-17, -21, -2, -3, ink);
                    canvas.drawOval(2, -21, 18, -3, ink);
                    ink.setStyle(Paint.Style.FILL);
                    canvas.drawCircle(0, 1, 10, ink);
                    canvas.restore();
                }
            };
            next.setContentView(view);
            screen = next;
            next.setOnDismissListener(dialog -> { if (screen == next) clear(); });
            next.show();
            schedule();
        } catch (WindowManager.InvalidDisplayException | SecurityException unavailable) {
            close();
        }
    }

    private void clear() {
        if (view != null) view.removeCallbacks(tick);
        view = null;
        screen = null;
    }

    private void close() {
        Presentation old = screen;
        clear();
        if (old != null && old.isShowing()) old.dismiss();
    }

    private final Runnable tick = this::advance;

    private void advance() {
        if (view == null || !menu.flyMotionEnabled()) return;
        motion.advance();
        view.invalidate();
        view.postDelayed(tick, 100);
    }

    private void menuChanged() {
        if (!menu.isShown()) close();
        else if (view == null) refresh();
        else schedule();
    }

    private void schedule() {
        if (view == null) return;
        view.removeCallbacks(tick);
        if (menu.flyMotionEnabled()) view.postDelayed(tick, 100);
    }
}
