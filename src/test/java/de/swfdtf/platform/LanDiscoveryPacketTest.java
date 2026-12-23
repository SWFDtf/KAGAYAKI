package de.swfdtf.platform;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Prüft Kodierung und Dekodierung der mDNS-Ankündigung ({@code #5619}).
 */
class LanDiscoveryPacketTest {

    @Test
    void encodedAnnouncementDecodesToSameDeviceAndPort() {
        LanDiscoveryPacket original = new LanDiscoveryPacket("geraet-a", 51234);
        assertEquals(original, LanDiscoveryPacket.decode(original.encode()));
    }

    @Test
    void truncatedPacketIsRejected() {
        byte[] packet = new LanDiscoveryPacket("geraet-a", 51234).encode();
        byte[] cut = java.util.Arrays.copyOf(packet, packet.length - 7);
        assertThrows(IllegalArgumentException.class, () -> LanDiscoveryPacket.decode(cut));
    }

    @Test
    void queryPacketWithoutResponseFlagIsRejected() {
        byte[] packet = new LanDiscoveryPacket("geraet-a", 51234).encode();
        packet[2] = 0;
        packet[3] = 0;
        assertThrows(IllegalArgumentException.class, () -> LanDiscoveryPacket.decode(packet));
    }

    @Test
    void invalidDeviceIdAndPortAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new LanDiscoveryPacket("mit.punkt", 80));
        assertThrows(IllegalArgumentException.class, () -> new LanDiscoveryPacket("", 80));
        assertThrows(IllegalArgumentException.class, () -> new LanDiscoveryPacket("ok", 0));
    }
}
