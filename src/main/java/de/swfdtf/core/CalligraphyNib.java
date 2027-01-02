package de.swfdtf.core;

/**
 * Strichbreite aus Stiftdruck und Neigung ({@code #2559}).
 */
public final class CalligraphyNib {

    private CalligraphyNib() {
    }

    /**
     * Berechnet die Breite als {@code maxWidth * pressure * sin(altitude)}.
     *
     * @param maxWidth        Breite bei vollem Druck und senkrechtem Stift
     * @param pressure        Druck in {@code [0, 1]}
     * @param altitudeRadians Winkel zwischen Stift und Fläche
     * @return Strichbreite
     */
    public static float width(float maxWidth, float pressure, float altitudeRadians) {
        float p = Math.max(0.0f, Math.min(1.0f, pressure));
        return (float) (maxWidth * p * Math.max(0.0, Math.sin(altitudeRadians)));
    }
}
