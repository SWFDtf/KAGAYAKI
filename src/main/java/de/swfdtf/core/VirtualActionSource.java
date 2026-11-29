package de.swfdtf.core;

/**
 * Einheitliche Schnittstelle für physische Barrierefreiheits-Eingabequellen ({@code #2427}): Switch-Taster,
 * Eye-Gaze, Copilot (zweite Person/zweites Gerät), Sprachbefehle oder Skript-/CI-Einspeisung. Eine Quelle kennt
 * nur {@link AccessibilityInputBus.VirtualAction}s, nie den {@link InputManager}; der {@link AccessibilityInputBus}
 * fragt sie einmal pro Frame ab.
 */
public interface VirtualActionSource {

    /** Art der physischen Quelle. */
    enum Kind {
        /** Ein- oder Zwei-Tasten-Switch (Scanning). */
        SWITCH,
        /** Blicksteuerung mit Verweilzeit. */
        EYE_GAZE,
        /** Copilot: zweite Person bzw. zweites Gerät steuert mit. */
        COPILOT,
        /** Sprachbefehle. */
        VOICE,
        /** Skript-/CI-Einspeisung. */
        SCRIPTED
    }

    /** Empfänger der von einer Quelle erzeugten virtuellen Aktionen. */
    @FunctionalInterface
    interface Sink {

        /**
         * Gibt eine virtuelle Aktion aus.
         *
         * @param action Aktion
         * @param phase  Phase
         */
        void emit(AccessibilityInputBus.VirtualAction action, AccessibilityInputBus.Phase phase);
    }

    /**
     * Eindeutige ID der Quelle.
     *
     * @return ID
     */
    String id();

    /**
     * Art der Quelle.
     *
     * @return Art
     */
    Kind kind();

    /**
     * Wird einmal pro Frame vom Bus aufgerufen.
     *
     * @param frame fortlaufende Frame-Nummer des Busses
     * @param sink  Empfänger
     */
    void poll(long frame, Sink sink);
}
