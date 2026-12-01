package com.harvana.app.utils;

import android.content.Context;

/**
 * Simple (the default) or Pro. Simple shows money in the person's currency, names instead of addresses, and leaves
 * out the chain's own words (coin fee figures, networks, Web3, the explorer). Pro brings all of it back.
 */
public final class UiMode {
    private UiMode() {}

    private static final String PREFS = "ui_mode";
    private static Boolean pro;

    public static boolean isPro(Context c) {
        if (pro == null) {
            try { pro = c != null && c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("pro", false); }
            catch (Exception e) { pro = false; }
        }
        return pro;
    }

    public static boolean isSimple(Context c) { return !isPro(c); }

    public static void setPro(Context c, boolean on) {
        pro = on;
        if (c != null) c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("pro", on).apply();
        if (on) Funnel.step(c, Funnel.PRO_MODE);
    }
}
