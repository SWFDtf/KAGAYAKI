package de.swfdtf.ai;

import java.util.Objects;

/**
 * GOAP-Aktion mit Vorbedingungen, Effekten und positiven Ganzzahlkosten ({@code #4425}).
 *
 * @param name          Name
 * @param cost          Kosten (&gt; 0)
 * @param preconditions Vorbedingungen
 * @param effects       Effekte
 */
public record GoapAction(String name, int cost, GoapState preconditions, GoapState effects) {

    /**
     * Validiert die Aktion.
     *
     * @param name          Name
     * @param cost          Kosten (&gt; 0)
     * @param preconditions Vorbedingungen
     * @param effects       Effekte
     */
    public GoapAction {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(preconditions, "preconditions");
        Objects.requireNonNull(effects, "effects");
        if (cost <= 0) {
            throw new IllegalArgumentException("cost must be positive");
        }
    }
}
