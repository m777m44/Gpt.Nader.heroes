package com.nadir.agent;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.HashMap;
import java.util.Map;

/** أدوات بناء واجهة: خطوط، زوايا، تدرجات، نصوص */
final class Ui {
    private Ui() { }

    private static final Map<String, Typeface> FONTS = new HashMap<String, Typeface>();

    static int px(Context c, float dp) {
        return Math.round(dp * c.getResources().getDisplayMetrics().density);
    }

    static Typeface font(Context c, String file) {
        Typeface t = FONTS.get(file);
        if (t == null) {
            try {
                t = Typeface.createFromAsset(c.getAssets(), "fonts/" + file);
            } catch (Throwable e) {
                t = Typeface.DEFAULT;
            }
            FONTS.put(file, t);
        }
        return t;
    }

    static Typeface regular(Context c) { return font(c, "Tajawal-Regular.ttf"); }
    static Typeface medium(Context c) { return font(c, "Tajawal-Medium.ttf"); }
    static Typeface bold(Context c) { return font(c, "Tajawal-Bold.ttf"); }
    static Typeface xbold(Context c) { return font(c, "Tajawal-ExtraBold.ttf"); }
    static Typeface mono() { return Typeface.MONOSPACE; }

    static GradientDrawable round(Context c, int color, float rDp) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setColor(color);
        d.setCornerRadius(px(c, rDp));
        return d;
    }

    static GradientDrawable card(Context c, int color, float rDp, int stroke) {
        GradientDrawable d = round(c, color, rDp);
        d.setStroke(Math.max(1, px(c, 1f)), stroke);
        return d;
    }

    static GradientDrawable grad(Context c, int from, int to, float rDp) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{from, to});
        d.setCornerRadius(px(c, rDp));
        return d;
    }

    static GradientDrawable gradV(Context c, int from, int to, float rDp) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{from, to});
        d.setCornerRadius(px(c, rDp));
        return d;
    }

    static Drawable ripple(Drawable content, int color) {
        return new RippleDrawable(ColorStateList.valueOf(color), content, null);
    }

    static TextView text(Context c, CharSequence s, float sp, int color, Typeface tf) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setTypeface(tf);
        t.setIncludeFontPadding(false);
        t.setLineSpacing(px(c, 5), 1f);
        return t;
    }

    static TextView label(Context c, CharSequence s) {
        return text(c, s, 13f, Theme.MUTED, medium(c));
    }

    static TextView title(Context c, CharSequence s, float sp) {
        return text(c, s, sp, Theme.TEXT, bold(c));
    }

    static LinearLayout box(Context c, int orientation) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(orientation);
        return l;
    }

    static LinearLayout vbox(Context c) { return box(c, LinearLayout.VERTICAL); }
    static LinearLayout hbox(Context c) { return box(c, LinearLayout.HORIZONTAL); }

    static LinearLayout.LayoutParams lp(int w, int h) {
        return new LinearLayout.LayoutParams(w, h);
    }

    static LinearLayout.LayoutParams lp(int w, int h, float weight) {
        return new LinearLayout.LayoutParams(w, h, weight);
    }

    static LinearLayout.LayoutParams match() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    static View spacer(Context c, float dp) {
        View v = new View(c);
        v.setLayoutParams(lp(1, px(c, dp)));
        return v;
    }

    static View hspacer(Context c, float dp) {
        View v = new View(c);
        v.setLayoutParams(lp(px(c, dp), 1));
        return v;
    }

    static View line(Context c, float dpHeight, int color, float radius) {
        View v = new View(c);
        v.setBackground(round(c, color, radius));
        v.setLayoutParams(lp(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, px(c, dpHeight))));
        return v;
    }

    static ImageView icon(Context c, int res, int tint, float sizeDp) {
        ImageView iv = new ImageView(c);
        iv.setImageResource(res);
        iv.setColorFilter(tint);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setLayoutParams(lp(px(c, sizeDp), px(c, sizeDp)));
        return iv;
    }

    /** زر دائري بلون التمييز المتدرج مع أيقونة */
    static LinearLayout circleButton(Context c, int res, int tint, float sizeDp, float radiusDp) {
        LinearLayout b = new LinearLayout(c);
        b.setOrientation(LinearLayout.VERTICAL);
        b.setGravity(Gravity.CENTER);
        b.setBackground(ripple(grad(c, Theme.accent, Theme.accent2(), radiusDp), Theme.withAlpha(0xFFFFFFFF, 0.25f)));
        b.setLayoutParams(lp(px(c, sizeDp), px(c, sizeDp)));
        ImageView iv = new ImageView(c);
        iv.setImageResource(res);
        iv.setColorFilter(tint);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        LinearLayout.LayoutParams p = lp(px(c, sizeDp * 0.44f), px(c, sizeDp * 0.44f));
        iv.setLayoutParams(p);
        b.addView(iv);
        b.setClickable(true);
        return b;
    }

    static void pad(View v, Context c, float l, float t, float r, float b) {
        v.setPadding(px(c, l), px(c, t), px(c, r), px(c, b));
    }

    static void pad(View v, Context c, float all) {
        pad(v, c, all, all, all, all);
    }
}
