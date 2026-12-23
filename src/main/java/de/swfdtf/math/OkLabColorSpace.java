package de.swfdtf.math;

/**
 * Wahrnehmungsgleichförmiger OKLab- und OKLCH-Farbraum nach Björn Ottosson ({@code #1584}).
 *
 * <p>Die Umrechnung läuft über linearisiertes sRGB, die Verbindungsmatrix auf LMS-Kegelantworten und die
 * Kubikwurzel-Stufe. Durch die Interpolation in OKLab entstehen beim Überblenden komplementärer Farben keine
 * grauen Schmutzzonen. Alle Werte sind {@code double} im Bereich {@code [0, 1]} für sRGB; OKLab-Helligkeit
 * {@code L} liegt in {@code [0, 1]}, {@code a} und {@code b} sind vorzeichenbehaftet.</p>
 *
 * <p>Die Klasse ist zustandslos. Ergebnisse werden in ein übergebenes Array geschrieben, sofern vorhanden.</p>
 */
public final class OkLabColorSpace {

    private static final double[] RGB_TO_LMS = {
        0.4122214708, 0.5363325363, 0.0514459929,
        0.2119034982, 0.6806995451, 0.1073969566,
        0.0883024619, 0.2817188376, 0.6299787005,
    };
    private static final double[] LMS_TO_LAB = {
        0.2104542553, 0.7936177850, -0.0040720468,
        1.9779984951, -2.4285922050, 0.4505937099,
        0.0259040371, 0.7827717662, -0.8086757660,
    };
    /** Inverse Matrizen werden aus den Vorwärtsmatrizen berechnet, damit der Round-Trip exakt bleibt. */
    private static final double[] LMS_TO_RGB = invert3(RGB_TO_LMS);
    private static final double[] LAB_TO_LMS = invert3(LMS_TO_LAB);

    private OkLabColorSpace() {
    }

    /**
     * Wandelt eine sRGB-Farbe (Werte in {@code [0, 1]}) nach OKLab um.
     *
     * @param r   Rotkanal sRGB
     * @param g   Grünkanal sRGB
     * @param b   Blaukanal sRGB
     * @param out Zielarray der Länge 3 oder {@code null} für ein neues Array
     * @return Array {@code [L, a, b]}
     */
    public static double[] srgbToOklab(double r, double g, double b, double[] out) {
        double lr = srgbToLinear(r);
        double lg = srgbToLinear(g);
        double lb = srgbToLinear(b);
        double l = Math.cbrt(mul(RGB_TO_LMS, 0, lr, lg, lb));
        double m = Math.cbrt(mul(RGB_TO_LMS, 3, lr, lg, lb));
        double s = Math.cbrt(mul(RGB_TO_LMS, 6, lr, lg, lb));
        double[] res = out == null ? new double[3] : out;
        res[0] = mul(LMS_TO_LAB, 0, l, m, s);
        res[1] = mul(LMS_TO_LAB, 3, l, m, s);
        res[2] = mul(LMS_TO_LAB, 6, l, m, s);
        return res;
    }

    /**
     * Wandelt eine OKLab-Farbe nach sRGB um (ohne Gamut-Clipping; Ergebnisse können außerhalb {@code [0, 1]} liegen).
     *
     * @param lightness OKLab-Helligkeit {@code L}
     * @param a         OKLab-Achse {@code a}
     * @param b         OKLab-Achse {@code b}
     * @param out       Zielarray der Länge 3 oder {@code null} für ein neues Array
     * @return Array {@code [r, g, b]} im sRGB-Bereich
     */
    public static double[] oklabToSrgb(double lightness, double a, double b, double[] out) {
        double lp = mul(LAB_TO_LMS, 0, lightness, a, b);
        double mp = mul(LAB_TO_LMS, 3, lightness, a, b);
        double sp = mul(LAB_TO_LMS, 6, lightness, a, b);
        double l = lp * lp * lp;
        double m = mp * mp * mp;
        double s = sp * sp * sp;
        double[] res = out == null ? new double[3] : out;
        res[0] = linearToSrgb(mul(LMS_TO_RGB, 0, l, m, s));
        res[1] = linearToSrgb(mul(LMS_TO_RGB, 3, l, m, s));
        res[2] = linearToSrgb(mul(LMS_TO_RGB, 6, l, m, s));
        return res;
    }

    /**
     * Wandelt OKLab in OKLCH (Helligkeit, Chroma, Farbton in Radiant im Bereich {@code [0, 2π)}) um.
     *
     * @param lightness OKLab-Helligkeit {@code L}
     * @param a         OKLab-Achse {@code a}
     * @param b         OKLab-Achse {@code b}
     * @param out       Zielarray der Länge 3 oder {@code null} für ein neues Array
     * @return Array {@code [L, C, h]}
     */
    public static double[] oklabToOklch(double lightness, double a, double b, double[] out) {
        double[] res = out == null ? new double[3] : out;
        res[0] = lightness;
        res[1] = Math.hypot(a, b);
        double h = Math.atan2(b, a);
        res[2] = h < 0 ? h + 2 * Math.PI : h;
        return res;
    }

    /**
     * Wandelt OKLCH in OKLab um.
     *
     * @param lightness OKLCH-Helligkeit {@code L}
     * @param chroma    Chroma {@code C} (nicht negativ)
     * @param hue       Farbton {@code h} in Radiant
     * @param out       Zielarray der Länge 3 oder {@code null} für ein neues Array
     * @return Array {@code [L, a, b]}
     * @throws IllegalArgumentException bei negativer Chroma
     */
    public static double[] oklchToOklab(double lightness, double chroma, double hue, double[] out) {
        if (chroma < 0) {
            throw new IllegalArgumentException("Chroma darf nicht negativ sein: " + chroma);
        }
        double[] res = out == null ? new double[3] : out;
        res[0] = lightness;
        res[1] = chroma * Math.cos(hue);
        res[2] = chroma * Math.sin(hue);
        return res;
    }

    /**
     * Mischt zwei sRGB-Farben linear im OKLab-Raum.
     *
     * @param r1 Rotkanal der ersten Farbe
     * @param g1 Grünkanal der ersten Farbe
     * @param b1 Blaukanal der ersten Farbe
     * @param r2 Rotkanal der zweiten Farbe
     * @param g2 Grünkanal der zweiten Farbe
     * @param b2 Blaukanal der zweiten Farbe
     * @param t  Mischfaktor in {@code [0, 1]}
     * @return Array {@code [r, g, b]} im sRGB-Bereich
     * @throws IllegalArgumentException wenn {@code t} außerhalb {@code [0, 1]} liegt
     */
    public static double[] mixSrgb(double r1, double g1, double b1, double r2, double g2, double b2, double t) {
        if (t < 0 || t > 1) {
            throw new IllegalArgumentException("Mischfaktor außerhalb [0, 1]: " + t);
        }
        double[] p = srgbToOklab(r1, g1, b1, null);
        double[] q = srgbToOklab(r2, g2, b2, null);
        return oklabToSrgb(p[0] + (q[0] - p[0]) * t, p[1] + (q[1] - p[1]) * t, p[2] + (q[2] - p[2]) * t, null);
    }

    private static double mul(double[] m, int row, double x, double y, double z) {
        return m[row] * x + m[row + 1] * y + m[row + 2] * z;
    }

    private static double[] invert3(double[] m) {
        double a = m[0];
        double b = m[1];
        double c = m[2];
        double d = m[3];
        double e = m[4];
        double f = m[5];
        double g = m[6];
        double h = m[7];
        double i = m[8];
        double det = a * (e * i - f * h) - b * (d * i - f * g) + c * (d * h - e * g);
        double[] inv = {
            (e * i - f * h), -(b * i - c * h), (b * f - c * e),
            -(d * i - f * g), (a * i - c * g), -(a * f - c * d),
            (d * h - e * g), -(a * h - b * g), (a * e - b * d),
        };
        for (int k = 0; k < 9; k++) {
            inv[k] /= det;
        }
        return inv;
    }

    private static double srgbToLinear(double c) {
        return c <= 0.04045 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
    }

    private static double linearToSrgb(double c) {
        return c <= 0.0031308 ? 12.92 * c : 1.055 * Math.pow(c, 1.0 / 2.4) - 0.055;
    }
}
