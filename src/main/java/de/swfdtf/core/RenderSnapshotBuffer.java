package de.swfdtf.core;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Double-Buffered Übergabe unveränderlicher {@link RenderSnapshot}s von der Simulation an den Render-Thread
 * ({@code #1623}).
 *
 * <p>Zwei vorab allokierte Snapshots (je eine eigene {@link FrameLinearArena}) wechseln sich ab. Der gesamte
 * Übergabezustand steckt in einem einzigen {@link AtomicInteger}: zuletzt veröffentlichter Slot und vom Render-Thread
 * gehaltener Slot. Daraus folgen die Garantien:</p>
 * <ul>
 *   <li>Die Simulation schreibt immer den Slot, der <em>nicht</em> zuletzt veröffentlicht wurde; hält der
 *       Render-Thread genau diesen Slot noch, wartet {@link #beginWrite(long)}, bis er ihn freigibt
 *       (höchstens ein Render-Frame). Ein gelesener Snapshot wird also nie gleichzeitig beschrieben.</li>
 *   <li>Der Render-Thread erhält mit {@link #acquire()} stets den neuesten vollständigen Snapshot; die
 *       Veröffentlichung per CAS stellt die Happens-Before-Beziehung zu allen Schreibzugriffen her.</li>
 *   <li>{@link #acquire()}, {@link #release(RenderSnapshot)} und alle Getter des Snapshots allozieren nichts auf
 *       dem Heap.</li>
 * </ul>
 *
 * <p>Protokoll: genau ein Simulations-Thread ({@code beginWrite → Writer → publish}) und genau ein Render-Thread
 * ({@code acquire → lesen → release}).</p>
 */
public final class RenderSnapshotBuffer {

    private static final int NONE = 3;
    private static final int SLOT_MASK = 3;
    private static final int READER_SHIFT = 2;

    private final RenderSnapshot[] slots;
    private final AtomicInteger state = new AtomicInteger(NONE | (NONE << READER_SHIFT));
    private int writeSlot = -1;
    private long nextFrame;
    private long writerWaits;

    /**
     * Erzeugt einen Puffer mit zwei Snapshots.
     *
     * @param maxInstances maximale Instanzzahl je Snapshot
     * @throws IllegalArgumentException wenn {@code maxInstances <= 0}
     */
    public RenderSnapshotBuffer(int maxInstances) {
        if (maxInstances <= 0) {
            throw new IllegalArgumentException("maxInstances must be > 0");
        }
        slots = new RenderSnapshot[]{new RenderSnapshot(maxInstances), new RenderSnapshot(maxInstances)};
    }

    private static int latest(int s) {
        return s & SLOT_MASK;
    }

    private static int reader(int s) {
        return (s >>> READER_SHIFT) & SLOT_MASK;
    }

    private static int pack(int latest, int reader) {
        return latest | (reader << READER_SHIFT);
    }

    /**
     * Beginnt die Extraktion eines neuen Frames (Simulations-Thread). Wartet, falls der Render-Thread den Zielslot
     * noch hält.
     *
     * @param simulationTick Simulations-Tick, aus dem extrahiert wird
     * @return Schreibzugang des Zielsnapshots
     * @throws IllegalStateException wenn bereits ein Frame in Arbeit ist
     */
    public RenderSnapshot.Writer beginWrite(long simulationTick) {
        if (writeSlot >= 0) {
            throw new IllegalStateException("Vorheriger Snapshot wurde nicht veröffentlicht");
        }
        int l = latest(state.get());
        int target = l == NONE ? 0 : 1 - l;
        if (reader(state.get()) == target) {
            writerWaits++;
            while (reader(state.get()) == target) {
                Thread.onSpinWait();
            }
        }
        writeSlot = target;
        return slots[target].beginWrite(nextFrame++, simulationTick);
    }

    /**
     * Veröffentlicht den beschriebenen Snapshot; er ist danach unveränderlich.
     *
     * @throws IllegalStateException ohne vorheriges {@link #beginWrite(long)}
     */
    public void publish() {
        if (writeSlot < 0) {
            throw new IllegalStateException("Kein Snapshot in Arbeit");
        }
        slots[writeSlot].seal();
        while (true) {
            int s = state.get();
            if (state.compareAndSet(s, pack(writeSlot, reader(s)))) {
                break;
            }
        }
        writeSlot = -1;
    }

    /**
     * Übernimmt den neuesten veröffentlichten Snapshot (Render-Thread); allokationsfrei.
     *
     * @return Snapshot oder {@code null}, solange noch keiner veröffentlicht wurde
     * @throws IllegalStateException wenn der Render-Thread noch einen Snapshot hält
     */
    public RenderSnapshot acquire() {
        while (true) {
            int s = state.get();
            if (reader(s) != NONE) {
                throw new IllegalStateException("Vorheriger Snapshot wurde nicht freigegeben");
            }
            int l = latest(s);
            if (l == NONE) {
                return null;
            }
            if (state.compareAndSet(s, pack(l, l))) {
                return slots[l];
            }
        }
    }

    /**
     * Gibt einen mit {@link #acquire()} übernommenen Snapshot frei (Render-Thread); allokationsfrei.
     *
     * @param snapshot freizugebender Snapshot
     * @throws IllegalStateException wenn {@code snapshot} nicht der gehaltene ist
     */
    public void release(RenderSnapshot snapshot) {
        while (true) {
            int s = state.get();
            int r = reader(s);
            if (r == NONE || slots[r] != snapshot) {
                throw new IllegalStateException("Snapshot wird nicht vom Render-Thread gehalten");
            }
            if (state.compareAndSet(s, pack(latest(s), NONE))) {
                return;
            }
        }
    }

    /**
     * Liefert die Anzahl der Fälle, in denen {@link #beginWrite(long)} auf den Render-Thread warten musste.
     *
     * @return Wartefälle (nur vom Simulations-Thread zu lesen)
     */
    public long writerWaits() {
        return writerWaits;
    }

    /**
     * Liefert die Anzahl bisher begonnener Frames.
     *
     * @return Frames (nur vom Simulations-Thread zu lesen)
     */
    public long framesWritten() {
        return nextFrame;
    }
}
