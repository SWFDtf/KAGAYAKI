package de.swfdtf.ecs;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicIntegerArray;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Generationelle Entity-ID-Registry mit lock-freier Recycling-Queue ({@code #3422}).
 *
 * <p>Pro Slot wird ein Zustandswort {@code (generation << 1) | aliveBit} gehalten. {@link #isAlive(long)} ist
 * ein einziger Array-Zugriff mit Vergleich (O(1)). Freigegebene Slots landen in einem lock-freien
 * Treiber-Stack mit ABA-Tag; ein Slot, dessen Generation das 24-Bit-Maximum erreicht, wird dauerhaft
 * stillgelegt, statt überzulaufen — dadurch können veraltete Handles <b>nie</b> fälschlich als lebendig
 * gelten.</p>
 *
 * <p>Alle Operationen sind thread-sicher und allokationsfrei.</p>
 */
public final class EntityRegistry {

    /** Standardkapazität ({@code 2^20} Slots). */
    public static final int DEFAULT_CAPACITY = 1 << 20;

    private static final int NO_SLOT = -1;
    private static final long TAG_INCREMENT = 1L << 32;
    private static final long LINK_MASK = 0xFFFF_FFFFL;

    private final int capacity;
    private final AtomicIntegerArray states;
    private final AtomicIntegerArray nextFree;
    private final AtomicLong freeHead = new AtomicLong();
    private final AtomicInteger highWater = new AtomicInteger();
    private final AtomicInteger aliveCount = new AtomicInteger();
    private final AtomicInteger retiredSlots = new AtomicInteger();

    /**
     * Erzeugt eine Registry mit {@link #DEFAULT_CAPACITY}.
     */
    public EntityRegistry() {
        this(DEFAULT_CAPACITY);
    }

    /**
     * Erzeugt eine Registry mit fester Slot-Kapazität.
     *
     * @param capacity maximale Anzahl gleichzeitig adressierbarer Slots (mindestens 1)
     * @throws IllegalArgumentException wenn {@code capacity < 1}
     */
    public EntityRegistry(int capacity) {
        if (capacity < 1 || capacity == Integer.MAX_VALUE) {
            throw new IllegalArgumentException("capacity must be in [1, Integer.MAX_VALUE)");
        }
        this.capacity = capacity;
        this.states = new AtomicIntegerArray(capacity);
        this.nextFree = new AtomicIntegerArray(capacity);
    }

    /**
     * Erzeugt eine neue Entity ohne Flags.
     *
     * @return lebendiges Handle
     * @throws IllegalStateException wenn alle Slots belegt oder stillgelegt sind
     */
    public long spawn() {
        return spawn(0);
    }

    /**
     * Erzeugt eine neue Entity mit Benutzer-Flags (Flags beeinflussen die Gültigkeitsprüfung nicht).
     *
     * @param flags Flags ({@code 0..EntityHandle.MAX_FLAGS})
     * @return lebendiges Handle
     * @throws IllegalStateException    wenn alle Slots belegt oder stillgelegt sind
     * @throws IllegalArgumentException bei ungültigen Flags
     */
    public long spawn(int flags) {
        if (flags < 0 || flags > EntityHandle.MAX_FLAGS) {
            throw new IllegalArgumentException("flags out of range");
        }
        int index = popFree();
        if (index == NO_SLOT) {
            index = highWater.getAndIncrement();
            if (index >= capacity) {
                highWater.decrementAndGet();
                throw new IllegalStateException("EntityRegistry capacity exhausted: " + capacity);
            }
            states.set(index, 1 << 1);
        }
        int state;
        do {
            state = states.get(index);
        } while (!states.compareAndSet(index, state, state | 1));
        aliveCount.incrementAndGet();
        return EntityHandle.pack(index, state >>> 1, flags);
    }

    /**
     * Zerstört eine Entity; das Handle (und alle Kopien) werden sofort ungültig.
     *
     * @param handle Handle
     * @return {@code true}, wenn die Entity lebte und nun zerstört ist
     */
    public boolean despawn(long handle) {
        int index = EntityHandle.index(handle);
        if (index >= capacity) {
            return false;
        }
        int expected = (EntityHandle.generation(handle) << 1) | 1;
        int generation = EntityHandle.generation(handle);
        boolean retire = generation >= EntityHandle.MAX_GENERATION;
        int next = retire ? (generation << 1) : ((generation + 1) << 1);
        if (!states.compareAndSet(index, expected, next)) {
            return false;
        }
        aliveCount.decrementAndGet();
        if (retire) {
            retiredSlots.incrementAndGet();
        } else {
            pushFree(index);
        }
        return true;
    }

    /**
     * O(1)-Gültigkeitsprüfung.
     *
     * @param handle Handle
     * @return {@code true}, wenn das Handle auf eine lebendige Entity der passenden Generation zeigt
     */
    public boolean isAlive(long handle) {
        int index = EntityHandle.index(handle);
        int generation = EntityHandle.generation(handle);
        return generation != 0 && index < capacity
                && states.get(index) == ((generation << 1) | 1);
    }

    /**
     * Liefert die Anzahl lebendiger Entities.
     *
     * @return Anzahl
     */
    public int aliveCount() {
        return aliveCount.get();
    }

    /**
     * Liefert die Slot-Kapazität.
     *
     * @return Kapazität
     */
    public int capacity() {
        return capacity;
    }

    /**
     * Liefert die Anzahl jemals benutzter Slots.
     *
     * @return Höchststand der Slot-Indizes
     */
    public int highWater() {
        return Math.min(highWater.get(), capacity);
    }

    /**
     * Liefert die Anzahl wegen Generations-Erschöpfung stillgelegter Slots.
     *
     * @return stillgelegte Slots
     */
    public int retiredSlots() {
        return retiredSlots.get();
    }

    /**
     * Liefert die aktuelle Generation eines Slots (Diagnose).
     *
     * @param index Slot-Index
     * @return Generation (0 = nie benutzt)
     */
    public int generationOf(int index) {
        return states.get(index) >>> 1;
    }

    /**
     * Kopiert alle Zustandswörter bis {@link #highWater()} für Binär-Snapshots ({@code #3452}).
     *
     * @return Zustandswörter {@code 0..highWater()-1}
     */
    int[] copyStates() {
        int hw = highWater();
        int[] copy = new int[hw];
        for (int i = 0; i < hw; i++) {
            copy[i] = states.getOpaque(i);
        }
        return copy;
    }

    /**
     * Stellt alle Zustandswörter und die Freiliste aus einem Snapshot wieder her ({@code #3452}, {@code #3453}).
     * Darf nur single-threaded während einer Welt-Wiederherstellung aufgerufen werden.
     *
     * @param restoredStates Zustandswörter {@code 0..restoredHighWater-1}
     */
    void restoreStates(int[] restoredStates) {
        if (restoredStates.length > capacity) {
            throw new IllegalArgumentException("snapshot highWater " + restoredStates.length
                    + " exceeds registry capacity " + capacity);
        }
        int prevHighWater = highWater();
        for (int i = restoredStates.length; i < prevHighWater; i++) {
            states.setPlain(i, 0);
        }
        freeHead.set(0L);
        int alive = 0;
        int retired = 0;
        for (int i = 0; i < restoredStates.length; i++) {
            int state = restoredStates[i];
            states.setPlain(i, state);
            if ((state & 1) != 0) {
                alive++;
            } else if ((state >>> 1) >= EntityHandle.MAX_GENERATION) {
                retired++;
            }
        }
        // Tote, nicht stillgelegte Slots in umgekehrter Reihenfolge auf den Treiber-Stack legen.
        for (int i = restoredStates.length - 1; i >= 0; i--) {
            int state = restoredStates[i];
            if ((state & 1) == 0 && (state >>> 1) > 0 && (state >>> 1) < EntityHandle.MAX_GENERATION) {
                pushFree(i);
            }
        }
        highWater.set(restoredStates.length);
        aliveCount.set(alive);
        retiredSlots.set(retired);
    }

    private void pushFree(int index) {
        while (true) {
            long head = freeHead.get();
            nextFree.set(index, (int) (head & LINK_MASK));
            long newHead = ((head & ~LINK_MASK) + TAG_INCREMENT) | (index + 1L);
            if (freeHead.compareAndSet(head, newHead)) {
                return;
            }
        }
    }

    private int popFree() {
        while (true) {
            long head = freeHead.get();
            int top = (int) (head & LINK_MASK);
            if (top == 0) {
                return NO_SLOT;
            }
            int index = top - 1;
            int next = nextFree.get(index);
            long newHead = ((head & ~LINK_MASK) + TAG_INCREMENT) | (next & LINK_MASK);
            if (freeHead.compareAndSet(head, newHead)) {
                return index;
            }
        }
    }
}
