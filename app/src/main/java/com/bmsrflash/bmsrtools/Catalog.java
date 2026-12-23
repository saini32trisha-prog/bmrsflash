package com.bmsrflash.bmsrtools;

import java.util.ArrayList;
import java.util.List;

/** Product IDs. They must match Play Console exactly. */
final class Catalog {
    static final String SUB_PRO = "pro_monthly";

    enum Feature {
        STROBE("strobe", "Party Strobe", "Adjustable flashing from 2 to 12 per second"),
        MORSE("morse", "Morse Messenger", "Type a message and flash it in Morse code"),
        COLOR("color", "Color Light", "Turn your screen into a colored lamp");

        final String key, title, about;
        Feature(String key, String title, String about) {
            this.key = key; this.title = title; this.about = about;
        }
    }

    static final class Pass {
        final String id;
        final Feature feature;
        final int days;
        Pass(Feature f, int days) {
            this.id = f.key + "_" + days + "d";
            this.feature = f;
            this.days = days;
        }
    }

    /** 3 features x 3 durations = 9 consumable products. */
    static final List<Pass> PASSES = new ArrayList<>();
    static {
        for (Feature f : Feature.values())
            for (int days : new int[]{1, 7, 30}) PASSES.add(new Pass(f, days));
    }

    static Pass find(String id) {
        for (Pass p : PASSES) if (p.id.equals(id)) return p;
        return null;
    }
}
