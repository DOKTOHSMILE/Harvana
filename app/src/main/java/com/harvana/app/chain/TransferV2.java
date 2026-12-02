package com.harvana.app.chain;

/**
 * A v2 transfer (audit N-03): the signature covers the chain id, the transaction type, the asset, the tFare cap and
 * every field length-prefixed ({@link LockV2}, the node's consensus/CanonicalCodec), so no field can be re-read as
 * another and no other chain accepts it. No Android classes here, so plain unit tests can check the bytes.
 */
public final class TransferV2 {
    private TransferV2() {}

    /** The chain a v2 signature is bound to (node consensus/Protocol.CHAIN_ID). */
    public static final String CHAIN_ID = "HARVANA-HARV-1";
    /** The protocol ceiling on one transaction's tFare, in raw units (node TransactionPayload.MAX_GAS_RAW). */
    public static final long MAX_FEE_RAW = 10_000_000L;

    /** The bytes a transfer signs. Expiry 0: a phone with a wrong clock must not be refused; replays are refused anyway. */
    public static byte[] signingBytes(String from, String to, long rawAmount, long maxFee, long nonce, String memo) {
        return LockV2.signingBytes(2, CHAIN_ID, "TRANSFER", from, to, "HARV",
                rawAmount, maxFee, 0, nonce, 0, memo == null ? "" : memo, "");
    }

    /** The tFare cap a transfer signs: twice the node's estimate (price and congestion can move), never above the ceiling. */
    public static long maxFeeFor(long estimatedGas) {
        if (estimatedGas <= 0) return MAX_FEE_RAW / 100;     // no estimate: a small cap (0.001 HARV); the node charges the real fee
        return estimatedGas >= MAX_FEE_RAW / 2 ? MAX_FEE_RAW : estimatedGas * 2;
    }

    /** True when a node answer means it does not take v2 transfers yet (an older node): send v1 instead. */
    public static boolean notSupported(String error) {
        if (error == null) return false;
        return error.contains("UNSUPPORTED_TX_VERSION") || error.contains("WRONG_CHAIN_ID")
                || error.contains("UNKNOWN_TX_TYPE") || error.contains("V2_VALIDATION_FAILED");
    }

    /**
     * Raw units (8 decimals) for an amount typed as a number (audit Q-02). The number's shortest decimal form is
     * converted exactly, so 0.29 is 29000000 and large amounts keep every digit, which amount x 1e8 in double does not.
     */
    public static long rawUnits(double amount) {
        if (Double.isNaN(amount) || Double.isInfinite(amount)) throw new IllegalArgumentException("INVALID_AMOUNT");
        return java.math.BigDecimal.valueOf(amount).movePointRight(8)
                .setScale(0, java.math.RoundingMode.HALF_UP).longValueExact();
    }
}
