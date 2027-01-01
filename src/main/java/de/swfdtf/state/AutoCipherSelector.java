package de.swfdtf.state;

import com.sun.management.HotSpotDiagnosticMXBean;

import java.lang.management.ManagementFactory;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;
import javax.crypto.AEADBadTagException;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Seals with AES-256-GCM where the VM has AES instructions, otherwise with XChaCha20-Poly1305, and records the
 * choice in the first byte so that every platform can open both ({@code #2291}).
 */
public final class AutoCipherSelector {

    /** Supported ciphers; the ordinal is the header id. */
    public enum CipherId {
        /** AES-256 in GCM mode. */
        AES_256_GCM,
        /** XChaCha20-Poly1305. */
        XCHACHA20_POLY1305
    }

    private static final int GCM_NONCE = 12;

    private AutoCipherSelector() {
    }

    /**
     * The cipher for this machine.
     *
     * @return AES if the VM uses hardware AES
     */
    public static CipherId preferred() {
        try {
            String value = ManagementFactory.getPlatformMXBean(HotSpotDiagnosticMXBean.class)
                    .getVMOption("UseAESIntrinsics").getValue();
            return Boolean.parseBoolean(value) ? CipherId.AES_256_GCM : CipherId.XCHACHA20_POLY1305;
        } catch (IllegalArgumentException | NullPointerException notHotSpot) {
            return CipherId.XCHACHA20_POLY1305;
        }
    }

    /**
     * Encrypts.
     *
     * @param cipher    cipher
     * @param key       32 bytes
     * @param plaintext content
     * @return id, nonce and ciphertext
     */
    public static byte[] seal(CipherId cipher, byte[] key, byte[] plaintext) {
        byte[] nonce = new byte[nonceLength(cipher)];
        new SecureRandom().nextBytes(nonce);
        byte[] header = {(byte) cipher.ordinal()};
        byte[] body;
        if (cipher == CipherId.XCHACHA20_POLY1305) {
            body = XChaCha20Poly1305.encrypt(key, nonce, header, plaintext);
        } else {
            try {
                body = gcm(Cipher.ENCRYPT_MODE, key, nonce, header).doFinal(plaintext);
            } catch (GeneralSecurityException e) {
                throw new IllegalStateException(e);
            }
        }
        byte[] out = Arrays.copyOf(header, 1 + nonce.length + body.length);
        System.arraycopy(nonce, 0, out, 1, nonce.length);
        System.arraycopy(body, 0, out, 1 + nonce.length, body.length);
        return out;
    }

    /**
     * Decrypts with the cipher named in the header.
     *
     * @param key    32 bytes
     * @param sealed output of {@link #seal}
     * @return content
     * @throws GeneralSecurityException if unknown, damaged or the wrong key
     */
    public static byte[] open(byte[] key, byte[] sealed) throws GeneralSecurityException {
        if (sealed.length < 1 || sealed[0] < 0 || sealed[0] >= CipherId.values().length) {
            throw new AEADBadTagException("unknown cipher id");
        }
        CipherId cipher = CipherId.values()[sealed[0]];
        int bodyAt = 1 + nonceLength(cipher);
        if (sealed.length < bodyAt) {
            throw new AEADBadTagException("truncated");
        }
        byte[] header = {sealed[0]};
        byte[] nonce = Arrays.copyOfRange(sealed, 1, bodyAt);
        byte[] body = Arrays.copyOfRange(sealed, bodyAt, sealed.length);
        return cipher == CipherId.XCHACHA20_POLY1305
                ? XChaCha20Poly1305.decrypt(key, nonce, header, body)
                : gcm(Cipher.DECRYPT_MODE, key, nonce, header).doFinal(body);
    }

    private static int nonceLength(CipherId cipher) {
        return cipher == CipherId.AES_256_GCM ? GCM_NONCE : XChaCha20Poly1305.NONCE_LENGTH;
    }

    private static Cipher gcm(int mode, byte[] key, byte[] nonce, byte[] aad) throws GeneralSecurityException {
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(mode, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, nonce));
        cipher.updateAAD(aad);
        return cipher;
    }
}
