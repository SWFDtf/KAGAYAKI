package de.swfdtf.platform;

import java.util.Optional;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Headless Referenz-Provider: liefert eingespeiste Messpunkte (Tests, Replay aufgezeichneter Daten). Die
 * nativen Adapter für Tobii, OpenXR und Webcam benötigen Hardware bzw. Laufzeitbibliotheken und sind nicht
 * enthalten. Thread-sicher.
 */
public final class SimulatedGazeProvider implements GazeProvider {

    private final Kind kind;
    private final boolean available;
    private final Queue<GazeSample> queue = new ConcurrentLinkedQueue<>();
    private volatile boolean closed;

    /**
     * Erstellt einen verfügbaren Provider.
     *
     * @param kind simulierte Art
     */
    public SimulatedGazeProvider(Kind kind) {
        this(kind, true);
    }

    /**
     * Erstellt einen Provider.
     *
     * @param kind simulierte Art
     * @param available ob die Quelle verfügbar ist
     */
    public SimulatedGazeProvider(Kind kind, boolean available) {
        this.kind = kind;
        this.available = available;
    }

    /**
     * Stellt einen Messpunkt in die Warteschlange.
     *
     * @param sample Messpunkt
     */
    public void offer(GazeSample sample) {
        queue.add(sample);
    }

    @Override
    public Kind kind() {
        return kind;
    }

    @Override
    public boolean isAvailable() {
        return available && !closed;
    }

    @Override
    public Optional<GazeSample> poll() {
        return Optional.ofNullable(queue.poll());
    }

    @Override
    public void close() {
        closed = true;
        queue.clear();
    }
}
