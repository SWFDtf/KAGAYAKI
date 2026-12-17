package de.swfdtf.gameplay;

import java.util.ArrayList;
import java.util.List;

/**
 * Generisches Inventar mit atomarem Commit/Rollback-Protokoll ({@code #4024}). Bestandsänderungen laufen
 * ausschließlich über {@link InventoryTransaction}s; die Komfortmethoden {@link #tryInsert}, {@link #tryExtract}
 * und {@link #transferTo} sind alles-oder-nichts und können weder Items duplizieren noch verlieren.
 */
public interface InventoryContainer {

    /**
     * Liefert die Slot-Anzahl.
     *
     * @return Slots
     */
    int slotCount();

    /**
     * Liefert den Inhalt eines Slots.
     *
     * @param index Slot
     * @return Stapel oder {@code null}
     */
    ItemInstance slot(int index);

    /**
     * Liefert die Versionsnummer (steigt mit jedem Commit).
     *
     * @return Version
     */
    long version();

    /**
     * Beginnt eine Transaktion auf einer Arbeitskopie.
     *
     * @return offene Transaktion
     */
    InventoryTransaction begin();

    /**
     * Liefert alle belegten Slots in Slot-Reihenfolge.
     *
     * @return unveränderliche Liste
     */
    default List<ItemInstance> contents() {
        List<ItemInstance> out = new ArrayList<>();
        for (int i = 0; i < slotCount(); i++) {
            ItemInstance s = slot(i);
            if (s != null) {
                out.add(s);
            }
        }
        return List.copyOf(out);
    }

    /**
     * Zählt die Stückzahl einer Item-ID.
     *
     * @param definitionId Item-ID
     * @return Summe
     */
    default int count(String definitionId) {
        int sum = 0;
        for (ItemInstance s : contents()) {
            if (s.definition().id().equals(definitionId)) {
                sum += s.count();
            }
        }
        return sum;
    }

    /**
     * Zählt alle Stück im Inventar.
     *
     * @return Summe
     */
    default long totalQuantity() {
        long sum = 0;
        for (ItemInstance s : contents()) {
            sum += s.count();
        }
        return sum;
    }

    /**
     * Fügt einen Stapel atomar ein.
     *
     * @param stack Stapel
     * @return {@code true}, wenn vollständig eingefügt
     */
    default boolean tryInsert(ItemInstance stack) {
        try (InventoryTransaction tx = begin()) {
            if (!tx.insert(stack) || !tx.prepare()) {
                return false;
            }
            tx.commit();
            return true;
        }
    }

    /**
     * Entnimmt atomar genau {@code count} Stück.
     *
     * @param definitionId Item-ID
     * @param count        Anzahl
     * @return entnommene Teilstapel oder leere Liste
     */
    default List<ItemInstance> tryExtract(String definitionId, int count) {
        try (InventoryTransaction tx = begin()) {
            List<ItemInstance> parts = tx.extract(definitionId, count);
            if (parts.isEmpty() || !tx.prepare()) {
                return List.of();
            }
            tx.commit();
            return parts;
        }
    }

    /**
     * Spaltet atomar einen Teilstapel in einen freien Slot ab.
     *
     * @param slot   Slot
     * @param amount Anzahl
     * @return {@code true} bei Erfolg
     */
    default boolean splitStack(int slot, int amount) {
        try (InventoryTransaction tx = begin()) {
            if (!tx.split(slot, amount) || !tx.prepare()) {
                return false;
            }
            tx.commit();
            return true;
        }
    }

    /**
     * Führt kompatible Stapel aus {@code from} in {@code to} zusammen, bis {@code maxStack} erreicht ist
     * ({@code #4030}).
     *
     * @param from Quell-Slot
     * @param to   Ziel-Slot
     * @return {@code true}, wenn etwas übertragen wurde
     */
    default boolean mergeSlots(int from, int to) {
        try (InventoryTransaction tx = begin()) {
            if (!tx.merge(from, to) || !tx.prepare()) {
                return false;
            }
            tx.commit();
            return true;
        }
    }

    /**
     * Überträgt atomar {@code count} Stück in ein anderes Inventar (Zwei-Phasen-Commit). Passt nicht alles ins Ziel,
     * werden beide Seiten zurückgerollt.
     *
     * @param target       Ziel
     * @param definitionId Item-ID
     * @param count        Anzahl
     * @return {@code true}, wenn übertragen
     */
    default boolean transferTo(InventoryContainer target, String definitionId, int count) {
        if (target == this) {
            return false;
        }
        try (InventoryTransaction source = begin(); InventoryTransaction sink = target.begin()) {
            List<ItemInstance> parts = source.extract(definitionId, count);
            if (parts.isEmpty()) {
                return false;
            }
            for (ItemInstance part : parts) {
                if (!sink.insert(part)) {
                    return false;
                }
            }
            if (!source.prepare() || !sink.prepare()) {
                return false;
            }
            source.commit();
            sink.commit();
            return true;
        }
    }
}
