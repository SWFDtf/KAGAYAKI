package de.swfdtf.xr;

/**
 * Nutzungsprofil für XR-Sitzungen ({@code #6061}): bestimmt Standard-Augenhöhe, Bühnenabstand und
 * sicheren Bewegungsradius.
 */
public enum XrPlayProfile {

    /** Sitzende Nutzung; Bühne wird passend zur niedrigeren Augenhöhe abgesenkt. */
    SEATED(1.15f, 2.0f, 0.0f),

    /** Stehende Nutzung auf fester Grundfläche. */
    STANDING(1.65f, 2.5f, 0.8f),

    /** Raumnutzung mit Bodenreferenz bei {@code y = 0}. */
    ROOM_SCALE(1.65f, 2.8f, 2.0f);

    private final float defaultEyeHeightMeters;
    private final float stageDistanceMeters;
    private final float safeRadiusMeters;

    XrPlayProfile(float defaultEyeHeightMeters, float stageDistanceMeters, float safeRadiusMeters) {
        this.defaultEyeHeightMeters = defaultEyeHeightMeters;
        this.stageDistanceMeters = stageDistanceMeters;
        this.safeRadiusMeters = safeRadiusMeters;
    }

    /**
     * Standard-Augenhöhe des Profils in Metern.
     *
     * @return Augenhöhe in Metern
     */
    public float defaultEyeHeightMeters() {
        return defaultEyeHeightMeters;
    }

    /**
     * Empfohlener Abstand zur Bühnenmitte in Metern.
     *
     * @return Bühnenabstand in Metern
     */
    public float stageDistanceMeters() {
        return stageDistanceMeters;
    }

    /**
     * Empfohlener sicherer Bewegungsradius um den Ursprung in Metern.
     *
     * @return Radius in Metern
     */
    public float safeRadiusMeters() {
        return safeRadiusMeters;
    }
}
