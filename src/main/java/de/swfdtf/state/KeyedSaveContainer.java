package de.swfdtf.state;

import java.nio.ByteBuffer;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.function.IntFunction;
import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Verschlüsselter Save-Container mit {@code keyId} im Header ({@code #2243}), damit mehrere Schlüsselversionen
 * gleichzeitig aktiv sein können.
 *
 * <p>Format: {@code "KRSV" | Version 1 | int keyId | 12-Byte-Nonce | ChaCha20-Poly1305(Klartext)}; der komplette
 * Header ist AAD, eine geänderte {@code keyId} scheitert daher an der Authentifizierung.</p>
 */
public final class KeyedSaveContainer {

    /** Headerlänge in Bytes. */
    public static final int HEADER_LENGTH = 4 + 1 + 4 + 12;

    private static final byte[] MAGIC = {'K', 'R', 'S', 'V'};
    private static final byte VERSION = 1;
    private static final int TAG_LENGTH = 16;

    private KeyedSaveContainer() {
    }

    /**
     * Versiegelt einen Klartext.
     *
     * @param keyId     Schlüsselversion
     * @param key       32-Byte-Schlüssel dieser Version
     * @param plaintext Klartext
     * @param random    Zufallsquelle für die Nonce
     * @return Container
     * @throws GeneralSecurityException bei Kryptofehlern
     */
    public static byte[] seal(int keyId, byte[] key, byte[] plaintext, SecureRandom random)
            throws GeneralSecurityException {
        byte[] nonce = new byte[12];
        random.nextBytes(nonce);
        byte[] header = ByteBuffer.allocate(HEADER_LENGTH).put(MAGIC).put(VERSION).putInt(keyId).put(nonce).array();
        Cipher cipher = Cipher.getInstance("ChaCha20-Poly1305");
        cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "ChaCha20"), new IvParameterSpec(nonce));
        cipher.updateAAD(header);
        byte[] body = cipher.doFinal(plaintext);
        byte[] out = Arrays.copyOf(header, HEADER_LENGTH + body.length);
        System.arraycopy(body, 0, out, HEADER_LENGTH, body.length);
        return out;
    }

    /**
     * Liest die Schlüsselversion aus dem Header.
     *
     * @param container Container
     * @return {@code keyId}
     * @throws GeneralSecurityException bei fehlendem oder fremdem Header
     */
    public static int keyId(byte[] container) throws GeneralSecurityException {
        if (container.length < HEADER_LENGTH + TAG_LENGTH
                || !Arrays.equals(Arrays.copyOf(container, 4), MAGIC) || container[4] != VERSION) {
            throw new GeneralSecurityException("not a keyed save container");
        }
        return ByteBuffer.wrap(container, 5, 4).getInt();
    }

    /**
     * Öffnet einen Container mit dem Schlüssel seiner {@code keyId}.
     *
     * @param container Container
     * @param keys      liefert den Schlüssel zu einer {@code keyId} oder {@code null}
     * @return Klartext
     * @throws GeneralSecurityException bei unbekannter Version, falschem Schlüssel oder Manipulation
     */
    public static byte[] open(byte[] container, IntFunction<byte[]> keys) throws GeneralSecurityException {
        int keyId = keyId(container);
        byte[] key = keys.apply(keyId);
        if (key == null) {
            throw new GeneralSecurityException("no active key for keyId " + keyId);
        }
        Cipher cipher = Cipher.getInstance("ChaCha20-Poly1305");
        cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "ChaCha20"),
                new IvParameterSpec(Arrays.copyOfRange(container, 9, HEADER_LENGTH)));
        cipher.updateAAD(container, 0, HEADER_LENGTH);
        return cipher.doFinal(container, HEADER_LENGTH, container.length - HEADER_LENGTH);
    }
}
