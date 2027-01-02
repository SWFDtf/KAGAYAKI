package de.swfdtf.ecs;

import java.util.Objects;

/**
 * Typ-Deskriptor einer unveränderlichen Shared-Component ({@code #3455}), die als Chunk-/Archetype-Metadaten
 * statt pro Entity-Zeile gespeichert wird (z. B. {@link MeshMaterialKey}, {@link RenderLayer}).
 *
 * <p>Entities mit demselben Wert (gleicher {@code hashCode} und {@code equals}) landen im selben {@link Archetype}
 * und damit in denselben {@link ArchetypeChunk}s, was automatisches Instancing-Batching ohne per-Entity-Sortierung
 * ermöglicht.</p>
 *
 * @param <T>       unveränderlicher Werttyp (z. B. Record)
 * @param id        eindeutige Typ-ID innerhalb einer {@link EcsWorld}
 * @param name      eindeutiger Name
 * @param valueType Laufzeitklasse des Werttyps
 */
public record SharedComponentType<T>(int id, String name, Class<T> valueType) {

    /**
     * Validiert die Shared-Component-Beschreibung.
     *
     * @param id        Typ-ID (&ge; 0)
     * @param name      nicht-leerer Name
     * @param valueType Wertklasse
     * @throws IllegalArgumentException bei ungültiger ID oder leerem Namen
     */
    public SharedComponentType {
        Objects.requireNonNull(name, "name must not be null");
        Objects.requireNonNull(valueType, "valueType must not be null");
        if (name.isBlank()) {
            throw new IllegalArgumentException("name must not be blank");
        }
        if (id < 0) {
            throw new IllegalArgumentException("id must be >= 0");
        }
    }

    /**
     * Prüft und wandelt einen Wert in den Zieltyp {@code T}.
     *
     * @param value Wert (darf nicht {@code null} sein)
     * @return typisierter Wert
     * @throws IllegalArgumentException wenn der Wert nicht vom Typ {@link #valueType()} ist
     */
    public T cast(Object value) {
        Objects.requireNonNull(value, "shared component value must not be null");
        if (!valueType.isInstance(value)) {
            throw new IllegalArgumentException("expected " + valueType.getName() + " for shared component "
                    + name + ", got " + value.getClass().getName());
        }
        return valueType.cast(value);
    }
}
