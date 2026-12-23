package de.swfdtf.graphics;

/**
 * Tilt-Shift-Miniatureffekt (#1570), CPU-Referenz.
 *
 * <p>Eine schräge Schärfeebene wird als Band um eine Gerade durch den Fokuspunkt definiert. Der Unschärferadius
 * wächst linear mit dem Abstand zum Band und ist innerhalb des Bandes null. Zusätzlich wird die Sättigung
 * angehoben, damit die Diorama-Optik entsteht. Fokuspunkt, Winkel und Bandbreite lassen sich zur Laufzeit
 * verschieben.</p>
 */
public final class TiltShiftDofPass {

    /** Abstand in Pixeln, über den der Radius von 0 auf das Maximum steigt. */
    private static final double FALLOFF_PIXELS = 48.0;

    private final int width;
    private final int height;
    private final int maxRadius;
    private double centerX;
    private double centerY;
    private double angle;
    private double bandHalfWidth;
    private double saturation = 1.0;

    /**
     * Erzeugt den Pass mit einem Fokusband in der Bildmitte und horizontaler Ausrichtung.
     *
     * @param width     Bildbreite
     * @param height    Bildhöhe
     * @param maxRadius maximaler Unschärferadius in Pixeln (0 bis 16)
     * @throws IllegalArgumentException bei ungültigen Maßen
     */
    public TiltShiftDofPass(int width, int height, int maxRadius) {
        if (width < 1 || height < 1 || maxRadius < 0 || maxRadius > 16) {
            throw new IllegalArgumentException("Ungültige Größe oder maxRadius");
        }
        this.width = width;
        this.height = height;
        this.maxRadius = maxRadius;
        this.centerX = width / 2.0;
        this.centerY = height / 2.0;
        this.bandHalfWidth = height / 8.0;
    }

    /**
     * Legt das scharfe Band fest.
     *
     * @param centerX       x-Koordinate des Fokuspunkts in Pixeln
     * @param centerY       y-Koordinate des Fokuspunkts in Pixeln
     * @param angleRadians  Neigung der Fokuslinie in Radiant, 0 ist horizontal
     * @param bandHalfWidth halbe Breite des scharfen Bandes in Pixeln (mindestens 0)
     * @throws IllegalArgumentException bei nicht-endlichen Werten oder negativer Bandbreite
     */
    public void setFocus(double centerX, double centerY, double angleRadians, double bandHalfWidth) {
        if (!Double.isFinite(centerX) || !Double.isFinite(centerY) || !Double.isFinite(angleRadians)
                || !(bandHalfWidth >= 0)) {
            throw new IllegalArgumentException("Ungültige Fokusparameter");
        }
        this.centerX = centerX;
        this.centerY = centerY;
        this.angle = angleRadians;
        this.bandHalfWidth = bandHalfWidth;
    }

    /**
     * Legt die Sättigungsverstärkung fest. 1 lässt die Farben unverändert.
     *
     * @param factor Faktor im Bereich 0 bis 2
     * @throws IllegalArgumentException bei Werten außerhalb des Bereichs
     */
    public void setSaturation(double factor) {
        if (!(factor >= 0 && factor <= 2)) {
            throw new IllegalArgumentException("Sättigung muss zwischen 0 und 2 liegen");
        }
        this.saturation = factor;
    }

    /**
     * Unschärferadius an einer Pixelposition.
     *
     * @param x Pixel-x
     * @param y Pixel-y
     * @return Radius in Pixeln von 0 bis {@code maxRadius}
     */
    public double blurRadiusAt(int x, int y) {
        double distance = Math.abs(-Math.sin(angle) * (x - centerX) + Math.cos(angle) * (y - centerY));
        double excess = Math.max(0.0, distance - bandHalfWidth);
        return Math.min(1.0, excess / FALLOFF_PIXELS) * maxRadius;
    }

    /**
     * Wendet Unschärfe und Sättigung auf ein Bild an.
     *
     * @param argb Eingabepixel als ARGB, Länge {@code width * height}
     * @return verarbeitetes Bild gleicher Größe
     * @throws IllegalArgumentException bei falscher Pixelanzahl
     */
    public int[] apply(int[] argb) {
        if (argb.length != width * height) {
            throw new IllegalArgumentException("Pixelanzahl passt nicht zur Größe");
        }
        int[] out = new int[argb.length];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int radius = (int) Math.round(blurRadiusAt(x, y));
                int color = radius == 0 ? argb[y * width + x] : boxAverage(argb, x, y, radius);
                out[y * width + x] = boostSaturation(color);
            }
        }
        return out;
    }

    /**
     * Mittelt ein quadratisches Fenster mit Randklemmung.
     *
     * @return gemittelte ARGB-Farbe
     */
    private int boxAverage(int[] argb, int cx, int cy, int radius) {
        long a = 0;
        long r = 0;
        long g = 0;
        long b = 0;
        int count = 0;
        for (int y = Math.max(0, cy - radius); y <= Math.min(height - 1, cy + radius); y++) {
            for (int x = Math.max(0, cx - radius); x <= Math.min(width - 1, cx + radius); x++) {
                int p = argb[y * width + x];
                a += (p >>> 24) & 0xFF;
                r += (p >>> 16) & 0xFF;
                g += (p >>> 8) & 0xFF;
                b += p & 0xFF;
                count++;
            }
        }
        return (int) (a / count) << 24 | (int) (r / count) << 16 | (int) (g / count) << 8 | (int) (b / count);
    }

    /**
     * Verstärkt die Sättigung eines Pixels um den Luminanzanteil.
     *
     * @param argb Farbe
     * @return Farbe mit angepasster Sättigung
     */
    private int boostSaturation(int argb) {
        double r = (argb >>> 16) & 0xFF;
        double g = (argb >>> 8) & 0xFF;
        double b = argb & 0xFF;
        double lum = 0.299 * r + 0.587 * g + 0.114 * b;
        int nr = clamp(lum + (r - lum) * saturation);
        int ng = clamp(lum + (g - lum) * saturation);
        int nb = clamp(lum + (b - lum) * saturation);
        return (argb & 0xFF000000) | (nr << 16) | (ng << 8) | nb;
    }

    /**
     * Begrenzt einen Kanalwert auf 0 bis 255.
     *
     * @param value Wert
     * @return begrenzter Kanalwert
     */
    private static int clamp(double value) {
        return (int) Math.max(0, Math.min(255, Math.round(value)));
    }
}
