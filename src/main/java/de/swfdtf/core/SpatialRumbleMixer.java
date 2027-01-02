package de.swfdtf.core;

import de.swfdtf.core.InputDeviceAndAccessibilityServices.RumbleEffect;

/**
 * Verteilt die Vibration nach der Richtung eines Ereignisses auf linken und rechten Motor ({@code #2485}).
 */
public final class SpatialRumbleMixer {

    /** Anteil, den der abgewandte Motor mindestens behält. */
    public static final float FAR_SIDE_GAIN = 0.15f;

    private SpatialRumbleMixer() {
    }

    /**
     * Mischt nach dem Azimut.
     *
     * @param azimuthDegrees Richtung relativ zur Blickrichtung, positiv rechts
     * @param intensity      Stärke in {@code [0, 1]}
     * @param durationSec    Dauer in Sekunden
     * @return Effekt mit linkem (tiefem) und rechtem (hohem) Motor
     */
    public static RumbleEffect fromAzimuth(double azimuthDegrees, float intensity, double durationSec) {
        float side = (float) Math.sin(Math.toRadians(azimuthDegrees));
        float left = 1.0f - Math.max(0.0f, side) * (1.0f - FAR_SIDE_GAIN);
        float right = 1.0f - Math.max(0.0f, -side) * (1.0f - FAR_SIDE_GAIN);
        return new RumbleEffect(left * intensity, right * intensity, durationSec);
    }

    /**
     * Mischt nach einer Position in der Ebene (Bildschirm: {@code z = 0} genügt in 2D).
     *
     * @param dx          Versatz nach rechts relativ zur Kamera
     * @param dz          Versatz nach vorn relativ zur Kamera
     * @param intensity   Stärke in {@code [0, 1]}
     * @param durationSec Dauer in Sekunden
     * @return Effekt
     */
    public static RumbleEffect fromOffset(double dx, double dz, float intensity, double durationSec) {
        return fromAzimuth(Math.toDegrees(Math.atan2(dx, dz)), intensity, durationSec);
    }
}
