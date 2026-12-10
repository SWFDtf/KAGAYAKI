package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #4643}: Die Cornell-Box konvergiert bei 1024 spp auf unter 1 % RMSE gegenüber einem Referenzbild.
 *
 * <p>Der RMSE ist <b>relativ zum Mittelwert</b> des Referenzbilds ({@link PathTracedLightmapBaker#relativeRmse}),
 * also strenger als der übliche Bezug auf den Wertebereich. Das Referenzbild {@code cornell_box_reference.bin} ist ein
 * Lauf desselben Bakers mit 16384 Samples × 4 Pfaden (65 536 Pfade je Texel, Seed {@code 0xC0FFEE}), 8×8 Texel je
 * Fläche; es wird mit {@link #main} (Argumente: Zielpfad) neu erzeugt, wenn
 * {@link PathTracedLightmapBaker#cornellBox()} oder der Estimator sich ändert. Ein Sample besteht im Test aus
 * 4 Pfaden (Branched Path Tracing); mit einem Pfad je Sample liegt der RMSE bei 1024 spp bei ca. 1,3 %.</p>
 *
 * <p>Das Backen läuft auf der CPU (kein Compute-Shader unter OpenGL 4.1).</p>
 */
class PathTracedLightmapBakerTest {

    private static final int TEXELS = 8;
    private static final int PATHS_PER_SAMPLE = 4;

    /**
     * Erzeugt das Referenzbild (8×8 Texel je Fläche, RR, Tiefe 64, 4 Pfade je Sample, Seed {@code 0xC0FFEE},
     * 16384 Samples) und schreibt es als Big-Endian-Binärdatei: Breite, Höhe (je int), dann die RGB-Floats.
     *
     * @param args {@code args[0]} = Zieldatei
     * @throws IOException bei Schreibfehlern
     */
    public static void main(String[] args) throws IOException {
        PathTracedLightmapBaker b = new PathTracedLightmapBaker(PathTracedLightmapBaker.cornellBox(), TEXELS, true,
                64, PATHS_PER_SAMPLE, 0xC0FFEEL);
        for (int done = 0; done < 16384; done += 512) {
            b.accumulate(512);
        }
        try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(new FileOutputStream(args[0])))) {
            out.writeInt(b.atlasWidth());
            out.writeInt(b.atlasHeight());
            for (float f : b.image()) {
                out.writeFloat(f);
            }
        }
    }

    private static float[] loadReference() throws IOException {
        try (InputStream in = PathTracedLightmapBakerTest.class.getResourceAsStream("cornell_box_reference.bin")) {
            assertNotNull(in, "Referenzbild fehlt");
            DataInputStream data = new DataInputStream(in);
            int w = data.readInt();
            int h = data.readInt();
            assertEquals(15 * TEXELS, w);
            assertEquals(TEXELS, h);
            float[] img = new float[w * h * 3];
            for (int i = 0; i < img.length; i++) {
                img[i] = data.readFloat();
            }
            return img;
        }
    }

    private static PathTracedLightmapBaker baker(long seed, int pathsPerSample) {
        return new PathTracedLightmapBaker(PathTracedLightmapBaker.cornellBox(), TEXELS, true, 64, pathsPerSample,
                seed);
    }

    @Test
    void bvhMatchesBruteForceOnRandomRays() {
        LightmapBvh bvh = baker(1, 1).bvh();
        Random rnd = new Random(7);
        double[] a = new double[1];
        double[] b = new double[1];
        int hits = 0;
        for (int i = 0; i < 3000; i++) {
            double[] d = {rnd.nextGaussian(), rnd.nextGaussian(), rnd.nextGaussian()};
            double len = Math.sqrt(d[0] * d[0] + d[1] * d[1] + d[2] * d[2]);
            double ox = 0.1 + rnd.nextDouble() * 0.8;
            double oy = 0.05 + rnd.nextDouble() * 0.9;
            double oz = 0.1 + rnd.nextDouble() * 0.8;
            int fast = bvh.closestHit(ox, oy, oz, d[0] / len, d[1] / len, d[2] / len, 1e9, a);
            int slow = bvh.closestHitBruteForce(ox, oy, oz, d[0] / len, d[1] / len, d[2] / len, 1e9, b);
            assertEquals(slow, fast, "Treffer-Dreieck, Strahl " + i);
            if (fast >= 0) {
                hits++;
                assertEquals(b[0], a[0], 1e-9);
            }
        }
        assertTrue(hits > 2000, "Die Mehrzahl der Strahlen muss die geschlossene Box treffen: " + hits);
    }

    @Test
    void sceneNormalsAreUnitLengthAndTheLightFacesDown() {
        List<PathTracedLightmapBaker.Surface> scene = PathTracedLightmapBaker.cornellBox();
        assertEquals(5 + 10 + 1, scene.size());
        for (PathTracedLightmapBaker.Surface s : scene) {
            double[] n = s.normal();
            assertEquals(1.0, Math.sqrt(n[0] * n[0] + n[1] * n[1] + n[2] * n[2]), 1e-9);
            if (s.name().equals("light")) {
                assertTrue(n[1] < -0.99, "Lichtfläche strahlt nach unten");
            }
        }
    }

    @Test
    void cornellBoxConvergesBelowOnePercentRmseAt1024Spp() throws IOException {
        float[] ref = loadReference();
        PathTracedLightmapBaker b = baker(42, PATHS_PER_SAMPLE);
        long t0 = System.nanoTime();
        b.accumulate(1024);
        double seconds = (System.nanoTime() - t0) / 1e9;
        double rmse = PathTracedLightmapBaker.relativeRmse(b.image(), ref);
        double[] peak = {0};
        for (float f : ref) {
            peak[0] = Math.max(peak[0], f);
        }
        System.out.printf("Lightmap 1024 spp x %d Pfade: relativer RMSE (zum Mittelwert) = %.3f %%, "
                + "bezogen auf den Spitzenwert = %.3f %%, %.1f s%n", PATHS_PER_SAMPLE, rmse * 100,
                rmse * mean(ref) / peak[0] * 100, seconds);
        assertEquals(1024, b.samplesPerTexel());
        assertTrue(rmse < 0.01, "RMSE " + rmse + " muss unter 1 % liegen");
    }

    private static double mean(float[] img) {
        double m = 0;
        for (float f : img) {
            m += f;
        }
        return m / img.length;
    }

    @Test
    void errorShrinksWithMoreSamplesAndColorBleedingIsVisible() throws IOException {
        float[] ref = loadReference();
        PathTracedLightmapBaker b = baker(99, 1);
        b.accumulate(16);
        double e16 = PathTracedLightmapBaker.relativeRmse(b.image(), ref);
        b.accumulate(112);
        double e128 = PathTracedLightmapBaker.relativeRmse(b.image(), ref);
        b.accumulate(896);
        double e1024 = PathTracedLightmapBaker.relativeRmse(b.image(), ref);
        System.out.printf("RMSE 16/128/1024 spp (1 Pfad): %.4f / %.4f / %.4f%n", e16, e128, e1024);
        assertTrue(e16 > e128 && e128 > e1024, "Fehler muss mit spp fallen");
        // Slot 0 = Boden: linke Kante nahe der roten Wand ist rötlicher, rechte Kante grünlicher.
        float[] img = b.image();
        int w = b.atlasWidth();
        double leftR = 0;
        double leftG = 0;
        double rightR = 0;
        double rightG = 0;
        for (int y = 0; y < TEXELS; y++) {
            leftR += img[(y * w) * 3];
            leftG += img[(y * w) * 3 + 1];
            rightR += img[(y * w + TEXELS - 1) * 3];
            rightG += img[(y * w + TEXELS - 1) * 3 + 1];
        }
        assertTrue(leftR / leftG > rightR / rightG, "Color Bleeding der roten/grünen Wand auf dem Boden");
    }

    @Test
    void russianRouletteIsUnbiasedComparedToFixedDepthTracing() {
        PathTracedLightmapBaker rr = new PathTracedLightmapBaker(PathTracedLightmapBaker.cornellBox(), 4, true, 64,
                1, 5);
        PathTracedLightmapBaker fixed = new PathTracedLightmapBaker(PathTracedLightmapBaker.cornellBox(), 4, false,
                20, 1, 6);
        rr.accumulate(512);
        fixed.accumulate(512);
        double meanRr = mean(rr.image());
        double meanFixed = mean(fixed.image());
        assertTrue(Math.abs(meanRr - meanFixed) / meanFixed < 0.015,
                "Mittelwerte RR " + meanRr + " vs. feste Tiefe " + meanFixed);
    }

    @Test
    void progressiveBakeStopsAtTargetVariance() {
        PathTracedLightmapBaker b = new PathTracedLightmapBaker(PathTracedLightmapBaker.cornellBox(), 4, true, 64, 1,
                5);
        int spp = b.bakeUntil(0.02, 64, 8192);
        assertEquals(spp, b.samplesPerTexel());
        assertTrue(b.meanRelativeStdError() <= 0.02, "Zielvarianz erreicht: " + b.meanRelativeStdError());
        assertTrue(spp < 8192, "Abbruch vor der Obergrenze: " + spp);
        assertTrue(spp >= 128, "mindestens zwei Blöcke");
        PathTracedLightmapBaker none = new PathTracedLightmapBaker(PathTracedLightmapBaker.cornellBox(), 4, true, 64,
                1, 5);
        assertEquals(256, none.bakeUntil(1e-9, 64, 256), "ohne erreichbares Ziel greift die Obergrenze");
    }

    @Test
    void bakingIsDeterministicForTheSameSeed() {
        PathTracedLightmapBaker a = new PathTracedLightmapBaker(PathTracedLightmapBaker.cornellBox(), 4, true, 64, 1,
                11);
        PathTracedLightmapBaker b = new PathTracedLightmapBaker(PathTracedLightmapBaker.cornellBox(), 4, true, 64, 1,
                11);
        a.accumulate(32);
        b.accumulate(8);
        b.accumulate(24);
        assertEquals(0.0, PathTracedLightmapBaker.relativeRmse(a.image(), b.image()), 1e-9,
                "gleiche Samples, unabhängig von Blockung und Threads");
    }
}
