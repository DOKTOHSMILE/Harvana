package com.harvana.app.group;

import java.util.Locale;
import java.util.Map;

/** Small classification helpers for group records. Pure Java. */
public final class GroupKinds {
    private GroupKinds() {}

    /** CIRCLE, ACCUM, FIXED, or "" when the id is not a protocol id. */
    public static String familyOf(String groupId) {
        if (groupId == null) return "";
        String id = groupId.trim();
        if (id.startsWith("CIRC-")) return "CIRCLE";
        if (id.startsWith("ACCUM-")) return "ACCUM";
        if (id.startsWith("FIXED-")) return "FIXED";
        return "";
    }

    /**
     * The plain name people see for a group type (owner, Dec 2026): stored types ("Rotating Pool", "Accumulative
     * Funds", "Fixed Contribution") and families (CIRCLE, ACCUM, FIXED) all map to one of four words. Data keeps its own.
     */
    public static String label(String typeOrFamily) {
        if (typeOrFamily == null) return "";
        String t = typeOrFamily.trim().toLowerCase(Locale.US);
        if (t.isEmpty() || "—".equals(t)) return typeOrFamily;
        if (t.contains("rotat") || t.equals("circle") || t.startsWith("circ")) return "Rotating circle (Ajo)";
        if (t.contains("accum") || t.contains("savings")) return "Savings box";
        if (t.contains("fixed") || t.contains("goal")) return "Goal";
        if (t.contains("loan")) return "Loan";
        return typeOrFamily;
    }

    /** The group's id on the node (CIRC-, ACCUM- or FIXED-), or "" for a Firestore-only group. */
    public static String nodeId(Map<String, Object> g) {
        if (g == null) return "";
        for (String key : new String[]{"nodeGroupId", "circleId", "nodeId", "groupId"}) {
            Object v = g.get(key);
            if (v == null) continue;
            String s = String.valueOf(v).trim();
            if (!familyOf(s).isEmpty()) return s;
        }
        return "";
    }

    public static boolean isOnChain(Map<String, Object> g) {
        return !nodeId(g).isEmpty();
    }

    /**
     * Test data, hidden from lists (owner, 12 Oct 2026: old groups are cleared): a rotating group from before rotating
     * groups ran on the network, and any group made before groups had a stable coin (no "asset").
     */
    public static boolean isLegacyRotating(Map<String, Object> g) {
        if (g == null) return false;
        Object coin = g.get("asset");
        if (coin == null || String.valueOf(coin).trim().isEmpty()) return true;
        Object t = g.get("groupType");
        boolean rotating = t != null && String.valueOf(t).toLowerCase(Locale.US).contains("rotating");
        return rotating && !isOnChain(g);
    }
}
