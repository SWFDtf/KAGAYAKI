package de.swfdtf.core;

import java.nio.ByteBuffer;

/**
 * Unveränderliche Sicht auf einen extrahierten 3D-Frame ({@code #1623}).
 *
 * <p>Ein Snapshot liegt vollständig in einer {@link FrameLinearArena} (Off-Heap): ein Kopf mit Kamera-Matrizen und
 * je Instanz ein Block aus Entity-ID, Mesh-ID, Material-ID und Modellmatrix (Spaltenhauptordnung). Die Simulation
 * füllt ihn über den {@link Writer} des {@link RenderSnapshotBuffer}; der Render-Thread liest ihn nach
 * {@link RenderSnapshotBuffer#acquire()} ausschließlich über die Getter dieser Klasse. Alle Getter sind absolute
 * Pufferzugriffe ohne Heap-Allokation.</p>
 *
 * <p>Zur Diagnose von Data-Races trägt jeder Snapshot eine beim Veröffentlichen berechnete Prüfsumme über seinen
 * gesamten Inhalt ({@link #verifyChecksum()}).</p>
 */
public final class RenderSnapshot {

    /** Floats einer 4×4-Matrix. */
    public static final int MATRIX_FLOATS = 16;

    /** Bytes je Instanz: Entity-ID (8), Mesh-ID (4), Material-ID (4), Modellmatrix (64). */
    public static final int INSTANCE_BYTES = 80;

    /** Bytes des Kopfes: View- und Projektionsmatrix. */
    public static final int HEADER_BYTES = 2 * MATRIX_FLOATS * Float.BYTES;

    private static final int ALIGNMENT = 16;
    private static final long FNV_OFFSET = 0xcbf29ce484222325L;
    private static final long FNV_PRIME = 0x100000001b3L;

    private final FrameLinearArena arena;
    private final ByteBuffer memory;
    private final int maxInstances;
    private final Writer writer = new Writer();
    private int headerOffset;
    private int instanceBase;
    private int instanceCount;
    private long frameIndex;
    private long simulationTick;
    private long checksum;
    private boolean writable;

    RenderSnapshot(int maxInstances) {
        this.maxInstances = maxInstances;
        int bytes = HEADER_BYTES + ALIGNMENT + maxInstances * INSTANCE_BYTES;
        // Auf das Basis-Alignment der Arena aufrunden (deren Speicherblock wird 64-Byte-granular zugeschnitten).
        int base = FrameLinearArena.BASE_ALIGNMENT;
        this.arena = FrameLinearArena.ofShared((bytes + base - 1) / base * base);
        this.memory = arena.memory();
    }

    Writer beginWrite(long frame, long tick) {
        arena.endFrame();
        headerOffset = arena.allocate(HEADER_BYTES, ALIGNMENT);
        for (int i = 0; i < 2 * MATRIX_FLOATS; i++) {
            memory.putFloat(headerOffset + i * Float.BYTES, (i % MATRIX_FLOATS) % 5 == 0 ? 1.0f : 0.0f);
        }
        instanceBase = -1;
        instanceCount = 0;
        frameIndex = frame;
        simulationTick = tick;
        writable = true;
        return writer;
    }

    void seal() {
        writable = false;
        checksum = computeChecksum();
    }

    private long computeChecksum() {
        long h = FNV_OFFSET ^ frameIndex;
        h = (h ^ simulationTick) * FNV_PRIME;
        h = (h ^ instanceCount) * FNV_PRIME;
        for (int i = 0; i < HEADER_BYTES; i += Integer.BYTES) {
            h = (h ^ memory.getInt(headerOffset + i)) * FNV_PRIME;
        }
        int bytes = instanceCount * INSTANCE_BYTES;
        for (int i = 0; i < bytes; i += Integer.BYTES) {
            h = (h ^ memory.getInt(instanceBase + i)) * FNV_PRIME;
        }
        return h;
    }

    /**
     * Prüft die Prüfsumme gegen den aktuellen Inhalt (Data-Race-Diagnose; allokationsfrei).
     *
     * @return {@code true}, wenn der Inhalt seit dem Veröffentlichen unverändert ist
     */
    public boolean verifyChecksum() {
        return computeChecksum() == checksum;
    }

    /**
     * Liefert die beim Veröffentlichen berechnete Prüfsumme.
     *
     * @return Prüfsumme
     */
    public long checksum() {
        return checksum;
    }

    /**
     * Liefert die fortlaufende Frame-Nummer der Extraktion.
     *
     * @return Frame-Index
     */
    public long frameIndex() {
        return frameIndex;
    }

    /**
     * Liefert den Simulations-Tick, aus dem der Snapshot extrahiert wurde.
     *
     * @return Tick
     */
    public long simulationTick() {
        return simulationTick;
    }

    /**
     * Liefert die Anzahl der Instanzen.
     *
     * @return Anzahl
     */
    public int instanceCount() {
        return instanceCount;
    }

    /**
     * Liefert die maximale Instanzzahl.
     *
     * @return Kapazität
     */
    public int maxInstances() {
        return maxInstances;
    }

    /**
     * Liefert ein Element der View-Matrix.
     *
     * @param element Index {@code 0..15} (Spaltenhauptordnung)
     * @return Wert
     */
    public float viewMatrix(int element) {
        return memory.getFloat(headerOffset + checkElement(element) * Float.BYTES);
    }

    /**
     * Liefert ein Element der Projektionsmatrix.
     *
     * @param element Index {@code 0..15} (Spaltenhauptordnung)
     * @return Wert
     */
    public float projectionMatrix(int element) {
        return memory.getFloat(headerOffset + (MATRIX_FLOATS + checkElement(element)) * Float.BYTES);
    }

    /**
     * Liefert die Entity-ID einer Instanz.
     *
     * @param instance Instanzindex
     * @return Entity-ID
     */
    public long entityId(int instance) {
        return memory.getLong(instanceOffset(instance));
    }

    /**
     * Liefert die Mesh-ID einer Instanz.
     *
     * @param instance Instanzindex
     * @return Mesh-ID
     */
    public int meshId(int instance) {
        return memory.getInt(instanceOffset(instance) + 8);
    }

    /**
     * Liefert die Material-ID einer Instanz.
     *
     * @param instance Instanzindex
     * @return Material-ID
     */
    public int materialId(int instance) {
        return memory.getInt(instanceOffset(instance) + 12);
    }

    /**
     * Liefert ein Element der Modellmatrix einer Instanz.
     *
     * @param instance Instanzindex
     * @param element  Index {@code 0..15} (Spaltenhauptordnung)
     * @return Wert
     */
    public float modelMatrix(int instance, int element) {
        return memory.getFloat(instanceOffset(instance) + 16 + checkElement(element) * Float.BYTES);
    }

    /**
     * Kopiert die Modellmatrix einer Instanz (z. B. in einen Instanzpuffer).
     *
     * @param instance Instanzindex
     * @param out      Ziel
     * @param offset   Startindex im Ziel
     */
    public void copyModelMatrix(int instance, float[] out, int offset) {
        int base = instanceOffset(instance) + 16;
        for (int i = 0; i < MATRIX_FLOATS; i++) {
            out[offset + i] = memory.getFloat(base + i * Float.BYTES);
        }
    }

    private int instanceOffset(int instance) {
        if (instance < 0 || instance >= instanceCount) {
            throw new IndexOutOfBoundsException(instance);
        }
        return instanceBase + instance * INSTANCE_BYTES;
    }

    private static int checkElement(int element) {
        if (element < 0 || element >= MATRIX_FLOATS) {
            throw new IndexOutOfBoundsException(element);
        }
        return element;
    }

    /**
     * Schreibzugang der Simulation; nur zwischen {@link RenderSnapshotBuffer#beginWrite(long)} und
     * {@link RenderSnapshotBuffer#publish()} gültig.
     */
    public final class Writer {

        private Writer() {
        }

        /**
         * Setzt die Kamera-Matrizen (Spaltenhauptordnung).
         *
         * @param view       View-Matrix (16 Floats)
         * @param projection Projektionsmatrix (16 Floats)
         * @throws IllegalStateException außerhalb der Schreibphase
         */
        public void setCamera(float[] view, float[] projection) {
            checkWritable();
            for (int i = 0; i < MATRIX_FLOATS; i++) {
                memory.putFloat(headerOffset + i * Float.BYTES, view[i]);
                memory.putFloat(headerOffset + (MATRIX_FLOATS + i) * Float.BYTES, projection[i]);
            }
        }

        /**
         * Hängt eine Instanz an.
         *
         * @param entityId   Entity-ID
         * @param meshId     Mesh-ID
         * @param materialId Material-ID
         * @param model      Modellmatrix (16 Floats, Spaltenhauptordnung)
         * @return Instanzindex
         * @throws IllegalStateException außerhalb der Schreibphase oder bei voller Kapazität
         */
        public int addInstance(long entityId, int meshId, int materialId, float[] model) {
            checkWritable();
            if (instanceCount >= maxInstances) {
                throw new IllegalStateException("Snapshot-Kapazität erschöpft: " + maxInstances);
            }
            int offset = arena.allocate(INSTANCE_BYTES, ALIGNMENT);
            if (instanceBase < 0) {
                instanceBase = offset;
            }
            memory.putLong(offset, entityId);
            memory.putInt(offset + 8, meshId);
            memory.putInt(offset + 12, materialId);
            for (int i = 0; i < MATRIX_FLOATS; i++) {
                memory.putFloat(offset + 16 + i * Float.BYTES, model[i]);
            }
            return instanceCount++;
        }

        /**
         * Liefert die Anzahl bisher geschriebener Instanzen.
         *
         * @return Anzahl
         */
        public int instanceCount() {
            return instanceCount;
        }

        private void checkWritable() {
            if (!writable) {
                throw new IllegalStateException("Snapshot ist veröffentlicht und unveränderlich");
            }
        }
    }
}
