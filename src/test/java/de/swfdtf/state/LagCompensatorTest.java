package de.swfdtf.state;

import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest {@code #5055}: Bei 150 ms Latenz werden mindestens 99 % der client-seitig sichtbaren Treffer
 * serverseitig durch {@link LagCompensator} bestätigt.
 */
class LagCompensatorTest {

    @Test
    void confirmsAtLeast99PercentOfClientVisibleHitsAt150MsLatency() {
        HitboxHistory history = new HitboxHistory(1000L, 128);
        LagCompensator compensator = new LagCompensator(history, 500L);
        Vec3 halfExtents = new Vec3(0.35, 0.90, 0.35);

        int shooterId = 0;
        int targetCount = 4;
        long rttMillis = 150L;
        long interpDelayMillis = 32L;

        // 450 Ticks à ~16,67 ms (60 Hz) aufzeichnen: schnell bewegte und rotierende Ziele.
        for (int tick = 0; tick <= 450; tick++) {
            long t = Math.round(tick * 1000.0 / 60.0);
            history.record(shooterId, t, new Vec3(0.0, 1.0, 0.0), Quat.IDENTITY, halfExtents);
            for (int id = 1; id <= targetCount; id++) {
                Vec3 pos = targetPosition(id, t);
                Quat rot = targetRotation(id, t);
                history.record(id, t, pos, rot, halfExtents);
            }
        }

        Random rnd = new Random(5055);
        int totalShots = 1_000;
        int compensatedHits = 0;
        int uncompensatedHits = 0;
        Vec3 shooterOrigin = new Vec3(0.0, 1.0, 0.0);

        for (int s = 0; s < totalShots; s++) {
            int targetId = 1 + (s % targetCount);
            // Serverzeit im letzten 800-ms-Fenster der Historie
            long serverTime = 6_800L + (s % 600);
            // Client sah das Ziel bei serverTime - rtt - interpDelay (mit realistischem ±2 ms Jitter)
            long jitter = rnd.nextInt(5) - 2;
            long clientViewTime = serverTime - rttMillis - interpDelayMillis + jitter;

            Vec3 seenPos = targetPosition(targetId, clientViewTime);
            Quat seenRot = targetRotation(targetId, clientViewTime);
            // Zielpunkt innerhalb der sichtbaren Hitbox (bis 55 % der Ausdehnung)
            Vec3 localOffset = new Vec3(
                    (rnd.nextDouble() - 0.5) * 2.0 * halfExtents.x() * 0.55,
                    (rnd.nextDouble() - 0.5) * 2.0 * halfExtents.y() * 0.55,
                    (rnd.nextDouble() - 0.5) * 2.0 * halfExtents.z() * 0.55);
            Vec3 aimPoint = seenPos.add(seenRot.rotate(localOffset));
            Vec3 dir = aimPoint.sub(shooterOrigin).normalize();

            Optional<LagCompensator.RayHit> compensated = compensator.verifyShot(
                    shooterOrigin, dir, 100.0, serverTime, rttMillis, interpDelayMillis, shooterId);
            if (compensated.isPresent() && compensated.get().entityId() == targetId) {
                compensatedHits++;
            }

            Optional<LagCompensator.RayHit> uncompensated = compensator.raycast(
                    shooterOrigin, dir, 100.0, serverTime, shooterId);
            if (uncompensated.isPresent() && uncompensated.get().entityId() == targetId) {
                uncompensatedHits++;
            }
        }

        double hitRate = (double) compensatedHits / totalShots;
        double uncompensatedRate = (double) uncompensatedHits / totalShots;
        assertTrue(hitRate >= 0.99,
                "Lag-Kompensation muss >= 99 % Treffer bestätigen, war: " + (hitRate * 100.0) + " %");
        assertTrue(uncompensatedRate < 0.25,
                "Kontrollprüfung: ohne Kompensation sollten bewegte Ziele deutlich verfehlen, war: "
                        + (uncompensatedRate * 100.0) + " %");
    }

    @Test
    void clampsExcessiveRewindAndHandlesRotatedObbAndSelfExclusion() {
        HitboxHistory history = new HitboxHistory(1000L, 64);
        LagCompensator compensator = new LagCompensator(history, 200L);
        Vec3 box = new Vec3(1.0, 0.2, 0.2);

        history.record(1, 1000L, new Vec3(0.0, 0.0, 5.0), Quat.fromAxisAngle(Vec3.UNIT_Y, Math.PI * 0.25), box);
        history.record(1, 1500L, new Vec3(10.0, 0.0, 5.0), Quat.IDENTITY, box);

        // Rückspulung um 500 ms wird auf 200 ms (Zeitpunkt 1300 ms) geklemmt
        assertEquals(1300L, compensator.computeRewindTime(1500L, 450L, 50L));

        // Direkter Treffer auf rotierte Box bei t=1000 ms
        assertTrue(compensator.verifyTargetHit(1, Vec3.ZERO, Vec3.UNIT_Z, 20.0, 1000L));
        // Schütze selbst wird übersprungen
        assertFalse(compensator.raycast(Vec3.ZERO, Vec3.UNIT_Z, 20.0, 1000L, 1).isPresent());
        // Ungültige Parameter
        assertThrows(IllegalArgumentException.class, () -> new LagCompensator(history, 1500L));
        assertThrows(IllegalArgumentException.class,
                () -> compensator.raycast(Vec3.ZERO, Vec3.ZERO, 10.0, 1000L, -1));
    }

    private static Vec3 targetPosition(int id, long timeMillis) {
        double t = timeMillis * 0.001;
        double baseX = (id % 2 == 0) ? 12.0 : -12.0;
        double baseZ = (id <= 2) ? 14.0 : -14.0;
        double x = baseX + Math.sin(t * (2.0 + id * 0.15) + id) * 3.5;
        double y = 1.0 + 0.3 * Math.cos(t * 2.0 + id);
        return new Vec3(x, y, baseZ);
    }

    private static Quat targetRotation(int id, long timeMillis) {
        return Quat.fromAxisAngle(Vec3.UNIT_Y, timeMillis * 0.0015 + id);
    }
}
