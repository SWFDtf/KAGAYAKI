package de.swfdtf.graphics;

import de.swfdtf.graphics.BarrierPlanner.Layout;
import de.swfdtf.graphics.TimelineFrameScheduler.GpuQueue;
import de.swfdtf.graphics.TimelineFrameScheduler.PipelineStage;
import de.swfdtf.graphics.TimelineFrameScheduler.SemaphoreSubmitInfo;
import de.swfdtf.graphics.TimelineFrameScheduler.SubmitInfo2;

import java.nio.ByteBuffer;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Objects;

/**
 * Staging-Ring-Upload-Queue ({@code #4633}): persistent gemappter Ringpuffer auf der dedizierten Transfer-Queue
 * mit Queue-Family-Ownership-Transfer und Timeline-Wert-Rückmeldung pro Upload.
 *
 * <p>{@link #upload(ByteBuffer, CopyCommand)} reserviert einen ausgerichteten Bereich im Ring, kopiert die Daten
 * per Bulk-{@code memcpy} hinein (der Ring ist ein direkter, dauerhaft „gemappter“ {@link ByteBuffer}) und reiht
 * den Kopierbefehl ({@code vkCmdCopyBufferToImage}) <em>nur</em> auf der Transfer-Queue ein; sie signalisiert danach
 * ihre {@link TimelineSemaphore} mit einem eigenen Wert je Upload ({@link Upload#timelineValue()}). Die
 * Grafik-Queue wartet GPU-seitig und nur im konsumierenden Submit ({@link #waitFor(Upload...)}); sie wird weder
 * vom Upload noch von der Ring-Verwaltung blockiert. Nur die CPU blockiert, wenn der Ring voll ist, bis die
 * ältesten Uploads fertig sind.</p>
 *
 * <p>Gehören Transfer- und Grafik-Queue zu verschiedenen Queue-Families, tragen {@link Upload#release()} (auf der
 * Transfer-Queue nach dem Kopieren) und {@link Upload#acquire()} (auf der Grafik-Queue vor der ersten Nutzung) das
 * zusammengehörige Barrierenpaar des Ownership-Transfers (gleiches Layout-Paar
 * {@code TRANSFER_DST → SHADER_READ_ONLY}).</p>
 *
 * <p>Nicht thread-sicher für mehrere Produzenten: {@code upload} wird von einem Thread aufgerufen.</p>
 */
public final class TransferStagingRing implements AutoCloseable {

    /** Kopierbefehl, der auf der Transfer-Queue läuft ({@code vkCmdCopyBufferToImage}/{@code ...Buffer}). */
    @FunctionalInterface
    public interface CopyCommand {

        /**
         * Kopiert {@code size} Bytes ab {@code offset} aus dem Ring zum Ziel.
         *
         * @param ring   gemappter Ring (nur Bereich {@code [offset, offset + size)} lesen)
         * @param offset Start im Ring
         * @param size   Länge in Bytes
         */
        void copy(ByteBuffer ring, int offset, int size);
    }

    /** Seite eines Queue-Family-Ownership-Transfers. */
    public enum Phase {
        /** Freigabe auf der abgebenden Queue-Family. */
        RELEASE,
        /** Übernahme auf der empfangenden Queue-Family. */
        ACQUIRE
    }

    /**
     * Eine Hälfte des Ownership-Transfers ({@code srcQueueFamilyIndex}/{@code dstQueueFamilyIndex}).
     *
     * @param phase     Freigabe oder Übernahme
     * @param srcFamily abgebende Queue-Family
     * @param dstFamily empfangende Queue-Family
     * @param oldLayout Layout vor dem Transfer
     * @param newLayout Layout danach
     */
    public record OwnershipTransfer(Phase phase, int srcFamily, int dstFamily, Layout oldLayout, Layout newLayout) {
    }

    /**
     * Rückmeldung zu einem Upload.
     *
     * @param timelineValue Wert der Transfer-Timeline, sobald der Upload fertig ist
     * @param offset        Start im Ring
     * @param size          Länge in Bytes
     * @param release       Freigabe-Barriere (Transfer-Queue) oder {@code null} bei gleicher Family
     * @param acquire       Übernahme-Barriere (Grafik-Queue) oder {@code null} bei gleicher Family
     */
    public record Upload(long timelineValue, long offset, long size, OwnershipTransfer release,
                         OwnershipTransfer acquire) {
    }

    /** Eintrag eines laufenden Uploads in der Freigabe-Reihenfolge. */
    private record InFlight(long timelineValue, long endLogical) {
    }

    private static final long WAIT_STAGES = PipelineStage.VERTEX_INPUT.mask()
            | PipelineStage.FRAGMENT_SHADER.mask();

    private final ByteBuffer ring;
    private final int capacity;
    private final int alignment;
    private final GpuQueue transferQueue;
    private final int transferFamily;
    private final int graphicsFamily;
    private final TimelineSemaphore timeline = new TimelineSemaphore("staging-transfer", 0);
    private final Deque<InFlight> inFlight = new ArrayDeque<>();
    private long head;
    private long tail;
    private long uploadNumber;
    private long totalBytes;
    private long cpuWaits;

    /**
     * Erzeugt den Ring.
     *
     * @param capacity       Ringgröße in Bytes (&gt; 0)
     * @param alignment      Ausrichtung jedes Uploads in Bytes (Potenz von 2)
     * @param transferQueue  Transfer-Queue
     * @param transferFamily Queue-Family-Index der Transfer-Queue
     * @param graphicsFamily Queue-Family-Index der Grafik-Queue
     * @throws IllegalArgumentException bei ungültiger Größe oder Ausrichtung
     */
    public TransferStagingRing(int capacity, int alignment, GpuQueue transferQueue, int transferFamily,
                               int graphicsFamily) {
        if (capacity <= 0 || alignment <= 0 || (alignment & (alignment - 1)) != 0 || capacity % alignment != 0) {
            throw new IllegalArgumentException("capacity=" + capacity + ", alignment=" + alignment);
        }
        this.ring = ByteBuffer.allocateDirect(capacity);
        this.capacity = capacity;
        this.alignment = alignment;
        this.transferQueue = Objects.requireNonNull(transferQueue, "transferQueue");
        this.transferFamily = transferFamily;
        this.graphicsFamily = graphicsFamily;
    }

    /**
     * Kopiert Daten in den Ring und reiht den Kopierbefehl auf der Transfer-Queue ein. Blockiert die CPU nur,
     * wenn der Ring voll ist.
     *
     * @param data Quelldaten ({@code remaining()} Bytes; Position bleibt unverändert)
     * @param copy Kopierbefehl, der auf der Transfer-Queue aus dem Ring liest
     * @return Upload mit Timeline-Wert
     * @throws IllegalArgumentException wenn die Daten größer als der Ring sind
     */
    public Upload upload(ByteBuffer data, CopyCommand copy) {
        Objects.requireNonNull(copy, "copy");
        int size = data.remaining();
        int padded = (size + alignment - 1) & -alignment;
        if (padded > capacity) {
            throw new IllegalArgumentException("Upload " + size + " B größer als Ring " + capacity + " B");
        }
        int offset = reserve(padded);
        ring.duplicate().position(offset).put(data.duplicate());
        long value = ++uploadNumber;
        totalBytes += size;
        inFlight.add(new InFlight(value, head));
        transferQueue.submit2(new SubmitInfo2(List.of(), () -> copy.copy(ring, offset, size),
                List.of(new SemaphoreSubmitInfo(timeline, value, PipelineStage.COPY.mask()))));
        boolean crossFamily = transferFamily != graphicsFamily;
        return new Upload(value, offset, size,
                crossFamily ? new OwnershipTransfer(Phase.RELEASE, transferFamily, graphicsFamily,
                        Layout.TRANSFER_DST, Layout.SHADER_READ_ONLY) : null,
                crossFamily ? new OwnershipTransfer(Phase.ACQUIRE, transferFamily, graphicsFamily,
                        Layout.TRANSFER_DST, Layout.SHADER_READ_ONLY) : null);
    }

    private int reserve(int padded) {
        retireFinished();
        int physical = (int) (head % capacity);
        long waste = physical + padded > capacity ? capacity - physical : 0;
        while (head + waste + padded - tail > capacity) {
            InFlight oldest = inFlight.peekFirst();
            if (oldest == null) {
                throw new IllegalStateException("Ring inkonsistent");
            }
            if (timeline.await(oldest.timelineValue())) {
                cpuWaits++;
            }
            retireFinished();
        }
        head += waste;
        int offset = (int) (head % capacity);
        head += padded;
        return offset;
    }

    private void retireFinished() {
        long done = timeline.value();
        while (!inFlight.isEmpty() && inFlight.peekFirst().timelineValue() <= done) {
            tail = inFlight.pollFirst().endLogical();
        }
    }

    /**
     * Wartebedingung für den Grafik-Submit, der die Uploads verbraucht (nur dieser Submit wartet).
     *
     * @param uploads Uploads, die der Submit verwendet
     * @return Wait-Info auf die Transfer-Timeline mit dem höchsten Wert
     */
    public SemaphoreSubmitInfo waitFor(Upload... uploads) {
        long max = 0;
        for (Upload u : uploads) {
            max = Math.max(max, u.timelineValue());
        }
        return new SemaphoreSubmitInfo(timeline, max, WAIT_STAGES);
    }

    /**
     * Timeline der Transfer-Queue (Wert = zuletzt abgeschlossener Upload).
     *
     * @return Semaphore
     */
    public TimelineSemaphore timeline() {
        return timeline;
    }

    /** Wartet, bis alle Uploads abgeschlossen sind. */
    public void waitIdle() {
        timeline.await(uploadNumber);
        retireFinished();
    }

    /**
     * Summe aller hochgeladenen Nutzdaten.
     *
     * @return Bytes
     */
    public long totalBytes() {
        return totalBytes;
    }

    /**
     * Wie oft die CPU auf freien Ringplatz warten musste.
     *
     * @return Anzahl der Wartevorgänge
     */
    public long cpuWaits() {
        return cpuWaits;
    }

    /**
     * Ringkapazität.
     *
     * @return Bytes
     */
    public int capacity() {
        return capacity;
    }

    @Override
    public void close() {
        waitIdle();
    }
}
