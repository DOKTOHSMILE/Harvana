package com.harvana.app.wallet;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Audit W-05: new cards carry a 128-bit GCM tag; every older card length still reads. */
public class CardDigitLengthTest {

    private static int digits(int bytes) { return (int) Math.ceil(bytes * Math.log10(256)); }

    @Test
    public void digitWidthsMatchTheirByteLengths() {
        assertEquals(digits(8 + 12 + 16 + 16), HarvanaCardCrypto.DIGIT_CODE_LENGTH);        // 52 bytes
        assertEquals(digits(8 + 12 + 32 + 16), HarvanaCardCrypto.DIGIT_CODE_LENGTH_24);     // 68 bytes
        assertEquals(digits(8 + 12 + 16 + 8), HarvanaCardCrypto.LEGACY_DIGIT_CODE_LENGTH);  // 44 bytes
        assertEquals(digits(8 + 12 + 32 + 8), HarvanaCardCrypto.LEGACY_DIGIT_CODE_LENGTH_24); // 60 bytes
    }

    @Test
    public void everyCardLengthIsAcceptedAndNothingElse() {
        for (int n : new int[]{126, 164, 106, 145}) assertTrue(HarvanaCardCrypto.isDigitCodeLength(n));
        for (int n : new int[]{0, 105, 107, 125, 144, 146, 163, 165}) assertFalse(HarvanaCardCrypto.isDigitCodeLength(n));
    }
}
