package com.harvana.app.group;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Client-side reservation so double-taps don't broadcast two spends.
 * Node still enforces available = confirmed − mempool pending.
 *
 * Lifecycle:
 *   tryReserve  → lock while signing/broadcasting
 *   markBroadcast → keep lock while waiting for confirmation (shorter window)
 *   release     → always call on confirm, timeout, or error
 *
 * Stale windows are short: pure double-tap protection, not a 15-minute ban.
 */
public final class PendingSpendGuard {
    private static final String PREF = "harvana_pending_spend";

    /** While still signing / about to broadcast — block rapid double-taps. */
    private static final long RESERVE_STALE_MS = 60 * 1000L;          // 60s

    /** After broadcast, while waiting for chain confirmation. */
    private static final long BROADCAST_STALE_MS = 3 * 60 * 1000L;    // 3 min

    private PendingSpendGuard() {}

    private static double readAmount(SharedPreferences p, String key) {
        if (!p.contains(key)) return 0;
        return Double.longBitsToDouble(p.getLong(key, 0L));
    }

    public static synchronized boolean tryReserve(Context ctx, String address, double amountHarv) {
        if (ctx == null || address == null) return false;
        SharedPreferences p = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE);
        String key = address.toLowerCase(java.util.Locale.US) + "_amt2";
        double existing = readAmount(p, key);
        long ts = p.getLong(address.toLowerCase(java.util.Locale.US) + "_ts", 0L);
        String phase = p.getString(address.toLowerCase(java.util.Locale.US) + "_phase", "reserve");

        long staleMs = "broadcast".equals(phase) ? BROADCAST_STALE_MS : RESERVE_STALE_MS;
        if (existing > 0 && System.currentTimeMillis() - ts < staleMs) {
            return false;
        }
        p.edit()
                .putLong(key, Double.doubleToRawLongBits(amountHarv))
                .putLong(address.toLowerCase(java.util.Locale.US) + "_ts", System.currentTimeMillis())
                .putString(address.toLowerCase(java.util.Locale.US) + "_phase", "reserve")
                .remove(address.toLowerCase(java.util.Locale.US) + "_tx")
                .apply();
        return true;
    }

    public static synchronized void markBroadcast(Context ctx, String address, double amountHarv, String txHash) {
        if (ctx == null || address == null) return;
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
                .putLong(address.toLowerCase(java.util.Locale.US) + "_amt2", Double.doubleToRawLongBits(amountHarv))
                .putString(address.toLowerCase(java.util.Locale.US) + "_tx", txHash != null ? txHash : "")
                .putString(address.toLowerCase(java.util.Locale.US) + "_phase", "broadcast")
                .putLong(address.toLowerCase(java.util.Locale.US) + "_ts", System.currentTimeMillis())
                .apply();
    }

    /** Always call when the transfer is confirmed, abandoned, or failed. */
    public static synchronized void release(Context ctx, String address) {
        if (ctx == null || address == null) return;
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
                .remove(address.toLowerCase(java.util.Locale.US) + "_amt2")
                .remove(address.toLowerCase(java.util.Locale.US) + "_tx")
                .remove(address.toLowerCase(java.util.Locale.US) + "_ts")
                .remove(address.toLowerCase(java.util.Locale.US) + "_phase")
                .apply();
    }

    /** @deprecated Use release(ctx, address) — amount is ignored. */
    public static void release(Context ctx, String address, double amountHarv) {
        release(ctx, address);
    }

    public static synchronized double getPendingOutbound(Context ctx, String address) {
        if (ctx == null || address == null) return 0;
        SharedPreferences p = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE);
        double existing = readAmount(p, address.toLowerCase(java.util.Locale.US) + "_amt2");
        if (existing <= 0) return 0;
        long ts = p.getLong(address.toLowerCase(java.util.Locale.US) + "_ts", 0L);
        String phase = p.getString(address.toLowerCase(java.util.Locale.US) + "_phase", "reserve");
        long staleMs = "broadcast".equals(phase) ? BROADCAST_STALE_MS : RESERVE_STALE_MS;
        if (System.currentTimeMillis() - ts >= staleMs) return 0;
        return existing;
    }

    /** Force-clear any stuck lock for this address (debug / recovery). */
    public static void forceClear(Context ctx, String address) {
        release(ctx, address);
    }
}
