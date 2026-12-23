package de.swfdtf.gpu;

import de.swfdtf.graphics.AtmosphereLuts;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #1652}: Atmosphären-LUTs auf echtem OpenGL (Zeit und Rayleigh/Mie-Färbung). */
class Ch04AtmosphereGpuTest {

    private static final int W = AtmosphereLuts.SKY_WIDTH;
    private static final int H = AtmosphereLuts.SKY_HEIGHT;

    private static float[] pixels(int texture, int width, int height) {
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        float[] out = new float[width * height * 4];
        GL11.glGetTexImage(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA, GL11.GL_FLOAT, out);
        return out;
    }

    /** Sky-View-Texel zu Azimut und Höhe in Grad. */
    private static float[] sky(float[] data, double azimuth, double elevation) {
        int x = (int) Math.round(azimuth / 180.0 * (W - 1));
        double s = Math.signum(elevation) * Math.sqrt(Math.abs(elevation) / 90.0);
        int y = (int) Math.round((0.5 + 0.5 * s) * (H - 1));
        return Arrays.copyOfRange(data, (y * W + x) * 4, (y * W + x) * 4 + 3);
    }

    private static double sum(float[] c) {
        return c[0] + c[1] + c[2];
    }

    @Test
    void sunAngleChangeUpdatesSkyLutsFastWithPhysicalColours() {
        try (GlTestContext gl = GlTestContext.create(64, 64); AtmosphereLuts luts = new AtmosphereLuts()) {
            float[] t = pixels(luts.transmittanceTexture(), 256, 64);
            assertZenithTransmittance(t);

            long[] nanos = new long[41];
            for (int i = -10; i < nanos.length; i++) {
                double angle = i % 2 == 0 ? 90.0 : -6.0;
                long n = gl.gpuTimeNanos(() -> luts.update(angle));
                if (i >= 0) {
                    nanos[i] = n;
                }
            }
            Arrays.sort(nanos);
            double medianMs = nanos[nanos.length / 2] / 1e6;
            // Minimum als Maß der Eigenkosten: die GPU wird parallel von anderen Prozessen benutzt
            double bestMs = nanos[0] / 1e6;
            System.out.println("Sky-LUT-Update ms Minimum/Median: " + bestMs + " / " + medianMs);

            luts.update(90.0);
            float[] noon = pixels(luts.skyViewTexture(), W, H);
            luts.update(0.0);
            float[] dawn = pixels(luts.skyViewTexture(), W, H);
            luts.update(-6.0);
            float[] dusk = pixels(luts.skyViewTexture(), W, H);
            float[] haze = pixels(luts.aerialPerspectiveTexture(), 512, 32);
            gl.assertNoGlError();

            float[] blue = sky(noon, 90, 45);
            assertTrue(blue[2] > 2 * blue[0] && blue[2] > blue[1], "Himmelsblau " + Arrays.toString(blue));
            float[] red = sky(dawn, 0, 1);
            assertTrue(red[0] > red[2], "Morgenröte " + Arrays.toString(red));
            assertTrue(sum(red) > 1.5 * sum(sky(dawn, 180, 1)), "Mie-Vorwärtsstreuung zur Sonne");
            float[] twilight = sky(dusk, 90, 60);
            assertTrue(sum(twilight) > 0 && sum(twilight) < 0.2 * sum(sky(noon, 90, 60)), "Dämmerung dunkel");
            assertTrue(twilight[2] > twilight[0], "blaue Stunde " + Arrays.toString(twilight));
            int near = 16 * 512 * 4 + 16 * 4;
            int far = near + 15 * 32 * 4;
            assertTrue(haze[far + 3] < haze[near + 3], "Ferndunst dämpft mit der Entfernung");
            assertTrue(bestMs < 0.3, "Update " + bestMs + " ms");
        }
    }

    private static void assertZenithTransmittance(float[] t) {
        double[] optical = new double[3];
        double[] beta = {0.005802, 0.013558, 0.033100};
        double[] ozone = {0.000650, 0.001881, 0.000085};
        for (double h = 0.005; h < 100; h += 0.01) {
            for (int c = 0; c < 3; c++) {
                optical[c] += 0.01 * (beta[c] * Math.exp(-h / 8) + 0.004436 * Math.exp(-h / 1.2)
                        + ozone[c] * Math.max(0, 1 - Math.abs(h - 25) / 15));
            }
        }
        for (int c = 0; c < 3; c++) {
            assertEquals(Math.exp(-optical[c]), t[c], 0.01, "Zenit-Transmittanz Kanal " + c);
        }
    }
}
