package de.swfdtf.core;

import java.util.Objects;

/**
 * Bei wenig Ausdauer wird der rechte Trigger schwerer ({@code #2527}).
 */
public final class StaminaTriggerLink {

    private static final float LOW_STAMINA = 0.2f;
    private static final int START_ZONE = 2;
    private static final int NORMAL_FORCE = 2;
    private static final int LOW_FORCE = 6;

    private final AdaptiveTriggerProfile.Controller controller;

    /**
     * Erzeugt die Instanz.
     *
     * @param controller Trigger-Steuerung
     */
    public StaminaTriggerLink(AdaptiveTriggerProfile.Controller controller) {
        this.controller = Objects.requireNonNull(controller, "controller");
    }

    /**
     * Setzt den Widerstand passend zur Ausdauer.
     *
     * @param stamina Anteil in {@code [0, 1]}
     * @return ob sich das Profil geändert hat
     */
    public boolean update(float stamina) {
        return controller.apply(AdaptiveTriggerProfile.Trigger.R2, profileFor(stamina));
    }

    /**
     * Liefert das Profil zur Ausdauer.
     *
     * @param stamina Anteil in {@code [0, 1]}
     * @return Feedback mit Stärke 2, unter 20 % mit Stärke 6
     */
    public static AdaptiveTriggerProfile profileFor(float stamina) {
        return AdaptiveTriggerProfile.feedback(START_ZONE, stamina < LOW_STAMINA ? LOW_FORCE : NORMAL_FORCE);
    }
}
