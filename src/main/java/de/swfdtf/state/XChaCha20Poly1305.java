package de.swfdtf.state;

import java.security.GeneralSecurityException;
import java.util.Arrays;
import javax.crypto.AEADBadTagException;
import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * {@code AEAD_XCHACHA20_POLY1305} nach draft-irtf-cfrg-xchacha-03 ({@code #2226}).
 *
 * <p>Das JDK bietet nur {@code ChaCha20-Poly1305} mit 96-Bit-Nonce. Die 192-Bit-Nonce-Variante entsteht
 * durch {@link #hChaCha20(byte[], byte[])}-Subkey-Ableitung aus den ersten 16 Nonce-Bytes; die restlichen
 * 8 Bytes bilden (mit 4 Null-Bytes davor) die IETF-Nonce für {@code javax.crypto}. Manipulierte Ciphertexte,
 * Tags, Nonces oder AAD führen deterministisch zu {@link AEADBadTagException}.</p>
 */
public final class XChaCha20Poly1305 {

    /** Schlüssellänge in Byte. */
    public static final int KEY_LENGTH = 32;
    /** Nonce-Länge in Byte. */
    public static final int NONCE_LENGTH = 24;
    /** Tag-Länge in Byte. */
    public static final int TAG_LENGTH = 16;

    private static final int[] SIGMA = {0x61707865, 0x3320646e, 0x79622d32, 0x6b206574};

    private XChaCha20Poly1305() {
    }

    /**
     * Verschlüsselt und authentifiziert.
     *
     * @param key       32-Byte-Schlüssel
     * @param nonce     24-Byte-Nonce (pro Schlüssel eindeutig!)
     * @param aad       zusätzlich authentifizierte Daten (darf leer sein)
     * @param plaintext Klartext
     * @return Ciphertext gefolgt vom 16-Byte-Tag
     */
    public static byte[] encrypt(byte[] key, byte[] nonce, byte[] aad, byte[] plaintext) {
        try {
            return cipher(Cipher.ENCRYPT_MODE, key, nonce, aad).doFinal(plaintext);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("XChaCha20-Poly1305-Verschlüsselung fehlgeschlagen", e);
        }
    }

    /**
     * Prüft und entschlüsselt.
     *
     * @param key        32-Byte-Schlüssel
     * @param nonce      24-Byte-Nonce
     * @param aad        zusätzlich authentifizierte Daten
     * @param ciphertext Ciphertext inklusive Tag
     * @return Klartext
     * @throws AEADBadTagException wenn Ciphertext, Tag, Nonce oder AAD manipuliert wurden
     */
    public static byte[] decrypt(byte[] key, byte[] nonce, byte[] aad, byte[] ciphertext) throws AEADBadTagException {
        if (ciphertext.length < TAG_LENGTH) {
            throw new AEADBadTagException("Ciphertext kürzer als Tag");
        }
        try {
            return cipher(Cipher.DECRYPT_MODE, key, nonce, aad).doFinal(ciphertext);
        } catch (AEADBadTagException e) {
            throw e;
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("XChaCha20-Poly1305-Entschlüsselung fehlgeschlagen", e);
        }
    }

    /**
     * HChaCha20-Subkey-Ableitung (20 Runden ohne finale Addition, Ausgabe Wörter 0..3 und 12..15).
     *
     * @param key    32-Byte-Schlüssel
     * @param nonce16 16-Byte-Nonce-Präfix
     * @return 32-Byte-Subkey
     */
    public static byte[] hChaCha20(byte[] key, byte[] nonce16) {
        if (key.length != KEY_LENGTH || nonce16.length != 16) {
            throw new IllegalArgumentException("HChaCha20 erwartet 32-Byte-Schlüssel und 16-Byte-Nonce");
        }
        int[] s = new int[16];
        System.arraycopy(SIGMA, 0, s, 0, 4);
        for (int i = 0; i < 8; i++) {
            s[4 + i] = le32(key, 4 * i);
        }
        for (int i = 0; i < 4; i++) {
            s[12 + i] = le32(nonce16, 4 * i);
        }
        for (int round = 0; round < 10; round++) {
            quarter(s, 0, 4, 8, 12);
            quarter(s, 1, 5, 9, 13);
            quarter(s, 2, 6, 10, 14);
            quarter(s, 3, 7, 11, 15);
            quarter(s, 0, 5, 10, 15);
            quarter(s, 1, 6, 11, 12);
            quarter(s, 2, 7, 8, 13);
            quarter(s, 3, 4, 9, 14);
        }
        byte[] out = new byte[32];
        for (int i = 0; i < 4; i++) {
            putLe32(out, 4 * i, s[i]);
            putLe32(out, 16 + 4 * i, s[12 + i]);
        }
        return out;
    }

    private static Cipher cipher(int mode, byte[] key, byte[] nonce, byte[] aad) throws GeneralSecurityException {
        if (key.length != KEY_LENGTH || nonce.length != NONCE_LENGTH) {
            throw new IllegalArgumentException("XChaCha20-Poly1305 erwartet 32-Byte-Schlüssel und 24-Byte-Nonce");
        }
        byte[] subkey = hChaCha20(key, Arrays.copyOfRange(nonce, 0, 16));
        byte[] ietfNonce = new byte[12];
        System.arraycopy(nonce, 16, ietfNonce, 4, 8);
        Cipher cipher = Cipher.getInstance("ChaCha20-Poly1305");
        cipher.init(mode, new SecretKeySpec(subkey, "ChaCha20"), new IvParameterSpec(ietfNonce));
        Arrays.fill(subkey, (byte) 0);
        if (aad != null && aad.length > 0) {
            cipher.updateAAD(aad);
        }
        return cipher;
    }

    private static void quarter(int[] s, int a, int b, int c, int d) {
        s[a] += s[b];
        s[d] = Integer.rotateLeft(s[d] ^ s[a], 16);
        s[c] += s[d];
        s[b] = Integer.rotateLeft(s[b] ^ s[c], 12);
        s[a] += s[b];
        s[d] = Integer.rotateLeft(s[d] ^ s[a], 8);
        s[c] += s[d];
        s[b] = Integer.rotateLeft(s[b] ^ s[c], 7);
    }

    private static int le32(byte[] b, int i) {
        return (b[i] & 0xFF) | (b[i + 1] & 0xFF) << 8 | (b[i + 2] & 0xFF) << 16 | (b[i + 3] & 0xFF) << 24;
    }

    private static void putLe32(byte[] b, int i, int v) {
        b[i] = (byte) v;
        b[i + 1] = (byte) (v >>> 8);
        b[i + 2] = (byte) (v >>> 16);
        b[i + 3] = (byte) (v >>> 24);
    }
}
