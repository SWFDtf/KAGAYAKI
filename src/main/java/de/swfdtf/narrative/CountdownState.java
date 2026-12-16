package de.swfdtf.narrative;

import java.util.Objects;

/**
 * Zustand des Zeitdruck-Countdowns, wie ihn der UI-Renderer erhält ({@code #4242}).
 *
 * @param remainingRatio  verbleibender Zeitanteil in {@code [0, 1]}
 * @param urgencyPhase    Dringlichkeitsphase
 * @param defaultChoiceId Auswahl, die beim Ablauf gilt
 */
public record CountdownState(double remainingRatio, UrgencyPhase urgencyPhase, String defaultChoiceId) {

    /** Dringlichkeitsphase. */
    public enum UrgencyPhase {
        /** Viel Zeit. */
        CALM,
        /** Zeit wird knapp. */
        WARNING,
        /** Letzter Augenblick. */
        CRITICAL,
        /** Abgelaufen. */
        EXPIRED
    }

    /** Prüft die Komponenten. */
    public CountdownState {
        Objects.requireNonNull(urgencyPhase, "urgencyPhase");
        Objects.requireNonNull(defaultChoiceId, "defaultChoiceId");
        if (!(remainingRatio >= 0.0 && remainingRatio <= 1.0)) {
            throw new IllegalArgumentException("remainingRatio außerhalb [0,1]: " + remainingRatio);
        }
    }
}
