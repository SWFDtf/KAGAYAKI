package de.swfdtf.gameplay;

import java.util.Objects;
import java.util.UUID;

/**
 * Unveränderliche Item-Instanz ({@code #4023}): UUID, Stapelgröße, Haltbarkeit und benutzerdefinierte
 * Affix-/NBT-Daten. Die statischen Eigenschaften stehen ausschließlich in der referenzierten {@link ItemDefinition}.
 */
public final class ItemInstance {

    /** Haltbarkeitswert für „keine Haltbarkeit“. */
    public static final int NO_DURABILITY = -1;

    private final UUID uuid;
    private final ItemDefinition definition;
    private final int count;
    private final int durability;
    private final TagValue.CompoundTag data;

    /**
     * Erzeugt eine Instanz.
     *
     * @param uuid       eindeutige Instanz-ID
     * @param definition Definition (Referenz aus der {@link ItemRegistry})
     * @param count      Stapelgröße ({@code 1..maxStack})
     * @param durability Haltbarkeit ({@code >= 0} oder {@link #NO_DURABILITY})
     * @param data       benutzerdefinierte Daten ({@code null} = leer)
     */
    public ItemInstance(UUID uuid, ItemDefinition definition, int count, int durability, TagValue.CompoundTag data) {
        this.uuid = Objects.requireNonNull(uuid, "uuid");
        this.definition = Objects.requireNonNull(definition, "definition");
        if (count < 1 || count > definition.maxStack()) {
            throw new IllegalArgumentException("count " + count + " außerhalb 1.." + definition.maxStack()
                    + " für " + definition.id());
        }
        if (durability < NO_DURABILITY) {
            throw new IllegalArgumentException("durability ungültig: " + durability);
        }
        this.count = count;
        this.durability = durability;
        this.data = data == null ? TagValue.CompoundTag.EMPTY : data;
    }

    /**
     * Erzeugt eine Instanz ohne Haltbarkeit und Zusatzdaten.
     *
     * @param uuid       Instanz-ID
     * @param definition Definition
     * @param count      Stapelgröße
     * @return Instanz
     */
    public static ItemInstance of(UUID uuid, ItemDefinition definition, int count) {
        return new ItemInstance(uuid, definition, count, NO_DURABILITY, null);
    }

    /**
     * Liefert die Instanz-ID.
     *
     * @return UUID
     */
    public UUID uuid() {
        return uuid;
    }

    /**
     * Liefert die geteilte Definition.
     *
     * @return Definition
     */
    public ItemDefinition definition() {
        return definition;
    }

    /**
     * Liefert die Stapelgröße.
     *
     * @return Anzahl
     */
    public int count() {
        return count;
    }

    /**
     * Liefert die Haltbarkeit.
     *
     * @return Haltbarkeit oder {@link #NO_DURABILITY}
     */
    public int durability() {
        return durability;
    }

    /**
     * Liefert die benutzerdefinierten Daten.
     *
     * @return Verbund (nie {@code null})
     */
    public TagValue.CompoundTag data() {
        return data;
    }

    /**
     * Liefert das Gesamtgewicht des Stapels.
     *
     * @return {@code count · baseWeight}
     */
    public double weight() {
        return count * definition.baseWeight();
    }

    /**
     * Liefert eine Kopie mit anderer Stapelgröße (gleiche UUID).
     *
     * @param newCount neue Anzahl
     * @return Instanz
     */
    public ItemInstance withCount(int newCount) {
        return new ItemInstance(uuid, definition, newCount, durability, data);
    }

    /**
     * Liefert eine Kopie mit anderer Haltbarkeit.
     *
     * @param newDurability neue Haltbarkeit
     * @return Instanz
     */
    public ItemInstance withDurability(int newDurability) {
        return new ItemInstance(uuid, definition, count, newDurability, data);
    }

    /**
     * Liefert eine Kopie mit gesetztem Datenfeld.
     *
     * @param key   Schlüssel
     * @param value Wert
     * @return Instanz
     */
    public ItemInstance withData(String key, TagValue value) {
        return new ItemInstance(uuid, definition, count, durability, data.with(key, value));
    }

    /**
     * Liefert eine Kopie mit neuer UUID (z. B. für abgespaltene Teilstapel).
     *
     * @param newUuid neue UUID
     * @param newCount Anzahl
     * @return Instanz
     */
    public ItemInstance copyAs(UUID newUuid, int newCount) {
        return new ItemInstance(newUuid, definition, newCount, durability, data);
    }

    /**
     * Prüft, ob zwei Instanzen zu einem Stapel zusammengeführt werden dürfen (gleiche Definition, Haltbarkeit und
     * Daten, {@code maxStack > 1}).
     *
     * @param other andere Instanz
     * @return {@code true}, wenn stapelbar
     */
    public boolean stacksWith(ItemInstance other) {
        return definition.maxStack() > 1 && definition.equals(other.definition)
                && durability == other.durability && data.equals(other.data);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof ItemInstance other && uuid.equals(other.uuid) && definition.equals(other.definition)
                && count == other.count && durability == other.durability && data.equals(other.data);
    }

    @Override
    public int hashCode() {
        return Objects.hash(uuid, definition.id(), count, durability, data);
    }

    @Override
    public String toString() {
        return definition.id() + "x" + count + "[" + uuid + "]";
    }
}
