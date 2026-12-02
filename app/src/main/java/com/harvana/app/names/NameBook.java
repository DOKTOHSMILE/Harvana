package com.harvana.app.names;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.widget.TextView;

import com.harvana.app.sync.HarvanaNodeClient;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A wallet's .harv name stands in for its HV0x address on every screen. The address stays underneath: it is what the
 * app signs and what the node checks; people see and type the name.
 *
 * <p>{@link #label} answers at once from what is known (memory, then the copy kept on the phone) and queues anything
 * unknown for one batched look-up at the node ({@code POST /api/v1/names/reverse}, up to 200 at a time). A screen that
 * shows an address through {@link #show} is repainted with the name when the answer comes back.
 */
public final class NameBook {
    private NameBook() {}

    private static final String PREFS = "harv_names";
    private static final long KNOWN_MS = 6L * 60 * 60 * 1000;     // a name (or "none") is asked again after 6 hours
    private static final Map<String, String> NAMES = new ConcurrentHashMap<>();   // address -> "name.harv" or ""
    private static final Map<String, Long> AT = new ConcurrentHashMap<>();
    private static final Set<String> QUEUE = java.util.Collections.synchronizedSet(new LinkedHashSet<>());
    private static final Map<TextView, String> WAITING = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
    private static Handler main;

    /** The main thread's handler, or null off Android (plain unit tests): then nothing is looked up. */
    private static Handler main() {
        if (main == null) {
            try { Looper l = Looper.getMainLooper(); if (l != null) main = new Handler(l); }
            catch (Throwable ignored) { }
        }
        return main;
    }
    private static volatile boolean loaded, scheduled;

    /** True for a Harvana wallet address in any letter case. */
    public static boolean isAddress(String s) {
        return s != null && s.trim().matches("(?i)hv0x[0-9a-f]{40}");
    }

    /** "name.harv" in place of the address when it has one; null when it has none (or none is known yet). */
    public static String name(String address) {
        if (!isAddress(address)) return null;
        String a = com.harvana.app.AddressUtil.canonical(address);
        load();
        String n = NAMES.get(a);
        Long at = AT.get(a);
        if (n == null || at == null || System.currentTimeMillis() - at > KNOWN_MS) want(a);
        return n == null || n.isEmpty() ? null : n;
    }

    /** What to show for an address: its name, else {@code fallback} (usually the shortened address). */
    public static String label(String address, String fallback) {
        String n = name(address);
        return n != null ? n : fallback;
    }

    /** Short form for a Harvana address: the name when it has one, else "HV0x1234…abcd". Other text comes back as is. */
    public static String shortLabel(String address) {
        if (!isAddress(address)) return address == null ? "" : address;
        String n = name(address);
        if (n != null) return n;
        String a = address.trim();
        return a.substring(0, 8) + "…" + a.substring(a.length() - 4);
    }

    /** Sets {@code tv} to the address's label now and again when its name arrives. {@code full}: the whole address as fallback. */
    public static void show(TextView tv, String address, boolean full) {
        if (tv == null) return;
        String fallback = full || !isAddress(address) ? (address == null ? "" : address) : shortLabel(address);
        String n = name(address);
        tv.setText(n != null ? n : fallback);
        if (n == null && isAddress(address)) WAITING.put(tv, com.harvana.app.AddressUtil.canonical(address));
        else WAITING.remove(tv);
    }

    /** Sets {@code tv} to the address's name, else {@code fallback} now and the name when it arrives. */
    public static void show(TextView tv, String address, String fallback) {
        if (tv == null) return;
        String n = name(address);
        tv.setText(n != null ? n : (fallback == null ? "" : fallback));
        if (n == null && isAddress(address)) WAITING.put(tv, com.harvana.app.AddressUtil.canonical(address));
        else WAITING.remove(tv);
    }

    /** Ask now for these addresses' names (wallets on the phone, contacts, group members), ahead of the screens. */
    public static void warm(List<String> addresses) {
        if (addresses == null) return;
        for (String a : addresses) name(a);
    }

    /** Remember a name the app already knows (just claimed, or resolved before a send). */
    public static void remember(String address, String name) {
        if (!isAddress(address)) return;
        String a = com.harvana.app.AddressUtil.canonical(address);
        String n = name == null ? "" : name.trim().toLowerCase(java.util.Locale.ROOT);
        if (!n.isEmpty() && !n.endsWith(".harv")) n = n + ".harv";
        NAMES.put(a, n);
        AT.put(a, System.currentTimeMillis());
        save();
        repaint(a);
    }

    /** Signed out: nothing of the last person's address book stays in memory or on the phone. */
    public static void forget() {
        NAMES.clear();
        AT.clear();
        QUEUE.clear();
        WAITING.clear();
        Context c = com.harvana.app.SketchApplication.getContext();
        if (c != null) c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply();
    }

    private static void want(String a) {
        Handler h = main();
        if (h == null) return;
        QUEUE.add(a);
        if (scheduled) return;
        scheduled = true;
        h.postDelayed(NameBook::flush, 250);
    }

    private static void flush() {
        scheduled = false;
        List<String> batch = new ArrayList<>();
        synchronized (QUEUE) {
            Iterator<String> it = QUEUE.iterator();
            while (it.hasNext() && batch.size() < 200) { batch.add(it.next()); it.remove(); }
        }
        if (batch.isEmpty()) return;
        if (!QUEUE.isEmpty()) { scheduled = true; main().postDelayed(NameBook::flush, 250); }
        long now = System.currentTimeMillis();
        for (String a : batch) AT.put(a, now);                  // one question per address at a time
        try {
            JSONObject body = new JSONObject().put("addresses", new JSONArray(batch));
            HarvanaNodeClient.nodePost("/api/v1/names/reverse", body.toString(), new HarvanaNodeClient.JsonCallback() {
                @Override public void onSuccess(JSONObject json) {
                    JSONObject got = json.optJSONObject("names");
                    for (String a : batch) {
                        String n = got == null ? "" : got.optString(a, "");
                        NAMES.put(a, n);
                        if (!n.isEmpty()) repaint(a);
                    }
                    save();
                }
                @Override public void onError(String error) {
                    for (String a : batch) AT.remove(a);           // ask again next time it is shown
                }
            });
        } catch (Exception ignored) { }
    }

    private static void repaint(String address) {
        Handler h = main();
        if (h == null) return;
        h.post(() -> {
            String n = NAMES.get(address);
            if (n == null || n.isEmpty()) return;
            List<TextView> hit = new ArrayList<>();
            synchronized (WAITING) {
                for (Map.Entry<TextView, String> e : WAITING.entrySet()) if (address.equals(e.getValue())) hit.add(e.getKey());
            }
            for (TextView tv : hit) { tv.setText(n); WAITING.remove(tv); }
        });
    }

    private static void load() {
        if (loaded) return;
        loaded = true;
        Context c;
        try { c = com.harvana.app.SketchApplication.getContext(); } catch (Throwable t) { return; }
        if (c == null) return;
        try {
            SharedPreferences sp = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            JSONObject all = new JSONObject(sp.getString("names", "{}"));
            Iterator<String> keys = all.keys();
            while (keys.hasNext()) {
                String a = keys.next();
                JSONObject row = all.optJSONObject(a);
                if (row == null) continue;
                NAMES.put(a, row.optString("n", ""));
                AT.put(a, row.optLong("t", 0L));
            }
        } catch (Exception ignored) { }
    }

    private static void save() {
        Context c = com.harvana.app.SketchApplication.getContext();
        if (c == null) return;
        try {
            JSONObject all = new JSONObject();
            int n = 0;
            for (Map.Entry<String, String> e : NAMES.entrySet()) {
                if (++n > 2000) break;
                Long at = AT.get(e.getKey());
                all.put(e.getKey(), new JSONObject().put("n", e.getValue()).put("t", at == null ? 0L : at));
            }
            c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("names", all.toString()).apply();
        } catch (Exception ignored) { }
    }
}
