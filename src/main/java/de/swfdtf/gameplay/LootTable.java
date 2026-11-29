package de.swfdtf.gameplay;

import java.util.List;
import java.util.Objects;

/**
 * Gewichtete Loot-Tabelle ({@code #4027}).
 *
 * @param id       Tabellen-ID
 * @param rolls    Anzahl Ziehungen
 * @param entries  gewichtete Einträge
 * @param currency Währung des Münzanteils
 * @param minCoins minimale Münzen
 * @param maxCoins maximale Münzen
 */
public record LootTable(String id, int rolls, List<Entry> entries, String currency, int minCoins, int maxCoins) {

    /**
     * Gewichteter Eintrag.
     *
     * @param itemId   Item-ID
     * @param weight   Gewicht ({@code > 0})
     * @param minCount minimale Anzahl
     * @param maxCount maximale Anzahl
     */
    public record Entry(String itemId, int weight, int minCount, int maxCount) {
        /** Prüft die Komponenten. */
        public Entry {
            Objects.requireNonNull(itemId, "itemId");
            if (weight < 1 || minCount < 1 || maxCount < minCount) {
                throw new IllegalArgumentException("Ungültiger Loot-Eintrag " + itemId);
            }
        }
    }

    /** Prüft die Komponenten. */
    public LootTable {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(currency, "currency");
        entries = List.copyOf(entries);
        if (rolls < 0 || entries.isEmpty() && rolls > 0 || minCoins < 0 || maxCoins < minCoins) {
            throw new IllegalArgumentException("Ungültige Loot-Tabelle " + id);
        }
    }

    /**
     * Liefert die Gewichtssumme.
     *
     * @return Summe
     */
    public int totalWeight() {
        int sum = 0;
        for (Entry e : entries) {
            sum = Math.addExact(sum, e.weight());
        }
        return sum;
    }
}
