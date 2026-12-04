package com.harvana.app.engine;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.HashMap;
import java.util.Map;

import org.junit.Test;

public class NodeLoanMathTest {
    private static final long DAY = 86_400_000L;

    private static Map<String, Object> loan(long principal, long bps, long disbursed, long repaid) {
        Map<String, Object> l = new HashMap<>();
        l.put("principalRaw", principal);
        l.put("dailyRateBps", bps);
        l.put("disbursedTimestamp", disbursed);
        l.put("repaidRaw", repaid);
        return l;
    }

    @Test public void interestIsDailyAndFractional() {
        // 100 HARV at 1%/day (100 bps): one day = 1 HARV, half a day = 0.5 HARV
        assertEquals(100_000_000L, NodeLoanMath.interestRaw(10_000_000_000L, 100, 0, DAY));
        assertEquals(50_000_000L, NodeLoanMath.interestRaw(10_000_000_000L, 100, 0, DAY / 2));
        assertEquals(0L, NodeLoanMath.interestRaw(10_000_000_000L, 100, DAY, 0));   // clock behind: no negative interest
    }

    @Test public void owedIncludesInterest() {
        // the old screen showed principal - repaid = 60 HARV; the node wants 60 + 3 days at 1% of 100
        Map<String, Object> l = loan(10_000_000_000L, 100, DAY, 4_000_000_000L);
        assertEquals(6_300_000_000L, NodeLoanMath.owedRaw(l, 4 * DAY));
    }

    @Test public void payoffCoversTheConfirmationDelay() {
        Map<String, Object> l = loan(10_000_000_000L, 100, DAY, 0);
        long pay = NodeLoanMath.payoffRaw(l, 2 * DAY);
        Map<String, Object> after = loan(10_000_000_000L, 100, DAY, pay);
        // confirmed up to 30 minutes later: nothing left, so the node marks it REPAID
        assertEquals(0L, NodeLoanMath.owedRaw(after, 2 * DAY + NodeLoanMath.CONFIRM_MARGIN_MS));
        // and the overpayment is small (30 minutes of interest)
        assertTrue(pay - NodeLoanMath.owedRaw(l, 2 * DAY) <= 2_100_000L);
    }

    @Test public void notYetDisbursedOwesPrincipalOnly() {
        assertEquals(500L, NodeLoanMath.owedRaw(loan(500L, 100, 0, 0), 10 * DAY));   // no disbursedTimestamp yet
        assertEquals(0L, NodeLoanMath.owedRaw(loan(500L, 100, 0, 900L), 10 * DAY));
    }
}
