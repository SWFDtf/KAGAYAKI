package de.swfdtf.state;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link CloudSyncManifestLog} ({@code #2237}).
 */
class CloudSyncManifestLogTest {

    private static final byte[] KEY = "konto-sync-schluessel-0123456789".getBytes(StandardCharsets.UTF_8);
    private static final Duration TTL = Duration.ofDays(30);

    private final AtomicLong now = new AtomicLong(1_000_000L);

    private CloudSyncManifestLog log(String device) {
        return new CloudSyncManifestLog(device, KEY, TTL, now::get);
    }

    /**
     * Akzeptanz {@code #2237}: Ein offline gelöschter Slot erscheint nach Reconnect des zweiten Geräts nicht
     * wieder im Katalog – unabhängig davon, welches Gerät sich zuerst wieder verbindet.
     */
    @Test
    void offlineDeletedSlotDoesNotReappearAfterSecondDeviceReconnects() {
        for (boolean deleterFirst : new boolean[] {true, false}) {
            CloudSyncManifestLog cloud = log("cloud");
            CloudSyncManifestLog handy = log("handy");
            CloudSyncManifestLog pc = log("pc");
            handy.put("slot_3", CloudSyncManifestLog.EntryKind.SLOT, "aa11");
            handy.put("slot_4", CloudSyncManifestLog.EntryKind.SLOT, "bb22");
            handy.syncWith(cloud);
            pc.syncWith(cloud);
            assertTrue(pc.contains("slot_3"));

            // Beide Geräte offline; das Handy löscht slot_3 offline.
            now.addAndGet(60_000);
            assertTrue(handy.delete("slot_3").isPresent());
            assertFalse(handy.contains("slot_3"));
            assertTrue(pc.contains("slot_3"), "PC hat noch die veraltete Kopie");

            now.addAndGet(60_000);
            if (deleterFirst) {
                handy.syncWith(cloud);
                pc.syncWith(cloud);
            } else {
                pc.syncWith(cloud);
                assertTrue(cloud.contains("slot_3"));
                handy.syncWith(cloud);
                pc.syncWith(cloud);
            }
            handy.syncWith(cloud);

            for (CloudSyncManifestLog device : List.of(cloud, handy, pc)) {
                assertFalse(device.contains("slot_3"), "Zombie-Save in " + device.catalog());
                assertTrue(device.contains("slot_4"));
                assertEquals(1, device.tombstones().size());
            }
            CloudSyncManifestLog.TombstoneEntry tomb = pc.tombstones().get(0);
            assertEquals("slot_3", tomb.id());
            assertEquals("handy", tomb.deviceId());
            assertEquals(tomb.deletedAtMillis() + TTL.toMillis(), tomb.expiresAtMillis());
            assertTrue(pc.verify(tomb));
        }
    }

    /** Manipulierte oder fremd signierte Tombstones werden verworfen; ein Neuanlegen nach Löschung gewinnt. */
    @Test
    void rejectsForgedTombstonesAndAllowsRecreation() {
        CloudSyncManifestLog cloud = log("cloud");
        CloudSyncManifestLog handy = log("handy");
        handy.put("slot_1", CloudSyncManifestLog.EntryKind.SLOT, "01");
        handy.put("ast_a", CloudSyncManifestLog.EntryKind.BRANCH, "02");
        handy.syncWith(cloud);

        CloudSyncManifestLog attacker = new CloudSyncManifestLog("x", "falscher-schluessel-0123456789ab"
                .getBytes(StandardCharsets.UTF_8), TTL, now::get);
        attacker.mergeFrom(cloud.snapshot());
        attacker.delete("slot_1");
        CloudSyncManifestLog.TombstoneEntry forged = attacker.tombstones().get(0);
        CloudSyncManifestLog.SyncResult result = cloud.mergeFrom(attacker.snapshot());
        assertEquals(1, result.rejectedTombstones());
        assertTrue(cloud.contains("slot_1"));

        handy.delete("ast_a");
        CloudSyncManifestLog.TombstoneEntry real = handy.tombstones().get(0);
        CloudSyncManifestLog.TombstoneEntry tampered = new CloudSyncManifestLog.TombstoneEntry(real.id(),
                real.kind(), real.deletedRevision() + 5, real.deletedAtMillis(), real.expiresAtMillis(),
                real.deviceId(), real.signatureHex());
        assertFalse(cloud.verify(tampered));
        assertFalse(cloud.verify(forged));

        handy.syncWith(cloud);
        assertFalse(cloud.contains("ast_a"));
        CloudSyncManifestLog.CatalogEntry recreated = cloud.put("ast_a", CloudSyncManifestLog.EntryKind.BRANCH,
                "03");
        assertEquals(real.deletedRevision() + 1, recreated.revision());
        handy.syncWith(cloud);
        assertTrue(handy.contains("ast_a"), "bewusstes Neuanlegen nach dem Löschen bleibt sichtbar");
    }

    /** Tombstones laufen nach der TTL ab; JSON-Schnappschüsse sind verlustfrei. */
    @Test
    void ttlPurgeAndJsonRoundTrip() {
        CloudSyncManifestLog handy = log("handy");
        handy.put("slot_9", CloudSyncManifestLog.EntryKind.SLOT, "99");
        handy.delete("slot_9");
        CloudSyncManifestLog copy = log("pc");
        copy.mergeFrom(CloudSyncManifestLog.snapshotFromJson(handy.toJson()));
        assertEquals(handy.tombstones(), copy.tombstones());
        assertEquals(0, handy.purgeExpired());
        now.addAndGet(TTL.toMillis());
        assertEquals(1, handy.purgeExpired());
        assertTrue(handy.tombstones().isEmpty());
        assertEquals(1, log("tablet").mergeFrom(copy.snapshot()).rejectedTombstones(), "abgelaufen");
    }
}
