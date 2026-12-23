package de.swfdtf.vfx;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests zu {@code #1472}. */
class RefractionDistortionPassTest {

    private static final int W = 16;
    private static final int H = 12;

    private static float[] gradientBackground() {
        float[] bg = new float[W * H * 4];
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                int p = (y * W + x) * 4;
                bg[p] = x / (float) W;
                bg[p + 1] = y / (float) H;
                bg[p + 2] = 0.25f;
                bg[p + 3] = 1f;
            }
        }
        return bg;
    }

    @Test
    void iorOneIsBitIdenticalToBackground() {
        float[] bg = gradientBackground();
        float[] normals = new float[W * H * 2];
        for (int i = 0; i < normals.length; i++) {
            normals[i] = (float) Math.sin(i * 0.37) * 0.8f;
        }
        float[] out = new float[bg.length];
        RefractionDistortionPass.apply(bg, normals, W, H, 1f, 6f, out);
        assertArrayEquals(bg, out);
    }

    @Test
    void flatNormalsLeaveImageUnchangedForAnyIor() {
        float[] bg = gradientBackground();
        float[] normals = new float[W * H * 2];
        float[] out = new float[bg.length];
        RefractionDistortionPass.apply(bg, normals, W, H, 1.33f, 6f, out);
        assertArrayEquals(bg, out);
    }

    @Test
    void tiltedNormalsDistortTheBackground() {
        float[] bg = gradientBackground();
        float[] normals = new float[W * H * 2];
        for (int i = 0; i < normals.length; i += 2) {
            normals[i] = 0.5f;
        }
        float[] out = new float[bg.length];
        RefractionDistortionPass.apply(bg, normals, W, H, 1.5f, 3f, out);
        boolean changed = false;
        for (int i = 0; i < bg.length; i++) {
            changed |= Math.abs(bg[i] - out[i]) > 1e-4f;
        }
        assertTrue(changed, "Brechung mit geneigter Normale muss das Bild verändern");
    }
}
