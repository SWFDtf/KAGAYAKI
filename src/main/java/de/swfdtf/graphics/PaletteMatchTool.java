package de.swfdtf.graphics;

import java.util.Locale;

/**
 * Erzeugt aus zwei pixelgleichen Referenzbildern eine 3D-LUT per Least-Squares-Fit ({@code #1598}).
 *
 * <p>Jede Ausgabe-Farbe ist eine trilineare Interpolation über die {@code size^3} Stützstellen. Die Stützwerte
 * werden so bestimmt, dass die LUT das Quellbild möglichst nah an das Zielbild bringt. Mit einem kleinen
 * Regularisierungsterm, der zur Identität zieht, bleiben Stützstellen ohne Abtastung neutral. Der Fit läuft
 * über die Normalengleichung mit dem Konjugierte-Gradienten-Verfahren, ohne dichte Matrix.
 */
public final class PaletteMatchTool {

    private static final double LAMBDA = 1e-6;
    private static final int MAX_ITERATIONS = 400;
    private static final double RESIDUAL_TOLERANCE = 1e-12;

    private PaletteMatchTool() {
    }

    /**
     * Fertige 3D-LUT.
     *
     * @param size Stützstellen je Achse, mindestens 2
     * @param values Stützwerte im Bereich {@code [0, 1]}, Länge {@code 3 * size^3}; Index
     *     {@code 3 * (r + size * (g + size * b)) + c}
     */
    public record CubeLut(int size, double[] values) {
    }

    /**
     * Passt eine LUT an ein Quell- und Zielbild an.
     *
     * @param source Quellbild als {@code ARGB}
     * @param target Zielbild als {@code ARGB}, gleiche Länge wie {@code source}
     * @param size Stützstellen je Achse, mindestens 2
     * @return angepasste LUT
     */
    public static CubeLut fit(int[] source, int[] target, int size) {
        if (source.length != target.length || source.length == 0) {
            throw new IllegalArgumentException("Quell- und Zielbild brauchen gleiche, nicht leere Länge");
        }
        if (size < 2) {
            throw new IllegalArgumentException("size muss mindestens 2 sein");
        }
        int samples = source.length;
        int nodes = size * size * size;
        int[][] idx = new int[samples][8];
        double[][] wt = new double[samples][8];
        for (int s = 0; s < samples; s++) {
            trilinear(source[s], size, idx[s], wt[s]);
        }
        double[] values = new double[3 * nodes];
        for (int c = 0; c < 3; c++) {
            double[] x0 = new double[nodes];
            for (int i = 0; i < nodes; i++) {
                x0[i] = nodeCoordinate(i, size, c);
            }
            double[] rhs = new double[nodes];
            for (int s = 0; s < samples; s++) {
                double b = channel(target[s], c);
                for (int k = 0; k < 8; k++) {
                    rhs[idx[s][k]] += wt[s][k] * b;
                }
            }
            for (int i = 0; i < nodes; i++) {
                rhs[i] += LAMBDA * x0[i];
            }
            double[] x = solve(idx, wt, rhs, x0, nodes);
            for (int i = 0; i < nodes; i++) {
                values[3 * i + c] = Math.max(0.0, Math.min(1.0, x[i]));
            }
        }
        return new CubeLut(size, values);
    }

    /**
     * Wendet eine LUT auf einen Farbwert an.
     *
     * @param lut LUT
     * @param argb Farbe als {@code ARGB}
     * @return Ergebnisfarbe als {@code ARGB} mit unverändertem Alpha
     */
    public static int apply(CubeLut lut, int argb) {
        int[] idx = new int[8];
        double[] wt = new double[8];
        trilinear(argb, lut.size(), idx, wt);
        int out = argb & 0xFF000000;
        for (int c = 0; c < 3; c++) {
            double v = 0.0;
            for (int k = 0; k < 8; k++) {
                v += wt[k] * lut.values()[3 * idx[k] + c];
            }
            out |= ((int) Math.round(v * 255.0)) << (16 - 8 * c);
        }
        return out;
    }

    /**
     * Schreibt die LUT im Format {@code .cube} (Rot läuft am schnellsten).
     *
     * @param lut LUT
     * @return Textinhalt der Datei
     */
    public static String toCube(CubeLut lut) {
        StringBuilder sb = new StringBuilder();
        sb.append("TITLE \"KAGAYAKI PaletteMatch\"\n");
        sb.append("LUT_3D_SIZE ").append(lut.size()).append('\n');
        int nodes = lut.size() * lut.size() * lut.size();
        for (int i = 0; i < nodes; i++) {
            sb.append(String.format(Locale.ROOT, "%.6f %.6f %.6f%n",
                    lut.values()[3 * i], lut.values()[3 * i + 1], lut.values()[3 * i + 2]));
        }
        return sb.toString();
    }

    /**
     * CIE-76-Farbabstand zwischen zwei {@code ARGB}-Farben in CIELAB (D65).
     *
     * @param a erste Farbe
     * @param b zweite Farbe
     * @return Delta-E nach CIE 1976
     */
    public static double deltaE(int a, int b) {
        double[] la = toLab(a);
        double[] lb = toLab(b);
        double dl = la[0] - lb[0];
        double da = la[1] - lb[1];
        double db = la[2] - lb[2];
        return Math.sqrt(dl * dl + da * da + db * db);
    }

    private static double[] solve(int[][] idx, double[][] wt, double[] rhs, double[] x0, int nodes) {
        double[] x = x0.clone();
        double[] ax = normalApply(idx, wt, x, nodes);
        double[] r = new double[nodes];
        for (int i = 0; i < nodes; i++) {
            r[i] = rhs[i] - ax[i];
        }
        double[] p = r.clone();
        double rr = dot(r, r);
        for (int it = 0; it < MAX_ITERATIONS && rr > RESIDUAL_TOLERANCE; it++) {
            double[] ap = normalApply(idx, wt, p, nodes);
            double alpha = rr / dot(p, ap);
            for (int i = 0; i < nodes; i++) {
                x[i] += alpha * p[i];
                r[i] -= alpha * ap[i];
            }
            double rrNew = dot(r, r);
            double beta = rrNew / rr;
            for (int i = 0; i < nodes; i++) {
                p[i] = r[i] + beta * p[i];
            }
            rr = rrNew;
        }
        return x;
    }

    private static double[] normalApply(int[][] idx, double[][] wt, double[] v, int nodes) {
        double[] out = new double[nodes];
        for (int s = 0; s < idx.length; s++) {
            double t = 0.0;
            for (int k = 0; k < 8; k++) {
                t += wt[s][k] * v[idx[s][k]];
            }
            for (int k = 0; k < 8; k++) {
                out[idx[s][k]] += wt[s][k] * t;
            }
        }
        for (int i = 0; i < nodes; i++) {
            out[i] += LAMBDA * v[i];
        }
        return out;
    }

    private static void trilinear(int argb, int size, int[] idx, double[] wt) {
        int[] base = new int[3];
        double[] frac = new double[3];
        for (int c = 0; c < 3; c++) {
            double pos = channel(argb, c) * (size - 1);
            int i0 = Math.min((int) Math.floor(pos), size - 2);
            base[c] = i0;
            frac[c] = pos - i0;
        }
        for (int k = 0; k < 8; k++) {
            int dr = k & 1;
            int dg = (k >> 1) & 1;
            int db = (k >> 2) & 1;
            idx[k] = (base[0] + dr) + size * ((base[1] + dg) + size * (base[2] + db));
            wt[k] = (dr == 1 ? frac[0] : 1 - frac[0])
                    * (dg == 1 ? frac[1] : 1 - frac[1])
                    * (db == 1 ? frac[2] : 1 - frac[2]);
        }
    }

    private static double nodeCoordinate(int node, int size, int channel) {
        int r = node % size;
        int g = (node / size) % size;
        int b = node / (size * size);
        int comp = channel == 0 ? r : channel == 1 ? g : b;
        return comp / (double) (size - 1);
    }

    private static double channel(int argb, int c) {
        return ((argb >> (16 - 8 * c)) & 0xFF) / 255.0;
    }

    private static double dot(double[] a, double[] b) {
        double s = 0.0;
        for (int i = 0; i < a.length; i++) {
            s += a[i] * b[i];
        }
        return s;
    }

    private static double[] toLab(int argb) {
        double r = linear(channel(argb, 0));
        double g = linear(channel(argb, 1));
        double b = linear(channel(argb, 2));
        double x = (0.4124 * r + 0.3576 * g + 0.1805 * b) / 0.95047;
        double y = 0.2126 * r + 0.7152 * g + 0.0722 * b;
        double z = (0.0193 * r + 0.1192 * g + 0.9505 * b) / 1.08883;
        double fx = labF(x);
        double fy = labF(y);
        double fz = labF(z);
        return new double[] {116.0 * fy - 16.0, 500.0 * (fx - fy), 200.0 * (fy - fz)};
    }

    private static double linear(double c) {
        return c <= 0.04045 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
    }

    private static double labF(double t) {
        return t > 0.008856 ? Math.cbrt(t) : 7.787 * t + 16.0 / 116.0;
    }
}
