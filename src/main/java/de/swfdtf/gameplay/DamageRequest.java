package de.swfdtf.gameplay;

import java.util.Objects;

/**
 * Eingabe der {@link DamagePipeline} ({@code #4036}).
 *
 * @param targetId       Ziel-Kennung für die {@link DamageTypeMatrix}
 * @param type           Schadenstyp
 * @param basePower      Grundstärke des Angriffs
 * @param attack         Angriffswert des Angreifers (skaliert die Grundstärke)
 * @param defense        Verteidigung des Ziels (mindert den Schaden)
 * @param critChance     Kritische Trefferchance im Bereich {@code [0, 1]}
 * @param critMultiplier Multiplikator bei kritischem Treffer
 * @param minDamage      Mindestschaden für nicht absorbierende Treffer ({@code >= 0})
 */
public record DamageRequest(
        String targetId,
        DamageType type,
        double basePower,
        double attack,
        double defense,
        double critChance,
        double critMultiplier,
        long minDamage) {

    /**
     * Validiert die Eingabe.
     *
     * @throws NullPointerException     bei fehlenden Feldern
     * @throws IllegalArgumentException bei ungültiger Chance oder negativem Mindestschaden
     */
    public DamageRequest {
        Objects.requireNonNull(targetId, "targetId");
        Objects.requireNonNull(type, "type");
        if (!(critChance >= 0 && critChance <= 1)) {
            throw new IllegalArgumentException("critChance muss in [0, 1] liegen");
        }
        if (minDamage < 0) {
            throw new IllegalArgumentException("minDamage darf nicht negativ sein");
        }
    }
}
