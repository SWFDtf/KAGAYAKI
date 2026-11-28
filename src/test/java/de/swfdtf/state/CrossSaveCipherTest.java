package de.swfdtf.state;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.HexFormat;
import javax.crypto.AEADBadTagException;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests für HKDF-SHA256, XChaCha20-Poly1305 und den Cross-Save-Umschlag ({@code #2226}).
 */
class CrossSaveCipherTest {

    private static final HexFormat HEX = HexFormat.of();

    private static byte[] seq(int from, int length) {
        byte[] out = new byte[length];
        for (int i = 0; i < length; i++) {
            out[i] = (byte) (from + i);
        }
        return out;
    }

    /** RFC 5869, Testfall 1. */
    @Test
    void hkdfMatchesRfc5869() {
        byte[] okm = Hkdf.derive(HEX.parseHex("000102030405060708090a0b0c"),
                HEX.parseHex("0b0b0b0b0b0b0b0b0b0b0b0b0b0b0b0b0b0b0b0b0b0b"),
                HEX.parseHex("f0f1f2f3f4f5f6f7f8f9"), 42);
        assertArrayEquals(HEX.parseHex("3cb25f25faacd57a90434f64d0362f2a2d2d0a90cf1a5a4c5db02d56ecc4c5bf"
                + "34007208d5b887185865"), okm);
    }

    /** draft-irtf-cfrg-xchacha-03, Abschnitt 2.2.1 (HChaCha20) und Anhang A.3.1 (AEAD). */
    @Test
    void xchachaMatchesDraftTestVectors() throws AEADBadTagException {
        assertArrayEquals(HEX.parseHex("82413b4227b27bfed30e42508a877d73a0f9e4d58a74a853c12ec41326d3ecdc"),
                XChaCha20Poly1305.hChaCha20(seq(0, 32), HEX.parseHex("000000090000004a0000000031415927")));
        byte[] plaintext = ("Ladies and Gentlemen of the class of '99: If I could offer you only one tip for the"
                + " future, sunscreen would be it.").getBytes(StandardCharsets.US_ASCII);
        byte[] aad = HEX.parseHex("50515253c0c1c2c3c4c5c6c7");
        byte[] key = seq(0x80, 32);
        byte[] nonce = seq(0x40, 24);
        byte[] expected = HEX.parseHex("bd6d179d3e83d43b9576579493c0e939572a1700252bfaccbed2902c21396cbb"
                + "731c7f1b0b4aa6440bf3a82f4eda7e39ae64c6708c54c216cb96b72e1213b452"
                + "2f8c9ba40db5d945b11b69b982c1bb9e3f3fac2bc369488f76b2383565d3fff9"
                + "21f9664c97637da9768812f615c68b13b52e"
                + "c0875924c1c7987947deafd8780acf49");
        assertArrayEquals(expected, XChaCha20Poly1305.encrypt(key, nonce, aad, plaintext));
        assertArrayEquals(plaintext, XChaCha20Poly1305.decrypt(key, nonce, aad, expected));
    }

    /**
     * Akzeptanz {@code #2226}: jedes modifizierte Byte im Ciphertext oder im AAD-Header (sowie Nonce und Tag)
     * scheitert deterministisch mit {@link AEADBadTagException}; der Roundtrip zwischen zwei unabhängig
     * abgeleiteten Instanzen (Gerät A/B) ist byte-exakt.
     */
    @Test
    void everyModifiedEnvelopeByteFailsWithBadTag() throws AEADBadTagException {
        byte[] master = "konto-geheimnis".getBytes(StandardCharsets.UTF_8);
        byte[] salt = "profil-42".getBytes(StandardCharsets.UTF_8);
        CrossSaveCipher deviceA = new CrossSaveCipher(master, salt, new SecureRandom());
        CrossSaveCipher deviceB = new CrossSaveCipher(master.clone(), salt.clone());
        byte[] header = "{\"slot\":\"auto_1\",\"version\":2}".getBytes(StandardCharsets.UTF_8);
        byte[] payload = new KStateV2Codec().encode(java.util.Map.of("gold", 140, "route", "wald"));

        byte[] envelope = deviceA.seal(header, payload);
        CrossSaveCipher.Opened opened = deviceB.open(envelope);
        assertArrayEquals(header, opened.header());
        assertArrayEquals(payload, opened.payload());
        assertArrayEquals(deviceA.seal(header, payload, seq(1, 24)), deviceB.seal(header, payload, seq(1, 24)),
                "plattformunabhängig reproduzierbares Format");

        for (int i = 0; i < envelope.length; i++) {
            for (int bit : new int[] {0, 7}) {
                byte[] tampered = envelope.clone();
                tampered[i] ^= (byte) (1 << bit);
                assertThrows(AEADBadTagException.class, () -> deviceB.open(tampered), "Byte " + i);
            }
        }
        assertThrows(AEADBadTagException.class, () -> deviceB.open(java.util.Arrays.copyOf(envelope, 20)));
        CrossSaveCipher otherProfile = new CrossSaveCipher(master, "profil-43".getBytes(StandardCharsets.UTF_8));
        assertThrows(AEADBadTagException.class, () -> otherProfile.open(envelope));
    }
}
