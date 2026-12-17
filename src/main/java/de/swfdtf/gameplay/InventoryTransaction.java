package de.swfdtf.gameplay;

import java.util.List;

/**
 * Transaktion auf einem {@link InventoryContainer} ({@code #4024}). Alle Operationen wirken zunächst nur auf eine
 * Arbeitskopie; erst {@link #commit()} übernimmt sie atomar, {@link #rollback()} verwirft sie. Jede einzelne
 * Operation ist ihrerseits alles-oder-nichts. Für Transaktionen über mehrere Container gilt das Zwei-Phasen-Protokoll
 * {@link #prepare()} (alle) → {@link #commit()} (alle).
 */
public interface InventoryTransaction extends AutoCloseable {

    /**
     * Fügt einen Stapel vollständig ein (zuerst auf passende Stapel, dann in freie Slots).
     *
     * @param stack Stapel
     * @return {@code true}, wenn alles Platz fand; sonst bleibt die Arbeitskopie unverändert
     */
    boolean insert(ItemInstance stack);

    /**
     * Entnimmt genau {@code count} Stück einer Item-ID.
     *
     * @param definitionId Item-ID
     * @param count        Anzahl ({@code > 0})
     * @return entnommene Teilstapel oder leere Liste, wenn nicht genug vorhanden ist (dann unverändert)
     */
    List<ItemInstance> extract(String definitionId, int count);

    /**
     * Spaltet {@code amount} Stück eines Slots in einen freien Slot ab (neue UUID).
     *
     * @param slot   Quell-Slot
     * @param amount Anzahl ({@code 1..count-1})
     * @return {@code true} bei Erfolg; sonst unverändert
     */
    boolean split(int slot, int amount);

    /**
     * Führt den Stapel aus {@code from} in {@code to} zusammen, soweit er bis {@code maxStack} passt ({@code #4030}).
     * Nur Stapel mit gleicher Definition, Haltbarkeit und Daten ({@link ItemInstance#stacksWith}) werden verbunden;
     * der Rest bleibt im Quell-Slot. Die Standardimplementierung unterstützt das nicht.
     *
     * @param from Quell-Slot
     * @param to   Ziel-Slot
     * @return {@code true}, wenn mindestens ein Stück übertragen wurde; sonst unverändert
     * @throws UnsupportedOperationException wenn die Implementierung Zusammenführen nicht unterstützt
     */
    default boolean merge(int from, int to) {
        throw new UnsupportedOperationException("merge wird von dieser Transaktion nicht unterstützt");
    }

    /**
     * Prüft, ob die Transaktion übernommen werden kann (keine konkurrierende Änderung seit {@code begin}).
     *
     * @return {@code true}, wenn {@link #commit()} gelingen wird
     */
    boolean prepare();

    /**
     * Übernimmt die Arbeitskopie atomar.
     *
     * @throws IllegalStateException wenn die Transaktion nicht offen ist oder der Container zwischenzeitlich
     *                               geändert wurde
     */
    void commit();

    /** Verwirft die Arbeitskopie (idempotent). */
    void rollback();

    /**
     * Liefert, ob die Transaktion noch offen ist.
     *
     * @return {@code true}, wenn weder übernommen noch verworfen
     */
    boolean isOpen();

    /** Verwirft eine noch offene Transaktion. */
    @Override
    default void close() {
        if (isOpen()) {
            rollback();
        }
    }
}
