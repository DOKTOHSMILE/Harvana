package com.harvana.app.utils;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Where people stop on the way in (owner, Dec 2026). Each step is sent once per install to the node's daily counter
 * ({@code POST /api/v1/funnel}): the step's name and nothing else, no account, wallet, amount or device. Me → Usage
 * counts turns it off.
 */
public final class Funnel {
    private Funnel() {}

    public static final String APP_OPEN = "APP_OPEN", SIGNED_IN = "SIGNED_IN", WALLET_READY = "WALLET_READY",
            FIRST_RECEIVE = "FIRST_RECEIVE", FIRST_SEND = "FIRST_SEND", GROUP_CREATED = "GROUP_CREATED",
            GROUP_JOINED = "GROUP_JOINED", FIRST_SAVING = "FIRST_SAVING", PRO_MODE = "PRO_MODE";

    private static final String PREFS = "funnel";

    private static SharedPreferences sp(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static boolean isOn(Context c) { return c != null && sp(c).getBoolean("on", true); }

    public static void setOn(Context c, boolean on) { if (c != null) sp(c).edit().putBoolean("on", on).apply(); }

    public static void step(Context c, String step) {
        if (c == null || step == null || !isOn(c)) return;
        SharedPreferences p = sp(c);
        if (p.getBoolean("sent_" + step, false) || p.getBoolean("busy_" + step, false)) return;
        p.edit().putBoolean("busy_" + step, true).apply();
        String body = "{\"step\":\"" + step + "\"}";
        com.harvana.app.sync.HarvanaNodeClient.nodePost("/api/v1/funnel", body, new com.harvana.app.sync.HarvanaNodeClient.JsonCallback() {
            @Override public void onSuccess(org.json.JSONObject json) { p.edit().putBoolean("sent_" + step, true).remove("busy_" + step).apply(); }
            @Override public void onError(String error) { p.edit().remove("busy_" + step).apply(); }
        });
    }
}
