package de.swfdtf.core;

import de.swfdtf.core.InputDeviceAndAccessibilityServices.StickVector;

/**
 * Getrennte Grenzen je Seite für abgenutzte Sticks und Fightsticks, auf ein rundes Gate projiziert
 * ({@code #2530}).
 *
 * @param minX erreichter Rohwert ganz links (negativ)
 * @param maxX erreichter Rohwert ganz rechts
 * @param minY erreichter Rohwert auf der negativen Y-Seite
 * @param maxY erreichter Rohwert auf der positiven Y-Seite
 */
public record StickGateCalibration(float minX, float maxX, float minY, float maxY) {

    /** Prüft die Grenzen. */
    public StickGateCalibration {
        if (!(minX < 0 && maxX > 0 && minY < 0 && maxY > 0)) {
            throw new IllegalArgumentException("Grenzen müssen beide Seiten der Mitte abdecken");
        }
    }

    /**
     * Skaliert einen Rohausschlag.
     *
     * @param x Rohwert X
     * @param y Rohwert Y
     * @return Vektor mit Betrag höchstens 1
     */
    public StickVector apply(float x, float y) {
        float sx = x >= 0 ? x / maxX : -x / minX;
        float sy = y >= 0 ? y / maxY : -y / minY;
        float magnitude = (float) Math.hypot(sx, sy);
        return magnitude > 1.0f ? new StickVector(sx / magnitude, sy / magnitude) : new StickVector(sx, sy);
    }
}
