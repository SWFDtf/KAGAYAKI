package de.swfdtf.vfx;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests zu {@code #1481}. */
class OpticalFlowFlipbookTest {

    private static final int W = 32;
    private static final int H = 16;

    private static float[] blob(float cx) {
        float[] img = new float[W * H];
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                float dx = x - cx;
                float dy = y - 8f;
                img[y * W + x] = (float) Math.exp(-(dx * dx + dy * dy) / (2 * 1.2f * 1.2f));
            }
        }
        return img;
    }

    /** Position des Helligkeitsmaximums in Zeile 8 mit quadratischer Interpolation. */
    private static double peakX(float[] img) {
        int best = 0;
        for (int x = 1; x < W - 1; x++) {
            if (img[8 * W + x] > img[8 * W + best]) {
                best = x;
            }
        }
        double l = img[8 * W + best - 1];
        double c = img[8 * W + best];
        double r = img[8 * W + best + 1];
        double denom = l - 2 * c + r;
        return best + (denom == 0 ? 0 : 0.5 * (l - r) / denom);
    }

    @Test
    void interpolatedFrameMovesTheBlobAlongTheTrackWithoutGhosts() {
        float[] a = blob(10f);
        float[] b = blob(14f);
        OpticalFlowFlipbook flow = new OpticalFlowFlipbook(W, H, 8, 6);
        flow.estimate(a, b);
        assertEquals(4f, flow.flowX(10, 8), 0f, "Block mit dem Blob hat Verschiebung 4");

        float[] mid = new float[W * H];
        flow.interpolate(a, b, 0.5f, mid);
        assertEquals(12.0, peakX(mid), 0.5, "Zwischenbild bei t=0.5 liegt in der Mitte");

        float[] crossfade = new float[W * H];
        for (int i = 0; i < crossfade.length; i++) {
            crossfade[i] = 0.5f * (a[i] + b[i]);
        }
        assertTrue(mid[8 * W + 12] > crossfade[8 * W + 12], "Kein Geisterdoppelbild: Mitte heller als Überblendung");
    }

    @Test
    void slowMotionPositionFollowsTimeFactor() {
        float[] a = blob(10f);
        float[] b = blob(14f);
        OpticalFlowFlipbook flow = new OpticalFlowFlipbook(W, H, 8, 6);
        flow.estimate(a, b);
        float[] frame = new float[W * H];
        flow.interpolate(a, b, 0.2f, frame);
        assertEquals(10.8, peakX(frame), 0.5, "0.2x Zeitlupe: Zwischenbild bei t=0.2");
    }
}
