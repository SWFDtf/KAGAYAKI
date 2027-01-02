package de.swfdtf.xr;

import java.util.Objects;

/**
 * Berechnet Bühnenhöhe und Objektplatzierung für Sitz-, Steh- und Raumprofile ({@code #6061}).
 */
public final class XrPlayProfileLayout {

    /** Referenz-Augenhöhe stehend in Metern, relativ zu der die Bühne angepasst wird. */
    public static final float STANDING_REFERENCE_EYE_HEIGHT = 1.65f;

    /**
     * Berechnete Bühnenparameter für ein Profil.
     *
     * @param profile              aktives Profil
     * @param eyeHeightMeters      zugrunde gelegte Augenhöhe in Metern
     * @param stageElevationMeters Höhenversatz des Bühnenbodens in Metern
     * @param stageDistanceMeters  Abstand der Bühnenmitte vor dem Spieler in Metern
     * @param safeRadiusMeters     sicherer Bewegungsradius in Metern
     * @param stageOrigin          resultierender Bühnenursprung
     */
    public record Layout(XrPlayProfile profile, float eyeHeightMeters, float stageElevationMeters,
                         float stageDistanceMeters, float safeRadiusMeters, XrPose stageOrigin) {
    }

    private XrPlayProfileLayout() {
    }

    /**
     * Berechnet das Layout mit der Standard-Augenhöhe des Profils.
     *
     * @param profile Nutzungsprofil
     * @return Bühnenlayout
     */
    public static Layout compute(XrPlayProfile profile) {
        Objects.requireNonNull(profile, "profile");
        return compute(profile, profile.defaultEyeHeightMeters());
    }

    /**
     * Berechnet das Layout anhand einer gemessenen Augenhöhe des Spielers.
     *
     * @param profile                 Nutzungsprofil
     * @param measuredEyeHeightMeters gemessene Augenhöhe in Metern (zwischen 0,3 m und 2,5 m)
     * @return Bühnenlayout
     * @throws IllegalArgumentException bei unplausibler Augenhöhe
     */
    public static Layout compute(XrPlayProfile profile, float measuredEyeHeightMeters) {
        Objects.requireNonNull(profile, "profile");
        if (!(measuredEyeHeightMeters >= 0.3f && measuredEyeHeightMeters <= 2.5f)) {
            throw new IllegalArgumentException("Unplausible Augenhöhe: " + measuredEyeHeightMeters);
        }
        float elevation = profile == XrPlayProfile.ROOM_SCALE
                ? 0.0f
                : measuredEyeHeightMeters - STANDING_REFERENCE_EYE_HEIGHT;
        float distance = profile.stageDistanceMeters();
        XrPose origin = XrPose.at(0.0f, elevation, -distance);
        return new Layout(profile, measuredEyeHeightMeters, elevation, distance,
                profile.safeRadiusMeters(), origin);
    }

    /**
     * Rechnet eine lokale Bühnenkoordinate in eine Weltpose gemäß Profil um.
     *
     * @param layout aktives Bühnenlayout
     * @param localX lokaler X-Versatz in Metern
     * @param localY lokale Höhe über Bühnenboden in Metern
     * @param localZ lokaler Z-Versatz relativ zur Bühnenmitte in Metern
     * @return Weltpose des Bühnenelements
     */
    public static XrPose placeStageElement(Layout layout, float localX, float localY, float localZ) {
        Objects.requireNonNull(layout, "layout");
        return XrPose.at(
                layout.stageOrigin().px() + localX,
                layout.stageOrigin().py() + localY,
                layout.stageOrigin().pz() + localZ);
    }
}
