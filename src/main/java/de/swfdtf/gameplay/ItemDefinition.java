package de.swfdtf.gameplay;

import java.util.Collections;
import java.util.Objects;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;

/**
 * Statische, unveränderliche Item-Definition ({@code #4023}); wird von beliebig vielen {@link ItemInstance}s geteilt
 * und zentral in der {@link ItemRegistry} verwaltet.
 *
 * @param id         eindeutige ID (z. B. {@code "sword.iron"})
 * @param category   Grundtyp
 * @param maxStack   maximale Stapelgröße ({@code >= 1})
 * @param baseWeight Basisgewicht je Stück ({@code >= 0})
 * @param tags       Tags (unveränderlich, sortiert)
 */
public record ItemDefinition(String id, ItemCategory category, int maxStack, double baseWeight, Set<String> tags) {

    /** Prüft die Komponenten und friert die Tags sortiert ein. */
    public ItemDefinition {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(category, "category");
        if (id.isBlank()) {
            throw new IllegalArgumentException("id darf nicht leer sein");
        }
        if (maxStack < 1) {
            throw new IllegalArgumentException("maxStack muss >= 1 sein: " + maxStack);
        }
        if (!(baseWeight >= 0.0) || Double.isInfinite(baseWeight)) {
            throw new IllegalArgumentException("baseWeight muss endlich und >= 0 sein: " + baseWeight);
        }
        SortedSet<String> sorted = new TreeSet<>(tags == null ? Set.of() : tags);
        tags = Collections.unmodifiableSortedSet(sorted);
    }

    /**
     * Liefert, ob die Definition ein Tag trägt.
     *
     * @param tag Tag
     * @return {@code true}, wenn vorhanden
     */
    public boolean hasTag(String tag) {
        return tags.contains(tag);
    }
}
