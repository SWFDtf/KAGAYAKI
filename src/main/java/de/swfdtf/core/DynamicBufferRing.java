package de.swfdtf.core;

import java.nio.ByteBuffer;
import java.util.Objects;

/**
 * Dreifach gepufferter Ring für dynamische Vertex-, Instanz- und Uniform-Daten ({@code #1753}).
 *
 * <p>Jedes der drei Slots besitzt einen Fence, der signalisiert, sobald die GPU den letzten Frame mit diesem Slot
 * fertig gelesen hat. {@link #beginFrame()} wartet nie: Ist der Fence des nächsten Slots noch nicht signalisiert,
 * wird der Speicher des Slots verwaist ({@link Backend#orphan(int)}), damit der Treiber frischen Speicher liefert.
 * Die GPU liest dann weiter den alten Speicher, die CPU schreibt in den neuen. Die Anzahl der Verwaisungen
 * ({@link #orphanCount()}) ist die einzige Folge eines zurückliegenden GPU-Frames.</p>
 *
 * <p>Die Schnittstelle {@link Backend} enthält bewusst keine blockierende Wartefunktion. OpenGL-Implementierungen
 * fragen Fences mit Timeout {@code 0} ab. Persistent-gemappte Puffer ({@code glBufferStorage}) fehlen auf GL 4.1,
 * dieser Pfad nutzt daher {@code glBufferSubData} und {@code glBufferData(null)}.</p>
 *
 * <p>Nicht thread-sicher; gedacht für den Render-Thread.</p>
 */
public final class DynamicBufferRing {

    /** Anzahl der Slots (dreifach gepuffert). */
    public static final int SLOTS = 3;

    /** Alignment je Allokation in Bytes. */
    public static final int ALIGNMENT = 16;

    /** Speicher- und Synchronisationsoperationen des Treibers (ohne Warten). */
    public interface Backend {
        /**
         * Schreibt Daten in den Speicher eines Slots.
         *
         * @param slot   Slot-Index
         * @param offset Byte-Offset im Slot
         * @param data   Daten (ab Position bis Limit)
         */
        void upload(int slot, long offset, ByteBuffer data);

        /**
         * Verwaist den Speicher eines Slots: frischer Speicher, alter Inhalt bleibt für bereits eingereihte
         * GPU-Befehle erhalten.
         *
         * @param slot Slot-Index
         */
        void orphan(int slot);

        /**
         * Setzt einen Fence hinter die bisher eingereihten GPU-Befehle.
         *
         * @return Fence-Handle ungleich {@code 0}
         */
        long fence();

        /**
         * Fragt einen Fence nicht blockierend ab.
         *
         * @param fence Handle
         * @return {@code true}, wenn die GPU den Fence passiert hat
         */
        boolean signaled(long fence);

        /**
         * Gibt einen Fence frei.
         *
         * @param fence Handle
         */
        void deleteFence(long fence);
    }

    private final Backend backend;
    private final long slotBytes;
    private final long[] fences = new long[SLOTS];
    private int slot = -1;
    private long cursor;
    private long orphans;
    private boolean inFrame;

    /**
     * Erzeugt einen Ring.
     *
     * @param backend   Treiberanbindung
     * @param slotBytes Kapazität je Slot in Bytes
     * @throws NullPointerException     wenn {@code backend} {@code null} ist
     * @throws IllegalArgumentException wenn {@code slotBytes} nicht positiv ist
     */
    public DynamicBufferRing(Backend backend, long slotBytes) {
        this.backend = Objects.requireNonNull(backend, "backend");
        if (slotBytes <= 0) {
            throw new IllegalArgumentException("slotBytes must be > 0");
        }
        this.slotBytes = slotBytes;
    }

    /**
     * Beginnt einen Frame und wählt das nächste Slot. Wartet nie; ist das Slot noch in Benutzung, wird es verwaist.
     *
     * @throws IllegalStateException wenn der vorige Frame nicht mit {@link #endFrame()} beendet wurde
     */
    public void beginFrame() {
        if (inFrame) {
            throw new IllegalStateException("previous frame not ended");
        }
        slot = (slot + 1) % SLOTS;
        if (fences[slot] != 0L) {
            if (backend.signaled(fences[slot])) {
                backend.deleteFence(fences[slot]);
            } else {
                backend.orphan(slot);
                orphans++;
                backend.deleteFence(fences[slot]);
            }
            fences[slot] = 0L;
        }
        cursor = 0L;
        inFrame = true;
    }

    /**
     * Reserviert Platz im aktuellen Slot.
     *
     * @param bytes Größe in Bytes
     * @return Byte-Offset im Slot
     * @throws IllegalStateException    wenn kein Frame begonnen wurde oder das Slot voll ist
     * @throws IllegalArgumentException wenn {@code bytes} nicht positiv ist
     */
    public long allocate(long bytes) {
        requireFrame();
        if (bytes <= 0) {
            throw new IllegalArgumentException("bytes must be > 0");
        }
        long offset = cursor;
        long next = offset + align(bytes);
        if (next > slotBytes) {
            throw new IllegalStateException("slot exhausted: " + next + " > " + slotBytes);
        }
        cursor = next;
        return offset;
    }

    /**
     * Reserviert Platz und schreibt die Daten ({@code data.remaining()} Bytes) in das aktuelle Slot.
     *
     * @param data Daten
     * @return Byte-Offset im Slot
     */
    public long write(ByteBuffer data) {
        long offset = allocate(data.remaining());
        backend.upload(slot, offset, data);
        return offset;
    }

    /**
     * Beendet den Frame und setzt den Fence hinter die eingereihten GPU-Befehle.
     *
     * @throws IllegalStateException wenn kein Frame begonnen wurde
     */
    public void endFrame() {
        requireFrame();
        fences[slot] = backend.fence();
        inFrame = false;
    }

    /**
     * Liefert das aktuelle Slot.
     *
     * @return Slot-Index im Bereich {@code [0, SLOTS)}
     */
    public int currentSlot() {
        return slot;
    }

    /**
     * Liefert die Anzahl der Verwaisungen seit Erzeugung.
     *
     * @return Verwaisungen (jede entsteht statt einer Wartezeit)
     */
    public long orphanCount() {
        return orphans;
    }

    private void requireFrame() {
        if (!inFrame) {
            throw new IllegalStateException("no frame in progress: call beginFrame()");
        }
    }

    private static long align(long bytes) {
        return (bytes + ALIGNMENT - 1) / ALIGNMENT * ALIGNMENT;
    }
}
