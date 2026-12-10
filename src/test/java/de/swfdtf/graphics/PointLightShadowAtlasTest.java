package de.swfdtf.graphics;

import de.swfdtf.graphics.PointLightShadowAtlas.Entry;
import de.swfdtf.graphics.PointLightShadowAtlas.Light;
import de.swfdtf.graphics.PointLightShadowAtlas.Result;
import de.swfdtf.graphics.PointLightShadowAtlas.Settings;
import de.swfdtf.graphics.PointLightShadowAtlas.Tile;
import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1645}: 16 gleichzeitig schattenwerfende Fackeln bleiben innerhalb eines festen 4096×4096-Atlas ohne
 * Überlauf.
 */
class PointLightShadowAtlasTest {

    private static final Settings TIERS = new Settings(10.0, 30.0);

    private static List<Light> torches(Random rnd, int count, double maxDistance) {
        List<Light> lights = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            lights.add(new Light(i, new Vec3((rnd.nextDouble() - 0.5) * 2.0 * maxDistance,
                    rnd.nextDouble() * 4.0, (rnd.nextDouble() - 0.5) * 2.0 * maxDistance)));
        }
        return lights;
    }

    /** Prüft Grenzen und Überlappungsfreiheit aller Kacheln auf einem 128-px-Belegungsraster. */
    private static long verify(Result r) {
        int grid = PointLightShadowAtlas.GRID;
        int[] covered = new int[grid * grid];
        long pixels = 0;
        for (Entry e : r.entries()) {
            assertEquals(PointLightShadowAtlas.FACES, e.faces().size());
            for (Tile t : e.faces()) {
                assertEquals(e.tileSize(), t.size());
                assertTrue(t.x() >= 0 && t.y() >= 0 && t.x() + t.size() <= PointLightShadowAtlas.ATLAS_SIZE
                        && t.y() + t.size() <= PointLightShadowAtlas.ATLAS_SIZE, "Kachel im Atlas: " + t);
                assertEquals(0, t.x() % t.size(), "ausgerichtet");
                assertEquals(0, t.y() % t.size(), "ausgerichtet");
                for (int y = t.y() / 128; y < (t.y() + t.size()) / 128; y++) {
                    for (int x = t.x() / 128; x < (t.x() + t.size()) / 128; x++) {
                        covered[y * grid + x]++;
                    }
                }
                pixels += (long) t.size() * t.size();
            }
        }
        for (int c : covered) {
            assertTrue(c <= 1, "keine Überlappung");
        }
        assertEquals(pixels, r.usedPixels());
        return pixels;
    }

    @Test
    void sixteenTorchesAlwaysFitIntoTheFixedAtlasWithoutOverflow() {
        Random rnd = new Random(1645);
        long worstUsed = 0;
        int demotedConfigs = 0;
        for (int config = 0; config < 2000; config++) {
            double spread = config % 4 == 0 ? 8.0 : config % 4 == 1 ? 25.0 : config % 4 == 2 ? 60.0 : 200.0;
            Result r = PointLightShadowAtlas.allocate(torches(rnd, 16, spread), Vec3.ZERO, TIERS);
            assertEquals(16, r.entries().size(), "alle 16 Fackeln werfen Schatten");
            assertTrue(r.unshadowed().isEmpty(), "kein Überlauf");
            long used = verify(r);
            worstUsed = Math.max(worstUsed, used);
            assertTrue(used <= 4096L * 4096L);
            if (r.entries().stream().anyMatch(e -> e.tileSize() < 512) && spread == 8.0) {
                demotedConfigs++;
            }
        }
        System.out.printf("[#1645] 2000 Konfigurationen à 16 Fackeln: größte Belegung %d von %d px (%.1f %%), "
                + "herabgestufte Nah-Konfigurationen %d%n", worstUsed, 4096L * 4096L,
                100.0 * worstUsed / (4096.0 * 4096.0), demotedConfigs);
        assertTrue(demotedConfigs > 0, "bei 16 nahen Fackeln greift die Herabstufung");
    }

    @Test
    void tierFollowsDistanceWhenThereIsEnoughRoom() {
        List<Light> lights = List.of(new Light(1, new Vec3(5, 0, 0)), new Light(2, new Vec3(20, 0, 0)),
                new Light(3, new Vec3(100, 0, 0)));
        Result r = PointLightShadowAtlas.allocate(lights, Vec3.ZERO, TIERS);
        assertEquals(512, r.entries().get(0).tileSize());
        assertEquals(256, r.entries().get(1).tileSize());
        assertEquals(128, r.entries().get(2).tileSize());
        assertEquals(List.of(1, 2, 3), r.entries().stream().map(Entry::lightId).toList());
        verify(r);
    }

    @Test
    void nearestLightsKeepTheLargestTilesUnderPressure() {
        List<Light> lights = new ArrayList<>();
        for (int i = 0; i < 16; i++) {
            lights.add(new Light(i, new Vec3(1.0 + i * 0.1, 0, 0)));
        }
        Result r = PointLightShadowAtlas.allocate(lights, Vec3.ZERO, TIERS);
        verify(r);
        int previous = Integer.MAX_VALUE;
        for (Entry e : r.entries()) {
            assertTrue(e.tileSize() <= previous, "näher = mindestens so groß");
            previous = e.tileSize();
        }
        assertEquals(512, r.entries().get(0).tileSize());
        assertTrue(r.entries().get(15).tileSize() < 512, "die fernste Fackel wurde herabgestuft");
    }

    @Test
    void extremeLightCountsDropOnlyFarthestShadowsAndStillPackWithoutOverlap() {
        Random rnd = new Random(7);
        Result r = PointLightShadowAtlas.allocate(torches(rnd, 300, 100.0), Vec3.ZERO, TIERS);
        verify(r);
        assertTrue(r.entries().size() >= 170, "rund 170 Lichter passen mit 128 px: " + r.entries().size());
        assertEquals(300, r.entries().size() + r.unshadowed().size());
        assertTrue(r.entries().stream().allMatch(e -> e.tileSize() == 128));
    }

    @Test
    void atlasTexelStaysInsideTheTileOfTheHitCubeFace() {
        Result r = PointLightShadowAtlas.allocate(List.of(new Light(1, Vec3.ZERO)), Vec3.ZERO, TIERS);
        Entry e = r.entries().get(0);
        Random rnd = new Random(3);
        for (int i = 0; i < 20000; i++) {
            double x = rnd.nextGaussian();
            double y = rnd.nextGaussian();
            double z = rnd.nextGaussian();
            double[] t = PointLightShadowAtlas.atlasTexel(e, x, y, z);
            boolean inside = false;
            for (Tile tile : e.faces()) {
                inside |= t[0] >= tile.x() + 0.5 && t[0] <= tile.x() + tile.size() - 0.5 && t[1] >= tile.y() + 0.5
                        && t[1] <= tile.y() + tile.size() - 0.5;
            }
            assertTrue(inside, "Texel innerhalb einer Kachel");
        }
        Tile plusX = e.faces().get(0);
        double[] hit = PointLightShadowAtlas.atlasTexel(e, 1.0, 0.0, 0.0);
        assertTrue(hit[0] >= plusX.x() && hit[0] < plusX.x() + plusX.size() && hit[1] >= plusX.y()
                && hit[1] < plusX.y() + plusX.size(), "+X-Richtung landet in der +X-Kachel");
        double[] uv = plusX.uvRect();
        assertEquals(plusX.x() / 4096.0, uv[0], 1e-12);
        assertEquals((plusX.y() + plusX.size()) / 4096.0, uv[3], 1e-12);
    }
}
