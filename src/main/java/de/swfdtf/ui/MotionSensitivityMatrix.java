package de.swfdtf.ui;

import de.swfdtf.state.PreferencesState;

import java.util.Objects;

/**
 * Feinstufige Bewegungs-Präferenzen ({@code #1911}): jeder Effekt ist einzeln abwählbar, „Reduzierte Bewegung“
 * sperrt alle. Die Matrix liest live aus den {@link PreferencesState}.
 */
public final class MotionSensitivityMatrix {

    /** Einzeln abwählbare Bewegungsarten. */
    public enum Effect {
        /** Bühnen-Erschütterung. */
        STAGE_SHAKE,
        /** Parallaxe der Oberfläche. */
        UI_PARALLAX,
        /** Selbsttätiges Scrollen. */
        AUTO_SCROLL,
        /** Überschwingen von UI-Federn. */
        SPRING_OVERSHOOT
    }

    private final PreferencesState preferences;

    /**
     * Erzeugt die Matrix.
     *
     * @param preferences Einstellungen
     */
    public MotionSensitivityMatrix(PreferencesState preferences) {
        this.preferences = Objects.requireNonNull(preferences, "preferences");
    }

    /**
     * Prüft, ob ein Effekt laufen darf.
     *
     * @param effect Effekt
     * @return {@code true}, wenn erlaubt
     */
    public boolean isAllowed(Effect effect) {
        if (preferences.isReduceMotion()) {
            return false;
        }
        return switch (effect) {
            case STAGE_SHAKE -> preferences.isMotionStageShake();
            case UI_PARALLAX -> preferences.isMotionUiParallax();
            case AUTO_SCROLL -> preferences.isMotionAutoScroll();
            case SPRING_OVERSHOOT -> preferences.isMotionSpringOvershoot();
        };
    }

    /**
     * Wählt einen Effekt an oder ab.
     *
     * @param effect  Effekt
     * @param allowed {@code true} für erlaubt
     */
    public void setAllowed(Effect effect, boolean allowed) {
        switch (effect) {
            case STAGE_SHAKE -> preferences.setMotionStageShake(allowed);
            case UI_PARALLAX -> preferences.setMotionUiParallax(allowed);
            case AUTO_SCROLL -> preferences.setMotionAutoScroll(allowed);
            case SPRING_OVERSHOOT -> preferences.setMotionSpringOvershoot(allowed);
        }
    }
}
