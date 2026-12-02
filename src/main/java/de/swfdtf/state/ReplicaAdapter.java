package de.swfdtf.state;

/**
 * Vom {@link ReplicatedFieldCompiler} erzeugter, reflektionsfreier Zugriff auf die {@link Replicated}-Felder
 * einer Klasse ({@code #5035}). Feldwerte werden als vorzeichenlose Rohbits in {@code long} abgebildet
 * (Breite siehe {@link FieldType#width()}), die Felder sind in Deklarationsreihenfolge indiziert (maximal 64).
 *
 * @param <T> replizierte Klasse
 */
public interface ReplicaAdapter<T> {

    /** Primitive Feldtypen mit ihrer Breite auf dem Draht. */
    enum FieldType {
        /** {@code boolean}, 1 Byte. */
        BOOLEAN(1),
        /** {@code byte}, 1 Byte. */
        BYTE(1),
        /** {@code short}, 2 Byte. */
        SHORT(2),
        /** {@code char}, 2 Byte. */
        CHAR(2),
        /** {@code int}, 4 Byte. */
        INT(4),
        /** {@code float}, 4 Byte. */
        FLOAT(4),
        /** {@code long}, 8 Byte. */
        LONG(8),
        /** {@code double}, 8 Byte. */
        DOUBLE(8);

        private final int width;

        FieldType(int width) {
            this.width = width;
        }

        /**
         * Breite im Binärformat.
         *
         * @return Anzahl Bytes
         */
        public int width() {
            return width;
        }
    }

    /**
     * Anzahl der replizierten Felder.
     *
     * @return Feldanzahl (0–64)
     */
    int fieldCount();

    /**
     * Name des Feldes.
     *
     * @param index Feldindex
     * @return Feldname
     */
    String fieldName(int index);

    /**
     * Typ des Feldes.
     *
     * @param index Feldindex
     * @return Feldtyp
     */
    FieldType fieldType(int index);

    /**
     * Gibt an, ob das Feld nur an den Besitzer repliziert wird.
     *
     * @param index Feldindex
     * @return {@code true} bei {@code ownerOnly}
     */
    boolean ownerOnly(int index);

    /**
     * Liest alle replizierten Felder als Rohbits.
     *
     * @param source Quellobjekt
     * @param out    Zielarray der Länge {@link #fieldCount()}
     */
    void extract(T source, long[] out);

    /**
     * Schreibt Rohbits zurück in die Felder des Zielobjekts.
     *
     * @param values Rohbits (Länge {@link #fieldCount()})
     * @param target Zielobjekt
     */
    void apply(long[] values, T target);

    /**
     * Bitmaske der Felder, die sich zwischen zwei Objekten unterscheiden (Bit {@code i} = Feld {@code i}).
     *
     * @param previous bisheriger Zustand
     * @param current  neuer Zustand
     * @return Dirty-Maske
     */
    long dirtyMask(T previous, T current);
}
