package de.swfdtf.math;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link SdfAtlasBaker} (Ziel {@code #1467}). */
class SdfAtlasBakerTest {

    private static final int SRC = 128;
    private static final int TILE = 64;
    private static final double SPREAD = 4.0;
    private static final double RADIUS = 40.0;
    private static final double CENTER = (SRC - 1) / 2.0;

    @Test
    void spreadMatchesAnalyticDistanceWithinHalfTilePixel() {
        byte[] mask = circleMask(SRC, RADIUS);
        byte[] tile = SdfAtlasBaker.bakeTile(mask, SRC, TILE, SPREAD);
        double scale = SRC / (double) TILE;
        double maxErr = 0;
        for (int y = 0; y < TILE; y++) {
            for (int x = 0; x < TILE; x++) {
                double sx = (x + 0.5) * scale - 0.5;
                double sy = (y + 0.5) * scale - 0.5;
                double analytic = (Math.hypot(sx - CENTER, sy - CENTER) - RADIUS) / scale;
                if (Math.abs(analytic) >= SPREAD) {
                    continue;
                }
                double decoded = SdfAtlasBaker.decode(tile[y * TILE + x], SPREAD);
                maxErr = Math.max(maxErr, Math.abs(decoded - analytic));
            }
        }
        assertTrue(maxErr <= 0.5, "maximaler Spread-Fehler in Kachelpixeln: " + maxErr);
    }

    @Test
    void atlasOf256IconsHasSixteenBySixteenLayout() {
        byte[][] masks = new byte[256][];
        for (int i = 0; i < masks.length; i++) {
            masks[i] = circleMask(SRC, 10 + i % 30);
        }
        byte[] atlas = SdfAtlasBaker.bakeAtlas(masks, SRC, TILE, SPREAD);
        assertEquals(16 * TILE * 16 * TILE, atlas.length);
    }

    @Test
    void bakingAtlasOf256IconsTakesUnder150Milliseconds() {
        Assumptions.assumeTrue(Runtime.getRuntime().availableProcessors() >= 8, "Zeitgrenze nur ab 8 Kernen");
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        Assumptions.assumeTrue(load < 0.75 * Runtime.getRuntime().availableProcessors(), "System zu ausgelastet");
        byte[][] masks = new byte[256][];
        for (int i = 0; i < masks.length; i++) {
            masks[i] = circleMask(SRC, 20 + i % 20);
        }
        for (int warm = 0; warm < 3; warm++) {
            SdfAtlasBaker.bakeAtlas(masks, SRC, TILE, SPREAD);
        }
        long best = Long.MAX_VALUE;
        for (int run = 0; run < 5; run++) {
            long start = System.nanoTime();
            SdfAtlasBaker.bakeAtlas(masks, SRC, TILE, SPREAD);
            best = Math.min(best, System.nanoTime() - start);
        }
        assertTrue(best < 150_000_000L, "Atlas-Bake dauert " + best / 1_000_000 + " ms");
    }

    @Test
    void rejectsInvalidArguments() {
        byte[] mask = circleMask(SRC, RADIUS);
        assertThrows(IllegalArgumentException.class, () -> SdfAtlasBaker.bakeTile(mask, SRC + 1, TILE, SPREAD));
        assertThrows(IllegalArgumentException.class, () -> SdfAtlasBaker.bakeTile(mask, SRC, SRC + 1, SPREAD));
        assertThrows(IllegalArgumentException.class, () -> SdfAtlasBaker.bakeTile(mask, SRC, TILE, 0));
        assertThrows(IllegalArgumentException.class, () -> SdfAtlasBaker.bakeAtlas(new byte[0][], SRC, TILE, SPREAD));
    }

    private static byte[] circleMask(int size, double radius) {
        byte[] m = new byte[size * size];
        double c = (size - 1) / 2.0;
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                double dx = x - c;
                double dy = y - c;
                m[y * size + x] = (byte) (dx * dx + dy * dy <= radius * radius ? 1 : 0);
            }
        }
        return m;
    }
}
