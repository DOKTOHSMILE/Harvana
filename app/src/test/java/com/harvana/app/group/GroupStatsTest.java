package com.harvana.app.group;

import static org.junit.Assert.assertEquals;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;

import org.junit.Test;

public class GroupStatsTest {
    private static final TimeZone UTC = TimeZone.getTimeZone("UTC");

    private static long at(int y, int m, int d) {
        Calendar c = Calendar.getInstance(UTC);
        c.clear();
        c.set(y, m - 1, d, 12, 0, 0);
        return c.getTimeInMillis();
    }

    private static Map<String, Object> pay(String uid, String status, long ts, double amt) {
        Map<String, Object> p = new HashMap<>();
        p.put("memberUid", uid); p.put("type", "CONTRIBUTION"); p.put("status", status);
        p.put("timestamp", ts); p.put("amountHarv", amt);
        return p;
    }

    @Test public void streakCountsConsecutiveMonths() {
        List<Map<String, Object>> l = new ArrayList<>();
        l.add(pay("a", "CONFIRMED", at(2026, 8, 3), 5));
        l.add(pay("a", "CONFIRMED", at(2026, 9, 20), 5));
        l.add(pay("a", "PAID", at(2026, 10, 2), 5));
        assertEquals(3, GroupStats.streak(l, "a", "Monthly", at(2026, 10, 15), UTC));
    }

    @Test public void anUnpaidCurrentPeriodDoesNotBreakTheStreak() {
        List<Map<String, Object>> l = new ArrayList<>();
        l.add(pay("a", "CONFIRMED", at(2026, 8, 3), 5));
        l.add(pay("a", "CONFIRMED", at(2026, 9, 3), 5));
        assertEquals(2, GroupStats.streak(l, "a", "Monthly", at(2026, 10, 1), UTC));
    }

    @Test public void aMissedMonthEndsIt() {
        List<Map<String, Object>> l = new ArrayList<>();
        l.add(pay("a", "CONFIRMED", at(2026, 7, 3), 5));
        l.add(pay("a", "CONFIRMED", at(2026, 9, 3), 5));
        assertEquals(1, GroupStats.streak(l, "a", "Monthly", at(2026, 10, 15), UTC));
    }

    @Test public void pendingFailedAndOtherMembersDoNotCount() {
        List<Map<String, Object>> l = new ArrayList<>();
        l.add(pay("a", "PENDING", at(2026, 10, 3), 5));
        l.add(pay("a", "FAILED", at(2026, 9, 3), 5));
        l.add(pay("b", "CONFIRMED", at(2026, 10, 3), 5));
        assertEquals(0, GroupStats.streak(l, "a", "Monthly", at(2026, 10, 15), UTC));
        assertEquals(1, GroupStats.streaks(l, "Monthly", at(2026, 10, 15), UTC).get("b").intValue());
    }

    @Test public void weeklyStreakCrossesAYearEnd() {
        List<Map<String, Object>> l = new ArrayList<>();
        l.add(pay("a", "CONFIRMED", at(2026, 12, 23), 1));
        l.add(pay("a", "CONFIRMED", at(2026, 12, 30), 1));
        l.add(pay("a", "CONFIRMED", at(2027, 1, 6), 1));
        assertEquals(3, GroupStats.streak(l, "a", "Weekly", at(2027, 1, 7), UTC));
    }

    @Test public void cycleCountsOnlyActiveMembersPaidThisPeriod() {
        List<Map<String, Object>> l = new ArrayList<>();
        l.add(pay("a", "CONFIRMED", at(2026, 10, 3), 5));
        l.add(pay("b", "PENDING", at(2026, 10, 4), 5));
        l.add(pay("c", "CONFIRMED", at(2026, 10, 5), 7));   // not an active member
        l.add(pay("a", "CONFIRMED", at(2026, 9, 5), 5));    // last month
        GroupStats.Cycle c = GroupStats.cycle(l, Arrays.asList("a", "b"), "Monthly", at(2026, 10, 15), UTC);
        assertEquals(1, c.paidMembers);
        assertEquals(2, c.activeMembers);
        assertEquals(5.0, c.collected, 1e-9);
        assertEquals(50, c.percent());
    }
}
