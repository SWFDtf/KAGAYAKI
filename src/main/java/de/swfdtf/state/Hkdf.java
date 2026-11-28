package de.swfdtf.state;

import java.security.GeneralSecurityException;
import java.util.Arrays;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * HKDF mit HMAC-SHA256 nach RFC 5869 (Extract-and-Expand) zur Ableitung der Cross-Save-Schlüssel
 * ({@code #2226}).
 */
public final class Hkdf {

    private static final String HMAC = "HmacSHA256";
    private static final int HASH_LEN = 32;

    private Hkdf() {
    }

    /**
     * HKDF-Extract: {@code PRK = HMAC-SHA256(salt, ikm)}.
     *
     * @param salt optionaler Salt ({@code null} oder leer = 32 Null-Bytes)
     * @param ikm  Eingangs-Schlüsselmaterial
     * @return 32-Byte-Pseudozufallsschlüssel
     */
    public static byte[] extract(byte[] salt, byte[] ikm) {
        byte[] effectiveSalt = salt == null || salt.length == 0 ? new byte[HASH_LEN] : salt;
        return hmac(effectiveSalt, ikm);
    }

    /**
     * HKDF-Expand: erzeugt {@code length} Byte Ausgabe aus PRK und Kontext-Info.
     *
     * @param prk    Pseudozufallsschlüssel (mindestens 32 Byte)
     * @param info   Kontext-Info ({@code null} = leer)
     * @param length gewünschte Länge (1..8160)
     * @return Schlüsselmaterial
     */
    public static byte[] expand(byte[] prk, byte[] info, int length) {
        if (length < 1 || length > 255 * HASH_LEN) {
            throw new IllegalArgumentException("HKDF-Länge ungültig: " + length);
        }
        byte[] safeInfo = info == null ? new byte[0] : info;
        byte[] out = new byte[length];
        byte[] previous = new byte[0];
        int written = 0;
        for (int counter = 1; written < length; counter++) {
            byte[] input = new byte[previous.length + safeInfo.length + 1];
            System.arraycopy(previous, 0, input, 0, previous.length);
            System.arraycopy(safeInfo, 0, input, previous.length, safeInfo.length);
            input[input.length - 1] = (byte) counter;
            previous = hmac(prk, input);
            int take = Math.min(HASH_LEN, length - written);
            System.arraycopy(previous, 0, out, written, take);
            written += take;
        }
        Arrays.fill(previous, (byte) 0);
        return out;
    }

    /**
     * Kombiniertes Extract-and-Expand.
     *
     * @param salt   optionaler Salt
     * @param ikm    Eingangs-Schlüsselmaterial
     * @param info   Kontext-Info
     * @param length gewünschte Länge
     * @return Schlüsselmaterial
     */
    public static byte[] derive(byte[] salt, byte[] ikm, byte[] info, int length) {
        byte[] prk = extract(salt, ikm);
        try {
            return expand(prk, info, length);
        } finally {
            Arrays.fill(prk, (byte) 0);
        }
    }

    private static byte[] hmac(byte[] key, byte[] data) {
        try {
            Mac mac = Mac.getInstance(HMAC);
            mac.init(new SecretKeySpec(key, HMAC));
            return mac.doFinal(data);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HmacSHA256 nicht verfügbar", e);
        }
    }
}
