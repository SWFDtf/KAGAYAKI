package de.swfdtf.ai;

/**
 * Abbruch-Policy eines Bedingungs-Dekorators ({@code #4430}).
 */
public enum BtAbortPolicy {
    /** Die Bedingung wird nur beim Eintritt geprüft. */
    NONE,
    /** Wird die Bedingung falsch, bricht der eigene laufende Teilbaum ab. */
    SELF,
    /** Wird die Bedingung wahr, bricht ein laufender niederpriorer Geschwisterzweig eines Selektors ab. */
    LOWER_PRIORITY,
    /** {@link #SELF} und {@link #LOWER_PRIORITY}. */
    BOTH;

    boolean abortsSelf() {
        return this == SELF || this == BOTH;
    }

    boolean abortsLowerPriority() {
        return this == LOWER_PRIORITY || this == BOTH;
    }
}
