package de.swfdtf.ui;

import java.util.Locale;

/**
 * Farbe im OKLCH-Raum mit sRGB-Umrechnung ({@code #1330}). Werte außerhalb von sRGB werden durch Verringern der
 * Buntheit eingepasst, Helligkeit und Farbton bleiben erhalten.
 *
 * @param lightness Helligkeit {@code [0, 1]}
 * @param chroma    Buntheit {@code >= 0}
 * @param hue       Farbton in Grad
 */
public record OklchColor(double lightness, double chroma, double hue) {

    /** Normalisiert die Werte. */
    public OklchColor {
        lightness = Math.clamp(lightness, 0.0, 1.0);
        chroma = Math.max(0.0, chroma);
        hue = ((hue % 360.0) + 360.0) % 360.0;
    }

    /**
     * Liest {@code #rrggbb}.
     *
     * @param hex Hex-Farbe
     * @return OKLCH-Farbe
     */
    public static OklchColor fromHex(String hex) {
        if (hex == null || !hex.matches("#[0-9a-fA-F]{6}")) {
            throw new IllegalArgumentException("Erwartet #rrggbb: " + hex);
        }
        double r = linear(Integer.parseInt(hex, 1, 3, 16) / 255.0);
        double g = linear(Integer.parseInt(hex, 3, 5, 16) / 255.0);
        double b = linear(Integer.parseInt(hex, 5, 7, 16) / 255.0);
        double l = Math.cbrt(0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b);
        double m = Math.cbrt(0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b);
        double s = Math.cbrt(0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b);
        double okL = 0.2104542553 * l + 0.7936177850 * m - 0.0040720468 * s;
        double okA = 1.9779984951 * l - 2.4285922050 * m + 0.4505937099 * s;
        double okB = 0.0259040371 * l + 0.7827717662 * m - 0.8086757660 * s;
        return new OklchColor(okL, Math.hypot(okA, okB), Math.toDegrees(Math.atan2(okB, okA)));
    }

    /**
     * Wandelt HSB in OKLCH.
     *
     * @param hueDegrees Farbton
     * @param saturation Sättigung {@code [0, 1]}
     * @param brightness Helligkeit {@code [0, 1]}
     * @return Farbe
     */
    public static OklchColor fromHsb(double hueDegrees, double saturation, double brightness) {
        double h = (((hueDegrees % 360.0) + 360.0) % 360.0) / 60.0;
        double[] rgb = new double[3];
        for (int i = 0; i < 3; i++) {
            double k = (new double[] {5, 3, 1}[i] + h) % 6.0;
            rgb[i] = brightness * (1.0 - saturation * Math.max(0.0, Math.min(1.0, Math.min(k, 4.0 - k))));
        }
        return fromHex(hex(rgb));
    }

    /**
     * Liefert die nächstliegende darstellbare sRGB-Farbe.
     *
     * @return {@code #rrggbb}
     */
    public String toHex() {
        double low = 0.0;
        double high = chroma;
        if (!inGamut(linearRgb(chroma))) {
            for (int i = 0; i < 24; i++) {
                double mid = (low + high) / 2.0;
                if (inGamut(linearRgb(mid))) {
                    low = mid;
                } else {
                    high = mid;
                }
            }
        } else {
            low = chroma;
        }
        double[] rgb = linearRgb(low);
        for (int i = 0; i < 3; i++) {
            rgb[i] = gamma(Math.clamp(rgb[i], 0.0, 1.0));
        }
        return hex(rgb);
    }

    /**
     * Wahrnehmungsabstand (OKLab).
     *
     * @param other andere Farbe
     * @return Abstand
     */
    public double distance(OklchColor other) {
        double da = chroma * Math.cos(Math.toRadians(hue)) - other.chroma * Math.cos(Math.toRadians(other.hue));
        double db = chroma * Math.sin(Math.toRadians(hue)) - other.chroma * Math.sin(Math.toRadians(other.hue));
        return Math.sqrt((lightness - other.lightness) * (lightness - other.lightness) + da * da + db * db);
    }

    private double[] linearRgb(double c) {
        double a = c * Math.cos(Math.toRadians(hue));
        double b = c * Math.sin(Math.toRadians(hue));
        double l = cube(lightness + 0.3963377774 * a + 0.2158037573 * b);
        double m = cube(lightness - 0.1055613458 * a - 0.0638541728 * b);
        double s = cube(lightness - 0.0894841775 * a - 1.2914855480 * b);
        return new double[] {4.0767416621 * l - 3.3077115913 * m + 0.2309699292 * s,
            -1.2684380046 * l + 2.6097574011 * m - 0.3413193965 * s,
            -0.0041960863 * l - 0.7034186147 * m + 1.7076147010 * s};
    }

    private static boolean inGamut(double[] rgb) {
        for (double v : rgb) {
            if (v < -1.0e-6 || v > 1.0 + 1.0e-6) {
                return false;
            }
        }
        return true;
    }

    private static double cube(double v) {
        return v * v * v;
    }

    private static double linear(double v) {
        return v <= 0.04045 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
    }

    private static double gamma(double v) {
        return v <= 0.0031308 ? v * 12.92 : 1.055 * Math.pow(v, 1.0 / 2.4) - 0.055;
    }

    private static String hex(double[] rgb) {
        return String.format(Locale.ROOT, "#%02x%02x%02x", Math.round(rgb[0] * 255.0), Math.round(rgb[1] * 255.0),
                Math.round(rgb[2] * 255.0));
    }
}
