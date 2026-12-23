package de.swfdtf.vfx;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests zu {@code #1477}. */
class LightningArcVfxTest {

    @Test
    void endpointsAreExactAndNoPointOverhangsTheArc() {
        float x0 = 10f;
        float y0 = 20f;
        float x1 = 210f;
        float y1 = 60f;
        float amp = 12f;
        float[] pts = LightningArcVfx.generate(x0, y0, x1, y1, amp, 7, 99L);
        int n = pts.length / 2;
        assertEquals(x0, pts[0], 0f);
        assertEquals(y0, pts[1], 0f);
        assertEquals(x1, pts[2 * (n - 1)], 0f);
        assertEquals(y1, pts[2 * (n - 1) + 1], 0f);
        double len = Math.hypot(x1 - x0, y1 - y0);
        double ux = (x1 - x0) / len;
        double uy = (y1 - y0) / len;
        for (int i = 0; i < n; i++) {
            double px = pts[2 * i] - x0;
            double py = pts[2 * i + 1] - y0;
            double perp = Math.abs(px * uy - py * ux);
            assertTrue(perp <= 2.0 * amp + 1e-3, "Punkt " + i + " ragt zu weit heraus: " + perp);
        }
    }

    @Test
    void hdrHaloHasCoreAboveOneAndDecaysOutward() {
        float[] pts = {10f, 10f, 50f, 10f};
        int w = 64;
        int h = 24;
        float[] out = new float[w * h];
        LightningArcVfx.rasterizeHdr(pts, 1f, 3f, 0.5f, w, h, out);
        float core = out[10 * w + 30];
        float halo = out[13 * w + 30];
        assertTrue(core > 1f, "Kern liegt über 1 (HDR): " + core);
        assertTrue(halo > 0f && halo < core, "Halo fällt nach außen ab: " + halo);
        assertTrue(out[0] < 1e-3f, "Ecke bleibt praktisch dunkel: " + out[0]);
    }
}
