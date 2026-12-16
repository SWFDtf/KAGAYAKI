package de.swfdtf.gameplay;

/** Unabhängige 2D-Kamera (Mittelpunkt in Weltkoordinaten und Zoom) für den Splitscreen ({@code #3037}). */
public final class Camera2D {

    private double x;
    private double y;
    private double zoom = 1.0;

    /** Erzeugt eine Kamera im Ursprung mit Zoom 1. */
    public Camera2D() {
    }

    /**
     * Zentriert die Kamera.
     *
     * @param centerX Welt-x
     * @param centerY Welt-y
     */
    public void lookAt(double centerX, double centerY) {
        x = centerX;
        y = centerY;
    }

    /**
     * Setzt den Zoom.
     *
     * @param value Zoom ({@code > 0})
     */
    public void setZoom(double value) {
        if (!(value > 0)) {
            throw new IllegalArgumentException("zoom: " + value);
        }
        zoom = value;
    }

    /**
     * Mittelpunkt x.
     *
     * @return x
     */
    public double x() {
        return x;
    }

    /**
     * Mittelpunkt y.
     *
     * @return y
     */
    public double y() {
        return y;
    }

    /**
     * Zoom.
     *
     * @return Zoom
     */
    public double zoom() {
        return zoom;
    }
}
