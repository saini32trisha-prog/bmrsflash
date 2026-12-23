package com.bmsrflash.bmsrtools;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputFilter;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.*;
import java.text.DateFormat;
import java.util.Date;

public class MainActivity extends Activity implements BillingManager.Listener {
    private Torch torch;
    private Entitlements owned;
    private BillingManager billing;
    private PowerButton power;
    private TextView status;
    private LinearLayout tools;
    private boolean running;
    private Catalog.Feature active; // premium mode currently flashing
    private int strobeHz = 6;

    private final Handler clock = new Handler(Looper.getMainLooper());
    private final Runnable expiryCheck = new Runnable() {
        @Override public void run() {
            if (active != null && !owned.has(active)) { off(); render(); }
            clock.postDelayed(this, 1000);
        }
    };

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        torch = new Torch(this);
        owned = new Entitlements(this);
        billing = BillingManager.get(this);

        LinearLayout body = Ui.page(this);
        Ui.add(body, Ui.text(this, getString(R.string.app_name), 26, Ui.TEXT, true), 0);
        status = Ui.text(this, "Tap to turn on", 14, Ui.MUTED, false);
        Ui.add(body, status, 4);

        power = new PowerButton(this);
        power.setOnClickListener(v -> {
            if (running) off();
            else if (torch.steady(true)) on(null, "Light is on");
            else noFlash();
        });
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(Ui.dp(this, 260), Ui.dp(this, 260));
        size.gravity = Gravity.CENTER_HORIZONTAL;
        body.addView(power, size);

        tools = new LinearLayout(this);
        tools.setOrientation(LinearLayout.VERTICAL);
        Ui.add(body, tools, 4);
        Ui.add(body, Ui.button(this, "Passes and Pro", true, this::openStore), 20);
    }

    private void render() {
        tools.removeAllViews();
        tool("SOS signal", "Emergency distress pattern. Always free.", "Start", () -> {
            if (torch.blink(Torch.morse("SOS"))) on(null, "Sending SOS"); else noFlash();
        });
        tool("Screen Light", "White screen lamp is free", "Open",
                () -> startActivity(new Intent(this, ScreenLightActivity.class)));
        premium(Catalog.Feature.STROBE, this::strobe);
        premium(Catalog.Feature.MORSE, this::morse);
    }

    private void premium(Catalog.Feature f, Runnable action) {
        boolean has = owned.has(f);
        String note = f.about;
        if (owned.isPro()) note += "\nIncluded in Pro";
        else if (has) note += "\nActive until " + DateFormat.getDateTimeInstance(
                DateFormat.MEDIUM, DateFormat.SHORT).format(new Date(owned.expiry(f)));
        tool(f.title, note, has ? "Start" : "Unlock", has ? action : this::openStore);
    }

    private void tool(String title, String note, String label, Runnable action) {
        LinearLayout card = Ui.card(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout words = new LinearLayout(this);
        words.setOrientation(LinearLayout.VERTICAL);
        Ui.add(words, Ui.text(this, title, 17, Ui.TEXT, true), 0);
        Ui.add(words, Ui.text(this, note, 13, Ui.MUTED, false), 4);
        card.addView(words, new LinearLayout.LayoutParams(0, -2, 1));
        card.addView(Ui.button(this, label, false, action));
        Ui.add(tools, card, 12);
    }

    private void strobe() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int p = Ui.dp(this, 24);
        box.setPadding(p, p, p, 0);
        TextView value = Ui.text(this, strobeHz + " flashes per second", 16, Ui.TEXT, true);
        SeekBar bar = new SeekBar(this);
        bar.setMax(10);
        bar.setProgress(strobeHz - 2);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int v, boolean user) {
                strobeHz = v + 2;
                value.setText(strobeHz + " flashes per second");
            }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {}
        });
        Ui.add(box, Ui.text(this, "Warning: flashing light can trigger seizures in people "
                + "with photosensitive epilepsy.", 13, Ui.MUTED, false), 0);
        Ui.add(box, value, 16);
        Ui.add(box, bar, 8);
        new AlertDialog.Builder(this).setTitle("Party Strobe").setView(box)
                .setPositiveButton("Start", (d, w) -> {
                    long half = 500 / strobeHz;
                    if (torch.blink(new long[]{half, half})) on(Catalog.Feature.STROBE, "Strobe running");
                    else noFlash();
                })
                .setNegativeButton("Cancel", null).show();
    }

    private void morse() {
        EditText input = new EditText(this);
        input.setHint("Your message");
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(60)});
        new AlertDialog.Builder(this).setTitle("Morse Messenger").setView(input)
                .setPositiveButton("Send", (d, w) -> {
                    long[] code = Torch.morse(input.getText().toString().trim());
                    if (code.length == 0) toast("Use letters A-Z or numbers.");
                    else if (torch.blink(code)) on(Catalog.Feature.MORSE, "Sending your message");
                    else noFlash();
                })
                .setNegativeButton("Cancel", null).show();
    }

    private void on(Catalog.Feature feature, String label) {
        active = feature;
        running = true;
        power.setOn(true);
        status.setText(label);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }

    private void off() {
        torch.release();
        running = false;
        active = null;
        power.setOn(false);
        status.setText("Tap to turn on");
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }

    private void openStore() { startActivity(new Intent(this, StoreActivity.class)); }
    private void noFlash() { off(); toast("Flash is unavailable. Try Screen Light."); }
    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }

    @Override protected void onResume() {
        super.onResume();
        billing.setListener(this);
        billing.refresh();
        render();
        clock.post(expiryCheck);
    }

    @Override protected void onPause() {
        clock.removeCallbacks(expiryCheck);
        billing.clearListener(this);
        super.onPause();
    }

    @Override protected void onStop() { off(); super.onStop(); }

    @Override public void onChanged() { render(); }
    @Override public void onMessage(String m) { toast(m); }
}
