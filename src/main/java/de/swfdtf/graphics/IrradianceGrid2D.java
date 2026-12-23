package de.swfdtf.graphics;

import java.nio.ByteBuffer;
import java.util.function.DoubleFunction;

/**
 * 2D-Lichtsonden-Gitter mit vier Ring-Harmonischen je Farbkanal ({@code #1526}). Basis: Konstante, {@code cos θ},
 * {@code sin θ} (Richtung in der Bildebene) und der Frontalanteil {@code z} (passend zu Normal-Maps). Bake-Format:
 * Kopf ({@code KIG2}, Breite, Höhe, Ursprung, Abstand), danach 12 Half-Floats je Sonde.
 */
public final class IrradianceGrid2D {

    private static final int MAGIC = 0x4B494732;
    private static final int PER_PROBE = 12;
    private static final int HEADER = 24;

    private final int width;
    private final int height;
    private final float originX;
    private final float originY;
    private final float spacing;
    private final float[] coefficients;

    /**
     * Erzeugt ein leeres Gitter.
     *
     * @param width   Sonden in x
     * @param height  Sonden in y
     * @param originX Weltposition der ersten Sonde x
     * @param originY Weltposition der ersten Sonde y
     * @param spacing Sondenabstand
     */
    public IrradianceGrid2D(int width, int height, float originX, float originY, float spacing) {
        if (width < 1 || height < 1 || !(spacing > 0)) {
            throw new IllegalArgumentException("Gitter mindestens 1x1 und spacing > 0");
        }
        this.width = width;
        this.height = height;
        this.originX = originX;
        this.originY = originY;
        this.spacing = spacing;
        this.coefficients = new float[width * height * PER_PROBE];
    }

    /**
     * Backt eine Sonde aus der Einstrahlung entlang des Rings.
     *
     * @param ix       Sondenspalte
     * @param iy       Sondenzeile
     * @param radiance Richtungswinkel (Radiant) → RGB
     * @param front    RGB-Frontallicht aus Blickrichtung
     * @param samples  Anzahl Richtungen ({@code >= 3})
     */
    public void bake(int ix, int iy, DoubleFunction<float[]> radiance, float[] front, int samples) {
        double[] c = new double[9];
        for (int s = 0; s < samples; s++) {
            double theta = 2 * Math.PI * s / samples;
            float[] rgb = radiance.apply(theta);
            for (int ch = 0; ch < 3; ch++) {
                c[ch] += rgb[ch] / samples;
                c[3 + ch] += 2 * rgb[ch] * Math.cos(theta) / samples;
                c[6 + ch] += 2 * rgb[ch] * Math.sin(theta) / samples;
            }
        }
        int base = index(ix, iy);
        for (int i = 0; i < 9; i++) {
            coefficients[base + i] = (float) c[i];
        }
        for (int ch = 0; ch < 3; ch++) {
            coefficients[base + 9 + ch] = front[ch] - (float) c[ch];
        }
    }

    /**
     * Bilinear interpolierte Beleuchtung an einer Weltposition.
     *
     * @param x  Welt-x (am Rand geklemmt)
     * @param y  Welt-y
     * @param nx Normale x
     * @param ny Normale y
     * @param nz Normale z (1 = zur Kamera)
     * @return RGB ({@code >= 0})
     */
    public float[] sample(float x, float y, float nx, float ny, float nz) {
        float gx = Math.clamp((x - originX) / spacing, 0, width - 1);
        float gy = Math.clamp((y - originY) / spacing, 0, height - 1);
        int x0 = (int) gx;
        int y0 = (int) gy;
        int x1 = Math.min(x0 + 1, width - 1);
        int y1 = Math.min(y0 + 1, height - 1);
        float fx = gx - x0;
        float fy = gy - y0;
        float[] c = new float[PER_PROBE];
        for (int i = 0; i < PER_PROBE; i++) {
            float top = coefficients[index(x0, y0) + i] * (1 - fx) + coefficients[index(x1, y0) + i] * fx;
            float bottom = coefficients[index(x0, y1) + i] * (1 - fx) + coefficients[index(x1, y1) + i] * fx;
            c[i] = top * (1 - fy) + bottom * fy;
        }
        float[] rgb = new float[3];
        for (int ch = 0; ch < 3; ch++) {
            rgb[ch] = Math.max(0, c[ch] + c[3 + ch] * nx + c[6 + ch] * ny + c[9 + ch] * nz);
        }
        return rgb;
    }

    /**
     * Serialisiert in das kompakte Bake-Format.
     *
     * @return Bytes
     */
    public byte[] toBytes() {
        ByteBuffer out = ByteBuffer.allocate(HEADER + coefficients.length * 2);
        out.putInt(MAGIC).putInt(width).putInt(height).putFloat(originX).putFloat(originY).putFloat(spacing);
        for (float v : coefficients) {
            out.putShort(Float.floatToFloat16(v));
        }
        return out.array();
    }

    /**
     * Liest das Bake-Format.
     *
     * @param data Bytes aus {@link #toBytes()}
     * @return Gitter
     * @throws IllegalArgumentException bei falschem Format
     */
    public static IrradianceGrid2D fromBytes(byte[] data) {
        ByteBuffer in = ByteBuffer.wrap(data);
        if (data.length < HEADER || in.getInt() != MAGIC) {
            throw new IllegalArgumentException("Kein IrradianceGrid2D-Format");
        }
        int w = in.getInt();
        int h = in.getInt();
        if (w < 1 || h < 1 || (long) w * h * PER_PROBE * 2 != data.length - HEADER) {
            throw new IllegalArgumentException("Größe passt nicht zum Gitter");
        }
        IrradianceGrid2D grid = new IrradianceGrid2D(w, h, in.getFloat(), in.getFloat(), in.getFloat());
        for (int i = 0; i < grid.coefficients.length; i++) {
            grid.coefficients[i] = Float.float16ToFloat(in.getShort());
        }
        return grid;
    }

    private int index(int ix, int iy) {
        if (ix < 0 || iy < 0 || ix >= width || iy >= height) {
            throw new IndexOutOfBoundsException("Sonde " + ix + "," + iy);
        }
        return (iy * width + ix) * PER_PROBE;
    }
}
