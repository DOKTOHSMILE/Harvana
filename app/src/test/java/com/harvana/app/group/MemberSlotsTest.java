package com.harvana.app.group;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.Test;

public class MemberSlotsTest {
    private static Map<String, Object> m(int slot, String status) {
        Map<String, Object> x = new HashMap<>();
        x.put("slot", slot);
        if (status != null) x.put("status", status);
        return x;
    }

    @Test public void emptyRosterStartsAtOne() {
        assertEquals(1, MemberSlots.nextFreeSlot(null));
        assertEquals(1, MemberSlots.nextFreeSlot(new ArrayList<>()));
    }

    @Test public void aMemberWhoLeftDoesNotMakeTheNextSlotRepeat() {
        List<Map<String, Object>> r = new ArrayList<>();
        r.add(m(1, "ACTIVE"));
        r.add(m(2, "LEFT"));
        r.add(m(3, "ACTIVE"));
        // 2 active members: counting + 1 would give 3, which member 3 already holds
        assertEquals(2, MemberSlots.activeCount(r));
        assertEquals(4, MemberSlots.nextFreeSlot(r));
    }

    @Test public void leftMembersDoNotHoldTheTopSlot() {
        List<Map<String, Object>> r = new ArrayList<>();
        r.add(m(1, "ACTIVE"));
        r.add(m(2, "LEFT"));
        assertEquals(2, MemberSlots.nextFreeSlot(r));
    }

    @Test public void fullnessCountsOnlyActiveMembers() {
        List<Map<String, Object>> r = new ArrayList<>();
        r.add(m(1, "ACTIVE"));
        r.add(m(2, null));
        r.add(m(3, "LEFT"));
        assertTrue(MemberSlots.isFull(r, 2));
        assertFalse(MemberSlots.isFull(r, 3));
        assertFalse(MemberSlots.isFull(r, 0));   // no limit
    }

    @Test public void limitReadsEitherFieldAndTextNumbers() {
        Map<String, Object> g = new HashMap<>();
        assertEquals(0, MemberSlots.limitOf(g));
        g.put("memberLimit", 8L);
        assertEquals(8, MemberSlots.limitOf(g));
        g.put("totalSlots", "5");
        assertEquals(5, MemberSlots.limitOf(g));
    }
}
