package de.swfdtf.core;

import org.joml.Vector2f;

/**
 * Kamerafahrt, wenn der Maus- oder Gamepad-Zeiger den Bildschirmrand berührt ({@code #2488}).
 *
 * @param width    logische Breite
 * @param height   logische Höhe
 * @param margin   Randbreite als Anteil, z. B. 0,04
 * @param maxSpeed Geschwindigkeit ganz am Rand in Einheiten je Sekunde
 */
public record EdgePanner(float width, float height, float margin, float maxSpeed) {

    /**
     * Rand von 4 % bei der gegebenen Auflösung.
     *
     * @param width    logische Breite
     * @param height   logische Höhe
     * @param maxSpeed Höchstgeschwindigkeit
     * @return Edge-Panner
     */
    public static EdgePanner of(float width, float height, float maxSpeed) {
        return new EdgePanner(width, height, 0.04f, maxSpeed);
    }

    /**
     * Liefert die Kamerageschwindigkeit für eine Zeigerposition.
     *
     * @param x Zeiger X
     * @param y Zeiger Y
     * @return Geschwindigkeit, null innerhalb des Rands
     */
    public Vector2f velocity(float x, float y) {
        return new Vector2f(axis(x, width), axis(y, height));
    }

    private float axis(float position, float size) {
        float band = size * margin;
        if (!(band > 0.0f)) {
            return 0.0f;
        }
        float low = (band - position) / band;
        float high = (position - (size - band)) / band;
        if (low > 0.0f) {
            return -Math.min(1.0f, low) * maxSpeed;
        }
        return high > 0.0f ? Math.min(1.0f, high) * maxSpeed : 0.0f;
    }
}
