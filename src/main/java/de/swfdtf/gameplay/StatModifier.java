package de.swfdtf.gameplay;

import java.util.Objects;

/**
 * Unveränderlicher Stat-Modifier ({@code #4022}).
 *
 * @param source Herkunft (z. B. Item-UUID oder Buff-ID), dient zum gezielten Entfernen
 * @param layer  Schicht der Auswertung
 * @param value  Wert (bei Prozentschichten als Bruchteil, {@code 0.25} = 25 %)
 */
public record StatModifier(String source, ModifierLayer layer, double value) {

    /** Prüft die Komponenten. */
    public StatModifier {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(layer, "layer");
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException("value muss endlich sein: " + value);
        }
    }
}
