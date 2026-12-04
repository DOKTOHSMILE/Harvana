package com.harvana.app.group;

import java.util.List;
import java.util.Map;

/**
 * Slot and capacity rules for admitting a member. Pure Java so they are unit tested.
 *
 * A slot is a member's place in a rotating pool's payout order, so two active members must never share one.
 * Counting members + 1 repeats a slot as soon as someone has left; the next free slot is one past the highest
 * slot an ACTIVE member holds.
 */
public final class MemberSlots {
    private MemberSlots() {}

    private static boolean active(Map<String, Object> m) {
        if (m == null) return false;
        Object st = m.get("status");
        String s = st == null ? "" : String.valueOf(st).trim();
        return s.isEmpty() || "ACTIVE".equalsIgnoreCase(s);
    }

    public static int activeCount(List<Map<String, Object>> members) {
        int n = 0;
        if (members != null) for (Map<String, Object> m : members) if (active(m)) n++;
        return n;
    }

    /** One past the highest slot an active member holds (1 when nobody holds one). */
    public static int nextFreeSlot(List<Map<String, Object>> members) {
        int max = 0;
        if (members != null) {
            for (Map<String, Object> m : members) {
                if (!active(m)) continue;
                Object s = m.get("slot");
                int slot = s instanceof Number ? ((Number) s).intValue() : 0;
                if (slot > max) max = slot;
            }
        }
        return max + 1;
    }

    /** The group's member limit from its record: totalSlots or memberLimit, 0 when it has none. */
    public static int limitOf(Map<String, Object> group) {
        if (group == null) return 0;
        for (String key : new String[]{"totalSlots", "memberLimit"}) {
            Object v = group.get(key);
            if (v instanceof Number && ((Number) v).intValue() > 0) return ((Number) v).intValue();
            try {
                if (v != null) {
                    int n = Integer.parseInt(String.valueOf(v).trim());
                    if (n > 0) return n;
                }
            } catch (NumberFormatException ignored) { }
        }
        return 0;
    }

    public static boolean isFull(List<Map<String, Object>> members, int limit) {
        return limit > 0 && activeCount(members) >= limit;
    }
}
