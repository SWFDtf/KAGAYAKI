package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * Gammakorrekte Mipmap-Erzeugung beim Import ({@code #5649}).
 *
 * <p>Gefiltert wird im linearen Farbraum (sRGB-Dekodierung vor, -Kodierung nach dem Filtern) mit einem separierbaren
 * Kaiser-gefensterten Sinc. Die Farbe wird mit Alpha gewichtet, damit transparente Texel nicht abfärben. Je Stufe
 * wird Alpha so skaliert, dass der Anteil der Texel mit {@code alpha >= 128} dem der Stufe 0 entspricht
 * (Alpha-Coverage-Erhalt). Ein- und Ausgabe sind nicht vormultipliziertes RGBA8.</p>
 *
 * <p>Alle Methoden sind zustandslos und threadsicher.</p>
 */
public final class MipmapGenerator {

    /** Alpha-Schwelle (8 Bit), ab der ein Texel als bedeckt zählt. */
    public static final int ALPHA_CUTOFF = 128;

    private static final double RADIUS = 3.0;
    private static final double KAISER_BETA = 4.0;
    private static final int CHANNELS = 7;
    private static final float[] SRGB_TO_LINEAR = new float[256];

    static {
        for (int i = 0; i < 256; i++) {
            double c = i / 255.0;
            SRGB_TO_LINEAR[i] = (float) (c <= 0.04045 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4));
        }
    }

    private MipmapGenerator() {
    }

    /**
     * Eine Mip-Stufe.
     *
     * @param width Breite in Pixeln
     * @param height Höhe in Pixeln
     * @param rgba nicht vormultipliziertes RGBA8
     */
    public record Level(int width, int height, byte[] rgba) {
    }

    /**
     * Erzeugt die vollständige Mip-Kette bis 1×1.
     *
     * @param width Breite in Pixeln
     * @param height Höhe in Pixeln
     * @param rgba {@code width * height * 4} Bytes, nicht vormultipliziert
     * @param preserveCoverage {@code true}, um die Alpha-Coverage der Stufe 0 zu erhalten
     * @return Stufen ab Stufe 0 (unveränderte Kopie der Eingabe)
     * @throws IllegalArgumentException bei unpassender Puffergröße
     */
    public static List<Level> generate(int width, int height, byte[] rgba, boolean preserveCoverage) {
        Objects.requireNonNull(rgba, "rgba");
        if (width <= 0 || height <= 0 || rgba.length != width * height * 4) {
            throw new IllegalArgumentException("rgba muss width*height*4 Bytes haben");
        }
        List<Level> levels = new ArrayList<>();
        levels.add(new Level(width, height, rgba.clone()));
        double base = coverage(rgba);
        float[] current = new float[width * height * CHANNELS];
        for (int i = 0; i < width * height; i++) {
            float a = (rgba[i * 4 + 3] & 0xFF) / 255f;
            for (int c = 0; c < 3; c++) {
                float linear = SRGB_TO_LINEAR[rgba[i * 4 + c] & 0xFF];
                current[i * CHANNELS + c] = linear * a;
                current[i * CHANNELS + 4 + c] = linear;
            }
            current[i * CHANNELS + 3] = a;
        }
        int w = width;
        int h = height;
        while (w > 1 || h > 1) {
            int nw = Math.max(1, w / 2);
            int nh = Math.max(1, h / 2);
            current = resample(resample(current, w, h, nw), h, nw, nh);
            w = nw;
            h = nh;
            levels.add(new Level(w, h, encode(current, w * h, preserveCoverage ? base : -1.0)));
        }
        return levels;
    }

    /**
     * Anteil der Texel mit {@code alpha >=} {@link #ALPHA_CUTOFF}.
     *
     * @param rgba RGBA8-Puffer
     * @return Coverage in {@code [0, 1]}
     */
    public static double coverage(byte[] rgba) {
        int covered = 0;
        for (int i = 3; i < rgba.length; i += 4) {
            if ((rgba[i] & 0xFF) >= ALPHA_CUTOFF) {
                covered++;
            }
        }
        return covered / (rgba.length / 4.0);
    }

    /** Filtert {@code lineCount} Zeilen der Länge {@code len} und liefert das Ergebnis transponiert. */
    private static float[] resample(float[] src, int len, int lineCount, int newLength) {
        float[] out = new float[newLength * lineCount * CHANNELS];
        double scale = len / (double) newLength;
        for (int i = 0; i < newLength; i++) {
            double center = (i + 0.5) * scale;
            int first = (int) Math.floor(center - RADIUS * scale);
            int last = (int) Math.ceil(center + RADIUS * scale);
            double[] weights = new double[last - first + 1];
            double sum = 0.0;
            for (int j = first; j <= last; j++) {
                weights[j - first] = len == newLength ? (j == i ? 1.0 : 0.0) : kaiser((j + 0.5 - center) / scale);
                sum += weights[j - first];
            }
            for (int line = 0; line < lineCount; line++) {
                for (int j = first; j <= last; j++) {
                    float weight = (float) (weights[j - first] / sum);
                    int from = (line * len + Math.max(0, Math.min(len - 1, j))) * CHANNELS;
                    int to = (i * lineCount + line) * CHANNELS;
                    for (int c = 0; c < CHANNELS; c++) {
                        out[to + c] += weight * src[from + c];
                    }
                }
            }
        }
        return out;
    }

    private static double kaiser(double x) {
        if (Math.abs(x) >= RADIUS) {
            return 0.0;
        }
        double sinc = x == 0.0 ? 1.0 : Math.sin(Math.PI * x) / (Math.PI * x);
        double t = x / RADIUS;
        return sinc * bessel0(KAISER_BETA * Math.sqrt(1.0 - t * t)) / bessel0(KAISER_BETA);
    }

    private static double bessel0(double x) {
        double sum = 1.0;
        double term = 1.0;
        for (int k = 1; k < 20; k++) {
            term *= (x / (2.0 * k)) * (x / (2.0 * k));
            sum += term;
        }
        return sum;
    }

    private static byte[] encode(float[] data, int pixels, double targetCoverage) {
        float[] alpha = new float[pixels];
        for (int i = 0; i < pixels; i++) {
            alpha[i] = clamp(data[i * CHANNELS + 3]);
        }
        float alphaScale = 1f;
        int wanted = (int) Math.round(targetCoverage * pixels);
        if (wanted > 0) {
            float[] sorted = alpha.clone();
            Arrays.sort(sorted);
            float kth = sorted[pixels - wanted];
            if (kth > 0f) {
                alphaScale = (ALPHA_CUTOFF / 255f) / kth;
            }
        }
        byte[] out = new byte[pixels * 4];
        for (int i = 0; i < pixels; i++) {
            float a = data[i * CHANNELS + 3];
            for (int c = 0; c < 3; c++) {
                float linear = a > 1f / 255f ? data[i * CHANNELS + c] / a : data[i * CHANNELS + 4 + c];
                out[i * 4 + c] = linearToSrgb(clamp(linear));
            }
            out[i * 4 + 3] = (byte) Math.round(clamp(alpha[i] * alphaScale) * 255f);
        }
        return out;
    }

    private static byte linearToSrgb(float linear) {
        double s = linear <= 0.0031308 ? linear * 12.92 : 1.055 * Math.pow(linear, 1.0 / 2.4) - 0.055;
        return (byte) Math.round(s * 255.0);
    }

    private static float clamp(float v) {
        return Math.max(0f, Math.min(1f, v));
    }
}
