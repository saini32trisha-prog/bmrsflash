package com.bmsrflash.bmsrtools;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Shared look: dark background, rounded cards, amber accent. */
final class Ui {
    static final int BG = 0xFF0B0E17, CARD = 0xFF171C2B, LINE = 0xFF262D42;
    static final int ACCENT = 0xFFFFC940, TEXT = 0xFFF4F6FB, MUTED = 0xFF98A1BA;

    static int dp(Context c, float v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    static TextView text(Context c, String s, float sp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        return t;
    }

    static GradientDrawable shape(Context c, int fill, int stroke, float radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(c, radius));
        if (stroke != Color.TRANSPARENT) g.setStroke(dp(c, 1), stroke);
        return g;
    }

    static void clickable(View v, int fill, int stroke, float radius, Runnable action) {
        v.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33FFFFFF),
                shape(v.getContext(), fill, stroke, radius), new ColorDrawable(Color.WHITE)));
        v.setOnClickListener(x -> action.run());
        v.setClipToOutline(true);
    }

    static LinearLayout card(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        int p = dp(c, 18);
        l.setPadding(p, p, p, p);
        l.setBackground(shape(c, CARD, LINE, 20));
        return l;
    }

    static TextView button(Context c, String label, boolean primary, Runnable action) {
        TextView b = text(c, label, 15, primary ? BG : TEXT, true);
        b.setGravity(Gravity.CENTER);
        b.setMinHeight(dp(c, 48));
        b.setPadding(dp(c, 16), dp(c, 8), dp(c, 16), dp(c, 8));
        clickable(b, primary ? ACCENT : LINE, Color.TRANSPARENT, 14, action);
        return b;
    }

    static void add(LinearLayout parent, View child, int topMargin) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.topMargin = dp(parent.getContext(), topMargin);
        parent.addView(child, p);
    }

    /** Scrolling page that respects status and navigation bars (edge-to-edge). */
    @SuppressWarnings("deprecation")
    static LinearLayout page(Activity a) {
        ScrollView scroll = new ScrollView(a);
        scroll.setBackgroundColor(BG);
        scroll.setClipToPadding(false);
        scroll.setOnApplyWindowInsetsListener((v, i) -> {
            v.setPadding(i.getSystemWindowInsetLeft(), i.getSystemWindowInsetTop(),
                    i.getSystemWindowInsetRight(), i.getSystemWindowInsetBottom());
            return i;
        });
        LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        int p = dp(a, 20);
        body.setPadding(p, p, p, p);
        scroll.addView(body);
        a.setContentView(scroll);
        return body;
    }
}
