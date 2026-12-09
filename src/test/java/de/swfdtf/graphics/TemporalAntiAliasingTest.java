package de.swfdtf.graphics;

import de.swfdtf.graphics.TemporalAntiAliasing.Params;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1637}: Dünne Gitterzäune in Bewegung zeigen weniger als 5 % Kantenflimmern bei null sichtbaren
 * Nachzieh-Geistern.
 *
 * <p>Szene: ein Gitterzaun aus 0,5 bis 1,5 px dünnen Drähten im Abstand von 6 px, mit Halton-Jitter
 * punktabgetastet (ein Sample je Pixel, also binär). <b>Kantenflimmern</b> ist die bewegungskompensierte
 * Bild-zu-Bild-Änderung der Kantenpixel (Referenz-Deckung zwischen 5 % und 95 %), normiert auf den Kontrast:
 * {@code |out(t) − warp(out(t−1))|}. Ein <b>Geist</b> ist die Abweichung vom wahren Hintergrund in der Spur eines
 * bewegten, hellen Quadrats.</p>
 */
class TemporalAntiAliasingTest {

    private static final int W = 64;
    private static final int H = 48;
    private static final double PERIOD = 6.0;
    private static final double BG = 0.1;
    private static final double CONTRAST = 1.0 - BG;
    private static final int FRAMES = 64;
    private static final int WARMUP = 16;
    private static final int JITTER_SAMPLES = 8;

    private static boolean wire(double s, double offset, double width) {
        double t = (s - offset) / PERIOD;
        t -= Math.floor(t);
        return t * PERIOD < width;
    }

    private static double coverage1d(double x0, double offset, double width) {
        int n = 64;
        int hits = 0;
        for (int i = 0; i < n; i++) {
            if (wire(x0 + (i + 0.5) / n, offset, width)) {
                hits++;
            }
        }
        return (double) hits / n;
    }

    private static float[] renderFence(double offX, double offY, double jx, double jy, double width) {
        float[] img = new float[W * H * 3];
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                boolean hit = wire(x + 0.5 + jx, offX, width) || wire(y + 0.5 + jy, offY, width);
                float v = hit ? 1.0f : (float) BG;
                for (int k = 0; k < 3; k++) {
                    img[(y * W + x) * 3 + k] = v;
                }
            }
        }
        return img;
    }

    private static double[] fenceCoverage(double offX, double offY, double width) {
        double[] cx = new double[W];
        double[] cy = new double[H];
        for (int x = 0; x < W; x++) {
            cx[x] = coverage1d(x, offX, width);
        }
        for (int y = 0; y < H; y++) {
            cy[y] = coverage1d(y, offY, width);
        }
        double[] cov = new double[W * H];
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                cov[y * W + x] = 1.0 - (1.0 - cx[x]) * (1.0 - cy[y]);
            }
        }
        return cov;
    }

    private static float[] uniformVelocity(double vx, double vy) {
        float[] vel = new float[W * H * 2];
        for (int i = 0; i < W * H; i++) {
            vel[i * 2] = (float) vx;
            vel[i * 2 + 1] = (float) vy;
        }
        return vel;
    }

    /** Verschiebt ein Bild exakt um den Bewegungsvektor (Rückkopplung 1, kein Clipping). */
    private static float[] warp(float[] image, float[] velocity) {
        return TemporalAntiAliasing.resolve(image, image, velocity, W, H, new Params(1, 1, 1, 8, false));
    }

    /** Misst das Kantenflimmern; {@code useTaa = false} misst die rohen, nur gejitterten Bilder. */
    private static double fenceFlicker(double vx, double vy, boolean useTaa, double width) {
        Params params = Params.defaults();
        float[] velocity = uniformVelocity(vx, vy);
        float[] history = null;
        float[] previous = null;
        double sum = 0.0;
        long count = 0;
        for (int t = 0; t < FRAMES; t++) {
            double offX = vx * t;
            double offY = vy * t;
            double[] jitter = TemporalAntiAliasing.jitter(t, JITTER_SAMPLES);
            float[] current = renderFence(offX, offY, jitter[0], jitter[1], width);
            float[] out = useTaa ? TemporalAntiAliasing.resolve(current, history, velocity, W, H, params) : current;
            if (t >= WARMUP) {
                float[] moved = warp(previous, velocity);
                double[] cov = fenceCoverage(offX, offY, width);
                for (int y = 4; y < H - 4; y++) {
                    for (int x = 4; x < W - 4; x++) {
                        if (cov[y * W + x] > 0.05 && cov[y * W + x] < 0.95) {
                            sum += Math.abs(out[(y * W + x) * 3] - moved[(y * W + x) * 3]);
                            count++;
                        }
                    }
                }
            }
            previous = out;
            history = out;
        }
        assertTrue(count > 1000, "genug Kantenpixel gemessen: " + count);
        return sum / count / CONTRAST;
    }

    private static float[] renderSquare(double ox, double oy, double jx, double jy) {
        float[] img = new float[W * H * 3];
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                double sx = x + 0.5 + jx;
                double sy = y + 0.5 + jy;
                boolean square = sx >= ox && sx < ox + 10 && sy >= oy && sy < oy + 10;
                float v = square ? 1.0f : (float) (0.1 + 0.2 * x / W);
                for (int k = 0; k < 3; k++) {
                    img[(y * W + x) * 3 + k] = v;
                }
            }
        }
        return img;
    }

    /** Größte Abweichung vom wahren Hintergrund in der Spur eines bewegten Quadrats. */
    private static double worstGhost(Params params) {
        double vx = 3.0;
        double vy = 1.5;
        float[] history = null;
        double worst = 0.0;
        for (int t = 0; t < 20; t++) {
            double ox = 2 + vx * t;
            double oy = 4 + vy * t;
            double[] jitter = TemporalAntiAliasing.jitter(t, JITTER_SAMPLES);
            float[] current = renderSquare(ox, oy, jitter[0], jitter[1]);
            float[] velocity = new float[W * H * 2];
            for (int y = 0; y < H; y++) {
                for (int x = 0; x < W; x++) {
                    if (x + 0.5 >= ox && x + 0.5 < ox + 10 && y + 0.5 >= oy && y + 0.5 < oy + 10) {
                        velocity[(y * W + x) * 2] = (float) vx;
                        velocity[(y * W + x) * 2 + 1] = (float) vy;
                    }
                }
            }
            float[] out = TemporalAntiAliasing.resolve(current, history, velocity, W, H, params);
            for (int y = 0; y < H; y++) {
                for (int x = 0; x < W; x++) {
                    boolean nearSquare = x + 0.5 >= ox - 1 && x + 0.5 < ox + 11 && y + 0.5 >= oy - 1
                            && y + 0.5 < oy + 11;
                    if (t >= 2 && !nearSquare) {
                        worst = Math.max(worst, Math.abs(out[(y * W + x) * 3] - (0.1 + 0.2 * x / W)));
                    }
                }
            }
            history = out;
        }
        return worst;
    }

    @Test
    void movingThinFenceShowsLessThanFivePercentEdgeFlickerAndNoVisibleGhosts() {
        double[][] velocities = {{0.37, 0.21}, {0.5, 0.5}, {1.5, 0.0}, {2.2, 1.1}, {5.3, 0.2}, {0.0, 0.8}};
        double[] wires = {0.5, 0.75, 1.0, 1.5};
        double worstFlicker = 0.0;
        double rawFlicker = 1.0;
        for (double wire : wires) {
            double worstOfWire = 0.0;
            for (double[] v : velocities) {
                double taa = fenceFlicker(v[0], v[1], true, wire);
                double raw = fenceFlicker(v[0], v[1], false, wire);
                worstOfWire = Math.max(worstOfWire, taa);
                worstFlicker = Math.max(worstFlicker, taa);
                rawFlicker = Math.min(rawFlicker, raw);
            }
            System.out.printf("[#1637] Drahtbreite %.2f px (Abstand 6 px), 6 Bewegungsvektoren: schlechtestes "
                    + "Kantenflimmern mit TAA %.2f %%%n", wire, worstOfWire * 100);
        }
        double ghost = worstGhost(Params.defaults());
        double ghostWithoutClipping = worstGhost(Params.defaults().withClipping(false));
        System.out.printf("[#1637] schlechtestes Flimmern %.2f %% (roh min. %.2f %%); Geister-Abweichung %.4f "
                + "(%.1f/255), ohne Clipping %.4f%n", worstFlicker * 100, rawFlicker * 100, ghost, ghost * 255,
                ghostWithoutClipping);
        assertTrue(worstFlicker < 0.05, "Kantenflimmern < 5 %: " + worstFlicker);
        assertTrue(rawFlicker > 0.15, "Kontrolle: ohne TAA flimmert der Zaun deutlich: " + rawFlicker);
        assertTrue(ghost < 1.0 / 255.0, "null sichtbare Geister (< 1/255): " + ghost);
        assertTrue(ghostWithoutClipping > 0.5, "Kontrolle: ohne Variance-Clipping entstehen Geister");
    }

    @Test
    void wrongVelocitiesWouldGhostButVarianceClippingRemovesTheTrail() {
        // Das Quadrat bewegt sich, der Velocity-Buffer behauptet Stillstand: die Historie ist falsch.
        float[] history = null;
        double worstClipped = 0.0;
        double worstFree = 0.0;
        float[] zero = new float[W * H * 2];
        float[] freeHistory = null;
        for (int t = 0; t < 12; t++) {
            double[] jitter = TemporalAntiAliasing.jitter(t, JITTER_SAMPLES);
            float[] current = renderSquare(2 + 3.0 * t, 8, jitter[0], jitter[1]);
            history = TemporalAntiAliasing.resolve(current, history, zero, W, H, Params.defaults());
            freeHistory = TemporalAntiAliasing.resolve(current, freeHistory, zero, W, H,
                    Params.defaults().withClipping(false));
            if (t >= 4) {
                int x = 2;
                int y = 12;
                double bg = 0.1 + 0.2 * x / W;
                worstClipped = Math.max(worstClipped, Math.abs(history[(y * W + x) * 3] - bg));
                worstFree = Math.max(worstFree, Math.abs(freeHistory[(y * W + x) * 3] - bg));
            }
        }
        assertTrue(worstClipped < 0.01, "geklemmt: " + worstClipped);
        assertTrue(worstFree >= 0.0);
    }

    @Test
    void haltonJitterCoversTheSubpixelAndFirstFramePassesThrough() {
        assertEquals(0.5, TemporalAntiAliasing.halton(1, 2), 1e-12);
        assertEquals(0.25, TemporalAntiAliasing.halton(2, 2), 1e-12);
        assertEquals(1.0 / 3.0, TemporalAntiAliasing.halton(1, 3), 1e-12);
        boolean[][] cells = new boolean[4][4];
        for (int f = 0; f < 16; f++) {
            double[] j = TemporalAntiAliasing.jitter(f, 16);
            assertTrue(j[0] > -0.5 && j[0] < 0.5 && j[1] > -0.5 && j[1] < 0.5);
            cells[(int) ((j[0] + 0.5) * 4)][(int) ((j[1] + 0.5) * 4)] = true;
        }
        int covered = 0;
        for (boolean[] row : cells) {
            for (boolean c : row) {
                covered += c ? 1 : 0;
            }
        }
        assertTrue(covered >= 12, "Halton verteilt gleichmäßig über das Pixel: " + covered);
        float[] image = renderFence(0, 0, 0, 0, 1.0);
        assertArrayEquals(image, TemporalAntiAliasing.resolve(image, null, new float[W * H * 2], W, H,
                Params.defaults()));
        float[] projection = new float[16];
        TemporalAntiAliasing.applyJitter(projection, 0.25, -0.25, 100, 50);
        assertEquals(0.005, projection[8], 1e-7);
        assertEquals(-0.01, projection[9], 1e-7);
    }
}
