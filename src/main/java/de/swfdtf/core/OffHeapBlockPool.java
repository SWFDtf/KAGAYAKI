package de.swfdtf.core;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

/**
 * Thread-sicherer Pool gleich großer, alignierter Off-Heap-Speicherblöcke ({@code #3426}, genutzt von den
 * ECS-Archetype-Chunks aus {@code #3423}).
 *
 * <p>Blöcke werden in Slabs (ein großer Direct-Buffer) reserviert und als alignierte Slices herausgegeben.
 * Freigegebene Blöcke wandern zurück in eine Freiliste und werden wiederverwendet, sodass der reservierte
 * Off-Heap-Speicher (RSS) nach der Aufwärmphase konstant bleibt.</p>
 */
public final class OffHeapBlockPool implements AutoCloseable {

    private final int blockSize;
    private final int alignment;
    private final int blocksPerSlab;
    private final ArrayDeque<ByteBuffer> freeBlocks = new ArrayDeque<>();
    private final Set<ByteBuffer> freeSet = Collections.newSetFromMap(new IdentityHashMap<>());
    private long reservedBytes;
    private int totalBlocks;
    private boolean closed;

    /**
     * Erzeugt einen Pool.
     *
     * @param blockSize     Blockgröße in Bytes (Vielfaches von {@code alignment})
     * @param alignment     Alignment jedes Blocks (Zweierpotenz)
     * @param blocksPerSlab Anzahl Blöcke pro Slab-Reservierung (mindestens 1)
     * @throws IllegalArgumentException bei ungültigen Parametern
     */
    public OffHeapBlockPool(int blockSize, int alignment, int blocksPerSlab) {
        if (alignment <= 0 || Integer.bitCount(alignment) != 1) {
            throw new IllegalArgumentException("alignment must be a power of two");
        }
        if (blockSize <= 0 || blockSize % alignment != 0) {
            throw new IllegalArgumentException("blockSize must be a positive multiple of alignment");
        }
        if (blocksPerSlab < 1 || (long) blockSize * blocksPerSlab + alignment > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("invalid blocksPerSlab");
        }
        this.blockSize = blockSize;
        this.alignment = alignment;
        this.blocksPerSlab = blocksPerSlab;
    }

    /**
     * Entnimmt einen Block (reserviert bei Bedarf einen neuen Slab). Der Block ist genullt, hat
     * Position 0, Limit = Kapazität = Blockgröße und native Byte-Order.
     *
     * @return alignierter Off-Heap-Block
     * @throws IllegalStateException wenn der Pool geschlossen ist
     */
    public synchronized ByteBuffer acquire() {
        if (closed) {
            throw new IllegalStateException("OffHeapBlockPool is closed");
        }
        if (freeBlocks.isEmpty()) {
            reserveSlab();
        }
        ByteBuffer block = freeBlocks.pop();
        freeSet.remove(block);
        block.clear();
        for (int i = 0; i < blockSize; i += Long.BYTES) {
            block.putLong(i, 0L);
        }
        return block;
    }

    /**
     * Gibt einen Block an den Pool zurück.
     *
     * @param block zuvor per {@link #acquire()} erhaltener Block
     * @throws IllegalArgumentException wenn der Block nicht passt oder bereits freigegeben wurde
     */
    public synchronized void release(ByteBuffer block) {
        if (block == null || !block.isDirect() || block.capacity() != blockSize) {
            throw new IllegalArgumentException("block does not belong to this pool");
        }
        if (!freeSet.add(block)) {
            throw new IllegalArgumentException("block released twice");
        }
        if (!closed) {
            freeBlocks.push(block);
        }
    }

    /**
     * Liefert die Blockgröße.
     *
     * @return Blockgröße in Bytes
     */
    public int blockSize() {
        return blockSize;
    }

    /**
     * Liefert das Block-Alignment.
     *
     * @return Alignment in Bytes
     */
    public int alignment() {
        return alignment;
    }

    /**
     * Liefert den insgesamt reservierten Off-Heap-Speicher.
     *
     * @return reservierte Bytes (inkl. Alignment-Verschnitt)
     */
    public synchronized long reservedBytes() {
        return reservedBytes;
    }

    /**
     * Liefert die Anzahl aller jemals reservierten Blöcke.
     *
     * @return Gesamtanzahl Blöcke
     */
    public synchronized int totalBlocks() {
        return totalBlocks;
    }

    /**
     * Liefert die Anzahl der aktuell freien Blöcke.
     *
     * @return freie Blöcke
     */
    public synchronized int freeBlockCount() {
        return freeBlocks.size();
    }

    /**
     * Schließt den Pool und verwirft die Freiliste; der native Speicher wird mit den Buffern freigegeben.
     */
    @Override
    public synchronized void close() {
        closed = true;
        freeBlocks.clear();
        freeSet.clear();
    }

    private void reserveSlab() {
        int slabBytes = blockSize * blocksPerSlab;
        ByteBuffer slab = ByteBuffer.allocateDirect(slabBytes + alignment).alignedSlice(alignment);
        for (int i = 0; i < blocksPerSlab; i++) {
            ByteBuffer block = slab.slice(i * blockSize, blockSize).order(ByteOrder.nativeOrder());
            freeBlocks.addLast(block);
            freeSet.add(block);
        }
        reservedBytes += slabBytes + alignment;
        totalBlocks += blocksPerSlab;
    }
}
