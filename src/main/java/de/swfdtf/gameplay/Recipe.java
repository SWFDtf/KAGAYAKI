package de.swfdtf.gameplay;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * Crafting-Rezept ({@code #4027}).
 *
 * @param id              Rezept-ID
 * @param inputs          verbrauchte Items (ID → Anzahl), sortiert
 * @param outputId        Ergebnis-Item
 * @param outputCount     Ergebnis-Anzahl
 * @param successPermille Erfolgschance in Promille ({@code 0..1000}); bei Misserfolg sind die Zutaten verbraucht
 */
public record Recipe(String id, SortedMap<String, Integer> inputs, String outputId, int outputCount,
                     int successPermille) {

    /** Prüft die Komponenten. */
    public Recipe {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(outputId, "outputId");
        TreeMap<String, Integer> copy = new TreeMap<>();
        for (Map.Entry<String, Integer> e : inputs.entrySet()) {
            if (e.getValue() < 1) {
                throw new IllegalArgumentException("Zutatenanzahl < 1: " + e.getKey());
            }
            copy.put(e.getKey(), e.getValue());
        }
        inputs = Collections.unmodifiableSortedMap(copy);
        if (outputCount < 1 || successPermille < 0 || successPermille > 1000) {
            throw new IllegalArgumentException("Ungültiges Rezept " + id);
        }
    }
}
