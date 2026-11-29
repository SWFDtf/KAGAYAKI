package de.swfdtf.ai;

/**
 * Typisiertes, vorab registriertes Key-Handle der Blackboard-Registry ({@code #4423}). Der generische Typ sorgt zur
 * Compile-Zeit für Typsicherheit; {@link #id()} ist ein dichter Index, über den Zugriffe in O(1) erfolgen.
 *
 * @param <T> Werttyp
 */
public final class BlackboardKey<T> {

    private final int id;
    private final String name;
    private final Class<T> type;
    private final BlackboardScope scope;
    private final T defaultValue;

    BlackboardKey(int id, String name, Class<T> type, BlackboardScope scope, T defaultValue) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.scope = scope;
        this.defaultValue = defaultValue;
    }

    /**
     * Dichter Index innerhalb der Registry.
     *
     * @return Index
     */
    public int id() {
        return id;
    }

    /**
     * Name des Schlüssels.
     *
     * @return Name
     */
    public String name() {
        return name;
    }

    /**
     * Werttyp.
     *
     * @return Klasse
     */
    public Class<T> type() {
        return type;
    }

    /**
     * Heimat-Scope, in dem der Wert gespeichert wird.
     *
     * @return Scope
     */
    public BlackboardScope scope() {
        return scope;
    }

    /**
     * Vorgabewert, solange kein Wert gesetzt ist.
     *
     * @return Vorgabe (kann {@code null} sein)
     */
    public T defaultValue() {
        return defaultValue;
    }

    /**
     * Bitmaske dieses Schlüssels für Change-Listener (Wortindex {@code id >>> 6}).
     *
     * @return Bit innerhalb seines Maskenworts
     */
    public long maskBit() {
        return 1L << (id & 63);
    }

    @Override
    public String toString() {
        return name + ":" + type.getSimpleName() + "@" + scope;
    }
}
