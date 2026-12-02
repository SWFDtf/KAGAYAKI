package de.swfdtf.net;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests für {@link PacketCrypto} ({@code #5029}).
 */
class PacketCryptoTest {

    private static final HexFormat HEX = HexFormat.of();

    private static PacketCrypto[] pair() {
        PacketCrypto.KeyExchange client = PacketCrypto.KeyExchange.generate();
        PacketCrypto.KeyExchange server = PacketCrypto.KeyExchange.generate();
        return new PacketCrypto[] {client.deriveClient(server.publicKey()), server.deriveServer(client.publicKey())};
    }

    @Test
    void x25519MatchesRfc7748Vectors() {
        PacketCrypto.KeyExchange alice = PacketCrypto.KeyExchange.fromPrivateKey(
                HEX.parseHex("77076d0a7318a57d3c16c17251b26645df4c2f87ebc0992ab177fba51db92c2a"));
        PacketCrypto.KeyExchange bob = PacketCrypto.KeyExchange.fromPrivateKey(
                HEX.parseHex("5dab087e624a8a4b79e17f8b83800ee66f3bb1292618b6fd1c2f8b27ff88e0eb"));
        assertEquals("8520f0098930a754748b7ddcb43ef75a0dbf3a0d26381af4eba4a98eaa9b4e6a",
                HEX.formatHex(alice.publicKey()));
        assertEquals("de9edb7d7b7dc1b4d35b61c2ece435373f8343c85b78674dadfc7e146f882b4f",
                HEX.formatHex(bob.publicKey()));
        String shared = "4a5d9d5ba4ce2de1728e3bf480350f25e07e21c947d19e3376f09b3c1e161742";
        assertEquals(shared, HEX.formatHex(alice.sharedSecret(bob.publicKey())));
        assertEquals(shared, HEX.formatHex(bob.sharedSecret(alice.publicKey())));
    }

    @Test
    void lowOrderPublicKeyIsRejected() {
        PacketCrypto.KeyExchange a = PacketCrypto.KeyExchange.generate();
        assertThrows(IllegalArgumentException.class, () -> a.sharedSecret(new byte[32]));
    }

    @Test
    void sealedPacketsRoundTripInBothDirections() {
        PacketCrypto[] p = pair();
        byte[] msg = "Hallo Welt".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        byte[] wire = p[0].seal(msg, msg.length);
        assertEquals(msg.length + PacketCrypto.OVERHEAD, wire.length);
        assertArrayEquals(msg, p[1].open(wire, wire.length));
        byte[] back = p[1].seal(msg, msg.length);
        assertArrayEquals(msg, p[0].open(back, back.length));
        assertNull(p[0].open(wire, wire.length), "Richtungsschlüssel müssen getrennt sein");
    }

    @Test
    void everyManipulatedPacketIsDroppedAndCounted() {
        PacketCrypto[] p = pair();
        byte[] msg = new byte[40];
        Arrays.fill(msg, (byte) 7);
        int tampered = 0;
        for (int i = 0; i < 100; i++) {
            p[0].seal(msg, msg.length);
        }
        byte[] wire = p[0].seal(msg, msg.length);
        for (int pos = 0; pos < wire.length; pos++) {
            for (int bit = 0; bit < 8; bit++) {
                byte[] copy = wire.clone();
                copy[pos] ^= (byte) (1 << bit);
                assertNull(p[1].open(copy, copy.length), "pos " + pos + " bit " + bit);
                tampered++;
            }
        }
        assertEquals(tampered, p[1].rejectedAuthentication() + p[1].rejectedReplay());
        assertNull(p[1].open(wire, wire.length - 1));
        assertEquals(tampered + 1, p[1].rejectedAuthentication() + p[1].rejectedReplay());
        assertEquals(0, p[1].accepted());
        assertNotNull(p[1].open(wire, wire.length), "das unveränderte Original bleibt gültig");
        assertEquals(1, p[1].accepted());
    }

    @Test
    void replayedPacketIsDroppedAndCounted() {
        PacketCrypto[] p = pair();
        byte[] w1 = p[0].seal(new byte[] {1}, 1);
        byte[] w2 = p[0].seal(new byte[] {2}, 1);
        assertNotNull(p[1].open(w2, w2.length));
        assertNotNull(p[1].open(w1, w1.length), "Umordnung im Fenster ist erlaubt");
        assertNull(p[1].open(w2, w2.length));
        assertNull(p[1].open(w1, w1.length));
        assertEquals(2, p[1].rejectedReplay());
        assertEquals(0, p[1].rejectedAuthentication());
        assertEquals(2, p[1].accepted());
    }

    @Test
    void packetsOlderThanTheWindowAreDroppedAndForgeriesDoNotMoveTheWindow() {
        PacketCrypto[] p = pair();
        byte[] first = p[0].seal(new byte[] {9}, 1);
        byte[] last = null;
        for (int i = 0; i < PacketCrypto.REPLAY_WINDOW + 5; i++) {
            last = p[0].seal(new byte[] {1}, 1);
        }
        byte[] forged = last.clone();
        forged[0] = 0x7F;
        assertNull(p[1].open(forged, forged.length));
        assertNotNull(p[1].open(last, last.length));
        assertNull(p[1].open(first, first.length));
        assertEquals(1, p[1].rejectedAuthentication());
        assertEquals(1, p[1].rejectedReplay());
    }
}
