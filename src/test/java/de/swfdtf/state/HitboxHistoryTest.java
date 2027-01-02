package de.swfdtf.state;

import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest {@code #5056}: HitboxHistory speichert die letzten 1000 ms mit Interpolation zwischen Ticks und
 * beantwortet Abfragen in unter 5 µs.
 */
class HitboxHistoryTest {

    @Test
    void retainsLast1000MillisAndInterpolatesBetweenTicks() {
        HitboxHistory history = new HitboxHistory();
        Vec3 extents = new Vec3(0.4, 0.9, 0.4);

        // 150 Ticks à 16 ms = 2400 ms aufzeichnen
        for (int tick = 0; tick <= 150; tick++) {
            long t = tick * 16L;
            Vec3 pos = new Vec3(t * 0.01, 1.0, -t * 0.005);
            Quat rot = Quat.fromAxisAngle(Vec3.UNIT_Y, t * 0.001);
            history.record(7, t, pos, rot, extents);
        }

        assertEquals(2400L, history.newestTimeMillis(7));
        assertTrue(history.oldestTimeMillis(7) <= 1400L, "1000-ms-Fenster muss abgedeckt sein");
        assertTrue(history.oldestTimeMillis(7) >= 1368L, "Alte Proben deutlich vor 1000 ms müssen entfernt sein");

        // Abfrage genau in der Mitte zwischen Tick 100 (1600 ms) und Tick 101 (1616 ms) -> 1608 ms
        HitboxHistory.HitboxPose mid = history.sample(7, 1608L);
        assertNotNull(mid);
        assertEquals(16.08, mid.position().x(), 1.0e-6);
        assertEquals(1.0, mid.position().y(), 1.0e-6);
        assertEquals(-8.04, mid.position().z(), 1.0e-6);

        Quat q0 = Quat.fromAxisAngle(Vec3.UNIT_Y, 1.600);
        Quat q1 = Quat.fromAxisAngle(Vec3.UNIT_Y, 1.616);
        Quat expectedRot = q0.nlerp(q1, 0.5);
        assertEquals(1.0, Math.abs(expectedRot.dot(mid.orientation())), 1.0e-9);

        // Vor dem Vorhaltefenster -> kein Treffer
        assertNull(history.sample(7, 500L));
        // Nach dem neuesten Tick -> auf neuesten Stand geklemmt
        HitboxHistory.HitboxPose latest = history.sample(7, 2500L);
        assertNotNull(latest);
        assertEquals(24.0, latest.position().x(), 1.0e-6);
    }

    @Test
    void historicalPoseQueryRunsUnder5Microseconds() {
        HitboxHistory history = new HitboxHistory();
        Vec3 extents = new Vec3(0.4, 0.9, 0.4);
        int entities = 64;
        for (int tick = 0; tick < 100; tick++) {
            long t = tick * 16L;
            for (int e = 0; e < entities; e++) {
                Vec3 pos = new Vec3(e * 2.0 + t * 0.005, 0.9, Math.sin(tick * 0.1 + e));
                Quat rot = Quat.fromAxisAngle(Vec3.UNIT_Y, tick * 0.03 + e);
                history.record(e, t, pos, rot, extents);
            }
        }

        HitboxHistory.PoseOut out = new HitboxHistory.PoseOut();
        long minTime = 700L;
        long span = 800L;

        // JIT-Warmup
        double sink = 0.0;
        for (int i = 0; i < 40_000; i++) {
            boolean ok = history.sampleInto(i & 63, minTime + (i % span), out);
            assertTrue(ok);
            sink += out.px();
        }

        int iterations = 100_000;
        long startNanos = System.nanoTime();
        for (int i = 0; i < iterations; i++) {
            history.sampleInto(i & 63, minTime + (i % span), out);
            sink += out.px() + out.qw();
        }
        long elapsedNanos = System.nanoTime() - startNanos;
        double nanosPerQuery = (double) elapsedNanos / iterations;

        assertTrue(Double.isFinite(sink));
        assertTrue(nanosPerQuery < 5_000.0,
                "Historische Pose-Abfrage zu langsam: " + nanosPerQuery + " ns (Grenze 5000 ns = 5 µs)");
    }

    @Test
    void handlesRemovalUnknownEntitiesAndRejectsBackwardsTimestamps() {
        HitboxHistory history = new HitboxHistory();
        Vec3 ext = new Vec3(0.5, 0.5, 0.5);
        history.record(5000, 100L, Vec3.ZERO, Quat.IDENTITY, ext);
        assertEquals(1, history.entityCount());
        assertThrows(IllegalArgumentException.class,
                () -> history.record(5000, 90L, Vec3.ZERO, Quat.IDENTITY, ext));

        history.removeEntity(5000);
        assertEquals(0, history.entityCount());
        assertFalse(history.sampleInto(5000, 100L, new HitboxHistory.PoseOut()));
    }
}
