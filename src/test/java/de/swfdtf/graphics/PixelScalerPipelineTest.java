package de.swfdtf.graphics;

import de.swfdtf.graphics.PixelScalerPipeline.Pass;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1438} (CPU-Referenz): 4x-Skalierung einer 320x180-Szene hält 45°-Pixelkanten glatt (Kantenlage auf
 * die Ideallinie genau) ohne Grauschleier (keine Mischfarben abseits der Kante). Die GPU-Zeit (<= 0,6 ms) belegt
 * {@code PixelScalerPipelineGpuTest}.
 */
class PixelScalerPipelineTest {

    static final int W = 320;
    static final int H = 180;
    static final int SCALE = 4;
    static final int RADIUS = 60;
    static final int CX = 160;
    static final int CY = 90;

    /** Schwarzer Hintergrund, weiße Raute {@code |dx|+|dy| <= 60}: vier reine 45°-Kanten. */
    static float[] diamondScene() {
        float[] rgb = new float[W * H * 3];
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                if (Math.abs(x - CX) + Math.abs(y - CY) <= RADIUS) {
                    int o = (y * W + x) * 3;
                    rgb[o] = 1.0f;
                    rgb[o + 1] = 1.0f;
                    rgb[o + 2] = 1.0f;
                }
            }
        }
        return rgb;
    }

    /** Ergebnis der Kantenanalyse. */
    record EdgeStats(double maxDeviation, double meanDeviation, int rows, int hazePixels, int partialPixels) {
    }

    /**
     * Misst Kantenlage (Abweichung der 0,5-Luma-Kreuzung von der idealen Rautenkante je Zeile) und Grauschleier
     * (Mischpixel mit mehr als 1,5 Ausgabepixeln Abstand zur Ideallinie) abseits der vier Spitzen.
     */
    static EdgeStats analyse(float[] out, int ow, int oh, int scale) {
        double max = 0.0;
        double sum = 0.0;
        int rows = 0;
        int haze = 0;
        int partial = 0;
        double tipZone = 14.0;
        for (int oy = 0; oy < oh; oy++) {
            double cy = (oy + 0.5) / scale - 0.5 - CY;
            if (Math.abs(cy) > RADIUS - tipZone || Math.abs(cy) < 4.0) {
                continue;
            }
            for (int ox = 0; ox < ow - 1; ox++) {
                double l0 = out[(oy * ow + ox) * 3];
                double l1 = out[(oy * ow + ox + 1) * 3];
                boolean rising = l0 < 0.5 && l1 >= 0.5;
                boolean falling = l0 >= 0.5 && l1 < 0.5;
                if (rising || falling) {
                    double xCross = (ox + 0.5) + (0.5 - l0) / (l1 - l0);
                    double idealX = (CX + 0.5 + (rising ? -1.0 : 1.0) * (RADIUS + 0.5 - Math.abs(cy))) * scale;
                    double dev = Math.abs(xCross - idealX);
                    max = Math.max(max, dev);
                    sum += dev;
                    rows++;
                }
            }
        }
        for (int oy = 0; oy < oh; oy++) {
            for (int ox = 0; ox < ow; ox++) {
                double cx = (ox + 0.5) / scale - 0.5 - CX;
                double cy = (oy + 0.5) / scale - 0.5 - CY;
                if (nearTip(cx, cy, 14.0)) {
                    continue;
                }
                double l = out[(oy * ow + ox) * 3];
                if (l > 0.04 && l < 0.96) {
                    partial++;
                    double dist = Math.abs(Math.abs(cx) + Math.abs(cy) - (RADIUS + 0.5)) / Math.sqrt(2.0) * scale;
                    if (dist > 1.5) {
                        haze++;
                    }
                }
            }
        }
        return new EdgeStats(max, rows == 0 ? 0.0 : sum / rows, rows, haze, partial);
    }

    private static boolean nearTip(double cx, double cy, double radius) {
        return Math.hypot(Math.abs(cx) - RADIUS, cy) < radius || Math.hypot(cx, Math.abs(cy) - RADIUS) < radius;
    }

    /** Nearest-Neighbor-Kontrolle: erwartet Treppenstufen. */
    static float[] nearest(float[] src, int factor) {
        float[] out = new float[W * factor * H * factor * 3];
        for (int y = 0; y < H * factor; y++) {
            for (int x = 0; x < W * factor; x++) {
                System.arraycopy(src, ((y / factor) * W + x / factor) * 3, out, (y * W * factor + x) * 3, 3);
            }
        }
        return out;
    }

    /** Bilinear-Kontrolle: erwartet Grauschleier. */
    static float[] bilinear(float[] src, int factor) {
        int ow = W * factor;
        int oh = H * factor;
        float[] out = new float[ow * oh * 3];
        for (int y = 0; y < oh; y++) {
            for (int x = 0; x < ow; x++) {
                float sx = (x + 0.5f) / factor - 0.5f;
                float sy = (y + 0.5f) / factor - 0.5f;
                int ix = (int) Math.floor(sx);
                int iy = (int) Math.floor(sy);
                float tx = sx - ix;
                float ty = sy - iy;
                float v = 0.0f;
                for (int dy = 0; dy < 2; dy++) {
                    for (int dx = 0; dx < 2; dx++) {
                        int px = Math.max(0, Math.min(W - 1, ix + dx));
                        int py = Math.max(0, Math.min(H - 1, iy + dy));
                        v += src[(py * W + px) * 3] * (dx == 0 ? 1 - tx : tx) * (dy == 0 ? 1 - ty : ty);
                    }
                }
                int o = (y * ow + x) * 3;
                out[o] = v;
                out[o + 1] = v;
                out[o + 2] = v;
            }
        }
        return out;
    }

    @Test
    void edgeDirectedPassesKeepDiagonalEdgesSmoothWithoutGrayHaze() {
        float[] scene = diamondScene();
        int ow = W * SCALE;
        int oh = H * SCALE;
        EdgeStats nn = analyse(nearest(scene, SCALE), ow, oh, SCALE);
        EdgeStats bl = analyse(bilinear(scene, SCALE), ow, oh, SCALE);
        System.out.printf("[#1438] Kontrolle Nearest: max. Kantenabweichung %.2f px (Mittel %.2f); "
                + "Bilinear: Grauschleier-Pixel %d von %d Mischpixeln%n", nn.maxDeviation(), nn.meanDeviation(),
                bl.hazePixels(), bl.partialPixels());
        assertTrue(nn.maxDeviation() > 1.4, "Nearest zeigt Treppenstufen: " + nn.maxDeviation());
        assertTrue(bl.hazePixels() > 1000, "Bilinear zeigt Grauschleier: " + bl.hazePixels());

        for (Pass pass : new Pass[]{Pass.XBRZ, Pass.SCALEFX, Pass.OMNISCALE}) {
            EdgeStats s = analyse(PixelScalerPipeline.scaleRgb(scene, W, H, SCALE, pass), ow, oh, SCALE);
            System.out.printf("[#1438] %s: Kantenabweichung max. %.3f px, Mittel %.3f px (%d Zeilen), "
                    + "Mischpixel %d, davon Grauschleier %d%n", pass, s.maxDeviation(), s.meanDeviation(), s.rows(),
                    s.partialPixels(), s.hazePixels());
            assertTrue(s.rows() > 400, "Kanten ausgewertet: " + s.rows());
            assertTrue(s.maxDeviation() <= 0.75, pass + ": Kante liegt auf der Ideallinie, max. " + s.maxDeviation());
            assertEquals(0, s.hazePixels(), pass + ": kein Grauschleier");
        }
    }

    @Test
    void sharpBilinearHasNoHazeButNoDiagonalSmoothing() {
        float[] scene = diamondScene();
        EdgeStats s = analyse(PixelScalerPipeline.scaleRgb(scene, W, H, SCALE, Pass.SHARP_BILINEAR), W * SCALE,
                H * SCALE, SCALE);
        System.out.printf("[#1438] SHARP_BILINEAR: Kantenabweichung max. %.3f px, Grauschleier %d%n",
                s.maxDeviation(), s.hazePixels());
        assertEquals(0, s.hazePixels(), "scharfe Übergänge: nie breiter als ein Ausgabepixel");
        assertTrue(s.maxDeviation() > 1.4, "ohne Kantenerkennung bleiben Treppenstufen (bewusst)");
    }

    @Test
    void shallowSlopeLinesImproveOverNearestNeighbor() {
        float[] rgb = new float[W * H * 3];
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                if (x - 2 * y >= 100) {
                    int o = (y * W + x) * 3;
                    rgb[o] = 1.0f;
                    rgb[o + 1] = 1.0f;
                    rgb[o + 2] = 1.0f;
                }
            }
        }
        double nnMax = shallowDeviation(nearest(rgb, SCALE));
        for (Pass pass : new Pass[]{Pass.XBRZ, Pass.SCALEFX, Pass.OMNISCALE}) {
            double dev = shallowDeviation(PixelScalerPipeline.scaleRgb(rgb, W, H, SCALE, pass));
            System.out.printf("[#1438] 2:1-Kante %s: max. Abweichung %.2f px (Nearest %.2f px)%n", pass, dev, nnMax);
            assertTrue(dev < nnMax, pass + " verbessert flache Kanten gegenüber Nearest");
        }
    }

    /** Abweichung der 0,5-Kreuzung von der idealen 2:1-Linie {@code x = 2y + 99,5} (Mittelpunktskoordinaten). */
    private static double shallowDeviation(float[] out) {
        int ow = W * SCALE;
        double max = 0.0;
        for (int oy = 8; oy < H * SCALE - 8; oy++) {
            double cy = (oy + 0.5) / SCALE - 0.5;
            double idealX = (2.0 * cy + 99.5 + 0.5) * SCALE;
            if (idealX < 8 || idealX > ow - 8) {
                continue;
            }
            for (int ox = 0; ox < ow - 1; ox++) {
                double l0 = out[(oy * ow + ox) * 3];
                double l1 = out[(oy * ow + ox + 1) * 3];
                if (l0 < 0.5 && l1 >= 0.5) {
                    double cross = (ox + 0.5) + (0.5 - l0) / (l1 - l0);
                    max = Math.max(max, Math.abs(cross - idealX));
                    break;
                }
            }
        }
        return max;
    }

    @Test
    void flatAreasIsolatedDotsAndThinLinesArePreserved() {
        float[] rgb = new float[16 * 16 * 3];
        Arrays.fill(rgb, 0.2f);
        // Einzelner Punkt und 1-Pixel-Linie
        set(rgb, 16, 4, 4, 1.0f);
        for (int x = 2; x < 14; x++) {
            set(rgb, 16, x, 10, 0.9f);
        }
        for (Pass pass : Pass.values()) {
            float[] out = PixelScalerPipeline.scaleRgb(rgb, 16, 16, 4, pass);
            assertEquals(0.2f, out[(2 * 64 + 2) * 3], 1e-6f, pass + ": Fläche unverändert");
            assertEquals(1.0f, out[((4 * 4 + 2) * 64 + 4 * 4 + 2) * 3], 1e-6f, pass + ": Punktmitte bleibt voll");
            assertEquals(0.9f, out[((10 * 4 + 2) * 64 + 8 * 4) * 3], 1e-6f, pass + ": Linienmitte bleibt voll");
        }
        assertEquals(4, PixelScalerPipeline.scaleRgb(rgb, 16, 16, 4, Pass.XBRZ).length / (16 * 16 * 3) / 4);
    }

    private static void set(float[] rgb, int width, int x, int y, float v) {
        int o = (y * width + x) * 3;
        rgb[o] = v;
        rgb[o + 1] = v;
        rgb[o + 2] = v;
    }
}
