package io.github.isaacrecomp;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.StateListDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;

/** Same OFL Kalam subsets as Atlas. Android supplies missing glyphs. */
final class DsType {
    private static final Typeface[] faces = new Typeface[2];
    static synchronized Typeface face(Context context, boolean bold) {
        int i = bold ? 1 : 0;
        if (faces[i] == null) {
            faces[i] = Typeface.createFromAsset(context.getAssets(),
                    bold ? "ds/Kalam-Bold.ttf" : "ds/Kalam-Regular.ttf");
        }
        return faces[i];
    }

    static <T extends TextView> T style(T view) {
        view.setTypeface(face(view.getContext(), view instanceof Button ||
                (view.getTypeface() != null && view.getTypeface().isBold())));
        return view;
    }

    // Leave check marks, editing affordances and system pickers alone.
    static void arrowFocus(View view) {
        if (android.os.Build.VERSION.SDK_INT >= 26) view.setDefaultFocusHighlightEnabled(false);
        int inset=Math.round(26*view.getResources().getDisplayMetrics().density);
        int top=view.getPaddingTop(), bottom=view.getPaddingBottom();
        StateListDrawable state=new StateListDrawable();
        Drawable marker=new Drawable() {
            private final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Path arrow=new Path();
            @Override public void draw(Canvas c) {
                float y=getBounds().exactCenterY(), x=inset*.5f, r=inset*.28f;
                ink.setColor(Color.WHITE);
                arrow.reset();
                arrow.moveTo(x-r,y-r); arrow.lineTo(x+r,y);
                arrow.lineTo(x-r,y+r); arrow.lineTo(x-r*.5f,y); arrow.close();
                c.drawPath(arrow,ink);
            }
            @Override public void setAlpha(int a) { ink.setAlpha(a); }
            @Override public void setColorFilter(ColorFilter f) { ink.setColorFilter(f); }
            @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
        };
        state.addState(new int[]{android.R.attr.state_pressed},marker);
        state.addState(new int[]{android.R.attr.state_focused},marker);
        view.setBackground(state);
        view.setPadding(inset,top,inset,bottom);
        if(view instanceof Button) {
            Button button=(Button)view;
            button.setTextColor(new android.content.res.ColorStateList(
                    new int[][]{{-android.R.attr.state_enabled},{}},new int[]{0xff888888,Color.WHITE}));
            button.setStateListAnimator(null);
        }
    }

    static Button action(Context context) {
        Button button=style(new Button(context));
        arrowFocus(button);
        return button;
    }

    static ArrayAdapter<String> choices(Context context, String[] values) {
        return new ArrayAdapter<String>(context, android.R.layout.simple_spinner_item, values) {
            @Override public View getView(int i, View old, ViewGroup parent) {
                TextView current=style((TextView)super.getView(i, old, parent));
                current.setTextColor(Color.WHITE);
                return current;
            }
            @Override public View getDropDownView(int i, View old, ViewGroup parent) {
                return style((TextView)super.getDropDownView(i, old, parent));
            }
        };
    }

    private static void apply(View v) {
        if (v instanceof EditText) return;
        if (v instanceof TextView) style((TextView)v);
        if (v instanceof ViewGroup) {
            ViewGroup group = (ViewGroup)v;
            for (int i=0;i<group.getChildCount();i++) apply(group.getChildAt(i));
        }
    }

    static AlertDialog.Builder dialog(Context context) {
        return new AlertDialog.Builder(context) {
            @Override public AlertDialog create() {
                AlertDialog dialog = super.create();
                dialog.setOnShowListener(ignored -> {
                    if (dialog.getWindow()!=null) apply(dialog.getWindow().getDecorView());
                    ListView list = dialog.getListView();
                    if (list!=null) list.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->apply(v));
                });
                return dialog;
            }
        };
    }
}
