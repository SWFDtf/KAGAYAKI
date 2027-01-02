package de.swfdtf.state;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.Locale;

/** Readable Base32 transfer code for a 32 byte save key, with checksum ({@code #2282}). */
public final class RecoveryKeyCode {

    private static final String ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
    private static final int KEY_LENGTH = 32;
    private static final int CHECK_LENGTH = 3;
    private static final int CODE_LENGTH = (KEY_LENGTH + CHECK_LENGTH) * 8 / 5;

    private RecoveryKeyCode() {
    }

    /**
     * Encodes a key.
     *
     * @param key 32 bytes
     * @return groups of four characters separated by dashes
     */
    public static String encode(byte[] key) {
        if (key.length != KEY_LENGTH) {
            throw new IllegalArgumentException("key must be 32 bytes");
        }
        byte[] data = Arrays.copyOf(key, KEY_LENGTH + CHECK_LENGTH);
        System.arraycopy(digest(key), 0, data, KEY_LENGTH, CHECK_LENGTH);
        StringBuilder out = new StringBuilder();
        int buffer = 0;
        int bits = 0;
        for (byte b : data) {
            buffer = (buffer << 8) | (b & 0xFF);
            bits += 8;
            while (bits >= 5) {
                bits -= 5;
                out.append(ALPHABET.charAt((buffer >> bits) & 31));
            }
        }
        return out.toString().replaceAll(".{4}(?=.)", "$0-");
    }

    /**
     * Decodes a code; case, spaces and dashes are ignored.
     *
     * @param code code
     * @return key
     * @throws IllegalArgumentException if the code is mistyped
     */
    public static byte[] decode(String code) {
        String clean = code.replaceAll("[\\s-]", "").toUpperCase(Locale.ROOT);
        if (clean.length() != CODE_LENGTH) {
            throw new IllegalArgumentException("recovery code must have " + CODE_LENGTH + " characters");
        }
        byte[] data = new byte[KEY_LENGTH + CHECK_LENGTH];
        int buffer = 0;
        int bits = 0;
        int at = 0;
        for (char c : clean.toCharArray()) {
            int value = ALPHABET.indexOf(c);
            if (value < 0) {
                throw new IllegalArgumentException("invalid character in recovery code");
            }
            buffer = (buffer << 5) | value;
            bits += 5;
            if (bits >= 8) {
                bits -= 8;
                data[at++] = (byte) (buffer >> bits);
            }
        }
        byte[] key = Arrays.copyOf(data, KEY_LENGTH);
        if (!Arrays.equals(data, KEY_LENGTH, data.length, digest(key), 0, CHECK_LENGTH)) {
            throw new IllegalArgumentException("recovery code checksum mismatch");
        }
        return key;
    }

    private static byte[] digest(byte[] key) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(key);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
