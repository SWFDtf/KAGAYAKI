package de.swfdtf.graphics;

/**
 * Luftperspektive für 2.5D-Diorama-Billboards ({@code #1776}, CPU): Eine Ebene wird mit wachsender Szenentiefe
 * zur Horizontfarbe hin gemischt und dabei kontrastkomprimiert. Ab der Fern-Tiefe ist das Ergebnis exakt die
 * Horizontfarbe der Sky-Box.
 */
public final class AerialPerspectiveTinter {

    private static final double MID_GRAY = 128.0;

    private AerialPerspectiveTinter() {
    }

    /**
     * Färbt eine ARGB-Farbe anhand ihrer Tiefe ein. Der Alphakanal bleibt erhalten.
     *
     * @param argb                Quellfarbe in ARGB
     * @param depth              Szenentiefe ({@code >= 0})
     * @param farDepth           Tiefe, ab der die Horizontfarbe exakt erreicht ist ({@code > 0})
     * @param horizonArgb        Horizontfarbe der Sky-Box in ARGB
     * @param contrastCompression Kontrastkompression in {@code [0, 1]}; {@code 0} lässt den Kontrast unberührt
     * @return eingefärbte ARGB-Farbe
     * @throws IllegalArgumentException wenn Tiefe oder Fern-Tiefe ungültig sind
     */
    public static int tint(int argb, double depth, double farDepth, int horizonArgb, double contrastCompression) {
        if (!(depth >= 0.0) || !Double.isFinite(depth) || !(farDepth > 0.0) || !Double.isFinite(farDepth)) {
            throw new IllegalArgumentException("depth >= 0 und farDepth > 0 erforderlich");
        }
        double t = Math.clamp(depth / farDepth, 0.0, 1.0);
        double k = Math.clamp(contrastCompression, 0.0, 1.0);
        double contrast = 1.0 - k * t;
        int a = (argb >>> 24) & 0xFF;
        int r = mix((argb >>> 16) & 0xFF, (horizonArgb >>> 16) & 0xFF, t, contrast);
        int g = mix((argb >>> 8) & 0xFF, (horizonArgb >>> 8) & 0xFF, t, contrast);
        int b = mix(argb & 0xFF, horizonArgb & 0xFF, t, contrast);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private static int mix(int channel, int horizon, double t, double contrast) {
        double compressed = MID_GRAY + (channel - MID_GRAY) * contrast;
        double value = compressed + (horizon - compressed) * t;
        return (int) Math.round(Math.clamp(value, 0.0, 255.0));
    }
}
