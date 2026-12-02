package de.swfdtf.state;

import java.security.GeneralSecurityException;
import java.security.InvalidKeyException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Signature;
import java.security.SignatureException;
import java.security.spec.X509EncodedKeySpec;
import java.util.Arrays;

/**
 * Dünne Hülle um das JDK-Ed25519 (RFC 8032, {@code SunEC}) für Save-Manifeste ({@code #2241}).
 */
public final class Ed25519 {

    /** Länge einer Signatur in Bytes. */
    public static final int SIGNATURE_LENGTH = 64;

    /** Länge eines rohen öffentlichen Schlüssels in Bytes. */
    public static final int PUBLIC_KEY_LENGTH = 32;

    private static final String ALGORITHM = "Ed25519";
    private static final byte[] X509_PREFIX = {
        0x30, 0x2a, 0x30, 0x05, 0x06, 0x03, 0x2b, 0x65, 0x70, 0x03, 0x21, 0x00
    };

    private Ed25519() {
    }

    /**
     * Erzeugt ein neues Schlüsselpaar.
     *
     * @return Schlüsselpaar
     */
    public static KeyPair generateKeyPair() {
        try {
            return KeyPairGenerator.getInstance(ALGORITHM).generateKeyPair();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Ed25519 unavailable", e);
        }
    }

    /**
     * Signiert eine Nachricht.
     *
     * @param privateKey privater Schlüssel
     * @param message    Nachricht
     * @return 64-Byte-Signatur
     * @throws InvalidKeyException bei ungeeignetem Schlüssel
     */
    public static byte[] sign(PrivateKey privateKey, byte[] message) throws InvalidKeyException {
        try {
            Signature signature = Signature.getInstance(ALGORITHM);
            signature.initSign(privateKey);
            signature.update(message);
            return signature.sign();
        } catch (InvalidKeyException e) {
            throw e;
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Ed25519 unavailable", e);
        }
    }

    /**
     * Prüft eine Signatur.
     *
     * @param publicKey öffentlicher Schlüssel
     * @param message   Nachricht
     * @param signature Signatur
     * @return {@code true} nur bei gültiger Signatur
     */
    public static boolean verify(PublicKey publicKey, byte[] message, byte[] signature) {
        if (signature == null || signature.length != SIGNATURE_LENGTH) {
            return false;
        }
        try {
            Signature verifier = Signature.getInstance(ALGORITHM);
            verifier.initVerify(publicKey);
            verifier.update(message);
            return verifier.verify(signature);
        } catch (InvalidKeyException | SignatureException e) {
            return false;
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Ed25519 unavailable", e);
        }
    }

    /**
     * Rohe 32-Byte-Kodierung eines öffentlichen Schlüssels (zum Einbetten in den Client).
     *
     * @param publicKey öffentlicher Ed25519-Schlüssel
     * @return 32 Bytes
     */
    public static byte[] rawPublicKey(PublicKey publicKey) {
        byte[] encoded = publicKey.getEncoded();
        return Arrays.copyOfRange(encoded, encoded.length - PUBLIC_KEY_LENGTH, encoded.length);
    }

    /**
     * Rekonstruiert einen öffentlichen Schlüssel aus seiner rohen 32-Byte-Kodierung.
     *
     * @param raw 32 Bytes
     * @return öffentlicher Schlüssel
     * @throws IllegalArgumentException bei falscher Länge oder ungültigem Punkt
     */
    public static PublicKey publicKeyFromRaw(byte[] raw) {
        if (raw.length != PUBLIC_KEY_LENGTH) {
            throw new IllegalArgumentException("Ed25519 public key must be 32 bytes");
        }
        byte[] encoded = Arrays.copyOf(X509_PREFIX, X509_PREFIX.length + PUBLIC_KEY_LENGTH);
        System.arraycopy(raw, 0, encoded, X509_PREFIX.length, PUBLIC_KEY_LENGTH);
        try {
            return KeyFactory.getInstance(ALGORITHM).generatePublic(new X509EncodedKeySpec(encoded));
        } catch (GeneralSecurityException e) {
            throw new IllegalArgumentException("invalid Ed25519 public key", e);
        }
    }
}
