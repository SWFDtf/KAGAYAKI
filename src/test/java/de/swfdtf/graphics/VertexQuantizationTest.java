package de.swfdtf.graphics;

import de.swfdtf.math.OctahedralNormals;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link VertexQuantization} (#1761). */
class VertexQuantizationTest {

    /** Auf einem 10-m-Mesh weicht die rekonstruierte Position um weniger als 0,2 mm ab. */
    @Test
    void reconstructedPositionOnTenMetreMeshWithinTwoTenthsMillimetre() {
        double[] min = {-5.0, -5.0, -5.0};
        double[] max = {5.0, 5.0, 5.0};
        Random rnd = new Random(42);
        float[] xyz = new float[30_000];
        for (int i = 0; i < xyz.length; i++) {
            xyz[i] = (float) (rnd.nextDouble() * 10.0 - 5.0);
        }
        double[] back = VertexQuantization.dequantizePositions(
                VertexQuantization.quantizePositions(xyz, min, max), min, max);
        double worst = 0.0;
        for (int i = 0; i < xyz.length; i++) {
            worst = Math.max(worst, Math.abs(back[i] - xyz[i]));
        }
        assertTrue(worst < 2e-4, "maximaler Fehler: " + worst + " m");
    }

    /** Der quantisierte Vertex ist halb so groß wie der Float-Vertex. */
    @Test
    void quantizedVertexHalvesStride() {
        assertEquals(VertexQuantization.FLOAT_STRIDE_BYTES / 2, VertexQuantization.QUANTIZED_STRIDE_BYTES);
    }

    /** Oktaeder-Normalen bleiben unter 1e-3 rad Fehler über zufällige Richtungen. */
    @Test
    void octahedralNormalStaysWithinOneMilliradian() {
        Random rnd = new Random(7);
        double[] out = new double[3];
        double worst = 0.0;
        for (int i = 0; i < 5000; i++) {
            double x = rnd.nextGaussian();
            double y = rnd.nextGaussian();
            double z = rnd.nextGaussian();
            double len = Math.sqrt(x * x + y * y + z * z);
            OctahedralNormals.decode(OctahedralNormals.encode(x, y, z), out, 0);
            double dot = (x * out[0] + y * out[1] + z * out[2]) / len;
            worst = Math.max(worst, Math.acos(Math.min(1.0, dot)));
        }
        assertTrue(worst < 1e-3, "maximaler Winkelfehler: " + worst + " rad");
    }

    /** Tiling-UVs im Bereich 0..4 bleiben bei Quantisierung gegen die eigene Box genau genug. */
    @Test
    void tilingUvsSurviveQuantizationAgainstTheirOwnBounds() {
        for (int i = 0; i <= 400; i++) {
            double u = i / 100.0;
            double back = VertexQuantization.dequantize(VertexQuantization.quantize(u, 0.0, 4.0), 0.0, 4.0);
            assertTrue(Math.abs(back - u) < 1e-4, "u=" + u + " → " + back);
        }
    }

    /** Werte außerhalb der Box werden auf den Rand geklemmt und eine Box ohne Ausdehnung liefert 0. */
    @Test
    void outOfRangeValuesClampToEdgeAndDegenerateBoxYieldsZero() {
        assertEquals(VertexQuantization.SNORM16_MAX, VertexQuantization.quantize(100.0, 0.0, 1.0));
        assertEquals(-VertexQuantization.SNORM16_MAX, VertexQuantization.quantize(-100.0, 0.0, 1.0));
        assertEquals(0, VertexQuantization.quantize(3.0, 2.0, 2.0));
    }
}
