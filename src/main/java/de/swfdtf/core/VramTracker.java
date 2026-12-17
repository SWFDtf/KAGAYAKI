package de.swfdtf.core;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Engine-seitige VRAM-Buchführung für Texturen und Puffer ({@code #1246}). OpenGL 4.1 (und Apple generell) bietet
 * keine verlässliche VRAM-Abfrage, daher melden die Allokationsstellen ihre Größen hier. Gezählt wird die
 * angeforderte Datengröße, nicht der Verschnitt des Treibers. Thread-sicher.
 */
public final class VramTracker {

    /** Art der GPU-Ressource. */
    public enum Kind {
        /** Textur inklusive Framebuffer-Farbanhang. */
        TEXTURE,
        /** Vertex-/Index-/sonstiger Puffer. */
        BUFFER
    }

    private static final VramTracker GLOBAL = new VramTracker();

    private final Map<Long, Long> allocations = new HashMap<>();
    private final long[] totals = new long[Kind.values().length];

    /** Erzeugt einen leeren Tracker. */
    public VramTracker() {
    }

    /**
     * Liefert den engineweiten Tracker.
     *
     * @return globale Instanz
     */
    public static VramTracker global() {
        return GLOBAL;
    }

    /**
     * Meldet eine (Neu-)Allokation; dieselbe Kennung ersetzt die bisherige Größe.
     *
     * @param kind  Art
     * @param id    GL-Name
     * @param bytes Größe in Bytes
     */
    public synchronized void allocate(Kind kind, int id, long bytes) {
        if (bytes < 0) {
            throw new IllegalArgumentException("bytes >= 0 erforderlich");
        }
        Long previous = allocations.put(key(kind, id), bytes);
        totals[kind.ordinal()] += bytes - (previous == null ? 0 : previous);
    }

    /**
     * Meldet eine Freigabe; unbekannte Kennungen werden ignoriert.
     *
     * @param kind Art
     * @param id   GL-Name
     */
    public synchronized void release(Kind kind, int id) {
        Long previous = allocations.remove(key(kind, id));
        if (previous != null) {
            totals[kind.ordinal()] -= previous;
        }
    }

    /**
     * Liefert die belegten Bytes einer Art.
     *
     * @param kind Art
     * @return Bytes
     */
    public synchronized long bytes(Kind kind) {
        return totals[kind.ordinal()];
    }

    private static long key(Kind kind, int id) {
        return (long) Objects.requireNonNull(kind, "kind").ordinal() << 32 | (id & 0xFFFF_FFFFL);
    }
}
