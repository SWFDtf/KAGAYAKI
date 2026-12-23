package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Luminanz-Histogramm, RGB-Parade und Pipette auf Framebuffer-Puffern {@code #1381} und {@code #1399}. */
class FramebufferProbeTest {

    private static byte[] solid(int pixels, int r, int g, int b) {
        byte[] rgba = new byte[pixels * 4];
        for (int i = 0; i < rgba.length; i += 4) {
            rgba[i] = (byte) r;
            rgba[i + 1] = (byte) g;
            rgba[i + 2] = (byte) b;
            rgba[i + 3] = (byte) 0xFF;
        }
        return rgba;
    }

    @Test
    void fullWhiteQuadHitsLumaOneAtTheRightEdge() {
        int pixels = 64 * 64;
        int[] histogram = FramebufferProbe.lumaHistogram(solid(pixels, 255, 255, 255));
        assertEquals(pixels, histogram[255], "Luminanz 1.0 am rechten Rand");
        assertEquals(0, histogram[254]);
        assertEquals(255, FramebufferProbe.luma(255, 255, 255));
        assertEquals(0, FramebufferProbe.luma(0, 0, 0));
    }

    @Test
    void rgbParadeCountsEachChannelSeparately() {
        int[][] parade = FramebufferProbe.rgbParade(solid(10, 16, 32, 48));
        assertEquals(10, parade[0][16]);
        assertEquals(10, parade[1][32]);
        assertEquals(10, parade[2][48]);
    }

    @Test
    void eyedropperMapsLogicalPositionThroughRetinaScale() {
        int width = 40;
        int height = 30;
        byte[] rgba = new byte[width * height * 4];
        int index = (6 * width + 10) * 4;
        rgba[index] = 0x12;
        rgba[index + 1] = 0x34;
        rgba[index + 2] = 0x56;
        int[] rgb = FramebufferProbe.sampleRgb(rgba, width, height, 5.25f, 3.0f, 2.0f);
        assertArrayEquals(new int[] {0x12, 0x34, 0x56}, rgb);
        assertEquals("#123456", FramebufferProbe.toHex(rgb));
        assertThrows(IllegalArgumentException.class,
                () -> FramebufferProbe.sampleRgb(rgba, width, height, 500.0f, 3.0f, 1.0f));
    }
}
