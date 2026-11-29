package de.swfdtf.gameplay;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * Zentrale Registry der {@link ItemDefinition}s ({@code #4023}); Deserialisierung löst IDs hierüber auf, sodass
 * Instanzen stets dieselbe Definitionsreferenz teilen.
 */
public final class ItemRegistry {

    private final Map<String, ItemDefinition> definitions = new TreeMap<>();

    /** Erzeugt eine leere Registry. */
    public ItemRegistry() {
    }

    /**
     * Registriert eine Definition. Eine identische erneute Registrierung liefert die vorhandene Referenz.
     *
     * @param definition Definition
     * @return registrierte (kanonische) Referenz
     * @throws IllegalArgumentException wenn die ID bereits mit abweichender Definition belegt ist
     */
    public synchronized ItemDefinition register(ItemDefinition definition) {
        Objects.requireNonNull(definition, "definition");
        ItemDefinition existing = definitions.get(definition.id());
        if (existing != null) {
            if (!existing.equals(definition)) {
                throw new IllegalArgumentException("Item-ID bereits abweichend registriert: " + definition.id());
            }
            return existing;
        }
        definitions.put(definition.id(), definition);
        return definition;
    }

    /**
     * Liefert eine Definition.
     *
     * @param id Item-ID
     * @return Definition
     * @throws IllegalArgumentException wenn unbekannt
     */
    public synchronized ItemDefinition get(String id) {
        ItemDefinition def = definitions.get(id);
        if (def == null) {
            throw new IllegalArgumentException("Unbekannte Item-ID: " + id);
        }
        return def;
    }

    /**
     * Liefert, ob eine ID registriert ist.
     *
     * @param id Item-ID
     * @return {@code true}, wenn registriert
     */
    public synchronized boolean contains(String id) {
        return definitions.containsKey(id);
    }

    /**
     * Liefert alle Definitionen sortiert nach ID.
     *
     * @return unveränderliche Liste
     */
    public synchronized List<ItemDefinition> definitions() {
        return List.copyOf(new ArrayList<>(definitions.values()));
    }

    /**
     * Liefert die Anzahl der Definitionen.
     *
     * @return Anzahl
     */
    public synchronized int size() {
        return definitions.size();
    }
}
