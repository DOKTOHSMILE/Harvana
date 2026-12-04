package com.harvana.app.engine;

import java.math.BigInteger;
import java.util.Map;

/**
 * What a network loan (GenLoan) still owes, exactly as the node works it out (GenLoanEngine._computeGenLoanInterestOwed and
 * _onGenLoanRepaymentConfirmed): simple daily interest on the principal, fractional to the millisecond, from disbursement until
 * the repayment CONFIRMS. A loan is REPAID only when repaid >= principal + interest at that moment; the node keeps any excess in
 * the pool. Pure Java so it is unit tested.
 */
public final class NodeLoanMath {
    private NodeLoanMath() {}

    /** Time allowed for a repayment to confirm. Interest keeps running until it does, so the amount asked covers this much more. */
    public static final long CONFIRM_MARGIN_MS = 30L * 60 * 1000;

    /** The node's formula, to the unit: principal x bps x ms / (10,000 x 86,400,000), rounded down. */
    public static long interestRaw(long principalRaw, long dailyRateBps, long disbursedMs, long asOfMs) {
        long elapsed = Math.max(0L, asOfMs - disbursedMs);
        return BigInteger.valueOf(principalRaw)
                .multiply(BigInteger.valueOf(dailyRateBps))
                .multiply(BigInteger.valueOf(elapsed))
                .divide(BigInteger.valueOf(10_000L).multiply(BigInteger.valueOf(86_400_000L)))
                .longValue();
    }

    /** Still owed at {@code asOfMs}: principal + interest - repaid, never below zero. A loan not yet paid out owes nothing. */
    public static long owedRaw(Map<String, Object> loan, long asOfMs) {
        long principal = lng(loan, "principalRaw");
        long repaid = lng(loan, "repaidRaw");
        long disbursed = lng(loan, "disbursedTimestamp");
        if (disbursed <= 0) return Math.max(0L, principal - repaid);
        long interest = interestRaw(principal, lng(loan, "dailyRateBps"), disbursed, asOfMs);
        return Math.max(0L, principal + interest - repaid);
    }

    /** The amount to send now so the loan closes when the repayment confirms (owed at now + margin). */
    public static long payoffRaw(Map<String, Object> loan, long nowMs) {
        long owed = owedRaw(loan, nowMs + CONFIRM_MARGIN_MS);
        return owed <= 0 ? 0L : owed;
    }

    private static long lng(Map<String, Object> m, String k) {
        Object o = m == null ? null : m.get(k);
        if (o instanceof Number) return ((Number) o).longValue();
        try { return o == null ? 0L : Long.parseLong(String.valueOf(o).trim()); } catch (NumberFormatException e) { return 0L; }
    }
}
