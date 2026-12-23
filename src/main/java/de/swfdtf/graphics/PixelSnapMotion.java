package de.swfdtf.graphics;

/**
 * Subpixel-Akkumulator mit gerasterter Renderposition ({@code #1144}). Die Physikposition wird ganzzahlig in
 * {@code 1 / (tickRate · 1000)} Pixel geführt, dadurch entsteht ohne Gleitkommadrift ein fester Bresenham-Rhythmus.
 * Gerundet wird symmetrisch zu {@code 0}, beide Achsen schalten bei gleicher Geschwindigkeit im selben Tick.
 */
public final class PixelSnapMotion {

    private final long unitsPerPixel;
    private long x;
    private long y;

    /**
     * Erzeugt den Akkumulator am Ursprung.
     *
     * @param tickRate Ticks je Sekunde
     * @throws IllegalArgumentException wenn {@code tickRate <= 0}
     */
    public PixelSnapMotion(int tickRate) {
        if (tickRate <= 0) {
            throw new IllegalArgumentException("tickRate muss positiv sein");
        }
        this.unitsPerPixel = tickRate * 1000L;
    }

    /**
     * Setzt die Position auf ganze Pixel.
     *
     * @param px Pixel X
     * @param py Pixel Y
     */
    public void reset(int px, int py) {
        x = px * unitsPerPixel;
        y = py * unitsPerPixel;
    }

    /**
     * Integriert einen Tick.
     *
     * @param vx Geschwindigkeit X in Pixel/s (auf 0,001 gerastert)
     * @param vy Geschwindigkeit Y in Pixel/s (auf 0,001 gerastert)
     */
    public void tick(double vx, double vy) {
        x += Math.round(vx * 1000.0);
        y += Math.round(vy * 1000.0);
    }

    /**
     * Gerasterte Renderposition X.
     *
     * @return Pixel
     */
    public long pixelX() {
        return snap(x);
    }

    /**
     * Gerasterte Renderposition Y.
     *
     * @return Pixel
     */
    public long pixelY() {
        return snap(y);
    }

    /**
     * Exakte Physikposition X.
     *
     * @return Pixel mit Nachkommaanteil
     */
    public double exactX() {
        return (double) x / unitsPerPixel;
    }

    /**
     * Exakte Physikposition Y.
     *
     * @return Pixel mit Nachkommaanteil
     */
    public double exactY() {
        return (double) y / unitsPerPixel;
    }

    private long snap(long units) {
        long p = (Math.abs(units) + unitsPerPixel / 2) / unitsPerPixel;
        return units < 0 ? -p : p;
    }
}
