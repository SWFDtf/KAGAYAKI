package de.swfdtf.state;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Arrays;
import javax.crypto.AEADBadTagException;

/**
 * AEAD-Cross-Save-Verschlüsselung mit {@code XChaCha20-Poly1305} und {@code HKDF-SHA256} ({@code #2226}).
 *
 * <p>Umschlagformat (plattformunabhängig, Big-Endian-Längen):</p>
 * <pre>
 *   "KXS1" | u32 headerLength | header (Klartext-Metadaten) | 24-Byte-Nonce | Ciphertext | 16-Byte-Tag
 * </pre>
 * <p>Magic, Länge und Klartext-Header bilden zusammen die Associated Data, die Nonce geht über die
 * HChaCha20-Subkey-Ableitung ein. Damit scheitert jede Änderung an irgendeinem Byte des Umschlags
 * deterministisch mit {@link AEADBadTagException}; auch strukturell ungültige Umschläge werden so gemeldet.
 * Der Datenschlüssel wird per HKDF aus Master-Secret, Salt und dem Kontext {@value #HKDF_INFO} abgeleitet.</p>
 */
public final class CrossSaveCipher {

    /** HKDF-Kontext-Info für Cross-Save-Schlüssel. */
    public static final String HKDF_INFO = "KAGAYAKI/cross-save/v1";

    private static final byte[] MAGIC = {'K', 'X', 'S', '1'};
    private static final int PREFIX = MAGIC.length + 4;

    private final byte[] key;
    private final SecureRandom random;

    /**
     * Ergebnis eines erfolgreichen Öffnens.
     *
     * @param header  authentifizierter Klartext-Header
     * @param payload entschlüsselter Payload
     */
    public record Opened(byte[] header, byte[] payload) {
    }

    /**
     * Leitet den Datenschlüssel ab und nutzt {@link SecureRandom} für Nonces.
     *
     * @param masterSecret geräteübergreifendes Geheimnis (z. B. aus dem Konto)
     * @param salt         Salt (z. B. Profil-ID)
     */
    public CrossSaveCipher(byte[] masterSecret, byte[] salt) {
        this(masterSecret, salt, new SecureRandom());
    }

    /**
     * Leitet den Datenschlüssel ab.
     *
     * @param masterSecret geräteübergreifendes Geheimnis
     * @param salt         Salt
     * @param random       Nonce-Quelle
     */
    public CrossSaveCipher(byte[] masterSecret, byte[] salt, SecureRandom random) {
        this.key = Hkdf.derive(salt, masterSecret, HKDF_INFO.getBytes(StandardCharsets.UTF_8),
                XChaCha20Poly1305.KEY_LENGTH);
        this.random = random;
    }

    /**
     * Versiegelt einen Payload mit zufälliger 24-Byte-Nonce.
     *
     * @param header  Klartext-Metadaten (authentifiziert, nicht verschlüsselt)
     * @param payload geheimer Save-Payload
     * @return Umschlag
     */
    public byte[] seal(byte[] header, byte[] payload) {
        byte[] nonce = new byte[XChaCha20Poly1305.NONCE_LENGTH];
        random.nextBytes(nonce);
        return seal(header, payload, nonce);
    }

    /**
     * Versiegelt einen Payload mit vorgegebener Nonce (nur für reproduzierbare Tests; Nonces dürfen pro
     * Schlüssel nie wiederverwendet werden).
     *
     * @param header  Klartext-Metadaten
     * @param payload geheimer Payload
     * @param nonce   24-Byte-Nonce
     * @return Umschlag
     */
    public byte[] seal(byte[] header, byte[] payload, byte[] nonce) {
        byte[] aad = new byte[PREFIX + header.length];
        System.arraycopy(MAGIC, 0, aad, 0, MAGIC.length);
        putInt(aad, MAGIC.length, header.length);
        System.arraycopy(header, 0, aad, PREFIX, header.length);
        byte[] ciphertext = XChaCha20Poly1305.encrypt(key, nonce, aad, payload);
        byte[] out = new byte[aad.length + nonce.length + ciphertext.length];
        System.arraycopy(aad, 0, out, 0, aad.length);
        System.arraycopy(nonce, 0, out, aad.length, nonce.length);
        System.arraycopy(ciphertext, 0, out, aad.length + nonce.length, ciphertext.length);
        return out;
    }

    /**
     * Prüft und öffnet einen Umschlag.
     *
     * @param envelope Umschlag aus {@link #seal}
     * @return Header und Payload
     * @throws AEADBadTagException bei jeder Manipulation oder strukturell ungültigem Umschlag
     */
    public Opened open(byte[] envelope) throws AEADBadTagException {
        if (envelope.length < PREFIX) {
            throw new AEADBadTagException("Umschlag zu kurz");
        }
        int headerLength = getInt(envelope, MAGIC.length);
        long aadEnd = (long) PREFIX + headerLength;
        if (headerLength < 0
                || aadEnd + XChaCha20Poly1305.NONCE_LENGTH + XChaCha20Poly1305.TAG_LENGTH > envelope.length) {
            throw new AEADBadTagException("Umschlag-Struktur ungültig");
        }
        int nonceEnd = (int) aadEnd + XChaCha20Poly1305.NONCE_LENGTH;
        byte[] aad = Arrays.copyOfRange(envelope, 0, (int) aadEnd);
        byte[] nonce = Arrays.copyOfRange(envelope, (int) aadEnd, nonceEnd);
        byte[] ciphertext = Arrays.copyOfRange(envelope, nonceEnd, envelope.length);
        byte[] payload = XChaCha20Poly1305.decrypt(key, nonce, aad, ciphertext);
        if (!Arrays.equals(aad, 0, MAGIC.length, MAGIC, 0, MAGIC.length)) {
            throw new AEADBadTagException("Magic ungültig");
        }
        return new Opened(Arrays.copyOfRange(aad, PREFIX, aad.length), payload);
    }

    private static void putInt(byte[] b, int at, int v) {
        b[at] = (byte) (v >>> 24);
        b[at + 1] = (byte) (v >>> 16);
        b[at + 2] = (byte) (v >>> 8);
        b[at + 3] = (byte) v;
    }

    private static int getInt(byte[] b, int at) {
        return (b[at] & 0xFF) << 24 | (b[at + 1] & 0xFF) << 16 | (b[at + 2] & 0xFF) << 8 | (b[at + 3] & 0xFF);
    }
}
