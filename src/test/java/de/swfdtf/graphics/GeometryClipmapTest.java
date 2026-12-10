package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanz {@code #3836} (logischer Teil): Bei einer Kamerafahrt über 10 km werden pro Frame nur die neu
 * eintretenden Texel-Streifen berechnet und hochgeladen, jedes Texel nur dort, wo zuvor ein bereits ausgetretenes
 * Sample lag, und der Ring-Puffer enthält nach jeder Etappe exakt die Quelldaten des Fensters.
 */
class GeometryClipmapTest {

    private static final int LEVELS = 8;
    private static final int SIZE = 255;

    /** Glatte, deterministische Quelle: Höhe hängt nur von der Weltposition ab. */
    static float terrain(double baseSpacing, int level, long ix, long iz) {
        double s = baseSpacing * (1L << level);
        double x = ix * s;
        double z = iz * s;
        return (float) (80.0 * Math.sin(x * 0.0007) * Math.cos(z * 0.0009) + 12.0 * Math.sin(x * 0.013 + z * 0.011)
                + 2.0 * Math.cos(x * 0.1 - z * 0.07));
    }

    /** Spiegel der GPU-Texturen samt Besitzer-Tabelle (welcher globale Index liegt in welchem Texel). */
    private static final class Mirror implements GeometryClipmap.UploadSink {
        final float[][] heights = new float[LEVELS][SIZE * SIZE];
        final float[][] normals = new float[LEVELS][2 * SIZE * SIZE];
        final long[][] ownerX = new long[LEVELS][SIZE * SIZE];
        final long[][] ownerZ = new long[LEVELS][SIZE * SIZE];
        final boolean[][] used = new boolean[LEVELS][SIZE * SIZE];
        GeometryClipmap clip;
        int violations;

        @Override
        public void upload(int level, int texX, int texZ, int width, int height, float[] h, float[] n) {
            assertTrue(texX >= 0 && texZ >= 0 && texX + width <= SIZE && texZ + height <= SIZE,
                    "Rechteck umschließt die Texturkante");
            long minX = clip.windowMinX(level);
            long minZ = clip.windowMinZ(level);
            for (int j = 0; j < height; j++) {
                for (int i = 0; i < width; i++) {
                    int t = (texZ + j) * SIZE + texX + i;
                    if (used[level][t]) {
                        // Das bisherige Sample dieses Texels muss bereits aus dem neuen Fenster ausgetreten sein.
                        long ox = ownerX[level][t];
                        long oz = ownerZ[level][t];
                        if (ox >= minX && ox < minX + SIZE && oz >= minZ && oz < minZ + SIZE) {
                            violations++;
                        }
                    }
                    // Globaler Index des neuen Samples: der Index im Fenster mit passender Texel-Adresse.
                    long gx = minX + Math.floorMod(texX + i - minX, (long) SIZE);
                    long gz = minZ + Math.floorMod(texZ + j - minZ, (long) SIZE);
                    ownerX[level][t] = gx;
                    ownerZ[level][t] = gz;
                    used[level][t] = true;
                    heights[level][t] = h[j * width + i];
                    normals[level][2 * t] = n[2 * (j * width + i)];
                    normals[level][2 * t + 1] = n[2 * (j * width + i) + 1];
                }
            }
        }
    }

    private static GeometryClipmap.HeightSource source() {
        return (level, ix, iz) -> terrain(1.0, level, ix, iz);
    }

    private static void assertContentMatchesSource(GeometryClipmap clip, Mirror m, String where) {
        for (int level = 0; level < LEVELS; level++) {
            long minX = clip.windowMinX(level);
            long minZ = clip.windowMinZ(level);
            for (int j = 0; j < SIZE; j += 3) {
                for (int i = 0; i < SIZE; i += 3) {
                    long ix = minX + i;
                    long iz = minZ + j;
                    int t = clip.texel(iz) * SIZE + clip.texel(ix);
                    assertEquals(terrain(1.0, level, ix, iz), m.heights[level][t], 0f,
                            where + " Ebene " + level + " (" + ix + "," + iz + ")");
                    double inv = 1.0 / (2.0 * clip.spacing(level));
                    double dhdx = (terrain(1.0, level, ix + 1, iz) - terrain(1.0, level, ix - 1, iz)) * inv;
                    double dhdz = (terrain(1.0, level, ix, iz + 1) - terrain(1.0, level, ix, iz - 1)) * inv;
                    double len = Math.sqrt(dhdx * dhdx + 1.0 + dhdz * dhdz);
                    assertEquals(-dhdx / len, m.normals[level][2 * t], 1e-6, where + " nx");
                    assertEquals(-dhdz / len, m.normals[level][2 * t + 1], 1e-6, where + " nz");
                }
            }
        }
    }

    @Test
    void tenKilometreFlightUploadsOnlyEnteringStripsAndKeepsRingBufferExact() {
        GeometryClipmap clip = new GeometryClipmap(LEVELS, SIZE, 1.0, source());
        Mirror m = new Mirror();
        m.clip = clip;
        assertEquals(LEVELS * SIZE * SIZE, clip.update(0.0, 0.0, m));
        long total = 0;
        long maxFrame = 0;
        int frames = 0;
        long[] oldX = new long[LEVELS];
        long[] oldZ = new long[LEVELS];
        // 10 km mit 1,7 m/Frame (≈ 100 m/s bei 60 Hz) auf einer leicht schrägen Bahn.
        for (int f = 1; f * 1.7 <= 10000.0; f++) {
            for (int l = 0; l < LEVELS; l++) {
                oldX[l] = clip.windowMinX(l);
                oldZ[l] = clip.windowMinZ(l);
            }
            int uploaded = clip.update(f * 1.7, f * 0.31 + 5.0, m);
            long expected = 0;
            for (int l = 0; l < LEVELS; l++) {
                long dx = Math.abs(clip.windowMinX(l) - oldX[l]);
                long dz = Math.abs(clip.windowMinZ(l) - oldZ[l]);
                expected += dx * SIZE + dz * (SIZE - dx);
            }
            assertEquals(expected, uploaded, "Frame " + f + ": nur eintretende Streifen");
            total += uploaded;
            maxFrame = Math.max(maxFrame, uploaded);
            frames++;
            if (f % 1000 == 0) {
                assertContentMatchesSource(clip, m, "Frame " + f);
            }
        }
        assertContentMatchesSource(clip, m, "Ende");
        assertEquals(0, m.violations, "überschriebene Texel, die noch im Fenster lagen");
        double fullPerFrame = (double) LEVELS * SIZE * SIZE;
        System.out.printf("[#3836] %d Frames über 10 km: Ø %.0f Texel/Frame, max. %d (Vollbild %.0f), Anteil %.2f %%%n",
                frames, (double) total / frames, maxFrame, fullPerFrame, 100.0 * total / frames / fullPerFrame);
        assertTrue(maxFrame < fullPerFrame / 20.0, "max. Frame " + maxFrame);
        assertTrue((double) total / frames < fullPerFrame / 100.0);
    }

    @Test
    void ringsAreNestedAndStopMovingWhenTheCameraStops() {
        GeometryClipmap clip = new GeometryClipmap(LEVELS, SIZE, 1.0, source());
        Mirror m = new Mirror();
        m.clip = clip;
        clip.update(12345.6, -789.1, m);
        for (int l = 1; l < LEVELS; l++) {
            double[] lo = clip.ringInnerMin(l);
            double[] hi = clip.ringInnerMax(l);
            double s = clip.spacing(l);
            double outerMinX = clip.windowMinX(l) * s;
            double outerMaxX = (clip.windowMinX(l) + SIZE - 1) * s;
            double outerMinZ = clip.windowMinZ(l) * s;
            double outerMaxZ = (clip.windowMinZ(l) + SIZE - 1) * s;
            assertTrue(lo[0] > outerMinX && lo[1] > outerMinZ && hi[0] < outerMaxX && hi[1] < outerMaxZ,
                    "Ebene " + l + " umschließt Ebene " + (l - 1));
            assertTrue(lo[0] - outerMinX >= 2 * s && outerMaxX - hi[0] >= 2 * s, "Ringbreite mindestens 2 Sample");
        }
        assertEquals(0, clip.update(12345.6, -789.1, m));
        assertEquals(0, clip.lastUploadedRects());
    }

    @Test
    void teleportRefillsOnlyAffectedLevelsFullyAndStaysExact() {
        GeometryClipmap clip = new GeometryClipmap(LEVELS, SIZE, 1.0, source());
        Mirror m = new Mirror();
        m.clip = clip;
        clip.update(0.0, 0.0, m);
        int uploaded = clip.update(500000.0, 300000.0, m);
        assertEquals(LEVELS * SIZE * SIZE, uploaded);
        assertContentMatchesSource(clip, m, "Teleport");
        assertEquals(0, m.violations);
        assertThrows(IllegalArgumentException.class, () -> new GeometryClipmap(8, 254, 1.0, source()));
        assertThrows(IllegalArgumentException.class, () -> new GeometryClipmap(0, 255, 1.0, source()));
    }
}
