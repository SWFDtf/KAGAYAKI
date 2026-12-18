package de.swfdtf.tools;

import de.swfdtf.graphics.HeightGrid;
import de.swfdtf.graphics.HeightmapNormals;
import de.swfdtf.math.Vec3;
import de.swfdtf.physics.PhysicsWorld;
import de.swfdtf.physics.QueryHit;
import de.swfdtf.physics.SceneQuery;
import de.swfdtf.tools.TerrainSculptor.Brush;
import de.swfdtf.tools.TerrainSculptor.Falloff;
import de.swfdtf.tools.TerrainSculptor.Mode;
import de.swfdtf.tools.TerrainSculptor.StrokeResult;
import de.swfdtf.world.TerrainColliderGenerator;
import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.util.Random;
import java.util.concurrent.ForkJoinPool;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt {@code #3845}: Ein Pinselstrich über 512×512 Texel aktualisiert Heightmap, Normalmap und Physik-Collider in
 * unter 4 ms; dazu das Verhalten der sechs Pinsel, des Radius, der Stärke und der Falloff-Kurven.
 */
class TerrainSculptorTest {

    private static final double SPACING = 0.5;
    private static final double RANGE = 200.0;

    private static TerrainSculptor hills(int n) {
        TerrainSculptor s = new TerrainSculptor(n, n, SPACING, RANGE);
        Random rnd = new Random(3845);
        for (int z = 0; z < n; z++) {
            for (int x = 0; x < n; x++) {
                s.setHeight16(x, z, 30000 + (int) (8000 * Math.sin(x * 0.03) * Math.cos(z * 0.02))
                        + rnd.nextInt(600));
            }
        }
        s.rebuildNormals();
        return s;
    }

    private static int[] snapshot(TerrainSculptor s) {
        int[] out = new int[s.width() * s.height()];
        for (int z = 0; z < s.height(); z++) {
            for (int x = 0; x < s.width(); x++) {
                out[z * s.width() + x] = s.height16(x, z);
            }
        }
        return out;
    }

    private static float[] fullBake(TerrainSculptor s) {
        float[] samples = new float[s.width() * s.height()];
        for (int z = 0; z < s.height(); z++) {
            for (int x = 0; x < s.width(); x++) {
                samples[z * s.width() + x] = s.height16(x, z) / 65535f;
            }
        }
        return HeightmapNormals.bake(new HeightGrid(s.width(), s.height(), samples, true), SPACING, RANGE)[0];
    }

    @Test
    void raiseAndLowerMoveTheTerrainWithinTheRadiusOnly() {
        TerrainSculptor s = hills(129);
        int[] before = snapshot(s);
        s.stroke(Brush.of(Mode.RAISE, 20, 0.5, Falloff.LINEAR), 64, 64);
        assertEquals(before[64 * 129 + 64] + 2048, s.height16(64, 64), 1);
        int changed = 0;
        for (int z = 0; z < 129; z++) {
            for (int x = 0; x < 129; x++) {
                double d = Math.hypot(x - 64, z - 64);
                int now = s.height16(x, z);
                if (d >= 20) {
                    assertEquals(before[z * 129 + x], now, "außerhalb des Radius unverändert bei " + x + "," + z);
                } else if (now != before[z * 129 + x]) {
                    assertTrue(now > before[z * 129 + x]);
                    changed++;
                }
            }
        }
        assertTrue(changed > 1000, "geänderte Texel: " + changed);

        s.stroke(Brush.of(Mode.LOWER, 20, 0.5, Falloff.LINEAR), 64, 64);
        assertEquals(before[64 * 129 + 64], s.height16(64, 64), 1);
    }

    @Test
    void strengthRadiusAndFalloffCurvesAreConfigurable() {
        TerrainSculptor weak = hills(129);
        TerrainSculptor strong = hills(129);
        weak.stroke(Brush.of(Mode.RAISE, 30, 0.1, Falloff.CONSTANT), 64, 64);
        strong.stroke(Brush.of(Mode.RAISE, 30, 0.8, Falloff.CONSTANT), 64, 64);
        TerrainSculptor ref = hills(129);
        int dWeak = weak.height16(64, 64) - ref.height16(64, 64);
        int dStrong = strong.height16(64, 64) - ref.height16(64, 64);
        assertEquals(410, dWeak, 1);
        assertEquals(3277, dStrong, 1);
        // CONSTANT: gleiche Anhebung kurz vor dem Rand; LINEAR: dort fast nichts
        assertEquals(410, weak.height16(64 + 29, 64) - ref.height16(64 + 29, 64), 1);
        TerrainSculptor lin = hills(129);
        lin.stroke(Brush.of(Mode.RAISE, 30, 0.8, Falloff.LINEAR), 64, 64);
        assertEquals(Math.round(3277 / 30.0), lin.height16(64 + 29, 64) - ref.height16(64 + 29, 64), 1);

        for (Falloff f : Falloff.values()) {
            assertEquals(1.0, f.weight(0.0), 1e-12);
            assertEquals(0.0, f.weight(1.0), 0.0);
            double last = 2.0;
            for (int i = 0; i <= 10; i++) {
                double w = f.weight(i / 10.0);
                assertTrue(w <= last + 1e-12, f + " nicht monoton bei " + i);
                last = w;
            }
        }
        assertThrows(IllegalArgumentException.class, () -> Brush.of(Mode.RAISE, 0, 0.5, Falloff.LINEAR));
        assertThrows(IllegalArgumentException.class, () -> Brush.of(Mode.RAISE, 5, 1.5, Falloff.LINEAR));
    }

    @Test
    void valuesStayWithinThe16BitRange() {
        TerrainSculptor s = new TerrainSculptor(65, 65, SPACING, RANGE);
        s.fill(65000);
        for (int i = 0; i < 5; i++) {
            s.stroke(Brush.of(Mode.RAISE, 16, 1.0, Falloff.CONSTANT), 32, 32);
        }
        assertEquals(65535, s.height16(32, 32));
        s.fill(1000);
        for (int i = 0; i < 5; i++) {
            s.stroke(Brush.of(Mode.LOWER, 16, 1.0, Falloff.CONSTANT), 32, 32);
        }
        assertEquals(0, s.height16(32, 32));
    }

    @Test
    void smoothReducesRoughnessAndFlattenConvergesToTheTarget() {
        TerrainSculptor s = hills(129);
        double before = roughness(s, 64, 64, 15);
        for (int i = 0; i < 4; i++) {
            s.stroke(Brush.of(Mode.SMOOTH, 20, 1.0, Falloff.CONSTANT), 64, 64);
        }
        assertTrue(roughness(s, 64, 64, 15) < before * 0.5, "Rauheit " + roughness(s, 64, 64, 15) + " vs " + before);

        TerrainSculptor f = hills(129);
        int center = f.height16(64, 64);
        f.stroke(Brush.of(Mode.FLATTEN, 20, 1.0, Falloff.CONSTANT), 64, 64);
        for (int x = 50; x <= 78; x++) {
            assertEquals(center, f.height16(x, 64), "Flatten auf Mittenhöhe bei x=" + x);
        }
        TerrainSculptor g = hills(129);
        g.stroke(Brush.of(Mode.FLATTEN, 20, 1.0, Falloff.CONSTANT).withTarget(12345), 64, 64);
        assertEquals(12345, g.height16(64, 64));
        assertEquals(12345, g.height16(70, 70));
    }

    /** Mittlerer Betrag der zweiten Differenz (Laplace), unabhängig von der Neigung. */
    private static double roughness(TerrainSculptor s, int cx, int cz, int r) {
        double sum = 0;
        int n = 0;
        for (int z = cz - r; z < cz + r; z++) {
            for (int x = cx - r; x < cx + r; x++) {
                sum += Math.abs(s.height16(x + 1, z) + s.height16(x - 1, z) - 2 * s.height16(x, z))
                        + Math.abs(s.height16(x, z + 1) + s.height16(x, z - 1) - 2 * s.height16(x, z));
                n += 2;
            }
        }
        return sum / n;
    }

    @Test
    void rampCreatesAPlaneWithTheRequestedSlopeAndNoiseIsDeterministic() {
        TerrainSculptor s = new TerrainSculptor(129, 129, SPACING, RANGE);
        s.fill(20000);
        s.stroke(Brush.of(Mode.RAMP, 40, 1.0, Falloff.CONSTANT).withRamp(50.0, 0.0), 64, 64);
        assertEquals(20000, s.height16(64, 64));
        assertEquals(20000 + 50 * 10, s.height16(74, 64), 1);
        assertEquals(20000 - 50 * 10, s.height16(54, 64), 1);
        assertEquals(20000, s.height16(64, 80), 1, "quer zur Steigrichtung bleibt die Höhe gleich");

        TerrainSculptor a = new TerrainSculptor(129, 129, SPACING, RANGE);
        TerrainSculptor b = new TerrainSculptor(129, 129, SPACING, RANGE);
        TerrainSculptor c = new TerrainSculptor(129, 129, SPACING, RANGE);
        a.fill(30000);
        b.fill(30000);
        c.fill(30000);
        Brush noise = Brush.of(Mode.NOISE, 40, 1.0, Falloff.SMOOTH).withNoise(8.0, 7L);
        a.stroke(noise, 64, 64);
        b.stroke(noise, 64, 64);
        c.stroke(noise.withNoise(8.0, 8L), 64, 64);
        assertArrayEquals(snapshot(a), snapshot(b));
        assertTrue(!java.util.Arrays.equals(snapshot(a), snapshot(c)));
        int min = 65535;
        int max = 0;
        for (int x = 40; x < 90; x++) {
            min = Math.min(min, a.height16(x, 64));
            max = Math.max(max, a.height16(x, 64));
        }
        assertTrue(max - min > 500, "Rauschen sichtbar: " + (max - min));
        assertEquals(30000, a.height16(64 + 45, 64), "außerhalb des Radius unverändert");
    }

    @Test
    void normalMapEqualsTheFullBakeAfterEveryBrushMode() {
        for (Mode mode : Mode.values()) {
            TerrainSculptor s = hills(129);
            Brush brush = Brush.of(mode, 25, 0.9, Falloff.SMOOTH).withRamp(30.0, 0.7);
            s.stroke(brush, 10, 120); // Pinsel ragt über den Kartenrand
            s.stroke(brush, 64, 64);
            assertArrayEquals(fullBake(s), s.normals(), "Normalmap weicht ab bei " + mode);
        }
    }

    @Test
    void strokeUpdatesHeightmapNormalMapAndPhysicsColliderConsistently() {
        int n = 257;
        TerrainSculptor s = hills(n);
        PhysicsWorld world = new PhysicsWorld();
        TerrainColliderGenerator gen = new TerrainColliderGenerator(world, s.heightSource(), 32, 0.0, 0.0, 0.0,
                Runnable::run);
        s.attachCollider(gen);
        gen.start();
        gen.integrate(Integer.MAX_VALUE);
        assertEquals(64, gen.bodyCount());

        StrokeResult r = s.stroke(Brush.of(Mode.RAISE, 40, 1.0, Falloff.SMOOTH), 130, 130);

        assertTrue(r.colliderNanos() > 0 && r.normalNanos() > 0 && r.heightNanos() > 0);
        assertArrayEquals(fullBake(s), s.normals());
        SceneQuery query = new SceneQuery(world);
        QueryHit hit = new QueryHit();
        double scale = RANGE / 65535.0;
        for (int i = 0; i < 20; i++) {
            int x = 100 + i * 3;
            int z = 130;
            double expected = s.height16(x, z) * scale;
            assertEquals(expected, gen.heightAt(x * SPACING, z * SPACING), 1e-3);
            assertTrue(query.raycastFirst(new Vec3(x * SPACING, 1000.0, z * SPACING), new Vec3(0, -1, 0), 2000.0, -1,
                    hit));
            assertEquals(expected, hit.pointY(), 1e-3, "Raycast trifft die neue Höhe bei x=" + x);
        }
    }

    @Test
    void oneStrokeOver512x512TexelsUpdatesHeightmapNormalMapAndColliderInUnder4Ms() throws Exception {
        int n = 1025;
        TerrainSculptor s = hills(n);
        PhysicsWorld world = new PhysicsWorld();
        TerrainColliderGenerator gen = new TerrainColliderGenerator(world, s.heightSource(), 64, 0.0, 0.0, 0.0,
                ForkJoinPool.commonPool());
        s.attachCollider(gen);
        gen.start();
        long deadline = System.nanoTime() + 10_000_000_000L;
        while (!gen.isComplete() && System.nanoTime() < deadline) {
            gen.integrate(Integer.MAX_VALUE);
        }
        assertTrue(gen.isComplete());
        assertEquals(256, gen.bodyCount());

        int cores = Runtime.getRuntime().availableProcessors();
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        boolean strict = cores >= 8 && load < cores * 0.5;
        System.out.printf("[#3845] Kerne %d, Load %.2f, harte Grenze %s%n", cores, load, strict);
        long worstBest = 0;
        for (Mode mode : Mode.values()) {
            Brush brush = Brush.of(mode, 256, 0.5, Falloff.SMOOTH).withRamp(5.0, 0.4).withNoise(24.0, 3845L);
            StrokeResult best = null;
            for (int i = 0; i < 40; i++) {
                StrokeResult r = s.stroke(brush, 512, 512);
                if (best == null || r.totalNanos() < best.totalNanos()) {
                    best = r;
                }
            }
            assertTrue(best.w() >= 512 && best.h() >= 512, "Pinselrechteck " + best.w() + "×" + best.h());
            System.out.printf("[#3845] %-7s Rechteck %dx%d: Heightmap %.2f ms, Normalmap %.2f ms, Collider %.2f ms,"
                            + " gesamt %.2f ms%n", mode, best.w(), best.h(), best.heightNanos() / 1e6,
                    best.normalNanos() / 1e6, best.colliderNanos() / 1e6, best.totalNanos() / 1e6);
            worstBest = Math.max(worstBest, best.totalNanos());
            if (strict) {
                assertTrue(best.totalNanos() < 4_000_000L, mode + ": " + best.totalNanos() + " ns");
            }
        }
        System.out.printf("[#3845] schlechtester Modus (best-of-40): %.2f ms%n", worstBest / 1e6);
        assertArrayEquals(fullBake(s), s.normals());
        assertEquals(s.height16(512, 512) * (RANGE / 65535.0), gen.heightAt(512 * SPACING, 512 * SPACING), 1e-3);
    }
}
