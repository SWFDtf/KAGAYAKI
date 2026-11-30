package de.swfdtf.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.function.Supplier;

/**
 * Atomarer Koordinator für DAG-Astwechsel zur Laufzeit ({@code #2234}).
 *
 * <p>Synchronisiert bei einem Sprung quer durch den Save-Baum alle Teilnehmer (Skript-Program-Counter,
 * {@code SceneController}-Layer, Audio-Busse, {@code StateStore}) per Zwei-Phasen-Commit:</p>
 * <ol>
 *   <li>{@link JumpParticipant#prepare(String)} baut den Zielzustand vollständig vor, ohne sichtbaren Zustand zu
 *       verändern; scheitert ein Teilnehmer, werden alle bereits vorbereiteten per
 *       {@link JumpParticipant#abort()} verworfen und der alte Ast bleibt unverändert.</li>
 *   <li>{@link JumpParticipant#commit()} setzt die vorbereiteten Zustände unter der Schreibsperre ein.</li>
 * </ol>
 * <p>Render- und Audio-Leser greifen über {@link #readConsistent(Supplier)} unter der Lesesperre zu und sehen
 * dadurch nie einen Mischzustand aus altem und neuem Ast (keine Alt-Sprite-Artefakte). Audio-Teilnehmer sollen
 * Buswechsel als kurze Rampen statt harter Schnitte einsetzen (keine Knackser).</p>
 */
public final class TimelineJumpCoordinator {

    /** Teilnehmer eines atomaren Astwechsels. */
    public interface JumpParticipant {
        /**
         * Name für Diagnose.
         *
         * @return Teilnehmername
         */
        String name();

        /**
         * Bereitet den Zielzustand vor, ohne sichtbaren Zustand zu ändern.
         *
         * @param targetNode Ziel-Knoten im Save-Baum
         * @throws Exception wenn der Ziel-Knoten für diesen Teilnehmer nicht herstellbar ist
         */
        void prepare(String targetNode) throws Exception;

        /** Setzt den vorbereiteten Zustand ein; darf nicht scheitern. */
        void commit();

        /** Verwirft einen vorbereiteten Zustand. */
        void abort();
    }

    /**
     * Ergebnis eines Sprungs.
     *
     * @param fromNode     vorheriger Knoten
     * @param toNode       Ziel-Knoten
     * @param prepareNanos Dauer der Vorbereitungsphase
     * @param commitNanos  Dauer der Commit-Phase (Schreibsperre gehalten)
     * @param epoch        Sprung-Epoche nach dem Commit
     */
    public record JumpReport(String fromNode, String toNode, long prepareNanos, long commitNanos, long epoch) {
        /**
         * Gesamtdauer des Sprungs.
         *
         * @return Nanosekunden
         */
        public long totalNanos() {
            return prepareNanos + commitNanos;
        }
    }

    private final List<JumpParticipant> participants;
    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();
    private volatile String currentNode;
    private volatile long epoch;

    /**
     * Erzeugt den Koordinator.
     *
     * @param participants Teilnehmer in Commit-Reihenfolge
     * @param initialNode  aktueller Knoten
     */
    public TimelineJumpCoordinator(List<JumpParticipant> participants, String initialNode) {
        this.participants = List.copyOf(participants);
        this.currentNode = Objects.requireNonNull(initialNode, "initialNode");
    }

    /**
     * Springt atomar auf einen anderen Knoten des Save-Baums.
     *
     * @param targetNode Ziel-Knoten
     * @return Sprungbericht
     * @throws IllegalStateException wenn ein Teilnehmer die Vorbereitung ablehnt (Zustand unverändert)
     */
    public JumpReport jump(String targetNode) {
        Objects.requireNonNull(targetNode, "targetNode");
        long t0 = System.nanoTime();
        List<JumpParticipant> prepared = new ArrayList<>(participants.size());
        for (JumpParticipant p : participants) {
            try {
                p.prepare(targetNode);
                prepared.add(p);
            } catch (Exception ex) {
                prepared.forEach(JumpParticipant::abort);
                throw new IllegalStateException("Sprung nach '" + targetNode + "' abgebrochen: " + p.name()
                        + " — " + ex.getMessage(), ex);
            }
        }
        long t1 = System.nanoTime();
        String from;
        long newEpoch;
        lock.writeLock().lock();
        try {
            for (JumpParticipant p : participants) {
                p.commit();
            }
            from = currentNode;
            currentNode = targetNode;
            newEpoch = ++epoch;
        } finally {
            lock.writeLock().unlock();
        }
        return new JumpReport(from, targetNode, t1 - t0, System.nanoTime() - t1, newEpoch);
    }

    /**
     * Liest einen konsistenten Zustand (z. B. Render-Frame-Aufbau) unter der Lesesperre.
     *
     * @param reader Lesefunktion
     * @param <R>    Ergebnistyp
     * @return Ergebnis des Lesers
     */
    public <R> R readConsistent(Supplier<R> reader) {
        lock.readLock().lock();
        try {
            return reader.get();
        } finally {
            lock.readLock().unlock();
        }
    }

    /**
     * Liefert den aktuellen Knoten.
     *
     * @return Knoten-ID
     */
    public String currentNode() {
        return currentNode;
    }

    /**
     * Liefert die Anzahl erfolgter Sprünge.
     *
     * @return Epoche
     */
    public long epoch() {
        return epoch;
    }
}
