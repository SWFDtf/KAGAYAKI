package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Ziele {@code #1543}, {@code #1544}, {@code #1551} und {@code #1554}. */
class Ch03DepthOutputAndDiffTest {

    @Test
    void foregroundStrandOccludesTheFaceInPerspectiveWhenTilting() {
        int w = 64;
        float[] color = new float[w * 3];
        float[] height = new float[w];
        for (int x = 0; x < w; x++) {
            boolean hair = x >= 30 && x < 34;
            height[x] = hair ? 0.9f : 0.2f;
            color[3 * x] = hair ? 1 : 0;
            color[3 * x + 1] = hair ? 0 : x / 64f;
        }
        for (float shift : new float[]{-10, -4, 4, 10}) {
            float[] out = DeepParallaxCard.render(color, height, w, 1, shift, 0);
            for (int x = 0; x < w; x++) {
                double a = x + 0.5 + shift * 0.1;
                double b = x + 0.5 + shift * 0.8;
                double lo = Math.min(a, b);
                double hi = Math.max(a, b);
                if (Math.abs(hi - 30) < 0.6 || Math.abs(lo - 34) < 0.6 || Math.abs(b - Math.rint(b)) < 0.05) {
                    continue;
                }
                boolean occluded = hi > 30 && lo < 34;
                assertEquals(occluded ? 1f : 0f, out[3 * x], 0f, "Verdeckung x=" + x + " shift=" + shift);
                if (!occluded) {
                    int face = Math.max(0, Math.min(w - 1, (int) Math.floor(b)));
                    assertEquals(face / 64f, out[3 * x + 1], 0f, "Gesichtspunkt x=" + x);
                }
            }
        }
        // Gesichtsspalte 36: nach der einen Seite verdeckt, nach der anderen frei.
        assertEquals(1f, DeepParallaxCard.render(color, height, w, 1, 10, 0)[3 * 28], 0f);
        assertEquals(36 / 64f, DeepParallaxCard.render(color, height, w, 1, -10, 0)[3 * 44 + 1], 0f);
        assertArrayEquals(new float[]{10, -5}, DeepParallaxCard.shiftFor(3f, -0.5f, 10f));
    }

    @Test
    void temporalAntiAliasingMergesDitheredShadowsIntoSmoothGradients() {
        int w = 64;
        int h = 32;
        float[] velocity = new float[w * h * 2];
        float[] history = null;
        float[] single = null;
        for (int frame = 0; frame < 96; frame++) {
            float[] current = new float[w * h * 3];
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    float v = StochasticAlphaPass.covers(x / 63f, x, y, frame) ? 1 : 0;
                    for (int c = 0; c < 3; c++) {
                        current[(y * w + x) * 3 + c] = v;
                    }
                }
            }
            single = current;
            history = history == null ? current : TemporalAntiAliasing.resolve(current, history, velocity, w, h,
                    TemporalAntiAliasing.Params.defaults());
        }
        double raw = rms(single, w, h);
        double resolved = rms(history, w, h);
        double worstColumn = 0;
        double worstMiddle = 0;
        for (int x = 0; x < w; x++) {
            double mean = 0;
            for (int y = 0; y < h; y++) {
                mean += history[(y * w + x) * 3] / h;
            }
            worstColumn = Math.max(worstColumn, Math.abs(mean - x / 63f));
            if (x >= 8 && x < 56) {
                worstMiddle = Math.max(worstMiddle, Math.abs(mean - x / 63f));
            }
        }
        System.out.printf("[#1543] RMS roh %.3f, mit TAA %.3f, größter Spaltenfehler %.3f%n", raw, resolved,
                worstColumn);
        assertTrue(raw > 0.35);
        assertTrue(resolved < 0.15, "Restrauschen " + resolved);
        assertTrue(worstMiddle < 0.05, "Verlauf Mitte " + worstMiddle);
        assertTrue(worstColumn < 0.11, "Verlauf Ränder " + worstColumn);
    }

    private static double rms(float[] image, int w, int h) {
        double sum = 0;
        for (int i = 0; i < w * h; i++) {
            double d = image[3 * i] - (i % w) / 63f;
            sum += d * d;
        }
        return Math.sqrt(sum / (w * h));
    }

    @Test
    void identicalImagesScoreExactlyOneAndOneChangedPixelFailsWithCoordinates() {
        int w = 37;
        int h = 21;
        float[] a = new float[w * h * 3];
        for (int i = 0; i < a.length; i++) {
            a[i] = (i * 31 % 251) / 255f;
        }
        GpuImageDiff.Result same = GpuImageDiff.compare(a, a.clone(), w, h);
        assertTrue(same.ssim() == 1.0, "SSIM " + same.ssim());
        assertEquals(Double.POSITIVE_INFINITY, same.psnr());
        assertEquals(0, same.exitCode());

        float[] b = a.clone();
        b[(7 * w + 13) * 3 + 1] += 1f / 255f;
        GpuImageDiff.Result changed = GpuImageDiff.compare(a, b, w, h);
        assertEquals(1, changed.exitCode());
        assertEquals(1, changed.changedPixels());
        assertArrayEquals(new int[]{13, 7}, changed.coordinates().get(0));
        assertTrue(changed.ssim() < 1.0 && changed.psnr() > 40);
        assertTrue(changed.report().contains("(13,7)"), changed.report());
    }

    @Test
    void outputFallsBackToSrgbWhenTheWindowMovesToAStandardMonitor() {
        Hdr10OutputPass.Display hdr = new Hdr10OutputPass.Display(0, 0, 3840, 2160, 10);
        Hdr10OutputPass.Display sdr = new Hdr10OutputPass.Display(3840, 0, 1920, 1080, 8);
        List<Hdr10OutputPass.Display> displays = List.of(hdr, sdr);
        Hdr10OutputPass pass = new Hdr10OutputPass();
        assertEquals(Hdr10OutputPass.Mode.HDR10_PQ,
                pass.onDisplayChanged(Hdr10OutputPass.displayFor(displays, 100, 100, 1280, 720)));
        assertEquals(Hdr10OutputPass.Mode.SDR_SRGB8,
                pass.onDisplayChanged(Hdr10OutputPass.displayFor(displays, 3700, 100, 1280, 720)));
        pass.onDisplayChanged(hdr);
        pass.setSdrFallback(true);
        assertEquals(Hdr10OutputPass.Mode.SDR_SRGB8, pass.mode());
        assertNull(Hdr10OutputPass.displayFor(displays, -5000, 0, 10, 10));
        assertEquals(1.0, Hdr10OutputPass.pqEncode(10000), 1e-9);
        assertEquals(0.5081, Hdr10OutputPass.pqEncode(100), 1e-4);
        assertEquals(0.5807, Hdr10OutputPass.pqEncode(203), 1e-4);
        double[] white = Hdr10OutputPass.encode(Hdr10OutputPass.Mode.HDR10_PQ, new float[]{1, 1, 1});
        assertEquals(white[0], white[2], 1e-4);
        assertEquals(1.0, Hdr10OutputPass.encode(Hdr10OutputPass.Mode.SDR_SRGB8, new float[]{1, 1, 1})[1], 1e-9);
    }
}
