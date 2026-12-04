package com.harvana.app.group;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

public class FixedPaymentEngineTest {
    private static List<Integer> days(int n) {
        List<Integer> l = new ArrayList<>();
        for (int i = 1; i <= n; i++) l.add(i);
        return l;
    }

    @Test public void monthLengths() {
        assertEquals(31, FixedPaymentEngine.daysInMonth("2026-01"));
        assertEquals(30, FixedPaymentEngine.daysInMonth("2026-04"));
        assertEquals(28, FixedPaymentEngine.daysInMonth("2026-02"));
        assertEquals(29, FixedPaymentEngine.daysInMonth("2028-02"));
        assertEquals(31, FixedPaymentEngine.daysInMonth("garbage"));
        assertEquals(31, FixedPaymentEngine.daysInMonth(null));
        assertEquals(31, FixedPaymentEngine.daysInMonth("2026-13"));
    }

    @Test public void aThirtyDayMonthCanBeCompleted() {
        assertFalse(FixedPaymentEngine.monthComplete(days(30)));            // the old rule: stuck forever in April
        assertTrue(FixedPaymentEngine.monthComplete(days(30), "2026-04"));
        assertFalse(FixedPaymentEngine.monthComplete(days(29), "2026-04"));
        assertTrue(FixedPaymentEngine.monthComplete(days(31), "2026-07"));
        assertFalse(FixedPaymentEngine.monthComplete(days(30), "2026-07"));
    }

    @Test public void aGapIsNotAFullMonth() {
        List<Integer> l = days(30);
        l.remove(Integer.valueOf(12));
        l.add(31);
        assertFalse(FixedPaymentEngine.monthComplete(l, "2026-07"));
    }

    @Test public void memberGetsEveryDayExceptTheAdminsOne() {
        assertEquals(30 * 2.0, FixedPaymentEngine.memberPayoutAmount(2.0, "2026-07"), 1e-9);
        assertEquals(29 * 2.0, FixedPaymentEngine.memberPayoutAmount(2.0, "2026-04"), 1e-9);
        assertEquals(27 * 2.0, FixedPaymentEngine.memberPayoutAmount(2.0, "2026-02"), 1e-9);
    }
}
