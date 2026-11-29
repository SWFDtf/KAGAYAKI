package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link RadianceCascadesGI} ({@code #1424}).
 */
class RadianceCascadesGITest {

    private static final int N = 128;

    /** Unabhängige Referenz: dichtes Raymarching mit 0,05-px-Schritten und 4096 Richtungen. */
    private static float bruteForceFluence(RadianceCascadesGI.Scene scene, float[] emission, int px, int py) {
        int rays = 4096;
        float sum = 0.0f;
        for (int j = 0; j < rays; j++) {
            double a = (j + 0.5) * 2.0 * Math.PI / rays;
            double dx = Math.cos(a);
            double dy = Math.sin(a);
            for (double t = 0.0; t < 400.0; t += 0.05) {
                int cx = (int) Math.floor(px + 0.5 + dx * t);
                int cy = (int) Math.floor(py + 0.5 + dy * t);
                if (cx < 0 || cy < 0 || cx >= scene.width() || cy >= scene.height()) {
                    break;
                }
                if (scene.isOpaque(cx, cy)) {
                    sum += emission[cy * scene.width() + cx];
                    break;
                }
            }
        }
        return sum / rays;
    }

    /** Breite der 10–90-%-Übergangszone links der Schattenmitte. */
    private static int penumbraWidth(float[] row) {
        int center = row.length / 2;
        float umbra = row[center];
        float lit = 0.0f;
        for (int x = 0; x < center; x++) {
            lit = Math.max(lit, row[x]);
        }
        int width = 0;
        for (int x = 0; x <= center; x++) {
            float rel = (row[x] - umbra) / (lit - umbra);
            if (rel > 0.1f && rel < 0.9f) {
                width++;
            }
        }
        return width;
    }

    @Test
    void sixCascadePenumbraMatchesBruteForceReferenceAndWidensWithDistance() {
        RadianceCascadesGI gi = new RadianceCascadesGI(N, N, 6);
        RadianceCascadesGI.Scene scene = new RadianceCascadesGI.Scene(N, N)
                .emitter(40, 8, 88, 10, 1, 1, 1)
                .wall(56, 40, 72, 44, 0.5f, 0.5f, 0.5f);
        float[] emission = new float[N * N];
        for (int y = 8; y < 10; y++) {
            for (int x = 40; x < 88; x++) {
                emission[y * N + x] = 1.0f;
            }
        }
        float[] fluence = gi.compute(scene, 0);
        double maxError = 0.0;
        double sumError = 0.0;
        int samples = 0;
        int[] rows = {50, 70, 90};
        int[] widths = new int[rows.length];
        int[] refWidths = new int[rows.length];
        for (int r = 0; r < rows.length; r++) {
            float[] gi4 = new float[N / 4 + 1];
            float[] ref4 = new float[N / 4 + 1];
            for (int i = 0; i <= N / 4; i++) {
                int x = Math.min(i * 4, N - 1);
                float ref = bruteForceFluence(scene, emission, x, rows[r]);
                float got = fluence[(rows[r] * N + x) * 3];
                gi4[i] = got;
                ref4[i] = ref;
                double err = Math.abs(got - ref);
                maxError = Math.max(maxError, err);
                sumError += err;
                samples++;
                assertEquals(fluence[(rows[r] * N + x) * 3], fluence[(rows[r] * N + x) * 3 + 2], 1e-6f);
            }
            widths[r] = penumbraWidth(gi4);
            refWidths[r] = penumbraWidth(ref4);
        }
        System.out.printf("[#1424] 6 Kaskaden 128^2: max. Fehler = %.4f, mittl. Fehler = %.4f (Spitze 0,148), "
                        + "Penumbra-Breiten GI %d/%d/%d, Referenz %d/%d/%d (Stichprobenabstand 4 px)%n",
                maxError, sumError / samples, widths[0], widths[1], widths[2],
                refWidths[0], refWidths[1], refWidths[2]);
        assertTrue(maxError < 0.015, "max. Abweichung von der Referenz " + maxError);
        assertTrue(sumError / samples < 0.004, "mittlere Abweichung " + sumError / samples);
        float[] umbra = new float[rows.length];
        for (int r = 0; r < rows.length; r++) {
            umbra[r] = fluence[(rows[r] * N + N / 2) * 3];
            assertTrue(Math.abs(widths[r] - refWidths[r]) <= 2, "Penumbra-Breite wie Referenz in Zeile " + rows[r]);
        }
        assertTrue(umbra[0] < 1e-3f, "direkt hinter dem Occluder: Kernschatten");
        assertTrue(umbra[0] < umbra[1] && umbra[1] < umbra[2], "Kernschatten hellt mit dem Abstand auf");
    }

    @Test
    void noLightLeaksThroughThinOrThickWalls() {
        RadianceCascadesGI gi = new RadianceCascadesGI(N, N, 6);
        RadianceCascadesGI.Scene thin = new RadianceCascadesGI.Scene(N, N)
                .emitter(20, 60, 28, 68, 4, 4, 4)
                .wall(64, 0, 65, N, 0.8f, 0.8f, 0.8f);
        float[] direct = gi.compute(thin, 0);
        assertDark(direct, 65, "1-px-Wand, direktes Licht");

        RadianceCascadesGI.Scene thick = new RadianceCascadesGI.Scene(N, N)
                .emitter(20, 60, 28, 68, 4, 4, 4)
                .wall(64, 0, 66, N, 0.8f, 0.8f, 0.8f);
        float[] bounced = gi.compute(thick, 3);
        assertDark(bounced, 66, "2-px-Wand, 3 Streurunden");
        assertTrue(bounced[(64 * N + 40) * 3] > 0.01f, "linker Raum ist hell");

        // Geschlossene Box um die Lichtquelle: außen exakt dunkel.
        RadianceCascadesGI.Scene box = new RadianceCascadesGI.Scene(N, N)
                .emitter(60, 60, 68, 68, 8, 8, 8)
                .wall(40, 40, 88, 41, 1, 1, 1).wall(40, 87, 88, 88, 1, 1, 1)
                .wall(40, 40, 41, 88, 1, 1, 1).wall(87, 40, 88, 88, 1, 1, 1);
        float[] boxed = gi.compute(box, 0);
        for (int y = 0; y < N; y++) {
            for (int x = 0; x < N; x++) {
                if (x < 40 || x >= 88 || y < 40 || y >= 88) {
                    assertEquals(0.0f, boxed[(y * N + x) * 3], 0.0f, "Leck bei " + x + "," + y);
                }
            }
        }
        assertTrue(boxed[(50 * N + 50) * 3] > 0.05f);
    }

    private static void assertDark(float[] fluence, int fromX, String label) {
        for (int y = 0; y < N; y++) {
            for (int x = fromX; x < N; x++) {
                assertEquals(0.0f, fluence[(y * N + x) * 3], 0.0f, label + ": Leck bei " + x + "," + y);
            }
        }
    }

    @Test
    void diffuseBounceBleedsWallColorOntoNearbySurfaces() {
        RadianceCascadesGI gi = new RadianceCascadesGI(N, N, 6);
        RadianceCascadesGI.Scene scene = new RadianceCascadesGI.Scene(N, N)
                .emitter(60, 4, 68, 8, 6, 6, 6)
                .wall(100, 0, 104, N, 0.9f, 0.1f, 0.1f);
        float[] direct = gi.compute(scene, 0).clone();
        float[] bounced = gi.compute(scene, 2);
        int near = (90 * N + 97) * 3;
        int far = (90 * N + 20) * 3;
        System.out.printf("[#1424] Farbbluten: nahe roter Wand R/G = %.3f (direkt %.3f), fern R/G = %.3f%n",
                bounced[near] / bounced[near + 1], direct[near] / direct[near + 1],
                bounced[far] / bounced[far + 1]);
        assertEquals(direct[near], direct[near + 1], 1e-6f, "direktes Licht ist weiß");
        assertTrue(bounced[near] / bounced[near + 1] > 1.15f, "rote Wand färbt nahe Flächen");
        assertTrue(bounced[far] / bounced[far + 1] < bounced[near] / bounced[near + 1]);
        assertTrue(bounced[near] > direct[near], "Streulicht erhöht die Fluenz");
    }

    @Test
    void raysPerCascadeStayConstantSoSixCascadesScaleLinearlyAt1080p() {
        long base = RadianceCascadesGI.raysPerCascade(1920, 1080, 0);
        assertEquals(1920L * 1080L * 4L, base);
        for (int c = 1; c < 6; c++) {
            long rays = RadianceCascadesGI.raysPerCascade(1920, 1080, c);
            assertTrue(Math.abs(rays - base) <= base * 0.05, "Kaskade " + c + ": " + rays);
        }
        assertEquals(341.0f, RadianceCascadesGI.intervalStart(5), 0.0f);
        assertEquals(1024, RadianceCascadesGI.rayCount(4));
        assertThrows(IllegalArgumentException.class, () -> new RadianceCascadesGI(4, 4, 9));
        assertTrue(RadianceCascadesGI.CASCADE_MERGE_COMPUTE_GLSL.contains("local_size_x"));
    }
}
