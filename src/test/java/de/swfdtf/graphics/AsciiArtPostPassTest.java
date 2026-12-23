package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AsciiArtPostPassTest {

    private static final int W = 32;
    private static final int H = 32;

    private static int gray(double lum) {
        int v = (int) Math.round(lum * 255);
        return 0xFF000000 | (v << 16) | (v << 8) | v;
    }

    private static void assertAllCells(char[][] grid, char expected) {
        for (char[] row : grid) {
            for (char c : row) {
                assertEquals(expected, c);
            }
        }
    }

    @Test
    void verticalEdgesPickBarAndHorizontalEdgesPickDash() {
        AsciiArtPostPass pass = new AsciiArtPostPass(8, 8, 0.02);
        int[] vertical = new int[W * H];
        int[] horizontal = new int[W * H];
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                vertical[y * W + x] = gray((double) x / W);
                horizontal[y * W + x] = gray((double) y / H);
            }
        }
        assertAllCells(pass.render(vertical, W, H), '|');
        assertAllCells(pass.render(horizontal, W, H), '-');
    }

    @Test
    void diagonalEdgePicksSlash() {
        AsciiArtPostPass pass = new AsciiArtPostPass(8, 8, 0.02);
        int[] diagonal = new int[W * H];
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                diagonal[y * W + x] = gray((double) (x + y) / (W + H));
            }
        }
        assertAllCells(pass.render(diagonal, W, H), '/');
    }

    @Test
    void flatAreasUseDensityRampFromDarkToLight() {
        AsciiArtPostPass pass = new AsciiArtPostPass(8, 8, 0.02);
        int[] white = new int[W * H];
        int[] black = new int[W * H];
        java.util.Arrays.fill(white, gray(1.0));
        java.util.Arrays.fill(black, gray(0.0));
        assertAllCells(pass.render(white, W, H), '@');
        assertAllCells(pass.render(black, W, H), ' ');
        assertTrue(AsciiArtPostPass.RAMP.indexOf(AsciiArtPostPass.densityGlyph(0.5)) > 0);
    }
}
