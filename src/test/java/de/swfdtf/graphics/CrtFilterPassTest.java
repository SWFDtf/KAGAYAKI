package de.swfdtf.graphics;

import de.swfdtf.graphics.CrtFilterPass.Mask;
import de.swfdtf.graphics.CrtFilterPass.Settings;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1439}: Der Masken-Moiré-Test bei 1080p, 1440p und 4K bestätigt eine gleichmäßige Luminanzverteilung
 * ohne Interferenzstreifen (kein Spektralanteil unterhalb der halben Masken-Grundfrequenz), auch bei nicht
 * ganzzahligem Verhältnis von Maskenabstand zu Pixelraster.
 */
class CrtFilterPassTest {

    private static final int SW = 320;
    private static final int SH = 180;
    private static final double[] LUMA = {0.2126, 0.7152, 0.0722};

    static float[] uniform(float value) {
        float[] src = new float[SW * SH * 3];
        Arrays.fill(src, value);
        return src;
    }

    static double[] luma(float[] rgb, int n) {
        double[] l = new double[n];
        for (int i = 0; i < n; i++) {
            l[i] = LUMA[0] * rgb[3 * i] + LUMA[1] * rgb[3 * i + 1] + LUMA[2] * rgb[3 * i + 2];
        }
        return l;
    }

    /** Mittelwert über Zeilen ({@code axisX = true}) bzw. Spalten. */
    static double[] profile(double[] l, int w, int h, boolean axisX) {
        double[] p = new double[axisX ? w : h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                p[axisX ? x : y] += l[y * w + x] / (axisX ? h : w);
            }
        }
        return p;
    }

    /**
     * Relative Leistung unterhalb der halben Masken-Grundfrequenz (Hann-Fenster, Mittelwert entfernt) — die Größe,
     * in der sich Moiré-/Schwebungsstreifen zeigen.
     */
    static double lowBandEnergy(double[] signal, double period) {
        int n = signal.length;
        double mean = 0.0;
        for (double v : signal) {
            mean += v / n;
        }
        double[] win = new double[n];
        double winSum = 0.0;
        for (int i = 0; i < n; i++) {
            double w = 0.5 - 0.5 * Math.cos(2.0 * Math.PI * (i + 0.5) / n);
            win[i] = (signal[i] - mean) * w;
            winSum += w;
        }
        int kMax = (int) Math.floor(n * 0.5 / period);
        double energy = 0.0;
        for (int k = 1; k < kMax; k++) {
            double re = 0.0;
            double im = 0.0;
            double step = 2.0 * Math.PI * k / n;
            for (int i = 0; i < n; i++) {
                re += win[i] * Math.cos(step * i);
                im -= win[i] * Math.sin(step * i);
            }
            energy += re * re + im * im;
        }
        return energy / (winSum * winSum * mean * mean);
    }

    /** Scanline-/Masken-Spektrum: Spitze-Spitze-Welligkeit relativ zum Mittelwert. */
    static double ripple(double[] signal) {
        double min = Double.MAX_VALUE;
        double max = -Double.MAX_VALUE;
        double mean = 0.0;
        for (double v : signal) {
            min = Math.min(min, v);
            max = Math.max(max, v);
            mean += v / signal.length;
        }
        return (max - min) / mean;
    }

    @Test
    void maskMoireTestAtFullHdQhdAndUhdShowsUniformLuminanceWithoutInterferenceFringes() {
        int[][] resolutions = {{1920, 1080}, {2560, 1440}, {3840, 2160}};
        double[] means = new double[resolutions.length];
        for (Mask mask : new Mask[]{Mask.APERTURE_GRILLE, Mask.SHADOW_MASK}) {
            Settings s = Settings.maskOnly(mask, 0.6f, 0.5f);
            for (int r = 0; r < resolutions.length; r++) {
                int w = resolutions[r][0];
                int h = resolutions[r][1];
                float[] out = CrtFilterPass.apply(uniform(0.5f), SW, SH, w, h, s);
                double[] l = luma(out, w * h);
                double[] px = profile(l, w, h, true);
                double[] py = profile(l, w, h, false);
                double[] row = Arrays.copyOfRange(l, (h / 2) * w, (h / 2) * w + w);
                double[] col = new double[h];
                for (int y = 0; y < h; y++) {
                    col[y] = l[y * w + w / 2];
                }
                double pitch = CrtFilterPass.triadPitch(w, s);
                double linePitch = CrtFilterPass.scanlinePitch(h, SH);
                double ex = lowBandEnergy(px, pitch);
                double ey = lowBandEnergy(py, linePitch);
                double exRow = lowBandEnergy(row, pitch);
                double eyCol = lowBandEnergy(col, linePitch);
                double mean = Arrays.stream(l).sum() / l.length;
                means[r] = mean;
                double tileSpread = tileSpread(l, w, h);
                System.out.printf("[#1439] %s %dx%d: Triade %.2f px, Scanline %.2f px; Niederband-Energie "
                        + "x=%.2e y=%.2e (Zeile %.2e, Spalte %.2e); Mittel-Luma %.4f; Kachel-Streuung %.3f %%; "
                        + "Maskenwelligkeit %.2f%n", mask, w, h, pitch, linePitch, ex, ey, exRow, eyCol, mean,
                        tileSpread * 100.0, ripple(row));
                assertTrue(ex < 1e-8, mask + " " + w + "x" + h + ": Interferenzstreifen in x: " + ex);
                assertTrue(ey < 1e-8, mask + " " + w + "x" + h + ": Interferenzstreifen in y: " + ey);
                assertTrue(exRow < 1e-8, mask + " " + w + "x" + h + ": Zeile: " + exRow);
                assertTrue(eyCol < 1e-8, mask + " " + w + "x" + h + ": Spalte: " + eyCol);
                assertTrue(tileSpread < 0.01, mask + " " + w + "x" + h + ": Kachel-Streuung " + tileSpread);
                assertTrue(ripple(row) > 0.1 || mask == Mask.SHADOW_MASK, "Maske wirkt tatsächlich");
                assertTrue(ripple(col) > 0.1, "Scanlines wirken tatsächlich");
            }
            for (int r = 1; r < means.length; r++) {
                assertEquals(means[0], means[r], means[0] * 0.01, mask + ": Helligkeit auflösungsunabhängig");
            }
        }
    }

    @Test
    void nonIntegerPitchRatiosStayFringeFreeWhileAPointSampledStripeMaskBeats() {
        int[][] odd = {{1366, 768}, {1600, 900}, {1280, 720}, {2048, 1152}, {3440, 1440}};
        Settings s = Settings.maskOnly(Mask.APERTURE_GRILLE, 0.6f, 0.5f);
        for (int[] res : odd) {
            int w = res[0];
            int h = res[1];
            float[] out = CrtFilterPass.apply(uniform(0.5f), SW, SH, w, h, s);
            double[] l = luma(out, w * h);
            double pitch = CrtFilterPass.triadPitch(w, s);
            double ex = lowBandEnergy(profile(l, w, h, true), pitch);
            double ey = lowBandEnergy(profile(l, w, h, false), CrtFilterPass.scanlinePitch(h, SH));
            System.out.printf("[#1439] %dx%d (Triade %.3f px, Scanline %.3f px): Niederband x=%.2e y=%.2e%n", w, h,
                    pitch, CrtFilterPass.scanlinePitch(h, SH), ex, ey);
            assertTrue(ex < 1e-8 && ey < 1e-8, w + "x" + h + ": " + ex + " / " + ey);
        }
        // Negative Kontrolle: punktabgetastete harte RGB-Streifen bei 1366 px zeigen niederfrequente Schwebung.
        int w = 1366;
        double pitch = w / 640.0;
        double[] stripes = new double[w];
        for (int x = 0; x < w; x++) {
            for (int c = 0; c < 3; c++) {
                double u = (x + 0.5) / pitch - c / 3.0;
                u -= Math.floor(u);
                stripes[x] += LUMA[c] * (u < 1.0 / 3.0 ? 3.0 : 0.0);
            }
        }
        double control = lowBandEnergy(stripes, pitch);
        System.out.printf("[#1439] Kontrolle (harte Streifen, Punktabtastung, 1366 px): Niederband %.2e%n", control);
        assertTrue(control > 1e-6, "der Test erkennt Moiré: " + control);
    }

    private static double tileSpread(double[] l, int w, int h) {
        int tx = 16;
        int ty = 9;
        double min = Double.MAX_VALUE;
        double max = -Double.MAX_VALUE;
        for (int j = 0; j < ty; j++) {
            for (int i = 0; i < tx; i++) {
                double sum = 0.0;
                int count = 0;
                for (int y = j * h / ty; y < (j + 1) * h / ty; y++) {
                    for (int x = i * w / tx; x < (i + 1) * w / tx; x++) {
                        sum += l[y * w + x];
                        count++;
                    }
                }
                double m = sum / count;
                min = Math.min(min, m);
                max = Math.max(max, m);
            }
        }
        return (max - min) / ((max + min) / 2.0);
    }

    @Test
    void convergenceShiftsRedAndBlueByTheConfiguredSourcePixelsAtAnyResolution() {
        float[] src = new float[SW * SH * 3];
        for (int y = 0; y < SH; y++) {
            for (int c = 0; c < 3; c++) {
                src[(y * SW + 100) * 3 + c] = 1.0f;
            }
        }
        for (int scale : new int[]{2, 4}) {
            Settings s = new Settings(Mask.NONE, 0.0f, 640.0f, 0.0f, 0.5f, 0.0f, 0.0f, 0.0f);
            int ow = SW * scale;
            int oh = SH * scale;
            float[] out = CrtFilterPass.apply(src, SW, SH, ow, oh, s);
            double[] centroid = new double[3];
            for (int c = 0; c < 3; c++) {
                double sum = 0.0;
                double weighted = 0.0;
                for (int x = 0; x < ow; x++) {
                    double v = out[((oh / 2) * ow + x) * 3 + c];
                    sum += v;
                    weighted += v * (x + 0.5);
                }
                centroid[c] = weighted / sum;
            }
            assertEquals(centroid[1] - 0.5 * scale, centroid[0], 0.05 * scale, "Rot nach links, Scale " + scale);
            assertEquals(centroid[1] + 0.5 * scale, centroid[2], 0.05 * scale, "Blau nach rechts, Scale " + scale);
            assertEquals(100.5 * scale, centroid[1], 0.05 * scale, "Grün bleibt an der Quellposition");
        }
    }

    @Test
    void halationAddsExactlyTheConfiguredFractionAndGlowsAroundBrightPixels() {
        Settings flat = new Settings(Mask.NONE, 0.0f, 640.0f, 0.0f, 0.0f, 0.25f, 3.0f, 0.0f);
        float[] out = CrtFilterPass.apply(uniform(0.4f), SW, SH, SW * 2, SH * 2, flat);
        int center = ((SH) * SW * 2 + SW) * 3;
        assertEquals(0.4f * 1.25f, out[center], 1e-5f, "gleichmäßige Fläche: Quelle · (1 + Halation)");

        float[] src = new float[SW * SH * 3];
        for (int c = 0; c < 3; c++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dx = -1; dx <= 1; dx++) {
                    src[((90 + dy) * SW + 160 + dx) * 3 + c] = 1.0f;
                }
            }
        }
        int scale = 4;
        float[] glow = CrtFilterPass.apply(src, SW, SH, SW * scale, SH * scale, flat);
        float[] none = CrtFilterPass.apply(src, SW, SH, SW * scale, SH * scale,
                new Settings(Mask.NONE, 0.0f, 640.0f, 0.0f, 0.0f, 0.0f, 3.0f, 0.0f));
        int y = 90 * scale + 2;
        int xRing = (160 + 4) * scale;
        assertEquals(0.0f, none[(y * SW * scale + xRing) * 3], 1e-6f, "ohne Halation dunkel ausserhalb");
        assertTrue(glow[(y * SW * scale + xRing) * 3] > 0.02f, "Halation glimmt im Abstand von 4 Quellpixeln");
        assertTrue(glow[(y * SW * scale + xRing + 40 * scale) * 3] < 1e-6f, "weit entfernt dunkel");
    }

    @Test
    void curvatureKeepsTheCenterBlanksTheCornersAndIsResolutionIndependent() {
        float[] src = uniform(0.7f);
        Settings flat = new Settings(Mask.NONE, 0.0f, 640.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f);
        Settings curved = new Settings(Mask.NONE, 0.0f, 640.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.08f);
        int ow = 640;
        int oh = 360;
        float[] a = CrtFilterPass.apply(src, SW, SH, ow, oh, flat);
        float[] b = CrtFilterPass.apply(src, SW, SH, ow, oh, curved);
        assertEquals(0.7f, a[0], 1e-6f, "flach: Ecke gefüllt");
        assertEquals(0.0f, b[0], 0.0f, "gewölbt: Ecke außerhalb des Glases schwarz");
        assertEquals(0.7f, b[((oh / 2) * ow + ow / 2) * 3], 1e-5f, "Mitte unverändert");
        int mirrored = 0;
        for (int y = 0; y < oh; y++) {
            for (int x = 0; x < ow / 2; x++) {
                boolean l = b[(y * ow + x) * 3] > 0.0f;
                boolean r = b[(y * ow + ow - 1 - x) * 3] > 0.0f;
                if (l != r) {
                    mirrored++;
                }
            }
        }
        assertEquals(0, mirrored, "Wölbung ist spiegelsymmetrisch");
        // Randposition der schwarzen Ecke relativ zur Bildgröße ist bei 2 Auflösungen gleich (±1 Pixel).
        double frac1 = firstLitColumn(b, ow, oh / 4) / (double) ow;
        float[] big = CrtFilterPass.apply(src, SW, SH, ow * 2, oh * 2, curved);
        double frac2 = firstLitColumn(big, ow * 2, oh / 2) / (double) (ow * 2);
        assertEquals(frac1, frac2, 1.5 / ow, "auflösungsunabhängige Glasform");
    }

    private static int firstLitColumn(float[] rgb, int w, int row) {
        for (int x = 0; x < w; x++) {
            if (rgb[(row * w + x) * 3] > 0.0f) {
                return x;
            }
        }
        return w;
    }

    @Test
    void settingsValidationAndDefaults() {
        assertThrows(IllegalArgumentException.class, () -> new Settings(Mask.NONE, 1.5f, 640.0f, 0, 0, 0, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new Settings(Mask.NONE, 0.5f, 0.0f, 0, 0, 0, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new Settings(null, 0.5f, 640.0f, 0, 0, 0, 0, 0));
        Settings d = Settings.defaults();
        assertEquals(Mask.APERTURE_GRILLE, d.mask());
        assertEquals(3.0, CrtFilterPass.triadPitch(1920, d), 1e-9);
        assertEquals(6.0, CrtFilterPass.scanlinePitch(1080, 180), 1e-9);
    }
}
