package de.swfdtf.graphics;

import de.swfdtf.graphics.CubeLut3DPass.Lut;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1449}: Eine Identity-33×33×33-{@code .cube}-Datei liefert im Round-Trip 0 Bit Abweichung auf
 * RGB8- und HDR-Puffern; außerdem Parser, Tetrahedral-Interpolation und Domain-Verhalten.
 */
class CubeLut3DPassTest {

    /** Identity-Datei wie ein Grading-Werkzeug sie schreibt: Text, 6 Nachkommastellen, rot am schnellsten. */
    private static Lut identity33FromText() {
        return CubeLut3DPass.parse(CubeLut3DPass.toCube(CubeLut3DPass.identity(33)));
    }

    @Test
    void identity33CubeFileRoundTripsRgb8WithZeroBitDeviation() {
        Lut lut = identity33FromText();
        assertEquals(33, lut.size());
        int n = 256 * 256;
        byte[] rgba = new byte[n * 4];
        for (int i = 0; i < n; i++) {
            // Jeder der 256 Werte tritt in jedem Kanal auf; die Kanäle sind gegeneinander verschoben.
            rgba[i * 4] = (byte) (i & 0xFF);
            rgba[i * 4 + 1] = (byte) ((i * 7 + (i >> 8)) & 0xFF);
            rgba[i * 4 + 2] = (byte) ((i * 13 + 5 * (i >> 8)) & 0xFF);
            rgba[i * 4 + 3] = (byte) ((i * 31) & 0xFF);
        }
        for (int r = 0; r < 256; r += 5) {
            for (int g = 0; g < 256; g += 5) {
                int p = (r * 256 + g) & (n - 1);
                rgba[p * 4] = (byte) r;
                rgba[p * 4 + 1] = (byte) g;
            }
        }
        assertArrayEquals(rgba, CubeLut3DPass.applyRgb8(lut, rgba), "RGB8: 0 Bit Abweichung");
    }

    @Test
    void identity33CubeFileRoundTripsHdrWithZeroBitDeviation() {
        Lut lut = identity33FromText();
        // Alle 65536 Halbfloat-Muster (endlich) auf R, verschobene Muster auf G und B: Werte weit über der
        // Domain (bis 65504), negative Werte, Subnormale und -0,0.
        int n = 65536;
        float[] rgba = new float[n * 4];
        for (int i = 0; i < n; i++) {
            rgba[i * 4] = finiteHalf(i);
            rgba[i * 4 + 1] = finiteHalf((i * 7 + 3) & 0xFFFF);
            rgba[i * 4 + 2] = finiteHalf((i * 13 + 11) & 0xFFFF);
            rgba[i * 4 + 3] = 0.5f;
        }
        float[] out = CubeLut3DPass.applyHdr(lut, rgba);
        int deviations = 0;
        for (int i = 0; i < rgba.length; i++) {
            if (Float.floatToRawIntBits(rgba[i]) != Float.floatToRawIntBits(out[i])) {
                deviations++;
            }
        }
        assertEquals(0, deviations, "HDR: 0 Bit Abweichung");
        // dichte Float32-Stichprobe in [0, 1]
        Random random = new Random(1449L);
        float[] dense = new float[40000 * 4];
        for (int i = 0; i < dense.length; i++) {
            dense[i] = random.nextFloat();
        }
        float[] denseOut = CubeLut3DPass.applyHdr(lut, dense);
        for (int i = 0; i < dense.length; i++) {
            assertEquals(Float.floatToRawIntBits(dense[i]), Float.floatToRawIntBits(denseOut[i]), "Float32 Index " + i);
        }
    }

    private static float finiteHalf(int bits) {
        float f = Float.float16ToFloat((short) bits);
        return Float.isFinite(f) ? f : 0.0f;
    }

    @Test
    void linearColorMatrixIsReproducedExactlyByTetrahedralInterpolation() {
        int n = 17;
        float[][] m = {{0.9f, 0.1f, 0.0f}, {0.05f, 0.8f, 0.15f}, {0.0f, 0.2f, 0.7f}};
        float[] bias = {0.02f, -0.01f, 0.03f};
        StringBuilder sb = new StringBuilder("TITLE \"matrix\"\nLUT_3D_SIZE " + n + "\n");
        for (int b = 0; b < n; b++) {
            for (int g = 0; g < n; g++) {
                for (int r = 0; r < n; r++) {
                    float[] in = {(float) r / (n - 1), (float) g / (n - 1), (float) b / (n - 1)};
                    sb.append(String.format(java.util.Locale.ROOT, "%.8f %.8f %.8f%n", mul(m[0], in) + bias[0],
                            mul(m[1], in) + bias[1], mul(m[2], in) + bias[2]));
                }
            }
        }
        Lut lut = CubeLut3DPass.parse(sb.toString());
        assertEquals("matrix", lut.title());
        Random random = new Random(7L);
        float[] out = new float[3];
        for (int i = 0; i < 5000; i++) {
            float[] in = {random.nextFloat(), random.nextFloat(), random.nextFloat()};
            lut.apply(in[0], in[1], in[2], out);
            for (int c = 0; c < 3; c++) {
                assertEquals(mul(m[c], in) + bias[c], out[c], 2e-6f, "Kanal " + c);
            }
        }
    }

    private static float mul(float[] row, float[] in) {
        return row[0] * in[0] + row[1] * in[1] + row[2] * in[2];
    }

    @Test
    void latticePointsReturnTheFileValuesAndOutOfDomainContinuesWithSlopeOne() {
        int n = 5;
        StringBuilder sb = new StringBuilder("LUT_3D_SIZE 5\n");
        for (int b = 0; b < n; b++) {
            for (int g = 0; g < n; g++) {
                for (int r = 0; r < n; r++) {
                    // Invertierung der Rot- und Blau-Achse, Grün auf 0,5
                    sb.append(String.format(java.util.Locale.ROOT, "%.6f 0.500000 %.6f%n", 1.0 - r / 4.0,
                            1.0 - b / 4.0));
                }
            }
        }
        Lut lut = CubeLut3DPass.parse(sb.toString());
        float[] out = new float[3];
        for (int b = 0; b < n; b++) {
            for (int r = 0; r < n; r++) {
                lut.apply(r / 4.0f, 0.25f, b / 4.0f, out);
                assertEquals(lut.value(r, 1, b, 0), out[0], 1e-6f);
                assertEquals(0.5f, out[1], 1e-6f);
                assertEquals(lut.value(r, 1, b, 2), out[2], 1e-6f);
            }
        }
        lut.apply(2.0f, 0.25f, -1.0f, out);
        // v + (LUT(clamp(v)) - clamp(v)): rot 2 -> 2 + (0 - 1) = 1, blau -1 -> -1 + (1 - 0) = 0
        assertEquals(1.0f, out[0], 1e-6f);
        assertEquals(0.0f, out[2], 1e-6f);
    }

    @Test
    void customDomainIsRespected() {
        String text = """
                TITLE "domain"
                DOMAIN_MIN -1.0 -1.0 -1.0
                DOMAIN_MAX 3.0 3.0 3.0
                LUT_3D_SIZE 2
                -1 -1 -1
                3 -1 -1
                -1 3 -1
                3 3 -1
                -1 -1 3
                3 -1 3
                -1 3 3
                3 3 3
                """;
        Lut lut = CubeLut3DPass.parse(text);
        assertEquals(-1.0f, lut.domainMin(0));
        assertEquals(3.0f, lut.domainMax(2));
        float[] out = new float[3];
        lut.apply(0.25f, 1.5f, 2.75f, out);
        assertEquals(0.25f, out[0], 1e-6f);
        assertEquals(1.5f, out[1], 1e-6f);
        assertEquals(2.75f, out[2], 1e-6f);
    }

    @Test
    void invalidFilesAreRejectedWithLineNumbers() {
        assertThrows(IllegalArgumentException.class, () -> CubeLut3DPass.parse("LUT_1D_SIZE 16\n"));
        assertThrows(IllegalArgumentException.class, () -> CubeLut3DPass.parse("0 0 0\n"));
        assertThrows(IllegalArgumentException.class, () -> CubeLut3DPass.parse("TITLE \"x\"\n"));
        assertThrows(IllegalArgumentException.class, () -> CubeLut3DPass.parse("LUT_3D_SIZE 1\n"));
        assertThrows(IllegalArgumentException.class, () -> CubeLut3DPass.parse("LUT_3D_SIZE 2\n0 0 0\n"));
        assertThrows(IllegalArgumentException.class,
                () -> CubeLut3DPass.parse("DOMAIN_MIN 1 1 1\nDOMAIN_MAX 0 0 0\nLUT_3D_SIZE 2\n"));
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> CubeLut3DPass.parse("LUT_3D_SIZE 2\n0 0 x\n"));
        assertTrue(e.getMessage().contains("Zeile 2"), e.getMessage());
    }

    @Test
    void identityFactoryMatchesParsedIdentityAndHasExactResidualZero() {
        Lut built = CubeLut3DPass.identity(33);
        for (float v : built.residual()) {
            assertEquals(0.0f, v, 0.0f);
        }
        for (float v : identity33FromText().residual()) {
            assertEquals(0.0f, v, 0.0f);
        }
    }
}
