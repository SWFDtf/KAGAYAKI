package de.swfdtf.gameplay;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * Typisierter, unveränderlicher NBT-artiger Wert für Affixe und benutzerdefinierte Instanzdaten ({@code #4023}).
 */
public sealed interface TagValue
        permits TagValue.BoolTag, TagValue.IntTag, TagValue.LongTag, TagValue.DoubleTag, TagValue.StringTag,
        TagValue.ListTag, TagValue.CompoundTag {

    /**
     * Wahrheitswert.
     *
     * @param value Wert
     */
    record BoolTag(boolean value) implements TagValue {
    }

    /**
     * 32-Bit-Ganzzahl.
     *
     * @param value Wert
     */
    record IntTag(int value) implements TagValue {
    }

    /**
     * 64-Bit-Ganzzahl.
     *
     * @param value Wert
     */
    record LongTag(long value) implements TagValue {
    }

    /**
     * Gleitkommazahl (bitgenau serialisiert).
     *
     * @param value Wert
     */
    record DoubleTag(double value) implements TagValue {
    }

    /**
     * Zeichenkette.
     *
     * @param value Wert
     */
    record StringTag(String value) implements TagValue {
        /** Prüft den Wert. */
        public StringTag {
            Objects.requireNonNull(value, "value");
        }
    }

    /**
     * Geordnete Liste.
     *
     * @param values Elemente
     */
    record ListTag(List<TagValue> values) implements TagValue {
        /** Kopiert die Elemente unveränderlich. */
        public ListTag {
            values = List.copyOf(values);
        }
    }

    /**
     * Schlüssel/Wert-Verbund mit sortierten Schlüsseln.
     *
     * @param values Einträge
     */
    record CompoundTag(SortedMap<String, TagValue> values) implements TagValue {
        /** Leerer Verbund. */
        public static final CompoundTag EMPTY = new CompoundTag(new TreeMap<>());

        /** Kopiert die Einträge unveränderlich und sortiert. */
        public CompoundTag {
            TreeMap<String, TagValue> copy = new TreeMap<>();
            for (Map.Entry<String, TagValue> e : values.entrySet()) {
                copy.put(Objects.requireNonNull(e.getKey(), "key"), Objects.requireNonNull(e.getValue(), "value"));
            }
            values = Collections.unmodifiableSortedMap(copy);
        }

        /**
         * Liefert einen Verbund mit gesetztem Eintrag.
         *
         * @param key   Schlüssel
         * @param value Wert
         * @return neuer Verbund
         */
        public CompoundTag with(String key, TagValue value) {
            TreeMap<String, TagValue> copy = new TreeMap<>(values);
            copy.put(key, value);
            return new CompoundTag(copy);
        }

        /**
         * Liefert einen Eintrag.
         *
         * @param key Schlüssel
         * @return Wert oder {@code null}
         */
        public TagValue get(String key) {
            return values.get(key);
        }
    }

    /**
     * Kurzform für {@link IntTag}.
     *
     * @param value Wert
     * @return Tag
     */
    static TagValue of(int value) {
        return new IntTag(value);
    }

    /**
     * Kurzform für {@link LongTag}.
     *
     * @param value Wert
     * @return Tag
     */
    static TagValue of(long value) {
        return new LongTag(value);
    }

    /**
     * Kurzform für {@link DoubleTag}.
     *
     * @param value Wert
     * @return Tag
     */
    static TagValue of(double value) {
        return new DoubleTag(value);
    }

    /**
     * Kurzform für {@link BoolTag}.
     *
     * @param value Wert
     * @return Tag
     */
    static TagValue of(boolean value) {
        return new BoolTag(value);
    }

    /**
     * Kurzform für {@link StringTag}.
     *
     * @param value Wert
     * @return Tag
     */
    static TagValue of(String value) {
        return new StringTag(value);
    }
}
