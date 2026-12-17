package de.swfdtf.xr;

import de.swfdtf.gpu.GlTestContext;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import java.nio.ByteBuffer;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Misst das sichtbare Sichtfeld mit Vignette per Readback ({@code #6031}). */
class XrComfortPassGpuTest {

    private static final int SIZE = 400;
    private static final XrFov FOV = new XrFov(-0.9f, 0.9f, 0.9f, -0.9f);

    /** Horizontales Sichtfeld in Grad aus den hellen Pixeln der mittleren Zeile. */
    private static double visibleFovDegrees(XrComfortPass pass, float aperture, float[] horizon, int row) {
        GL11.glViewport(0, 0, SIZE, SIZE);
        GL11.glClearColor(1, 1, 1, 1);
        GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
        pass.render(FOV, aperture, horizon);
        ByteBuffer pixels = BufferUtils.createByteBuffer(SIZE * 4);
        GL11.glReadPixels(0, row, SIZE, 1, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixels);
        int first = -1;
        int last = -1;
        for (int x = 0; x < SIZE; x++) {
            if ((pixels.get(x * 4) & 0xFF) > 127) {
                first = first < 0 ? x : first;
                last = x;
            }
        }
        double tan = Math.tan(0.9);
        double left = -tan + 2 * tan * first / SIZE;
        double right = -tan + 2 * tan * (last + 1) / SIZE;
        return Math.toDegrees(Math.atan(right) - Math.atan(left));
    }

    @Test
    @Timeout(value = 60, unit = TimeUnit.SECONDS)
    void vignetteNarrowsFieldOfViewDuringCameraMotion() {
        try (GlTestContext gl = GlTestContext.create(SIZE, SIZE); XrComfortPass pass = new XrComfortPass()) {
            XrComfort comfort = new XrComfort(new XrComfortSettings(true, 30, false, 30, false, false));
            float resting = comfort.update(XrPose.IDENTITY, new Vector3f(), 0, 0.011f).apertureDegrees();
            float moving = comfort.update(XrPose.at(0, 0, -0.05f), new Vector3f(), 0, 0.011f)
                    .apertureDegrees();
            double still = visibleFovDegrees(pass, resting, null, SIZE / 2);
            double narrowed = visibleFovDegrees(pass, moving, null, SIZE / 2);
            System.out.printf("XR Vignette: Sichtfeld Ruhe %.1f Grad, Bewegung %.1f Grad%n", still, narrowed);
            assertEquals(Math.toDegrees(1.8), still, 0.5);
            assertTrue(narrowed < still - 30, "Sichtfeld " + narrowed);
            assertTrue(narrowed > 52 && narrowed <= 60.5, "Sichtfeld " + narrowed);
            // Horizontlinie: bläulicher Pixel in Bildmitte, ohne Linie weiß.
            ByteBuffer pixel = BufferUtils.createByteBuffer(4);
            boolean bluish = false;
            visibleFovDegrees(pass, XrComfort.OPEN_DEGREES, XrComfort.horizonLine(XrPose.IDENTITY), SIZE / 2);
            for (int y = SIZE / 2 - 2; y <= SIZE / 2 + 2; y++) {
                GL11.glReadPixels(SIZE / 2, y, 1, 1, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixel);
                bluish |= (pixel.get(2) & 0xFF) - (pixel.get(0) & 0xFF) > 40;
            }
            assertTrue(bluish, "Horizontlinie fehlt");
            gl.assertNoGlError();
        }
    }
}
