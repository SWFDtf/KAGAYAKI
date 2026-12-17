package de.swfdtf.gameplay;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Referenzimplementierung von {@link InventoryContainer} mit fester Slot-Anzahl, Stapelgrenzen aus der
 * {@link ItemDefinition} und optionaler Gewichtsgrenze ({@code #4024}). Transaktionen arbeiten auf einer flachen
 * Kopie des Slot-Arrays (Instanzen sind unveränderlich) und werden per optimistischer Versionsprüfung übernommen.
 * Nicht thread-sicher.
 */
public final class SlotInventory implements InventoryContainer {

    private ItemInstance[] slots;
    private final double maxWeight;
    private final Supplier<UUID> idSource;
    private long version;

    /**
     * Erzeugt ein Inventar ohne Gewichtsgrenze.
     *
     * @param slotCount Slot-Anzahl
     * @param idSource  Quelle für UUIDs abgespaltener Teilstapel (für Determinismus z. B.
     *                  {@link SeededRandom#nextUuid()})
     */
    public SlotInventory(int slotCount, Supplier<UUID> idSource) {
        this(slotCount, Double.POSITIVE_INFINITY, idSource);
    }

    /**
     * Erzeugt ein Inventar.
     *
     * @param slotCount Slot-Anzahl ({@code > 0})
     * @param maxWeight Gewichtsgrenze ({@code > 0}, {@link Double#POSITIVE_INFINITY} = keine)
     * @param idSource  Quelle für UUIDs abgespaltener Teilstapel
     */
    public SlotInventory(int slotCount, double maxWeight, Supplier<UUID> idSource) {
        if (slotCount < 1) {
            throw new IllegalArgumentException("slotCount muss > 0 sein");
        }
        if (!(maxWeight > 0.0)) {
            throw new IllegalArgumentException("maxWeight muss > 0 sein");
        }
        this.slots = new ItemInstance[slotCount];
        this.maxWeight = maxWeight;
        this.idSource = Objects.requireNonNull(idSource, "idSource");
    }

    @Override
    public int slotCount() {
        return slots.length;
    }

    @Override
    public ItemInstance slot(int index) {
        return slots[index];
    }

    @Override
    public long version() {
        return version;
    }

    /**
     * Liefert das aktuelle Gesamtgewicht.
     *
     * @return Gewicht
     */
    public double weight() {
        return weightOf(slots);
    }

    @Override
    public InventoryTransaction begin() {
        return new Tx();
    }

    private static double weightOf(ItemInstance[] array) {
        double w = 0.0;
        for (ItemInstance s : array) {
            if (s != null) {
                w += s.weight();
            }
        }
        return w;
    }

    private final class Tx implements InventoryTransaction {
        private final long baseVersion = version;
        private ItemInstance[] working = slots.clone();
        private boolean open = true;

        @Override
        public boolean insert(ItemInstance stack) {
            requireOpen();
            Objects.requireNonNull(stack, "stack");
            ItemInstance[] next = working.clone();
            int remaining = stack.count();
            int max = stack.definition().maxStack();
            for (int i = 0; i < next.length && remaining > 0; i++) {
                ItemInstance s = next[i];
                if (s != null && s.stacksWith(stack) && s.count() < max) {
                    int moved = Math.min(max - s.count(), remaining);
                    next[i] = s.withCount(s.count() + moved);
                    remaining -= moved;
                }
            }
            if (remaining > 0) {
                int free = firstFree(next);
                if (free < 0) {
                    return false;
                }
                next[free] = stack.withCount(remaining);
            }
            if (weightOf(next) > maxWeight) {
                return false;
            }
            working = next;
            return true;
        }

        @Override
        public List<ItemInstance> extract(String definitionId, int count) {
            requireOpen();
            if (count < 1) {
                throw new IllegalArgumentException("count muss > 0 sein");
            }
            int available = 0;
            for (ItemInstance s : working) {
                if (s != null && s.definition().id().equals(definitionId)) {
                    available += s.count();
                }
            }
            if (available < count) {
                return List.of();
            }
            ItemInstance[] next = working.clone();
            List<ItemInstance> parts = new ArrayList<>();
            int remaining = count;
            for (int i = next.length - 1; i >= 0 && remaining > 0; i--) {
                ItemInstance s = next[i];
                if (s == null || !s.definition().id().equals(definitionId)) {
                    continue;
                }
                if (s.count() <= remaining) {
                    parts.add(s);
                    remaining -= s.count();
                    next[i] = null;
                } else {
                    parts.add(s.copyAs(idSource.get(), remaining));
                    next[i] = s.withCount(s.count() - remaining);
                    remaining = 0;
                }
            }
            working = next;
            return List.copyOf(parts);
        }

        @Override
        public boolean split(int slot, int amount) {
            requireOpen();
            if (slot < 0 || slot >= working.length) {
                return false;
            }
            ItemInstance s = working[slot];
            if (s == null || amount < 1 || amount >= s.count()) {
                return false;
            }
            int free = firstFree(working);
            if (free < 0) {
                return false;
            }
            ItemInstance[] next = working.clone();
            next[slot] = s.withCount(s.count() - amount);
            next[free] = s.copyAs(idSource.get(), amount);
            working = next;
            return true;
        }

        @Override
        public boolean merge(int from, int to) {
            requireOpen();
            if (from == to || from < 0 || to < 0 || from >= working.length || to >= working.length) {
                return false;
            }
            ItemInstance src = working[from];
            ItemInstance dst = working[to];
            if (src == null || dst == null || !dst.stacksWith(src)) {
                return false;
            }
            int moved = Math.min(dst.definition().maxStack() - dst.count(), src.count());
            if (moved <= 0) {
                return false;
            }
            ItemInstance[] next = working.clone();
            next[to] = dst.withCount(dst.count() + moved);
            next[from] = src.count() == moved ? null : src.withCount(src.count() - moved);
            working = next;
            return true;
        }

        @Override
        public boolean prepare() {
            requireOpen();
            return version == baseVersion;
        }

        @Override
        public void commit() {
            requireOpen();
            if (version != baseVersion) {
                throw new IllegalStateException("Inventar wurde seit Transaktionsbeginn geändert");
            }
            slots = working;
            version++;
            open = false;
        }

        @Override
        public void rollback() {
            open = false;
            working = null;
        }

        @Override
        public boolean isOpen() {
            return open;
        }

        private void requireOpen() {
            if (!open) {
                throw new IllegalStateException("Transaktion ist nicht mehr offen");
            }
        }

        private int firstFree(ItemInstance[] array) {
            for (int i = 0; i < array.length; i++) {
                if (array[i] == null) {
                    return i;
                }
            }
            return -1;
        }
    }
}
