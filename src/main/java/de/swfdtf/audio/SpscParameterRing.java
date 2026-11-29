package de.swfdtf.audio;

import java.util.concurrent.atomic.AtomicLong;

/**
 * Lock-freier Single-Producer-/Single-Consumer-Ringpuffer für Parameter-Updates vom Steuer-Thread
 * zum Audio-Render-Thread ({@code #2022}).
 *
 * <p>Einträge liegen in parallelen primitiven Arrays; weder {@link #offer(int, int, float)} noch
 * {@link #drainTo(CompiledAudioGraph)} allokieren. Sichtbarkeit wird über Release-/Acquire-Semantik
 * der beiden Indizes ({@link AtomicLong#lazySet(long)} / {@link AtomicLong#get()}) hergestellt.</p>
 */
public final class SpscParameterRing {

    private final int[] nodes;
    private final int[] params;
    private final float[] values;
    private final int mask;
    private final AtomicLong head = new AtomicLong();
    private final AtomicLong tail = new AtomicLong();

    /**
     * Erzeugt einen Ring.
     *
     * @param capacity Kapazität (wird auf die nächste Zweierpotenz aufgerundet)
     */
    public SpscParameterRing(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("capacity must be > 0");
        }
        int cap = 1;
        while (cap < capacity) {
            cap <<= 1;
        }
        nodes = new int[cap];
        params = new int[cap];
        values = new float[cap];
        mask = cap - 1;
    }

    /**
     * Legt ein Update ab (nur vom Producer-Thread aufrufen).
     *
     * @param node    Knotenindex
     * @param paramId Parameter-ID
     * @param value   Wert
     * @return {@code false}, wenn der Ring voll ist
     */
    public boolean offer(int node, int paramId, float value) {
        long t = tail.get();
        if (t - head.get() > mask) {
            return false;
        }
        int slot = (int) (t & mask);
        nodes[slot] = node;
        params[slot] = paramId;
        values[slot] = value;
        tail.lazySet(t + 1);
        return true;
    }

    /**
     * Wendet alle anstehenden Updates auf den Plan an (nur vom Consumer-/Render-Thread aufrufen).
     *
     * @param graph Zielplan
     * @return Anzahl angewendeter Updates
     */
    public int drainTo(CompiledAudioGraph graph) {
        long h = head.get();
        long t = tail.get();
        int applied = 0;
        while (h < t) {
            int slot = (int) (h & mask);
            graph.applyParameter(nodes[slot], params[slot], values[slot]);
            h++;
            applied++;
        }
        head.lazySet(h);
        return applied;
    }

    /**
     * Anzahl derzeit anstehender Einträge.
     *
     * @return Füllstand
     */
    public int size() {
        return (int) (tail.get() - head.get());
    }

    /**
     * Kapazität des Rings.
     *
     * @return Kapazität (Zweierpotenz)
     */
    public int capacity() {
        return mask + 1;
    }
}
