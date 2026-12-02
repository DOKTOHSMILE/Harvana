package com.harvana.app.chain;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Audit N-03: the wallet's v2 transfer bytes equal the node's CanonicalCodec.signingBytes, byte for byte. */
public class TransferV2BytesTest {

    /** Printed by the node's own CanonicalCodec for the same fields (memo includes a multi-byte character). */
    private static final String NODE_BYTES =
            "0000000d48415256414e415f54585f5632000000020000000e48415256414e412d484152562d31000000085452414e534645520000002c48"
            + "563078313131313131313131313131313131313131313131313131313131313131313131313131313131310000002c485630783232323232"
            + "323232323232323232323232323232323232323232323232323232323232323232323200000004484152560000000029b927000000000000"
            + "0007d00000000000000000000000000000000500000000000000000000000872656e7420e282a600000000";

    @Test
    public void walletBytesMatchTheNode() {
        byte[] b = TransferV2.signingBytes("HV0x1111111111111111111111111111111111111111",
                "HV0x2222222222222222222222222222222222222222", 700000000L, 2000L, 5, "rent ₦");
        StringBuilder hex = new StringBuilder();
        for (byte x : b) hex.append(String.format("%02x", x));
        assertEquals(NODE_BYTES, hex.toString());
    }

    @Test
    public void feeCapIsTwiceTheEstimateWithinTheCeiling() {
        assertEquals(2000L, TransferV2.maxFeeFor(1000L));
        assertEquals(TransferV2.MAX_FEE_RAW, TransferV2.maxFeeFor(9_000_000L));
        assertEquals(TransferV2.MAX_FEE_RAW / 100, TransferV2.maxFeeFor(0L));
    }

    @Test
    public void onlyAnOldNodesAnswerFallsBackToV1() {
        assertTrue(TransferV2.notSupported("Node error: UNSUPPORTED_TX_VERSION"));
        assertFalse(TransferV2.notSupported("INSUFFICIENT_BALANCE"));
        assertFalse(TransferV2.notSupported("SIGNATURE_REUSED"));
        assertFalse(TransferV2.notSupported(null));
    }

    @Test
    public void amountsConvertToRawUnitsExactly() {
        assertEquals(29_000_000L, TransferV2.rawUnits(0.29));
        assertEquals(1L, TransferV2.rawUnits(0.00000001));
        assertEquals(12_345_678_912_345_678L, TransferV2.rawUnits(123456789.12345678));
        assertEquals(0L, TransferV2.rawUnits(0.000000001));
    }
}
