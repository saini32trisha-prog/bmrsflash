package com.bmsrflash.bmsrtools;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.HashSet;
import java.util.Set;

/** What the user owns: the subscription flag and pass expiry times. */
final class Entitlements {
    private static final long DAY_MS = 24L * 60 * 60 * 1000;
    private final SharedPreferences prefs;

    Entitlements(Context c) {
        prefs = c.getApplicationContext().getSharedPreferences("entitlements", Context.MODE_PRIVATE);
    }

    boolean isPro() { return prefs.getBoolean("pro", false); }

    void setPro(boolean pro) { prefs.edit().putBoolean("pro", pro).apply(); }

    long expiry(Catalog.Feature f) { return prefs.getLong("until_" + f.key, 0); }

    boolean has(Catalog.Feature f) { return isPro() || expiry(f) > System.currentTimeMillis(); }

    /**
     * Adds pass time once per purchase token. Time and token are saved together,
     * so a retry after a failed consume never grants twice.
     * Returns false only if the save failed (then do NOT consume).
     */
    synchronized boolean grant(Catalog.Pass pass, int quantity, String token) {
        Set<String> done = new HashSet<>(prefs.getStringSet("tokens", new HashSet<String>()));
        if (done.contains(token)) return true;
        done.add(token);
        long start = Math.max(System.currentTimeMillis(), expiry(pass.feature));
        return prefs.edit()
                .putLong("until_" + pass.feature.key, start + pass.days * DAY_MS * quantity)
                .putStringSet("tokens", done)
                .commit();
    }
}
