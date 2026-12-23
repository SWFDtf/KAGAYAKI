package de.swfdtf.graphics;

/**
 * Pixel-Raster-Kamera ({@code #1492}): Positionen bleiben subpixelgenau, gerendert wird auf ganzen
 * Viewport-Pixeln mit ganzzahligem Zoom, sodass keine Pixelbreiten pulsieren.
 *
 * <p>Ein nicht ganzzahliger Zoomwunsch wird auf die nächstkleinere ganze Zahl (mindestens {@code 1}) gesetzt.</p>
 */
public final class PixelPerfectCamera {

    private static final double EPSILON = 1e-7;

    private final int zoom;
    private double x;
    private double y;

    /**
     * Erzeugt die Kamera.
     *
     * @param requestedZoom gewünschte Viewport-Pixel je Welteinheit
     */
    public PixelPerfectCamera(double requestedZoom) {
        if (!(requestedZoom > 0.0) || Double.isInfinite(requestedZoom)) {
            throw new IllegalArgumentException("Zoom muss positiv und endlich sein: " + requestedZoom);
        }
        this.zoom = (int) Math.max(1, Math.floor(requestedZoom + EPSILON));
    }

    /**
     * Setzt die subpixelgenaue Weltposition der linken unteren Ecke.
     *
     * @param worldX X
     * @param worldY Y
     */
    public void setPosition(double worldX, double worldY) {
        this.x = worldX;
        this.y = worldY;
    }

    /**
     * Ganzzahliger Zoom.
     *
     * @return Viewport-Pixel je Welteinheit
     */
    public int zoom() {
        return zoom;
    }

    /**
     * Exakte Weltposition X.
     *
     * @return X
     */
    public double x() {
        return x;
    }

    /**
     * Exakte Weltposition Y.
     *
     * @return Y
     */
    public double y() {
        return y;
    }

    /**
     * Auf Viewport-Pixel gerasterter Kameraversatz X.
     *
     * @return Pixel
     */
    public long pixelOffsetX() {
        return snap(x);
    }

    /**
     * Auf Viewport-Pixel gerasterter Kameraversatz Y.
     *
     * @return Pixel
     */
    public long pixelOffsetY() {
        return snap(y);
    }

    /**
     * Bildschirmposition einer Welt-X-Koordinate.
     *
     * @param worldX Welt-X
     * @return ganzzahliges Viewport-Pixel
     */
    public long screenX(double worldX) {
        return snap(worldX) - snap(x);
    }

    /**
     * Bildschirmposition einer Welt-Y-Koordinate.
     *
     * @param worldY Welt-Y
     * @return ganzzahliges Viewport-Pixel
     */
    public long screenY(double worldY) {
        return snap(worldY) - snap(y);
    }

    private long snap(double world) {
        return (long) Math.floor(world * zoom + EPSILON);
    }
}
