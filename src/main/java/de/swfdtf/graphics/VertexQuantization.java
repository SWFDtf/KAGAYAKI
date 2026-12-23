package de.swfdtf.graphics;

/**
 * 16-Bit-SNORM-Quantisierung von Vertex-Attributen relativ zur Bounding-Box ({@code #1761}).
 *
 * <p>Ein Wert wird auf {@code [center - half, center + half]} abgebildet und als {@code short} im Bereich
 * {@code -32767..32767} gespeichert. Die Normale nutzt die Oktaeder-Kodierung aus {@link
 * de.swfdtf.math.OctahedralNormals}. Das ergibt pro Vertex 16 Byte (Position 4 × int16 mit Padding, Normale als
 * int, UV 2 × int16) gegenüber 32 Byte bei Float (Position, Normale und UV je 3 bzw. 2 Floats). Der Wert wird im
 * Shader über {@code x / 32767} rekonstruiert. Die Java-Funktionen sind die Referenz dafür.
 */
public final class VertexQuantization {

    /** Größter Betrag eines SNORM-16-Werts. */
    public static final int SNORM16_MAX = 32767;

    /** Byte pro Vertex bei Float-Attributen (Position 3, Normale 3, UV 2). */
    public static final int FLOAT_STRIDE_BYTES = 32;

    /** Byte pro Vertex bei quantisierten Attributen (Position 4 × int16, Normale int, UV 2 × int16). */
    public static final int QUANTIZED_STRIDE_BYTES = 16;

    private VertexQuantization() {
    }

    /**
     * Quantisiert einen Wert auf eine Achse einer Bounding-Box.
     *
     * @param value Wert, wird auf {@code [min, max]} geklemmt
     * @param min   kleinste Koordinate der Achse
     * @param max   größte Koordinate der Achse
     * @return SNORM-16-Wert
     */
    public static short quantize(double value, double min, double max) {
        double center = 0.5 * (min + max);
        double half = 0.5 * (max - min);
        if (half == 0.0) {
            return 0;
        }
        double n = Math.max(-1.0, Math.min(1.0, (value - center) / half));
        return (short) Math.round(n * SNORM16_MAX);
    }

    /**
     * Rekonstruiert einen Wert aus einem SNORM-16-Wert.
     *
     * @param q   quantisierter Wert
     * @param min kleinste Koordinate der Achse
     * @param max größte Koordinate der Achse
     * @return rekonstruierter Wert
     */
    public static double dequantize(short q, double min, double max) {
        double center = 0.5 * (min + max);
        double half = 0.5 * (max - min);
        return center + q / (double) SNORM16_MAX * half;
    }

    /**
     * Quantisiert eine Position mit gegebener Bounding-Box.
     *
     * @param xyz Positionen als flaches Array {@code x0, y0, z0, x1, ...}
     * @param min Bounding-Box-Minimum {@code {x, y, z}}
     * @param max Bounding-Box-Maximum {@code {x, y, z}}
     * @return je Vertex vier Werte {@code x, y, z, 0} (Padding)
     */
    public static short[] quantizePositions(float[] xyz, double[] min, double[] max) {
        int count = xyz.length / 3;
        short[] out = new short[count * 4];
        for (int v = 0; v < count; v++) {
            for (int axis = 0; axis < 3; axis++) {
                out[v * 4 + axis] = quantize(xyz[v * 3 + axis], min[axis], max[axis]);
            }
        }
        return out;
    }

    /**
     * Rekonstruiert Positionen aus quantisierten Werten (4 je Vertex).
     *
     * @param packed quantisierte Positionen aus {@link #quantizePositions}
     * @param min    Bounding-Box-Minimum {@code {x, y, z}}
     * @param max    Bounding-Box-Maximum {@code {x, y, z}}
     * @return Positionen als flaches Array {@code x0, y0, z0, ...}
     */
    public static double[] dequantizePositions(short[] packed, double[] min, double[] max) {
        int count = packed.length / 4;
        double[] out = new double[count * 3];
        for (int v = 0; v < count; v++) {
            for (int axis = 0; axis < 3; axis++) {
                out[v * 3 + axis] = dequantize(packed[v * 4 + axis], min[axis], max[axis]);
            }
        }
        return out;
    }
}
