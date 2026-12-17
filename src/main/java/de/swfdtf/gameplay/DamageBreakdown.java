package de.swfdtf.gameplay;

import java.util.List;
import java.util.Objects;

/**
 * Protokoll einer {@link DamagePipeline}-Auswertung ({@code #4036}): jeder Phasenschritt mit Eingang und Ausgang.
 *
 * @param targetId    Ziel-Kennung
 * @param steps       Phasenschritte in Auswertungsreihenfolge (unveränderlich)
 * @param finalDamage Endergebnis; negativ bedeutet Heilung durch Absorption
 */
public record DamageBreakdown(String targetId, List<Step> steps, long finalDamage) {

    /**
     * Ein Phasenschritt.
     *
     * @param phase  Phase
     * @param before Wert vor der Phase
     * @param after  Wert nach der Phase
     */
    public record Step(DamagePipeline.Phase phase, double before, double after) {
    }

    /**
     * Validiert und kopiert die Schritte.
     *
     * @throws NullPointerException bei fehlenden Feldern
     */
    public DamageBreakdown {
        Objects.requireNonNull(targetId, "targetId");
        steps = List.copyOf(steps);
    }
}
