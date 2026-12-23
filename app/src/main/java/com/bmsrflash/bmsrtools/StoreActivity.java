package com.bmsrflash.bmsrtools;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.Toast;

public class StoreActivity extends Activity implements BillingManager.Listener {
    private BillingManager billing;
    private Entitlements owned;
    private LinearLayout body;

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        billing = BillingManager.get(this);
        owned = new Entitlements(this);
        body = Ui.page(this);
    }

    private void render() {
        body.removeAllViews();
        Ui.add(body, Ui.button(this, "Back", false, this::finish), 0);
        Ui.add(body, Ui.text(this, "Passes and Pro", 26, Ui.TEXT, true), 16);

        LinearLayout pro = Ui.card(this);
        pro.setBackground(Ui.shape(this, Ui.CARD, Ui.ACCENT, 20));
        Ui.add(pro, Ui.text(this, "Pro subscription", 20, Ui.ACCENT, true), 0);
        Ui.add(pro, Ui.text(this, "Party Strobe, Morse Messenger and Color Light, all unlocked "
                + "while subscribed.", 14, Ui.TEXT, false), 6);
        if (owned.isPro()) {
            Ui.add(pro, Ui.button(this, "Manage subscription", false, this::manage), 14);
        } else {
            String price = billing.price(Catalog.SUB_PRO);
            Ui.add(pro, Ui.button(this, price == null ? "Loading..." : "Subscribe " + price, true,
                    () -> billing.buy(this, Catalog.SUB_PRO)), 14);
            Ui.add(pro, Ui.text(this, "Renews automatically until cancelled. Cancel any time in "
                    + "Google Play > Subscriptions.", 12, Ui.MUTED, false), 8);
        }
        Ui.add(body, pro, 16);

        Ui.add(body, Ui.text(this, "One-time passes", 18, Ui.TEXT, true), 24);
        Ui.add(body, Ui.text(this, "No auto-renewal. Buying more adds more time. Passes are kept "
                + "on this device and can be lost if you clear app data or uninstall."
                + (owned.isPro() ? " Pro already includes these, so you don't need them." : ""),
                13, Ui.MUTED, false), 4);

        for (Catalog.Feature f : Catalog.Feature.values()) {
            LinearLayout card = Ui.card(this);
            Ui.add(card, Ui.text(this, f.title, 17, Ui.TEXT, true), 0);
            Ui.add(card, Ui.text(this, f.about, 13, Ui.MUTED, false), 4);
            for (Catalog.Pass p : Catalog.PASSES) {
                if (p.feature != f) continue;
                String price = billing.price(p.id);
                String label = (p.days == 1 ? "1 day" : p.days + " days")
                        + "   " + (price == null ? "..." : price);
                Ui.add(card, Ui.button(this, label, false, () -> {
                    if (!owned.isPro()) billing.buy(this, p.id);
                    else onMessage("Pro already includes this.");
                }), 8);
            }
            Ui.add(body, card, 12);
        }
    }

    private void manage() {
        startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(
                "https://play.google.com/store/account/subscriptions?sku="
                        + Catalog.SUB_PRO + "&package=" + getPackageName())));
    }

    @Override protected void onResume() {
        super.onResume();
        billing.setListener(this);
        billing.refresh();
        render();
    }

    @Override protected void onPause() {
        billing.clearListener(this);
        super.onPause();
    }

    @Override public void onChanged() { render(); }
    @Override public void onMessage(String m) { Toast.makeText(this, m, Toast.LENGTH_LONG).show(); }
}
