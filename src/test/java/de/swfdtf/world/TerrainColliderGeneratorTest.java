package de.swfdtf.world;

import de.swfdtf.graphics.TerrainHeightmap;
import de.swfdtf.math.Vec3;
import de.swfdtf.physics.PhysicsWorld;
import de.swfdtf.physics.QueryHit;
import de.swfdtf.physics.SceneQuery;
import org.junit.jupiter.api.Test;

import java.util.Random;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Terrain-Physics-Heightfield-Collider-Generator ({@code #3838}): Raycasts gegen das physikalische Heightfield
 * weichen an 1.000 Stichproben höchstens 0,5 mm von der Höhenfläche des visuellen Terrains ab.
 */
class TerrainColliderGeneratorTest {

    static final double SPACING = 0.75;
    static final double SCALE = 2.5;
    static final double ORIGIN_X = 10.0;
    static final double ORIGIN_Y = -3.0;
    static final double ORIGIN_Z = -20.0;

    /** Adapter der visuellen Heightmap auf die Höhenquelle des Generators. */
    static TerrainColliderGenerator.HeightSource source(TerrainHeightmap m) {
        return new TerrainColliderGenerator.HeightSource() {
            @Override
            public int samplesX() {
                return m.samplesX();
            }

            @Override
            public int samplesZ() {
                return m.samplesZ();
            }

            @Override
            public double spacing() {
                return m.spacing();
            }

            @Override
            public void readRect(int x0, int z0, int w, int h, float[] out) {
                m.readRect(x0, z0, w, h, out);
            }
        };
    }

    static TerrainHeightmap map(int n) {
        TerrainHeightmap hm = new TerrainHeightmap(n, n, SPACING);
        Random rnd = new Random(3838);
        for (int z = 0; z < n; z++) {
            for (int x = 0; x < n; x++) {
                hm.setHeight(x, z, (float) (14.0 * Math.sin(x * 0.07) * Math.cos(z * 0.05)
                        + rnd.nextDouble() * 1.5));
            }
        }
        return hm;
    }

    /** Visuelle Referenz: Dreiecksfläche des CDLOD-Gittermeshes (Diagonale (i,j)-(i+1,j+1)) über den Werten. */
    static double visualHeight(TerrainHeightmap map, double scale, double lx, double lz) {
        double fx = lx / map.spacing();
        double fz = lz / map.spacing();
        int ix = (int) Math.min(map.samplesX() - 2, Math.floor(fx));
        int iz = (int) Math.min(map.samplesZ() - 2, Math.floor(fz));
        double h00 = map.height(ix, iz) * scale;
        double h10 = map.height(ix + 1, iz) * scale;
        double h01 = map.height(ix, iz + 1) * scale;
        double h11 = map.height(ix + 1, iz + 1) * scale;
        double u = fx - ix;
        double v = fz - iz;
        // Ebene durch die drei Eckpunkte des Dreiecks, in dem (u, v) liegt
        return u >= v ? h00 + u * (h10 - h00) + v * (h11 - h10) : h00 + u * (h11 - h01) + v * (h01 - h00);
    }

    private static double maxDeviation(TerrainHeightmap map, PhysicsWorld world, double scale, long seed) {
        SceneQuery query = new SceneQuery(world);
        QueryHit hit = new QueryHit();
        Random rnd = new Random(seed);
        double extent = (map.samplesX() - 1) * map.spacing();
        double max = 0.0;
        for (int i = 0; i < 1000; i++) {
            double lx = 0.01 + rnd.nextDouble() * (extent - 0.02);
            double lz = 0.01 + rnd.nextDouble() * (extent - 0.02);
            boolean ok = query.raycastFirst(new Vec3(ORIGIN_X + lx, 1000.0, ORIGIN_Z + lz), new Vec3(0, -1, 0),
                    2000.0, -1, hit);
            assertTrue(ok, "Treffer bei Stichprobe " + i);
            max = Math.max(max, Math.abs(hit.pointY() - (ORIGIN_Y + visualHeight(map, scale, lx, lz))));
        }
        return max;
    }

    @Test
    void raycastsDeviateAtMost0Point5MillimetersFromTheVisualHeightmapAt1000SamplePoints() throws Exception {
        TerrainHeightmap map = map(161);
        PhysicsWorld world = new PhysicsWorld();
        ExecutorService pool = Executors.newFixedThreadPool(4);
        try {
            CountDownLatch latch = new CountDownLatch(25);
            AtomicInteger asyncThreads = new AtomicInteger();
            Thread caller = Thread.currentThread();
            TerrainColliderGenerator gen = new TerrainColliderGenerator(world, source(map), 32, ORIGIN_X, ORIGIN_Y,
                    ORIGIN_Z, r -> pool.execute(() -> {
                        if (Thread.currentThread() != caller) {
                            asyncThreads.incrementAndGet();
                        }
                        r.run();
                        latch.countDown();
                    }));
            gen.setVerticalScale(SCALE);
            assertEquals(25, gen.chunksX() * gen.chunksZ());
            assertTrue(latch.await(30, TimeUnit.SECONDS), "Chunk-Aufbau");
            drain(gen);
            assertEquals(25, gen.bodyCount());
            assertEquals(25, asyncThreads.get(), "Chunks werden asynchron gebaut");
            double max = maxDeviation(map, world, SCALE, 1);
            System.out.printf("[#3838] max. Abweichung Raycast vs. visuelle Höhenfläche: %.6f mm%n", max * 1000.0);
            assertTrue(max <= 0.0005, "Abweichung " + max * 1000.0 + " mm");
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void resyncAfterScaleChangeAndHeightEditsStaysWithinTolerance() throws Exception {
        TerrainHeightmap map = map(97);
        PhysicsWorld world = new PhysicsWorld();
        ExecutorService pool = Executors.newFixedThreadPool(3);
        try {
            TerrainColliderGenerator gen = new TerrainColliderGenerator(world, source(map), 16, ORIGIN_X, ORIGIN_Y,
                    ORIGIN_Z, pool);
            gen.setVerticalScale(1.0);
            drain(gen);
            assertEquals(36, gen.bodyCount());
            // visuelle Skalierung ändert sich -> Kollider ziehen nach
            gen.setVerticalScale(4.0);
            drain(gen);
            assertEquals(36, world.bodies().size(), "alte Chunk-Körper wurden ersetzt");
            assertTrue(maxDeviation(map, world, 4.0, 2) <= 0.0005);
            // Editor-Delta über Chunk-Grenzen hinweg
            for (int z = 14; z <= 18; z++) {
                for (int x = 30; x <= 34; x++) {
                    map.setHeight(x, z, 40.0f);
                }
            }
            gen.heightsChanged(30, 14, 5, 5);
            drain(gen);
            assertEquals(36, world.bodies().size());
            assertTrue(maxDeviation(map, world, 4.0, 3) <= 0.0005);
            assertFalse(Double.isNaN(gen.heightAt(ORIGIN_X + 10.0, ORIGIN_Z + 10.0)));
        } finally {
            pool.shutdownNow();
        }
    }

    private static void drain(TerrainColliderGenerator gen) {
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(30);
        while (!gen.isComplete()) {
            assertTrue(System.nanoTime() < end, "Timeout");
            gen.integrate(5);
            Thread.onSpinWait();
        }
    }
}
