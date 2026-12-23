package de.swfdtf.platform;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft den Spielstand-Abgleich zweier Instanzen über Loopback: Erkennung per mDNS-Paket, Übernahme nur bei neuerer
 * Version ({@code #5619}). Zwei physische Geräte im echten Netz sind damit nicht belegt.
 */
class LanSaveSyncTest {

    @Test
    void newerSaveIsPulledFromAnnouncedPeer() throws Exception {
        byte[] saveA = "Kapitel 3".getBytes(StandardCharsets.UTF_8);
        try (LanSaveSync a = new LanSaveSync("geraet-a", 2, saveA);
                LanSaveSync b = new LanSaveSync("geraet-b", 1, "Kapitel 1".getBytes(StandardCharsets.UTF_8))) {
            a.announceTo(b.discoveryPort());
            LanDiscoveryPacket peer = b.awaitAnnouncement();
            assertEquals("geraet-a", peer.deviceId());
            assertEquals(a.syncPort(), peer.port());

            assertTrue(b.pullFrom(peer));
            assertEquals(2, b.version());
            assertArrayEquals(saveA, b.save());
        }
    }

    @Test
    void olderOrEqualSaveIsNotOverwritten() throws Exception {
        try (LanSaveSync a = new LanSaveSync("geraet-a", 2, "A".getBytes(StandardCharsets.UTF_8));
                LanSaveSync b = new LanSaveSync("geraet-b", 2, "B".getBytes(StandardCharsets.UTF_8))) {
            b.announceTo(a.discoveryPort());
            assertFalse(a.pullFrom(a.awaitAnnouncement()));
            assertArrayEquals("A".getBytes(StandardCharsets.UTF_8), a.save());
        }
    }
}
