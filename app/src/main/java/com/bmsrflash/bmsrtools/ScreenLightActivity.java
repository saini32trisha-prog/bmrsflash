package com.bmsrflash.bmsrtools;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;

public class ScreenLightActivity extends Activity {
    private static final int[] COLORS = {0xFFFFFFFF, 0xFFFFD9A0, 0xFFFF3B30,
            0xFF34C759, 0xFF2F7BFF, 0xFFAF52DE};
    private static final String[] NAMES = {"White", "Warm", "Red", "Green", "Blue", "Purple"};
    private LinearLayout root;

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        WindowManager.LayoutParams lp = getWindow().getAttributes();
        lp.screenBrightness = 1f;
        getWindow().setAttributes(lp);

        root = new LinearLayout(this);
        root.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        root.setBackgroundColor(COLORS[0]);
        root.setFitsSystemWindows(true);
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER);
        row.setBackground(Ui.shape(this, Ui.CARD, Ui.LINE, 32));
        int p = Ui.dp(this, 8);
        row.setPadding(p, p, p, p);
        for (int i = 0; i < COLORS.length; i++) {
            final int color = COLORS[i];
            View dot = new View(this);
            dot.setContentDescription(NAMES[i]);
            Ui.clickable(dot, color, Ui.LINE, 22, () -> {
                // white is free; other colors need a pass or Pro
                if (color == COLORS[0] || new Entitlements(this).has(Catalog.Feature.COLOR))
                    root.setBackgroundColor(color);
                else startActivity(new Intent(this, StoreActivity.class));
            });
            LinearLayout.LayoutParams s = new LinearLayout.LayoutParams(Ui.dp(this, 40), Ui.dp(this, 40));
            s.setMargins(p / 2, 0, p / 2, 0);
            row.addView(dot, s);
        }
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-2, -2);
        rp.bottomMargin = Ui.dp(this, 32);
        root.addView(row, rp);
        setContentView(root);
    }

    @Override protected void onResume() {
        super.onResume();
        if (!new Entitlements(this).has(Catalog.Feature.COLOR)) root.setBackgroundColor(COLORS[0]);
    }
}
