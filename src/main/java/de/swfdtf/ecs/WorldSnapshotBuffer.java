package de.swfdtf.ecs;

import java.nio.ByteBuffer;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Double-Buffered World-State-Snapshots für den Render-Thread ({@code #3443}).
 *
 * <p>Zwei Snapshot-Puffer: Der Render-Thread liest den <i>Front</i>-Puffer ({@link #acquire()}), während die
 * Simulation den nächsten Tick in der Welt berechnet und anschließend per {@link #publish(EcsWorld, long)} in den
 * <i>Back</i>-Puffer extrahiert und beide tauscht. Ein Snapshot enthält für jede Entity mit allen konfigurierten
 * Komponenten die Werte genau eines Ticks — Transform/Sprite-Paare können daher nicht reißen.</p>
 *
 * <p>Synchronisation ohne Locks: Leser zählen sich je Puffer in einem {@link AtomicInteger} ein und prüfen danach
 * erneut, dass der Puffer noch Front ist (sonst Rückzug und neuer Versuch). Der einzige Schreiber wartet vor dem
 * Beschreiben des Back-Puffers, bis dessen Leserzahl {@code 0} ist (nur möglich, wenn ein Leser einen veralteten
 * Snapshot länger als einen Tick hält). Die volatile Front-Umschaltung veröffentlicht die Daten
 * (Happens-Before).</p>
 *
 * <p>{@link #publish} darf nur von einem Thread (Simulation) aufgerufen werden; {@link #acquire()} von beliebig
 * vielen.</p>
 */
public final class WorldSnapshotBuffer {

    private final ComponentType[] types;
    private final long requiredMask;
    private final Snapshot[] buffers;
    private final AtomicInteger[] readers = {new AtomicInteger(), new AtomicInteger()};
    private volatile int front;

    /**
     * Erzeugt einen Snapshot-Puffer für Entities, die alle {@code types} besitzen.
     *
     * @param types zu extrahierende Komponenten (z. B. Transform, Sprite)
     * @throws IllegalArgumentException wenn keine Typen angegeben sind oder eine Größe kein Vielfaches von 4 ist
     */
    public WorldSnapshotBuffer(ComponentType... types) {
        if (types.length == 0) {
            throw new IllegalArgumentException("at least one component type required");
        }
        for (ComponentType type : types) {
            if (type.sizeBytes() % Integer.BYTES != 0) {
                throw new IllegalArgumentException("component size must be a multiple of 4: " + type.name());
            }
        }
        this.types = types.clone();
        this.requiredMask = ComponentType.maskOf(types);
        this.buffers = new Snapshot[] {new Snapshot(0), new Snapshot(1)};
    }

    /**
     * Extrahiert den aktuellen Weltzustand in den Back-Puffer und macht ihn zum Front-Puffer
     * (nur Simulations-Thread).
     *
     * @param world Welt
     * @param tick  Simulations-Tick dieses Snapshots
     */
    public void publish(EcsWorld world, long tick) {
        int back = 1 - front;
        AtomicInteger backReaders = readers[back];
        while (backReaders.get() != 0) {
            Thread.onSpinWait();
        }
        Snapshot snapshot = buffers[back];
        snapshot.extract(world, tick);
        front = back;
    }

    /**
     * Liefert den aktuellen Front-Snapshot; muss per {@link Snapshot#close()} (try-with-resources) freigegeben
     * werden.
     *
     * @return Snapshot (allokationsfrei, wiederverwendet)
     */
    public Snapshot acquire() {
        while (true) {
            int f = front;
            readers[f].incrementAndGet();
            if (front == f) {
                return buffers[f];
            }
            readers[f].decrementAndGet();
        }
    }

    /**
     * Unveränderliche Sicht auf einen konsistenten Weltzustand eines Ticks.
     */
    public final class Snapshot implements AutoCloseable {
        private final int index;
        private final int[][] data = new int[types.length][];
        private long[] entities = new long[0];
        private int size;
        private long tick = -1;

        private Snapshot(int index) {
            this.index = index;
            for (int t = 0; t < types.length; t++) {
                data[t] = new int[0];
            }
        }

        /**
         * Liefert den Simulations-Tick des Snapshots ({@code -1}, wenn noch nichts veröffentlicht wurde).
         *
         * @return Tick
         */
        public long tick() {
            return tick;
        }

        /**
         * Liefert die Anzahl Entities.
         *
         * @return Anzahl
         */
        public int size() {
            return size;
        }

        /**
         * Liefert das Handle der {@code i}-ten Entity.
         *
         * @param i Index
         * @return Handle
         */
        public long entity(int i) {
            return entities[i];
        }

        /**
         * Liest ein {@code float}-Feld.
         *
         * @param type       Komponententyp
         * @param i          Entity-Index im Snapshot
         * @param floatIndex Float-Index innerhalb der Komponente
         * @return Wert
         */
        public float getFloat(ComponentType type, int i, int floatIndex) {
            return Float.intBitsToFloat(getInt(type, i, floatIndex));
        }

        /**
         * Liest ein {@code int}-Feld.
         *
         * @param type     Komponententyp
         * @param i        Entity-Index im Snapshot
         * @param intIndex Int-Index innerhalb der Komponente
         * @return Wert
         */
        public int getInt(ComponentType type, int i, int intIndex) {
            int t = typeIndex(type);
            int words = types[t].sizeBytes() / Integer.BYTES;
            return data[t][i * words + intIndex];
        }

        /**
         * Gibt den Snapshot frei (Leserzähler dekrementieren).
         */
        @Override
        public void close() {
            readers[index].decrementAndGet();
        }

        private void extract(EcsWorld world, long newTick) {
            int count = 0;
            for (Archetype archetype : world.archetypes()) {
                if ((archetype.mask() & requiredMask) == requiredMask) {
                    count += archetype.entityCount();
                }
            }
            if (entities.length < count) {
                entities = new long[count];
                for (int t = 0; t < types.length; t++) {
                    data[t] = new int[count * (types[t].sizeBytes() / Integer.BYTES)];
                }
            }
            int cursor = 0;
            for (Archetype archetype : world.archetypes()) {
                if ((archetype.mask() & requiredMask) != requiredMask) {
                    continue;
                }
                for (int c = 0; c < archetype.chunkCount(); c++) {
                    ArchetypeChunk chunk = archetype.chunk(c);
                    int rows = chunk.size();
                    for (int row = 0; row < rows; row++) {
                        entities[cursor + row] = chunk.rawEntity(row);
                    }
                    for (int t = 0; t < types.length; t++) {
                        copyColumn(chunk, types[t], rows, data[t], cursor);
                    }
                    cursor += rows;
                }
            }
            size = count;
            tick = newTick;
        }

        private int typeIndex(ComponentType type) {
            for (int t = 0; t < types.length; t++) {
                if (types[t].id() == type.id()) {
                    return t;
                }
            }
            throw new IllegalArgumentException("type not in snapshot: " + type.name());
        }
    }

    private static void copyColumn(ArchetypeChunk chunk, ComponentType type, int rows, int[] target, int cursor) {
        int words = type.sizeBytes() / Integer.BYTES;
        int dst = cursor * words;
        if (type.floatColumn()) {
            float[] column = chunk.floatColumn(type);
            for (int i = 0; i < rows * words; i++) {
                target[dst + i] = Float.floatToRawIntBits(column[i]);
            }
            return;
        }
        ByteBuffer memory = chunk.memory();
        int base = chunk.columnOffset(type);
        for (int i = 0; i < rows * words; i++) {
            target[dst + i] = memory.getInt(base + i * Integer.BYTES);
        }
    }
}
