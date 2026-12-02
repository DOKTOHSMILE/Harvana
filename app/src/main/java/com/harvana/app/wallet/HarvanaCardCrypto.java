package com.harvana.app.wallet;

import android.content.Context;
import android.util.Base64;

import org.bouncycastle.crypto.generators.Argon2BytesGenerator;
import org.bouncycastle.crypto.params.Argon2Parameters;

import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;

import javax.crypto.Cipher;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Harvana Protocol Wallet Access Card — password-encrypted wallet backup, deliberately
 * INDEPENDENT of the device's Android Keystore (unlike SecureWalletStorage).
 * A physical card must be decryptable on ANY device by anyone who knows the
 * password — Harvana itself must never be able to decrypt it.
 *
 * KEY DERIVATION — combined PBKDF2 + Argon2id (added Sept 2026 for extra
 * hardening on a system protecting real financial wallets): the same
 * password+salt run through TWO independent, differently-designed KDFs,
 * combined via SHA-256(key1 || key2) into the final AES-256 key. An
 * attacker must break BOTH schemes, not just one — PBKDF2 alone is
 * CPU-bound and more amenable to GPU/ASIC acceleration; Argon2id is
 * deliberately memory-hard and resists that kind of hardware speedup much
 * better. Neither stage is weakened by adding the other; the combiner can
 * only add security over either alone.
 *   Stage 1: PBKDF2-HMAC-SHA512, 300,000 iterations -> 256-bit key1
 *   Stage 2: Argon2id, OWASP-recommended mobile-interactive parameters
 *            (19 MiB memory, 2 iterations, 1 thread) -> 256-bit key2
 *   Final:   AES key = SHA-256(key1 || key2)
 *
 * FORMAT 2: encrypts the wallet's raw BIP-39 entropy (16 bytes for a 12-word wallet, 32 bytes for a 24-word one;
 * a 24-word card is 60 bytes, 145 digits) — the words are 100% deterministically
 * reconstructible from entropy via WalletGenerator.mnemonicFromEntropy().
 * Payload: salt(8) || iv(12) || entropy_ciphertext || GCM tag. New cards (Dec 2026, audit W-05) carry the standard
 * 128-bit tag: 52 bytes / 126 digits (12 words), 68 bytes / 164 digits (24 words). Older cards carry a 64-bit tag:
 * 44 bytes / 106 digits, 60 bytes / 145 digits. The length tells them apart, so every card ever printed still restores.
 *   QR code    — "HARVANACARD2:" + Base64(payload)
 *   Digit code — the payload as fixed-width decimal digits, grouped by 5 -> printable QR-damage fallback
 */
public final class HarvanaCardCrypto {

    public static final String FORMAT_PREFIX = "HARVANACARD2:";

    public static final int MIN_PASSWORD_LENGTH = 24;

    private static final int SALT_LENGTH = 8;
    private static final int GCM_IV_LENGTH = 12;
    private static final int GCM_TAG_LENGTH_BITS = 128;          // new cards
    private static final int LEGACY_GCM_TAG_LENGTH_BITS = 64;    // cards made before Dec 2026: read only
    /** A card holds the phrase's entropy: 16 bytes for a 12-word wallet, 32 bytes for a 24-word wallet. */
    private static final int OVERHEAD = SALT_LENGTH + GCM_IV_LENGTH + (GCM_TAG_LENGTH_BITS / 8);                // 36
    private static final int LEGACY_OVERHEAD = SALT_LENGTH + GCM_IV_LENGTH + (LEGACY_GCM_TAG_LENGTH_BITS / 8);  // 28
    private static final int TOTAL_BYTES = OVERHEAD + 16;             // 52: a 12-word card
    private static final int TOTAL_BYTES_24 = OVERHEAD + 32;          // 68: a 24-word card
    private static final int LEGACY_TOTAL_BYTES = LEGACY_OVERHEAD + 16;     // 44
    private static final int LEGACY_TOTAL_BYTES_24 = LEGACY_OVERHEAD + 32;  // 60

    /** Fixed digit widths for a lossless round trip: ceil(bytes * log10(256)). */
    public static final int DIGIT_CODE_LENGTH = 126;
    public static final int DIGIT_CODE_LENGTH_24 = 164;
    public static final int LEGACY_DIGIT_CODE_LENGTH = 106;
    public static final int LEGACY_DIGIT_CODE_LENGTH_24 = 145;

    /** True for a digit-code length any card (new or older) uses. */
    public static boolean isDigitCodeLength(int n) {
        return n == DIGIT_CODE_LENGTH || n == DIGIT_CODE_LENGTH_24 || n == LEGACY_DIGIT_CODE_LENGTH || n == LEGACY_DIGIT_CODE_LENGTH_24;
    }

    private static int bytesForDigits(int n) {
        return n == DIGIT_CODE_LENGTH_24 ? TOTAL_BYTES_24 : n == DIGIT_CODE_LENGTH ? TOTAL_BYTES
                : n == LEGACY_DIGIT_CODE_LENGTH_24 ? LEGACY_TOTAL_BYTES_24 : LEGACY_TOTAL_BYTES;
    }

    private static int digitsForBytes(int n) {
        return n == TOTAL_BYTES_24 ? DIGIT_CODE_LENGTH_24 : n == TOTAL_BYTES ? DIGIT_CODE_LENGTH
                : n == LEGACY_TOTAL_BYTES_24 ? LEGACY_DIGIT_CODE_LENGTH_24 : LEGACY_DIGIT_CODE_LENGTH;
    }

    private static final int PBKDF2_ITERATIONS = 300_000;
    private static final int AES_KEY_LENGTH_BITS = 256;

    // Argon2id cost parameters — OWASP's minimum recommended profile for an
    // interactive (user-waiting) context: memory=19 MiB, iterations=2,
    // parallelism=1. This already runs alongside PBKDF2's 300k iterations
    // on a background thread (see CreateHarvanaCardActivity/RestoreWalletActivity),
    // so combined cost is roughly 2-4 seconds on a modern phone — acceptable
    // for a deliberate, rare action like creating or restoring a wallet card.
    private static final int ARGON2_MEMORY_KB = 19_456;
    private static final int ARGON2_ITERATIONS = 2;
    private static final int ARGON2_PARALLELISM = 1;
    private static final int ARGON2_OUTPUT_BYTES = 32; // 256 bits

    private HarvanaCardCrypto() {}

    public static final class ValidationException extends Exception {
        public ValidationException(String message) { super(message); }
    }

    public static void validatePassword(String password) throws ValidationException {
        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            throw new ValidationException(
                    "Password must be at least " + MIN_PASSWORD_LENGTH + " characters (including spaces).");
        }
        if (password.trim().length() < MIN_PASSWORD_LENGTH) {
            throw new ValidationException(
                    "Password must contain at least " + MIN_PASSWORD_LENGTH + " real characters, not just spaces.");
        }
    }

    // ── Encryption ───────────────────────────────────────────────────────

    private static byte[] encryptToRawBytes(Context context, String mnemonic, String password) throws Exception {
        if (mnemonic == null || mnemonic.trim().isEmpty()) {
            throw new IllegalArgumentException("Mnemonic must not be empty.");
        }
        validatePassword(password);

        byte[] entropy = WalletGenerator.entropyFromMnemonic(context, mnemonic);
        if (entropy == null) {
            throw new IllegalArgumentException("This mnemonic's checksum doesn't verify — cannot create a card from it.");
        }

        SecureRandom random = new SecureRandom();
        byte[] salt = new byte[SALT_LENGTH];
        random.nextBytes(salt);

        SecretKeySpec key = deriveKey(password, salt);

        byte[] iv = new byte[GCM_IV_LENGTH];
        random.nextBytes(iv);

        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv));

        byte[] ciphertextWithTag = cipher.doFinal(entropy);

        byte[] raw = new byte[OVERHEAD + entropy.length];
        System.arraycopy(salt, 0, raw, 0, SALT_LENGTH);
        System.arraycopy(iv, 0, raw, SALT_LENGTH, GCM_IV_LENGTH);
        System.arraycopy(ciphertextWithTag, 0, raw, SALT_LENGTH + GCM_IV_LENGTH, ciphertextWithTag.length);
        return raw;
    }

    public static String encryptToQrString(Context context, String mnemonic, String password) throws Exception {
        return encryptToQrString(context, mnemonic, password, null);
    }

    /**
     * The QR also carries the card's tag (owner, 20 Oct 2026), after a '#': it is printed on the card anyway and is not
     * secret. Restoring the card names the wallet with it ("My main wallet" instead of "Wallet 1").
     */
    public static String encryptToQrString(Context context, String mnemonic, String password, String tag) throws Exception {
        byte[] raw = encryptToRawBytes(context, mnemonic, password);
        String t = tag == null ? "" : tag.trim();
        if (t.length() > 40) t = t.substring(0, 40);
        return FORMAT_PREFIX + Base64.encodeToString(raw, Base64.NO_WRAP)
                + (t.isEmpty() ? "" : "#" + java.net.URLEncoder.encode(t, "UTF-8"));
    }

    /** The tag a card's QR carries, or "" (older cards carry none). */
    public static String tagOf(String scannedText) {
        if (scannedText == null) return "";
        int hash = scannedText.indexOf('#');
        if (hash < 0) return "";
        try { return java.net.URLDecoder.decode(scannedText.substring(hash + 1), "UTF-8").trim(); }
        catch (Exception e) { return ""; }
    }

    public static String encryptToDigitCode(Context context, String mnemonic, String password) throws Exception {
        byte[] raw = encryptToRawBytes(context, mnemonic, password);
        return rawBytesToDigitString(raw);
    }

    // ── Decryption ───────────────────────────────────────────────────────

    public static final class DecryptResult {
        public final boolean success;
        public final String mnemonic;
        public final String errorMessage;

        private DecryptResult(boolean success, String mnemonic, String errorMessage) {
            this.success = success;
            this.mnemonic = mnemonic;
            this.errorMessage = errorMessage;
        }

        static DecryptResult ok(String mnemonic) { return new DecryptResult(true, mnemonic, null); }
        static DecryptResult fail(String message) { return new DecryptResult(false, null, message); }
    }

    public static DecryptResult decryptCardPayload(Context context, String scannedText, String password) {
        if (scannedText == null || !scannedText.startsWith(FORMAT_PREFIX)) {
            return DecryptResult.fail("This QR code isn't a Harvana Protocol Wallet Access Card.");
        }
        try {
            String body = scannedText.substring(FORMAT_PREFIX.length());
            int hash = body.indexOf('#');
            if (hash >= 0) body = body.substring(0, hash);                       // the tag after '#' is not part of the secret
            byte[] raw = Base64.decode(body, Base64.NO_WRAP);
            return decryptRawBytes(context, raw, password);
        } catch (Exception e) {
            return DecryptResult.fail("This card's QR code looks damaged or incomplete.");
        }
    }

    public static DecryptResult decryptDigitCode(Context context, String digitCode, String password) {
        if (digitCode == null) {
            return DecryptResult.fail("Enter the digit code from the back of the card.");
        }
        String cleaned = digitCode.replaceAll("[^0-9]", "");
        if (!isDigitCodeLength(cleaned.length())) {
            return DecryptResult.fail("That's " + cleaned.length() + " digits. A card code has " + DIGIT_CODE_LENGTH_24 + ", "
                    + DIGIT_CODE_LENGTH + ", " + LEGACY_DIGIT_CODE_LENGTH_24 + " or " + LEGACY_DIGIT_CODE_LENGTH + " digits. Check for a missing or extra digit.");
        }
        try {
            byte[] raw = digitStringToRawBytes(cleaned, bytesForDigits(cleaned.length()));
            return decryptRawBytes(context, raw, password);
        } catch (Exception e) {
            return DecryptResult.fail("Couldn't read this code. Please check it against the card.");
        }
    }

    private static DecryptResult decryptRawBytes(Context context, byte[] raw, String password) {
        if (raw == null || (raw.length != TOTAL_BYTES && raw.length != TOTAL_BYTES_24
                && raw.length != LEGACY_TOTAL_BYTES && raw.length != LEGACY_TOTAL_BYTES_24)) {
            return DecryptResult.fail("This card's data looks damaged or incomplete.");
        }
        if (password == null || password.trim().isEmpty()) {
            return DecryptResult.fail("Enter the password for this card.");
        }
        try {
            byte[] salt = new byte[SALT_LENGTH];
            byte[] iv = new byte[GCM_IV_LENGTH];
            byte[] ciphertextWithTag = new byte[raw.length - SALT_LENGTH - GCM_IV_LENGTH];
            System.arraycopy(raw, 0, salt, 0, SALT_LENGTH);
            System.arraycopy(raw, SALT_LENGTH, iv, 0, GCM_IV_LENGTH);
            System.arraycopy(raw, SALT_LENGTH + GCM_IV_LENGTH, ciphertextWithTag, 0, ciphertextWithTag.length);

            SecretKeySpec key = deriveKey(password, salt);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            boolean legacy = raw.length == LEGACY_TOTAL_BYTES || raw.length == LEGACY_TOTAL_BYTES_24;
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(legacy ? LEGACY_GCM_TAG_LENGTH_BITS : GCM_TAG_LENGTH_BITS, iv));

            byte[] entropy = cipher.doFinal(ciphertextWithTag);
            String mnemonic = WalletGenerator.mnemonicFromEntropy(context, entropy);
            if (mnemonic == null) {
                return DecryptResult.fail("Decrypted, but couldn't rebuild a valid recovery phrase from it.");
            }
            return DecryptResult.ok(mnemonic);
        } catch (javax.crypto.AEADBadTagException e) {
            return DecryptResult.fail("Wrong password. Please try again.");
        } catch (Exception e) {
            return DecryptResult.fail("Couldn't read this card: " + com.harvana.app.utils.ErrorText.of(e));
        }
    }

    // ── Digit encoding (BigInteger base-10, fixed width for lossless round-trip) ──

    private static String rawBytesToDigitString(byte[] raw) {
        BigInteger value = new BigInteger(1, raw);
        String digits = value.toString();
        StringBuilder sb = new StringBuilder();
        int width = digitsForBytes(raw.length);
        for (int i = digits.length(); i < width; i++) sb.append('0');
        sb.append(digits);
        return sb.toString();
    }

    private static byte[] digitStringToRawBytes(String digits, int totalBytes) {
        BigInteger value = new BigInteger(digits);
        byte[] rawSigned = value.toByteArray();
        byte[] result = new byte[totalBytes];
        int srcStart = Math.max(0, rawSigned.length - totalBytes);
        int destStart = Math.max(0, totalBytes - rawSigned.length);
        int copyLen = rawSigned.length - srcStart;
        System.arraycopy(rawSigned, srcStart, result, destStart, copyLen);
        return result;
    }

    public static String formatDigitCodeForDisplay(String rawDigits) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < rawDigits.length(); i++) {
            if (i > 0 && i % 5 == 0) sb.append(' ');
            sb.append(rawDigits.charAt(i));
        }
        return sb.toString();
    }

    // ── Combined KDF: PBKDF2-HMAC-SHA512 + Argon2id -> SHA-256(key1 || key2) ──

    private static SecretKeySpec deriveKey(String password, byte[] salt) throws Exception {
        byte[] key1 = derivePbkdf2(password, salt);
        byte[] key2 = deriveArgon2id(password, salt);

        MessageDigest sha256 = MessageDigest.getInstance("SHA-256");
        sha256.update(key1);
        sha256.update(key2);
        byte[] combined = sha256.digest(); // 32 bytes = 256 bits, exactly what AES-256 needs

        // Defensive zeroing of the intermediate key material — best-effort,
        // since Java strings/arrays aren't guaranteed-erasable, but costs nothing.
        java.util.Arrays.fill(key1, (byte) 0);
        java.util.Arrays.fill(key2, (byte) 0);

        return new SecretKeySpec(combined, "AES");
    }

    private static byte[] derivePbkdf2(String password, byte[] salt) throws Exception {
        // Same bytes as SecretKeyFactory "PBKDF2WithHmacSHA512", which Android 6 and 7 do not have.
        return com.harvana.app.crypto.Pbkdf2.hmacSha512(password.getBytes(java.nio.charset.StandardCharsets.UTF_8),
                salt, PBKDF2_ITERATIONS, AES_KEY_LENGTH_BITS / 8);
    }

    private static byte[] deriveArgon2id(String password, byte[] salt) {
        Argon2Parameters params = new Argon2Parameters.Builder(Argon2Parameters.ARGON2_id)
                .withVersion(Argon2Parameters.ARGON2_VERSION_13)
                .withIterations(ARGON2_ITERATIONS)
                .withMemoryAsKB(ARGON2_MEMORY_KB)
                .withParallelism(ARGON2_PARALLELISM)
                .withSalt(salt)
                .build();

        Argon2BytesGenerator generator = new Argon2BytesGenerator();
        generator.init(params);

        byte[] passwordBytes = password.getBytes(StandardCharsets.UTF_8);
        byte[] output = new byte[ARGON2_OUTPUT_BYTES];
        generator.generateBytes(passwordBytes, output);
        java.util.Arrays.fill(passwordBytes, (byte) 0);
        return output;
    }
}
