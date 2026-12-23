package de.swfdtf.platform;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Prüft die reine Java-Hochskalierung ({@code #5618}). Die Zeitgrenze von 20 ms auf einer NPU ist hier nicht belegt.
 */
class CpuBilinearUpscalerTest {

    @Test
    void constantImageStaysConstant() {
        int[] src = new int[4 * 3];
        java.util.Arrays.fill(src, 0xFF336699);
        int[] dst = CpuBilinearUpscaler.upscale(src, 4, 3, 9, 7);
        assertEquals(9 * 7, dst.length);
        for (int p : dst) {
            assertEquals(0xFF336699, p);
        }
    }

    @Test
    void cornersOfTwoByTwoSourceArePreserved() {
        int[] src = {0xFF000000, 0xFFFFFFFF, 0xFF0000FF, 0xFF00FF00};
        int[] dst = CpuBilinearUpscaler.upscale(src, 2, 2, 4, 4);
        assertEquals(src[0], dst[0]);
        assertEquals(src[3], dst[15]);
    }

    @Test
    void sizeMismatchIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> CpuBilinearUpscaler.upscale(new int[3], 2, 2, 4, 4));
        assertThrows(IllegalArgumentException.class, () -> CpuBilinearUpscaler.upscale(new int[4], 2, 2, 0, 4));
    }

    @Test
    void identitySizeReturnsSourcePixels() {
        int[] src = {1, 2, 3, 4, 5, 6};
        assertArrayEquals(src, CpuBilinearUpscaler.upscale(src, 3, 2, 3, 2));
    }
}
