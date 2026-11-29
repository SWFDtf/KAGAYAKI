package de.swfdtf.ecs;

import java.util.Objects;

/**
 * Beschreibung eines plain-old-data-Komponententyps mit fester Byte-Größe ({@code #3423}).
 *
 * <p>Die {@code id} (0..63) ist zugleich die Bitposition in der 64-Bit-Archetype-Maske. Instanzen werden
 * über {@link EcsWorld#component(String, int)} in deterministischer Registrierungsreihenfolge vergeben.</p>
 *
 * <p>Typen mit {@code floatColumn == true} (registriert über {@link EcsWorld#floatComponent(String, int)})
 * bestehen nur aus {@code float}-Feldern und liegen je Chunk in einer zusammenhängenden Heap-{@code float[]}-Spalte
 * statt im Off-Heap-Puffer: Auf Java 21 vektorisiert C2 Schleifen über zwei {@code float[]} zuverlässig, über
 * Direct-Buffer mit laufzeitabhängigen Spalten-Offsets dagegen nicht (P0-Welle 9b).</p>
 *
 * @param id          Bitposition in der Archetype-Maske ({@code 0..MAX_COMPONENT_TYPES-1})
 * @param name        eindeutiger Name (z. B. {@code "Position"}), wird von {@link Read}/{@link Write} referenziert
 * @param sizeBytes   Größe einer Komponenteninstanz in Bytes ({@code 1..MAX_SIZE_BYTES})
 * @param floatColumn {@code true}, wenn die Komponente in einer Heap-{@code float[]}-Spalte gespeichert wird
 */
public record ComponentType(int id, String name, int sizeBytes, boolean floatColumn) {

    /** Maximale Anzahl Komponententypen pro Welt (Bits der Archetype-Maske). */
    public static final int MAX_COMPONENT_TYPES = Long.SIZE;

    /** Maximale Größe einer Komponente in Bytes. */
    public static final int MAX_SIZE_BYTES = 1024;

    /**
     * Validiert die Komponentenbeschreibung.
     *
     * @param id        Bitposition
     * @param name      Name
     * @param sizeBytes Größe in Bytes
     * @param floatColumn Heap-{@code float[]}-Spalte statt Off-Heap-Spalte
     * @throws IllegalArgumentException bei Wertebereichsverletzung, leerem Namen oder einer Float-Spalten-Größe,
     *                                  die kein Vielfaches von 4 Bytes ist
     */
    public ComponentType {
        Objects.requireNonNull(name, "name must not be null");
        if (name.isBlank()) {
            throw new IllegalArgumentException("name must not be blank");
        }
        if (id < 0 || id >= MAX_COMPONENT_TYPES) {
            throw new IllegalArgumentException("id must be in [0, " + MAX_COMPONENT_TYPES + ")");
        }
        if (sizeBytes < 1 || sizeBytes > MAX_SIZE_BYTES) {
            throw new IllegalArgumentException("sizeBytes must be in [1, " + MAX_SIZE_BYTES + "]");
        }
        if (floatColumn && sizeBytes % Float.BYTES != 0) {
            throw new IllegalArgumentException("float column components need a multiple of 4 bytes");
        }
    }

    /**
     * Erzeugt einen Off-Heap-Komponententyp ({@code floatColumn == false}).
     *
     * @param id        Bitposition
     * @param name      Name
     * @param sizeBytes Größe in Bytes
     * @throws IllegalArgumentException bei Wertebereichsverletzung oder leerem Namen
     */
    public ComponentType(int id, String name, int sizeBytes) {
        this(id, name, sizeBytes, false);
    }

    /**
     * Liefert die Anzahl {@code float}-Felder je Komponenteninstanz ({@code sizeBytes / 4}).
     *
     * @return Floats je Instanz
     */
    public int floatCount() {
        return sizeBytes / Float.BYTES;
    }

    /**
     * Liefert das Masken-Bit dieses Typs.
     *
     * @return {@code 1L << id}
     */
    public long bit() {
        return 1L << id;
    }

    /**
     * Bildet die Archetype-Maske aus mehreren Typen.
     *
     * @param types Komponententypen
     * @return ODER-verknüpfte Maske
     */
    public static long maskOf(ComponentType... types) {
        long mask = 0L;
        for (ComponentType type : types) {
            mask |= type.bit();
        }
        return mask;
    }
}
