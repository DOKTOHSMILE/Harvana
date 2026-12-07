package com.harvana.app.group;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TimeZone;

/**
 * Figures group-savings apps put next to every member (Ajo and Esusu apps, stokvel and chama trackers):
 * an on-time streak and how much of the current cycle is in. Pure Java, values only.
 *
 * A period is the calendar period of the group's frequency ({@link PaymentDueResolver#periodStartMs}). A member
 * "paid" a period when a CONFIRMED or PAID contribution of theirs falls inside it.
 */
public final class GroupStats {
    private GroupStats() {}

    /** Cycle progress: members who have paid this period, active members, and the coins collected. */
    public static final class Cycle {
        public final int paidMembers;
        public final int activeMembers;
        public final double collected;
        Cycle(int paidMembers, int activeMembers, double collected) {
            this.paidMembers = paidMembers; this.activeMembers = activeMembers; this.collected = collected;
        }
        public int percent() { return activeMembers <= 0 ? 0 : (int) Math.round(100.0 * paidMembers / activeMembers); }
    }

    private static String str(Object o) { return o == null ? "" : String.valueOf(o).trim(); }

    private static boolean counts(Map<String, Object> p) {
        String type = str(p.get("type"));
        if (!type.isEmpty() && !"CONTRIBUTION".equalsIgnoreCase(type) && !"FIXED_DAILY".equalsIgnoreCase(type)) return false;
        String st = str(p.get("status")).toUpperCase(Locale.US);
        return "CONFIRMED".equals(st) || "PAID".equals(st);
    }

    private static long ts(Map<String, Object> p) {
        Object t = p.get("timestamp");
        return t instanceof Number ? ((Number) t).longValue() : 0L;
    }

    /** Start of the period before the one that starts at {@code periodStart}. */
    private static long previousStart(String frequency, long periodStart, TimeZone tz) {
        return PaymentDueResolver.periodStartMs(frequency, periodStart - 1, tz);
    }

    /**
     * Consecutive periods paid, counting back from now. The current period counts when it is paid; when it is not
     * paid yet it is simply skipped (the member still has time), so the streak is not lost mid-period.
     */
    public static int streak(List<Map<String, Object>> payments, String uid, String frequency, long nowMs, TimeZone tz) {
        if (payments == null || uid == null || uid.isEmpty()) return 0;
        Set<Long> paidPeriods = new HashSet<>();
        for (Map<String, Object> p : payments) {
            if (p == null || !uid.equals(str(p.get("memberUid"))) || !counts(p)) continue;
            long t = ts(p);
            if (t > 0) paidPeriods.add(PaymentDueResolver.periodStartMs(frequency, t, tz));
        }
        long cur = PaymentDueResolver.periodStartMs(frequency, nowMs, tz);
        long period = paidPeriods.contains(cur) ? cur : previousStart(frequency, cur, tz);
        int n = 0;
        // 4000 periods is far beyond any group's life; it only guards a frequency that fails to step back.
        while (n < 4000 && paidPeriods.contains(period)) {
            n++;
            long prev = previousStart(frequency, period, tz);
            if (prev >= period) break;
            period = prev;
        }
        return n;
    }

    /** Streak for every member uid that has one, in one pass over the payments. */
    public static Map<String, Integer> streaks(List<Map<String, Object>> payments, String frequency, long nowMs, TimeZone tz) {
        Map<String, Integer> out = new HashMap<>();
        if (payments == null) return out;
        Set<String> uids = new HashSet<>();
        for (Map<String, Object> p : payments) if (p != null && !str(p.get("memberUid")).isEmpty()) uids.add(str(p.get("memberUid")));
        for (String uid : uids) {
            int s = streak(payments, uid, frequency, nowMs, tz);
            if (s > 0) out.put(uid, s);
        }
        return out;
    }

    /** Who has paid the current period, out of the active members, and what was collected. */
    public static Cycle cycle(List<Map<String, Object>> payments, List<String> activeUids, String frequency, long nowMs, TimeZone tz) {
        long start = PaymentDueResolver.periodStartMs(frequency, nowMs, tz);
        Set<String> paid = new HashSet<>();
        double collected = 0;
        if (payments != null) {
            for (Map<String, Object> p : payments) {
                if (p == null || !counts(p) || ts(p) < start) continue;
                String uid = str(p.get("memberUid"));
                if (activeUids != null && !activeUids.contains(uid)) continue;
                paid.add(uid);
                Object a = p.get("amountHarv");
                if (a instanceof Number) collected += ((Number) a).doubleValue();
            }
        }
        return new Cycle(paid.size(), activeUids == null ? 0 : activeUids.size(), collected);
    }
}
