package de.swfdtf.net;

import java.math.BigInteger;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.interfaces.XECPublicKey;
import java.security.spec.NamedParameterSpec;
import java.security.spec.XECPrivateKeySpec;
import java.security.spec.XECPublicKeySpec;
import java.util.Objects;
import javax.crypto.AEADBadTagException;
import javax.crypto.Cipher;
import javax.crypto.KeyAgreement;
import javax.crypto.Mac;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Verschlüsselung und Authentifizierung von Paketen ({@code #5029}): ChaCha20-Poly1305-AEAD pro Verbindung,
 * X25519-Schlüsselaustausch (HKDF-SHA256 je Richtung getrennt) und Replay-Schutz über ein Nonce-Fenster.
 *
 * <p>Paketformat: {@code u64 Zähler (big-endian) · Chiffretext · 16 Byte Poly1305-Tag}. Der Zähler ist zugleich
 * Nonce (12 Byte: 4 Nullbytes + Zähler) und zusätzliche authentifizierte Daten. Der Empfänger prüft zuerst das
 * Fenster (1024 Zähler), danach das Tag; erst ein authentisches Paket markiert seinen Zähler als gesehen. Manipulierte
 * Pakete zählen in {@link #rejectedAuthentication()}, wiederholte oder zu alte in {@link #rejectedReplay()}.
 * Es gibt keine Server-Identitätsprüfung (anonymer Schlüsselaustausch); Schutz gegen aktive Man-in-the-Middle-Angriffe
 * erfordert eine zusätzliche Zertifizierung. Nicht thread-sicher.</p>
 */
public final class PacketCrypto {

    /** Zusätzliche Bytes je Paket (Zähler + Tag). */
    public static final int OVERHEAD = 8 + 16;
    /** Größe des Replay-Fensters in Paketen. */
    public static final int REPLAY_WINDOW = 1024;
    /** Länge der rohen X25519-Schlüssel in Bytes. */
    public static final int KEY_BYTES = 32;

    private static final String CIPHER = "ChaCha20-Poly1305";

    private final SecretKeySpec sendKey;
    private final SecretKeySpec receiveKey;
    private final Cipher sendCipher;
    private final Cipher receiveCipher;
    private final boolean[] seen = new boolean[REPLAY_WINDOW];
    private long sendCounter;
    private long highest = -1;
    private long accepted;
    private long rejectedAuth;
    private long rejectedReplay;

    private PacketCrypto(byte[] sendKeyBytes, byte[] receiveKeyBytes) {
        this.sendKey = new SecretKeySpec(sendKeyBytes, "ChaCha20");
        this.receiveKey = new SecretKeySpec(receiveKeyBytes, "ChaCha20");
        try {
            this.sendCipher = Cipher.getInstance(CIPHER);
            this.receiveCipher = Cipher.getInstance(CIPHER);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("ChaCha20-Poly1305 nicht verfügbar", e);
        }
    }

    /**
     * Erzeugt eine Verbindung aus zwei vorhandenen 32-Byte-Schlüsseln.
     *
     * @param sendKey    Schlüssel für ausgehende Pakete
     * @param receiveKey Schlüssel für eingehende Pakete
     * @return Verbindungskontext
     */
    public static PacketCrypto fromKeys(byte[] sendKey, byte[] receiveKey) {
        if (sendKey.length != KEY_BYTES || receiveKey.length != KEY_BYTES) {
            throw new IllegalArgumentException("keys must be 32 bytes");
        }
        return new PacketCrypto(sendKey.clone(), receiveKey.clone());
    }

    /**
     * Ein X25519-Schlüsselpaar mit Ableitung der Sitzungsschlüssel.
     */
    public static final class KeyExchange {
        private final PrivateKey privateKey;
        private final byte[] publicRaw;

        private KeyExchange(PrivateKey privateKey, byte[] publicRaw) {
            this.privateKey = privateKey;
            this.publicRaw = publicRaw;
        }

        /**
         * Erzeugt ein zufälliges Schlüsselpaar.
         *
         * @return Schlüsselaustausch
         */
        public static KeyExchange generate() {
            try {
                KeyPairGenerator g = KeyPairGenerator.getInstance("X25519");
                KeyPair kp = g.generateKeyPair();
                return new KeyExchange(kp.getPrivate(), rawPublic((XECPublicKey) kp.getPublic()));
            } catch (GeneralSecurityException e) {
                throw new IllegalStateException("X25519 nicht verfügbar", e);
            }
        }

        /**
         * Erzeugt ein Schlüsselpaar aus einem rohen 32-Byte-Skalar (RFC 7748), z. B. für Testvektoren.
         *
         * @param scalar privater Schlüssel (32 Byte)
         * @return Schlüsselaustausch
         */
        public static KeyExchange fromPrivateKey(byte[] scalar) {
            try {
                KeyFactory f = KeyFactory.getInstance("X25519");
                PrivateKey priv = f.generatePrivate(new XECPrivateKeySpec(NamedParameterSpec.X25519, scalar.clone()));
                KeyAgreement ka = KeyAgreement.getInstance("X25519");
                ka.init(priv);
                byte[] base = new byte[KEY_BYTES];
                base[0] = 9;
                PublicKey basePoint = toPublic(base);
                ka.doPhase(basePoint, true);
                return new KeyExchange(priv, ka.generateSecret());
            } catch (GeneralSecurityException e) {
                throw new IllegalArgumentException("ungültiger X25519-Schlüssel", e);
            }
        }

        /**
         * Roher öffentlicher Schlüssel (u-Koordinate, little-endian, 32 Byte).
         *
         * @return Kopie des öffentlichen Schlüssels
         */
        public byte[] publicKey() {
            return publicRaw.clone();
        }

        /**
         * Gemeinsames X25519-Geheimnis.
         *
         * @param peerPublic öffentlicher Schlüssel der Gegenstelle (32 Byte)
         * @return 32 Byte Geheimnis
         * @throws IllegalArgumentException bei ungültigem oder niedrig-geordnetem Schlüssel
         */
        public byte[] sharedSecret(byte[] peerPublic) {
            try {
                KeyAgreement ka = KeyAgreement.getInstance("X25519");
                ka.init(privateKey);
                ka.doPhase(toPublic(peerPublic), true);
                return ka.generateSecret();
            } catch (GeneralSecurityException e) {
                throw new IllegalArgumentException("ungültiger öffentlicher Schlüssel", e);
            }
        }

        /**
         * Leitet die Sitzungsschlüssel auf Client-Seite ab.
         *
         * @param serverPublic öffentlicher Schlüssel des Servers
         * @return Verbindungskontext (sendet mit dem Client→Server-Schlüssel)
         */
        public PacketCrypto deriveClient(byte[] serverPublic) {
            byte[][] keys = deriveKeys(sharedSecret(serverPublic), publicRaw, serverPublic);
            return new PacketCrypto(keys[0], keys[1]);
        }

        /**
         * Leitet die Sitzungsschlüssel auf Server-Seite ab.
         *
         * @param clientPublic öffentlicher Schlüssel des Clients
         * @return Verbindungskontext (sendet mit dem Server→Client-Schlüssel)
         */
        public PacketCrypto deriveServer(byte[] clientPublic) {
            byte[][] keys = deriveKeys(sharedSecret(clientPublic), clientPublic, publicRaw);
            return new PacketCrypto(keys[1], keys[0]);
        }
    }

    private static byte[] rawPublic(XECPublicKey key) {
        byte[] be = key.getU().toByteArray();
        byte[] le = new byte[KEY_BYTES];
        for (int i = 0; i < Math.min(be.length, KEY_BYTES); i++) {
            le[i] = be[be.length - 1 - i];
        }
        return le;
    }

    private static PublicKey toPublic(byte[] raw) throws GeneralSecurityException {
        if (raw.length != KEY_BYTES) {
            throw new IllegalArgumentException("public key must be 32 bytes");
        }
        byte[] be = new byte[KEY_BYTES];
        for (int i = 0; i < KEY_BYTES; i++) {
            be[KEY_BYTES - 1 - i] = raw[i];
        }
        be[0] &= 0x7F;
        return KeyFactory.getInstance("X25519")
                .generatePublic(new XECPublicKeySpec(NamedParameterSpec.X25519, new BigInteger(1, be)));
    }

    /** HKDF-SHA256 (RFC 5869), Salt {@code clientPub || serverPub}: Client→Server- und Server→Client-Schlüssel. */
    private static byte[][] deriveKeys(byte[] shared, byte[] clientPub, byte[] serverPub) {
        try {
            byte[] salt = new byte[clientPub.length + serverPub.length];
            System.arraycopy(clientPub, 0, salt, 0, clientPub.length);
            System.arraycopy(serverPub, 0, salt, clientPub.length, serverPub.length);
            byte[] prk = hmac(salt, shared);
            byte[] info = "kagayaki-net-v1".getBytes(java.nio.charset.StandardCharsets.US_ASCII);
            byte[] t1 = hmac(prk, concat(info, new byte[] {1}));
            byte[] t2 = hmac(prk, concat(t1, info, new byte[] {2}));
            return new byte[][] {t1, t2};
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HMAC-SHA256 nicht verfügbar", e);
        }
    }

    static byte[] hmac(byte[] key, byte[] data) throws GeneralSecurityException {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(key, "HmacSHA256"));
        return mac.doFinal(data);
    }

    private static byte[] concat(byte[]... parts) {
        int n = 0;
        for (byte[] p : parts) {
            n += p.length;
        }
        byte[] out = new byte[n];
        int off = 0;
        for (byte[] p : parts) {
            System.arraycopy(p, 0, out, off, p.length);
            off += p.length;
        }
        return out;
    }

    private static byte[] nonce(long counter) {
        byte[] n = new byte[12];
        for (int i = 0; i < 8; i++) {
            n[11 - i] = (byte) (counter >>> (8 * i));
        }
        return n;
    }

    private static byte[] counterBytes(long counter) {
        byte[] b = new byte[8];
        for (int i = 0; i < 8; i++) {
            b[7 - i] = (byte) (counter >>> (8 * i));
        }
        return b;
    }

    /**
     * Verschlüsselt und authentifiziert ein Paket.
     *
     * @param plain Nutzdaten
     * @param len   Länge der Nutzdaten
     * @return Paket ({@code len + OVERHEAD} Byte)
     */
    public byte[] seal(byte[] plain, int len) {
        Objects.requireNonNull(plain, "plain must not be null");
        long counter = sendCounter++;
        try {
            sendCipher.init(Cipher.ENCRYPT_MODE, sendKey, new IvParameterSpec(nonce(counter)));
            byte[] header = counterBytes(counter);
            sendCipher.updateAAD(header);
            byte[] out = new byte[len + OVERHEAD];
            System.arraycopy(header, 0, out, 0, 8);
            sendCipher.doFinal(plain, 0, len, out, 8);
            return out;
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Verschlüsselung fehlgeschlagen", e);
        }
    }

    /**
     * Prüft und entschlüsselt ein Paket. Manipulierte, wiederholte und zu alte Pakete werden verworfen und gezählt.
     *
     * @param packet empfangenes Paket
     * @param len    Länge in Bytes
     * @return Klartext oder {@code null}, wenn das Paket verworfen wurde
     */
    public byte[] open(byte[] packet, int len) {
        if (len < OVERHEAD) {
            rejectedAuth++;
            return null;
        }
        long counter = 0;
        for (int i = 0; i < 8; i++) {
            counter = (counter << 8) | (packet[i] & 0xFFL);
        }
        if (counter < 0 || !windowAllows(counter)) {
            rejectedReplay++;
            return null;
        }
        try {
            receiveCipher.init(Cipher.DECRYPT_MODE, receiveKey, new IvParameterSpec(nonce(counter)));
            receiveCipher.updateAAD(packet, 0, 8);
            byte[] plain = receiveCipher.doFinal(packet, 8, len - 8);
            markSeen(counter);
            accepted++;
            return plain;
        } catch (AEADBadTagException e) {
            rejectedAuth++;
            return null;
        } catch (GeneralSecurityException e) {
            rejectedAuth++;
            return null;
        }
    }

    private boolean windowAllows(long counter) {
        if (counter > highest) {
            return true;
        }
        long age = highest - counter;
        return age < REPLAY_WINDOW && !seen[(int) (counter % REPLAY_WINDOW)];
    }

    private void markSeen(long counter) {
        if (counter > highest) {
            long from = Math.max(highest + 1, counter - REPLAY_WINDOW + 1);
            for (long c = from; c <= counter; c++) {
                seen[(int) (c % REPLAY_WINDOW)] = false;
            }
            highest = counter;
        }
        seen[(int) (counter % REPLAY_WINDOW)] = true;
    }

    /**
     * Erfolgreich entschlüsselte Pakete.
     *
     * @return Anzahl
     */
    public long accepted() {
        return accepted;
    }

    /**
     * Wegen fehlerhaftem Tag (Manipulation, falscher Schlüssel, zu kurz) verworfene Pakete.
     *
     * @return Anzahl
     */
    public long rejectedAuthentication() {
        return rejectedAuth;
    }

    /**
     * Wegen Wiederholung oder zu altem Zähler verworfene Pakete.
     *
     * @return Anzahl
     */
    public long rejectedReplay() {
        return rejectedReplay;
    }

    /**
     * Nächster Sendezähler (zum Testen von Zählerständen).
     *
     * @return Zähler
     */
    public long nextSendCounter() {
        return sendCounter;
    }
}
