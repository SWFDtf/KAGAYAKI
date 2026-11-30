package de.swfdtf.state;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import javax.crypto.AEADBadTagException;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Grenzfälle von {@link Hkdf} und {@link XChaCha20Poly1305}, die das Mutation-Gate ({@code #3227}) als ungetestet
 * gemeldet hat (Salt {@code null}, Längengrenzen, leerer Klartext, Argumentprüfung).
 */
class CryptoPrimitiveEdgeTest {

    private static final byte[] KEY = new byte[XChaCha20Poly1305.KEY_LENGTH];
    private static final byte[] NONCE = new byte[XChaCha20Poly1305.NONCE_LENGTH];

    @Test
    void hkdfNullAndEmptySaltEqualZeroSaltPerRfc5869() {
        byte[] ikm = "ikm".getBytes(StandardCharsets.UTF_8);
        byte[] zero = Hkdf.extract(new byte[32], ikm);
        assertArrayEquals(zero, Hkdf.extract(null, ikm));
        assertArrayEquals(zero, Hkdf.extract(new byte[0], ikm));
    }

    @Test
    void hkdfExpandLengthBoundaries() {
        byte[] prk = Hkdf.extract(null, new byte[22]);
        assertThrows(IllegalArgumentException.class, () -> Hkdf.expand(prk, null, 0));
        assertThrows(IllegalArgumentException.class, () -> Hkdf.expand(prk, null, 255 * 32 + 1));
        assertEquals(1, Hkdf.expand(prk, null, 1).length);
        assertEquals(255 * 32, Hkdf.expand(prk, null, 255 * 32).length);
    }

    @Test
    void hkdfRfc5869TestCase3() {
        byte[] ikm = HexFormat.of().parseHex("0b0b0b0b0b0b0b0b0b0b0b0b0b0b0b0b0b0b0b0b0b0b");
        byte[] okm = Hkdf.derive(new byte[0], ikm, new byte[0], 42);
        assertEquals("8da4e775a563c18f715f802a063c5a31b8a11f5c5ee1879ec3454e5f3c738d2d"
                + "9d201395faa4b61a96c8", HexFormat.of().formatHex(okm));
    }

    @Test
    void xchachaEmptyPlaintextRoundTripsAndShortCiphertextFails() throws Exception {
        byte[] sealed = XChaCha20Poly1305.encrypt(KEY, NONCE, null, new byte[0]);
        assertEquals(XChaCha20Poly1305.TAG_LENGTH, sealed.length);
        assertEquals(0, XChaCha20Poly1305.decrypt(KEY, NONCE, null, sealed).length);
        assertThrows(AEADBadTagException.class,
                () -> XChaCha20Poly1305.decrypt(KEY, NONCE, null, new byte[XChaCha20Poly1305.TAG_LENGTH - 1]));
        assertDoesNotThrow(() -> XChaCha20Poly1305.decrypt(KEY, NONCE, new byte[0], sealed));
    }

    @Test
    void xchachaRejectsWrongKeyOrNonceLengthIndividually() {
        assertThrows(IllegalArgumentException.class,
                () -> XChaCha20Poly1305.encrypt(new byte[31], NONCE, null, new byte[1]));
        assertThrows(IllegalArgumentException.class,
                () -> XChaCha20Poly1305.encrypt(KEY, new byte[23], null, new byte[1]));
        assertThrows(IllegalArgumentException.class, () -> XChaCha20Poly1305.hChaCha20(new byte[31], new byte[16]));
        assertThrows(IllegalArgumentException.class, () -> XChaCha20Poly1305.hChaCha20(KEY, new byte[15]));
    }
}
