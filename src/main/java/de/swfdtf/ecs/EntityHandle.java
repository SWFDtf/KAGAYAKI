package de.swfdtf.ecs;

/**
 * Bit-Layout und Hilfsfunktionen für 64-Bit-Entity-Handles ({@code #3422}).
 *
 * <pre>
 *  63      56 55                 32 31                              0
 * +----------+---------------------+---------------------------------+
 * |  Flags   |  Generation (24 Bit)|        Index (32 Bit)           |
 * +----------+---------------------+---------------------------------+
 * </pre>
 *
 * <p>Handles sind reine {@code long}-Werte (keine Objekte, kein GC-Druck). Die Generation 0 wird nie
 * vergeben, daher ist {@link #NULL} nie lebendig.</p>
 */
public final class EntityHandle {

    /** Ungültiges Null-Handle. */
    public static final long NULL = 0L;

    /** Größte darstellbare Generation (24 Bit). */
    public static final int MAX_GENERATION = (1 << 24) - 1;

    /** Größter Flag-Wert (8 Bit). */
    public static final int MAX_FLAGS = 0xFF;

    /** Flag für vorläufige Handles aus einem {@link CommandBuffer} (vor dem Sync-Point-Flush). */
    public static final int FLAG_DEFERRED = 0x80;

    private static final long INDEX_MASK = 0xFFFF_FFFFL;
    private static final int GENERATION_SHIFT = 32;
    private static final int FLAGS_SHIFT = 56;

    private EntityHandle() {
    }

    /**
     * Packt Index, Generation und Flags in ein Handle.
     *
     * @param index      Slot-Index (nicht negativ)
     * @param generation Generation ({@code 0..MAX_GENERATION})
     * @param flags      Flags ({@code 0..MAX_FLAGS})
     * @return gepacktes Handle
     * @throws IllegalArgumentException bei Wertebereichsverletzung
     */
    public static long pack(int index, int generation, int flags) {
        if (index < 0) {
            throw new IllegalArgumentException("index must be >= 0");
        }
        if (generation < 0 || generation > MAX_GENERATION) {
            throw new IllegalArgumentException("generation out of range");
        }
        if (flags < 0 || flags > MAX_FLAGS) {
            throw new IllegalArgumentException("flags out of range");
        }
        return ((long) flags << FLAGS_SHIFT) | ((long) generation << GENERATION_SHIFT) | (index & INDEX_MASK);
    }

    /**
     * Liefert den Slot-Index.
     *
     * @param handle Handle
     * @return Index (untere 32 Bit)
     */
    public static int index(long handle) {
        return (int) (handle & INDEX_MASK);
    }

    /**
     * Liefert die Generation.
     *
     * @param handle Handle
     * @return Generation (24 Bit)
     */
    public static int generation(long handle) {
        return (int) ((handle >>> GENERATION_SHIFT) & MAX_GENERATION);
    }

    /**
     * Liefert die Flags.
     *
     * @param handle Handle
     * @return Flags (8 Bit)
     */
    public static int flags(long handle) {
        return (int) (handle >>> FLAGS_SHIFT) & MAX_FLAGS;
    }

    /**
     * Ersetzt die Flags eines Handles; Index und Generation bleiben unverändert.
     *
     * @param handle Handle
     * @param flags  neue Flags ({@code 0..MAX_FLAGS})
     * @return neues Handle
     * @throws IllegalArgumentException bei Wertebereichsverletzung
     */
    public static long withFlags(long handle, int flags) {
        return pack(index(handle), generation(handle), flags);
    }

    /**
     * Prüft, ob das Handle ein vorläufiges {@link CommandBuffer}-Handle ist.
     *
     * @param handle Handle
     * @return {@code true}, wenn {@link #FLAG_DEFERRED} gesetzt ist
     */
    public static boolean isDeferred(long handle) {
        return (flags(handle) & FLAG_DEFERRED) != 0;
    }

    /**
     * Formatiert ein Handle lesbar.
     *
     * @param handle Handle
     * @return Text der Form {@code Entity(index:generation[/flags])}
     */
    public static String format(long handle) {
        int flags = flags(handle);
        return "Entity(" + index(handle) + ":" + generation(handle)
                + (flags == 0 ? "" : "/0x" + Integer.toHexString(flags)) + ")";
    }
}
