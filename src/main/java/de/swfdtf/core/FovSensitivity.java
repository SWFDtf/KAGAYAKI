package de.swfdtf.core;

/**
 * Blickempfindlichkeit getrennt nach Hüftfeuer, Zoom und freier Kamera, angepasst an das Sichtfeld
 * ({@code #2492}).
 *
 * @param baseFovDegrees Sichtfeld ohne Zoom
 * @param hipFire        Faktor ohne Zoom
 * @param aimDownSights  Faktor im Zoom
 * @param freeCamera     Faktor der freien Kamera
 */
public record FovSensitivity(float baseFovDegrees, float hipFire, float aimDownSights, float freeCamera) {

    /** Kameramodus. */
    public enum Mode {
        /** Ohne Zoom. */
        HIP_FIRE,
        /** Gezoomt zielen. */
        AIM_DOWN_SIGHTS,
        /** Freie Kamera. */
        FREE_CAMERA
    }

    /**
     * Skaliert ein Maus- oder Stick-Delta.
     *
     * @param delta      Rohdelta
     * @param mode       Kameramodus
     * @param fovDegrees aktuelles Sichtfeld in {@code (0, 180)}
     * @return skaliertes Delta
     */
    public float scale(float delta, Mode mode, float fovDegrees) {
        float factor = switch (mode) {
            case HIP_FIRE -> hipFire;
            case AIM_DOWN_SIGHTS -> aimDownSights;
            case FREE_CAMERA -> freeCamera;
        };
        double ratio = Math.tan(Math.toRadians(fovDegrees) / 2.0) / Math.tan(Math.toRadians(baseFovDegrees) / 2.0);
        return (float) (delta * factor * ratio);
    }
}
