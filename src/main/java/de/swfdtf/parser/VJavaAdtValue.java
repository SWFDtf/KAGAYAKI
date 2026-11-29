package de.swfdtf.parser;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * Laufzeitwert eines algebraischen Datentyps der vJava-Kernsprache ({@code #1023}): unveränderlicher
 * {@code record}, veränderlicher {@code struct} oder Variante eines (parametrisierten) Summen-{@code enum}.
 *
 * <p>{@link #equals(Object)} und {@link #hashCode()} sind strukturell (Typ, Konstruktor und rekursiv alle Felder),
 * sodass verschachtelte Werte wie {@code Some(Circle(Point(1, 2), 3.0))} als Map-Schlüssel und in {@code ==}
 * vergleichbar sind. Structs vergleichen ebenfalls strukturell; als Hash-Schlüssel sollten sie daher nach dem
 * Einfügen nicht mehr verändert werden.</p>
 */
public final class VJavaAdtValue {

    /** Art des Werts. */
    public enum Kind {
        /** Unveränderlicher Value-Record. */
        RECORD,
        /** Veränderlicher Struct. */
        STRUCT,
        /** Enum-Variante. */
        ENUM_VARIANT
    }

    /**
     * Konstruktor-Beschreibung (pro Record/Variante genau eine Instanz je Programm).
     *
     * @param kind       Art
     * @param typeName   qualifizierter Typname ({@code modul.Typ})
     * @param ctorName   Konstruktor- bzw. Variantenname
     * @param fieldNames Feldnamen in Deklarationsreihenfolge
     */
    public record Descriptor(Kind kind, String typeName, String ctorName, List<String> fieldNames) {
        /**
         * Kopiert die Feldnamen.
         *
         * @param kind       Art
         * @param typeName   Typname
         * @param ctorName   Konstruktorname
         * @param fieldNames Feldnamen
         */
        public Descriptor {
            Objects.requireNonNull(kind, "kind");
            fieldNames = List.copyOf(fieldNames);
        }

        /**
         * Liefert den Index eines Felds.
         *
         * @param field Feldname
         * @return Index oder {@code -1}
         */
        public int indexOf(String field) {
            return fieldNames.indexOf(field);
        }
    }

    private final Descriptor descriptor;
    private final Object[] fields;

    /**
     * Erzeugt einen Wert.
     *
     * @param descriptor Konstruktor-Beschreibung
     * @param fields     Feldwerte (werden kopiert)
     * @throws IllegalArgumentException bei falscher Feldanzahl
     */
    public VJavaAdtValue(Descriptor descriptor, Object... fields) {
        this.descriptor = Objects.requireNonNull(descriptor, "descriptor");
        if (fields.length != descriptor.fieldNames().size()) {
            throw new IllegalArgumentException(descriptor.ctorName() + " erwartet "
                    + descriptor.fieldNames().size() + " Felder, erhalten " + fields.length);
        }
        this.fields = fields.clone();
    }

    /**
     * Liefert die Konstruktor-Beschreibung.
     *
     * @return Beschreibung
     */
    public Descriptor descriptor() {
        return descriptor;
    }

    /**
     * Liefert den Konstruktor- bzw. Variantennamen.
     *
     * @return Name
     */
    public String ctorName() {
        return descriptor.ctorName();
    }

    /**
     * Liefert die Anzahl der Felder.
     *
     * @return Feldanzahl
     */
    public int arity() {
        return fields.length;
    }

    /**
     * Liefert ein Feld per Index.
     *
     * @param index Index
     * @return Feldwert
     */
    public Object get(int index) {
        return fields[index];
    }

    /**
     * Liefert ein Feld per Name.
     *
     * @param field Feldname
     * @return Feldwert
     * @throws IllegalArgumentException bei unbekanntem Feld
     */
    public Object get(String field) {
        int i = descriptor.indexOf(field);
        if (i < 0) {
            throw new IllegalArgumentException(descriptor.ctorName() + " hat kein Feld '" + field + "'");
        }
        return fields[i];
    }

    /**
     * Setzt ein Feld eines Structs.
     *
     * @param field Feldname
     * @param value neuer Wert
     * @throws UnsupportedOperationException bei Records und Enum-Varianten
     * @throws IllegalArgumentException      bei unbekanntem Feld
     */
    public void set(String field, Object value) {
        if (descriptor.kind() != Kind.STRUCT) {
            throw new UnsupportedOperationException(descriptor.ctorName() + " ist unveränderlich");
        }
        int i = descriptor.indexOf(field);
        if (i < 0) {
            throw new IllegalArgumentException(descriptor.ctorName() + " hat kein Feld '" + field + "'");
        }
        fields[i] = value;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof VJavaAdtValue other)) {
            return false;
        }
        return descriptor.typeName().equals(other.descriptor.typeName())
                && descriptor.ctorName().equals(other.descriptor.ctorName())
                && Arrays.deepEquals(fields, other.fields);
    }

    @Override
    public int hashCode() {
        return 31 * (31 * descriptor.typeName().hashCode() + descriptor.ctorName().hashCode())
                + Arrays.deepHashCode(fields);
    }

    @Override
    public String toString() {
        if (fields.length == 0) {
            return descriptor.ctorName();
        }
        StringBuilder sb = new StringBuilder(descriptor.ctorName()).append('(');
        for (int i = 0; i < fields.length; i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append(descriptor.fieldNames().get(i)).append('=').append(fields[i]);
        }
        return sb.append(')').toString();
    }
}
