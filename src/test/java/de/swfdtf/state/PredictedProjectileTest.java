package de.swfdtf.state;

import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest {@code #5057}: Vorhergesagtes Projektil verschmilzt über die Spawn-ID nahtlos und ohne sichtbaren
 * Doppel-Spawn mit dem autoritativen Server-Projektil.
 */
class PredictedProjectileTest {

    @Test
    void predictedProjectileMergesWithServerSpawnWithoutDuplicateSpawn() {
        PredictedProjectile tracker = new PredictedProjectile(0.5, 20.0);
        double dt = 1.0 / 60.0;
        double now = 0.0;

        long spawnId = tracker.spawnPredicted(new Vec3(0.0, 1.5, 0.0), new Vec3(30.0, 0.0, 0.0), now);
        assertEquals(1, tracker.activeProjectiles().size());
        assertEquals(1L, tracker.stats().visibleSpawnEvents());
        assertEquals(PredictedProjectile.Authority.PREDICTED, tracker.bySpawnId(spawnId).authority());

        // 6 Frames (~100 ms RTT) lokal vorhersagen
        for (int i = 0; i < 6; i++) {
            now += dt;
            tracker.step(dt, now);
        }
        Vec3 visualBeforeMerge = tracker.bySpawnId(spawnId).visualPosition();

        // Autoritative Server-Bestätigung mit leicht abweichender Position trifft ein
        Vec3 serverPos = new Vec3(2.85, 1.48, 0.02);
        Vec3 serverVel = new Vec3(29.8, -0.1, 0.0);
        boolean merged = tracker.reconcileServerSpawn(spawnId, 42, serverPos, serverVel, 0.095, now);

        assertTrue(merged, "Server-Spawn muss mit der Vorhersage verschmelzen");
        assertEquals(1, tracker.activeProjectiles().size(), "Kein zweites Projektil darf entstehen");
        assertEquals(1L, tracker.stats().visibleSpawnEvents(), "Kein doppeltes sichtbares Spawn-Ereignis");
        assertEquals(1L, tracker.stats().mergedSpawns());

        PredictedProjectile.Snapshot afterMerge = tracker.byServerEntityId(42);
        assertNotNull(afterMerge);
        assertEquals(PredictedProjectile.Authority.CONFIRMED, afterMerge.authority());
        assertEquals(spawnId, afterMerge.spawnId());
        assertEquals(serverPos, afterMerge.position(), "Autoritative Position sofort übernommen");
        assertEquals(0.0, visualBeforeMerge.sub(afterMerge.visualPosition()).length(), 1.0e-9,
                "Kein sichtbarer Positionssprung im Verschmelzungs-Frame");

        // Nach 250 ms klingt der visuelle Versatz vollständig auf die Server-Bahn ab
        for (int i = 0; i < 15; i++) {
            now += dt;
            tracker.step(dt, now);
        }
        PredictedProjectile.Snapshot converged = tracker.byServerEntityId(42);
        double visualError = converged.visualPosition().sub(converged.position()).length();
        assertTrue(visualError < 0.005, "Visuelle Position muss auf Server-Bahn konvergieren, Rest: " + visualError);
    }

    @Test
    void handlesOutOfOrderMergesRemoteSpawnsDespawnAndExpiration() {
        PredictedProjectile tracker = new PredictedProjectile(0.3, 18.0);
        long id1 = tracker.spawnPredicted(Vec3.ZERO, new Vec3(10.0, 0.0, 0.0), 0.0);
        long id2 = tracker.spawnPredicted(Vec3.ZERO, new Vec3(0.0, 10.0, 0.0), 0.05);
        long id3 = tracker.spawnPredicted(Vec3.ZERO, new Vec3(0.0, 0.0, 10.0), 0.10);

        // Bestätigungen in umgekehrter Reihenfolge für id2 und id1; id3 wird vom Server abgelehnt (nie bestätigt)
        assertTrue(tracker.reconcileServerSpawn(
                id2, 200, new Vec3(0.0, 0.5, 0.0), new Vec3(0.0, 10.0, 0.0), 0.05, 0.1));
        assertTrue(tracker.reconcileServerSpawn(
                id1, 100, new Vec3(1.0, 0.0, 0.0), new Vec3(10.0, 0.0, 0.0), 0.10, 0.1));

        // Fremdes Projektil eines anderen Spielers
        assertFalse(tracker.reconcileServerSpawn(
                0L, 300, new Vec3(5.0, 0.0, 0.0), new Vec3(-10.0, 0.0, 0.0), 0.0, 0.1));
        assertEquals(4, tracker.activeProjectiles().size());
        assertEquals(4L, tracker.stats().visibleSpawnEvents());
        assertEquals(1L, tracker.stats().remoteSpawns());

        // Nach Ablauf des Timeouts verfällt unbestätigtes id3
        tracker.step(0.016, 0.45);
        assertNull(tracker.bySpawnId(id3));
        assertEquals(1L, tracker.stats().expiredPredictions());
        assertEquals(3, tracker.activeProjectiles().size());

        assertTrue(tracker.despawnServer(100));
        assertNull(tracker.byServerEntityId(100));
        assertNull(tracker.bySpawnId(id1));
        assertEquals(2, tracker.activeProjectiles().size());
    }
}
