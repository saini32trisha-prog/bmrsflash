package com.bmsrflash.bmsrtools;

import android.app.Activity;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import com.android.billingclient.api.*;
import java.util.*;

/** One shared billing connection: load products, buy, consume, acknowledge. */
final class BillingManager implements PurchasesUpdatedListener {

    interface Listener {
        void onChanged();
        void onMessage(String message);
    }

    private static BillingManager instance;

    static synchronized BillingManager get(Context c) {
        if (instance == null) instance = new BillingManager(c.getApplicationContext());
        return instance;
    }

    private final Context app;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final BillingClient client;
    private final Entitlements owned;
    private final Map<String, ProductDetails> details = new HashMap<>();
    private final Set<String> inFlight = new HashSet<>();
    private Listener listener;
    private boolean connecting;

    private BillingManager(Context app) {
        this.app = app;
        owned = new Entitlements(app);
        client = BillingClient.newBuilder(app)
                .setListener(this)
                .enablePendingPurchases(PendingPurchasesParams.newBuilder()
                        .enableOneTimeProducts().build())
                .enableAutoServiceReconnection()
                .build();
    }

    void setListener(Listener l) { listener = l; }

    void clearListener(Listener l) { if (listener == l) listener = null; }

    /** Call from onResume: connects if needed and recovers unfinished purchases. */
    void refresh() {
        if (client.isReady()) { loadProducts(); queryPurchases(); return; }
        if (connecting) return;
        connecting = true;
        client.startConnection(new BillingClientStateListener() {
            @Override public void onBillingSetupFinished(BillingResult r) {
                connecting = false;
                if (ok(r)) { loadProducts(); queryPurchases(); }
                else message("Google Play billing is unavailable.");
            }
            @Override public void onBillingServiceDisconnected() { connecting = false; }
        });
    }

    private void loadProducts() {
        List<String> passIds = new ArrayList<>();
        for (Catalog.Pass p : Catalog.PASSES) passIds.add(p.id);
        load(passIds, BillingClient.ProductType.INAPP);
        load(Collections.singletonList(Catalog.SUB_PRO), BillingClient.ProductType.SUBS);
    }

    private void load(List<String> ids, String type) {
        List<QueryProductDetailsParams.Product> list = new ArrayList<>();
        for (String id : ids) {
            list.add(QueryProductDetailsParams.Product.newBuilder()
                    .setProductId(id).setProductType(type).build());
        }
        client.queryProductDetailsAsync(
                QueryProductDetailsParams.newBuilder().setProductList(list).build(),
                (result, response) -> main.post(() -> {
                    if (!ok(result)) return;
                    for (ProductDetails d : response.getProductDetailsList())
                        details.put(d.getProductId(), d);
                    changed();
                }));
    }

    private void queryPurchases() {
        client.queryPurchasesAsync(
                QueryPurchasesParams.newBuilder()
                        .setProductType(BillingClient.ProductType.INAPP).build(),
                (result, purchases) -> {
                    if (ok(result)) for (Purchase p : purchases) handle(p);
                });
        client.queryPurchasesAsync(
                QueryPurchasesParams.newBuilder()
                        .setProductType(BillingClient.ProductType.SUBS).build(),
                (result, purchases) -> {
                    if (!ok(result)) return; // keep cached state when offline
                    boolean pro = false;
                    for (Purchase p : purchases) {
                        if (isValidSub(p)) { pro = true; handle(p); }
                    }
                    owned.setPro(pro);
                    changed();
                });
    }

    String price(String id) {
        ProductDetails d = details.get(id);
        if (d == null) return null;
        if (!id.equals(Catalog.SUB_PRO)) {
            ProductDetails.OneTimePurchaseOfferDetails o = d.getOneTimePurchaseOfferDetails();
            return o == null ? null : o.getFormattedPrice();
        }
        ProductDetails.SubscriptionOfferDetails offer = basePlan(d);
        if (offer == null) return null;
        ProductDetails.PricingPhase phase = offer.getPricingPhases().getPricingPhaseList().get(0);
        return phase.getFormattedPrice() + period(phase.getBillingPeriod());
    }

    private static String period(String iso) {
        switch (iso) {
            case "P1W": return " / week";
            case "P1M": return " / month";
            case "P3M": return " / 3 months";
            case "P1Y": return " / year";
            default: return "";
        }
    }

    /** The plain base plan (no offer ID), so the price shown is the price charged. */
    private static ProductDetails.SubscriptionOfferDetails basePlan(ProductDetails d) {
        List<ProductDetails.SubscriptionOfferDetails> offers = d.getSubscriptionOfferDetails();
        if (offers == null) return null;
        for (ProductDetails.SubscriptionOfferDetails o : offers)
            if (o.getOfferId() == null) return o;
        return null;
    }

    void buy(Activity activity, String id) {
        ProductDetails d = details.get(id);
        if (d == null || !client.isReady()) {
            message("Store is still loading. Check your connection and try again.");
            refresh();
            return;
        }
        BillingFlowParams.ProductDetailsParams.Builder item =
                BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(d);
        if (id.equals(Catalog.SUB_PRO)) {
            ProductDetails.SubscriptionOfferDetails offer = basePlan(d);
            if (offer == null) { message("Subscription is not available."); return; }
            item.setOfferToken(offer.getOfferToken());
        }
        client.launchBillingFlow(activity, BillingFlowParams.newBuilder()
                .setProductDetailsParamsList(Collections.singletonList(item.build()))
                .build());
    }

    @Override public void onPurchasesUpdated(BillingResult r, List<Purchase> purchases) {
        if (ok(r) && purchases != null) {
            for (Purchase p : purchases) handle(p);
        } else if (r.getResponseCode() == BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED) {
            queryPurchases();
        } else if (r.getResponseCode() != BillingClient.BillingResponseCode.USER_CANCELED) {
            message("Purchase failed. Please try again.");
        }
    }

    private boolean isValidSub(Purchase p) {
        return p.getPurchaseState() == Purchase.PurchaseState.PURCHASED
                && p.getProducts().contains(Catalog.SUB_PRO) && signed(p);
    }

    private boolean signed(Purchase p) {
        return Security.verify(app.getString(R.string.play_license_key),
                p.getOriginalJson(), p.getSignature());
    }

    private void handle(Purchase purchase) {
        main.post(() -> {
            if (purchase.getPurchaseState() == Purchase.PurchaseState.PENDING) {
                message("Payment pending. It unlocks once Google confirms it.");
                return;
            }
            if (purchase.getPurchaseState() != Purchase.PurchaseState.PURCHASED || !signed(purchase))
                return;
            if (purchase.getProducts().contains(Catalog.SUB_PRO)) acknowledge(purchase);
            else consume(purchase);
        });
    }

    /** Subscriptions: acknowledge within 3 days or Google refunds them. */
    private void acknowledge(Purchase p) {
        owned.setPro(true);
        changed();
        if (p.isAcknowledged()) return;
        client.acknowledgePurchase(
                AcknowledgePurchaseParams.newBuilder()
                        .setPurchaseToken(p.getPurchaseToken()).build(),
                result -> { /* a failure is retried on the next refresh() */ });
    }

    /** Passes: grant first, then consume (consuming also acknowledges). */
    private void consume(Purchase p) {
        Catalog.Pass pass = Catalog.find(p.getProducts().get(0));
        String token = p.getPurchaseToken();
        if (pass == null || !inFlight.add(token)) return;
        if (!owned.grant(pass, p.getQuantity(), token)) { inFlight.remove(token); return; }
        changed();
        client.consumeAsync(ConsumeParams.newBuilder().setPurchaseToken(token).build(),
                (result, t) -> main.post(() -> {
                    inFlight.remove(token);
                    if (ok(result)) message(pass.feature.title + " pass added.");
                }));
    }

    private static boolean ok(BillingResult r) {
        return r.getResponseCode() == BillingClient.BillingResponseCode.OK;
    }

    private void changed() {
        main.post(() -> { if (listener != null) listener.onChanged(); });
    }

    private void message(String m) {
        main.post(() -> { if (listener != null) listener.onMessage(m); });
    }
}
