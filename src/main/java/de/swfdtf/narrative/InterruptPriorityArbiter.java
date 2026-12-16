package de.swfdtf.narrative;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Konfliktlöser für überlappende Dialog-Streams ({@code #4243}):
 * {@code CRITICAL_STORY > TIMED_INTERRUPT > AMBIENT_BARK}.
 *
 * <p>Höchstens ein Stream ist {@code ACTIVE}. Kommt ein höher priorisierter, wird je nach
 * {@link Strategy} der Priorität des Verdrängten dieser abgebrochen, pausiert oder geduckt (spielt leiser weiter).
 * Gleich oder niedriger priorisierte Anfragen werden eingereiht; Ambient-Barks verfallen stattdessen. Endet der
 * aktive Stream, übernimmt der höchstpriorisierte wartende, bei Gleichstand der älteste. Alle Entscheidungen hängen
 * nur von der Aufruffolge ab (deterministisch). Nicht threadsicher.</p>
 */
public final class InterruptPriorityArbiter {

    /** Priorität, aufsteigend deklariert. */
    public enum Priority {
        /** Beiläufiges Gerede. */
        AMBIENT_BARK,
        /** Zeitgebundener Einwurf. */
        TIMED_INTERRUPT,
        /** Handlungskritischer Dialog. */
        CRITICAL_STORY
    }

    /** Behandlung eines verdrängten Streams. */
    public enum Strategy {
        /** Abbrechen. */
        ABORT,
        /** Anhalten und später fortsetzen. */
        PAUSE,
        /** Mit {@link InterruptPriorityArbiter#DUCK_GAIN} weiterspielen. */
        DUCK
    }

    /** Zustand eines Streams. */
    public enum State {
        /** Spielt im Vordergrund. */
        ACTIVE,
        /** Spielt leiser. */
        DUCKED,
        /** Angehalten. */
        PAUSED,
        /** Wartet auf den ersten Start. */
        QUEUED,
        /** Abgebrochen. */
        ABORTED,
        /** Verworfen, ohne je zu starten. */
        DROPPED,
        /** Regulär beendet. */
        FINISHED
    }

    /** Lautstärkefaktor geduckter Streams. */
    public static final float DUCK_GAIN = 0.25f;

    /**
     * Zustandswechsel.
     *
     * @param streamId Stream
     * @param state    neuer Zustand
     */
    public record Transition(String streamId, State state) {
    }

    private static final class Stream {
        private final Priority priority;
        private final long order;
        private State state;

        private Stream(Priority priority, long order) {
            this.priority = priority;
            this.order = order;
        }
    }

    private final Map<Priority, Strategy> strategies = new EnumMap<>(Priority.class);
    private final Map<String, Stream> live = new LinkedHashMap<>();
    private long counter;

    /** Erzeugt den Arbiter: Barks werden abgebrochen, Einwürfe pausiert. */
    public InterruptPriorityArbiter() {
        strategies.put(Priority.AMBIENT_BARK, Strategy.ABORT);
        strategies.put(Priority.TIMED_INTERRUPT, Strategy.PAUSE);
        strategies.put(Priority.CRITICAL_STORY, Strategy.PAUSE);
    }

    /**
     * Legt fest, wie verdrängte Streams einer Priorität behandelt werden.
     *
     * @param preempted Priorität des verdrängten Streams
     * @param strategy  Behandlung
     */
    public void setStrategy(Priority preempted, Strategy strategy) {
        strategies.put(Objects.requireNonNull(preempted, "preempted"), Objects.requireNonNull(strategy, "strategy"));
    }

    /**
     * Meldet einen neuen Stream an.
     *
     * @param streamId eindeutige Kennung
     * @param priority Priorität
     * @return Zustandswechsel in Ausführungsreihenfolge
     * @throws IllegalArgumentException wenn die Kennung bereits läuft
     */
    public List<Transition> request(String streamId, Priority priority) {
        Objects.requireNonNull(streamId, "streamId");
        Objects.requireNonNull(priority, "priority");
        if (live.containsKey(streamId)) {
            throw new IllegalArgumentException("Stream läuft bereits: " + streamId);
        }
        List<Transition> out = new ArrayList<>();
        Stream incoming = new Stream(priority, counter++);
        Optional<Stream> front = active().map(live::get);
        if (front.isPresent() && priority.compareTo(front.get().priority) <= 0) {
            if (priority == Priority.AMBIENT_BARK) {
                out.add(new Transition(streamId, State.DROPPED));
            } else {
                live.put(streamId, incoming);
                move(streamId, incoming, State.QUEUED, out);
            }
            return out;
        }
        for (Map.Entry<String, Stream> e : List.copyOf(live.entrySet())) {
            Stream s = e.getValue();
            if (s.state == State.ACTIVE || s.state == State.DUCKED) {
                State next = switch (strategies.get(s.priority)) {
                    case ABORT -> State.ABORTED;
                    case PAUSE -> State.PAUSED;
                    case DUCK -> State.DUCKED;
                };
                if (next == State.ABORTED) {
                    live.remove(e.getKey());
                }
                if (s.state != next) {
                    move(e.getKey(), s, next, out);
                }
            }
        }
        live.put(streamId, incoming);
        move(streamId, incoming, State.ACTIVE, out);
        return out;
    }

    /**
     * Beendet einen Stream und befördert gegebenenfalls den nächsten.
     *
     * @param streamId Kennung
     * @return Zustandswechsel; leer bei unbekannter Kennung
     */
    public List<Transition> finish(String streamId) {
        List<Transition> out = new ArrayList<>();
        Stream done = live.remove(streamId);
        if (done == null) {
            return out;
        }
        boolean wasActive = done.state == State.ACTIVE;
        move(streamId, done, State.FINISHED, out);
        if (wasActive) {
            live.entrySet().stream()
                    .max(Comparator.<Map.Entry<String, Stream>, Priority>comparing(e -> e.getValue().priority)
                            .thenComparing(e -> -e.getValue().order))
                    .ifPresent(e -> move(e.getKey(), e.getValue(), State.ACTIVE, out));
        }
        return out;
    }

    /**
     * Liefert den Vordergrund-Stream.
     *
     * @return Kennung oder leer
     */
    public Optional<String> active() {
        return live.entrySet().stream()
                .filter(e -> e.getValue().state == State.ACTIVE)
                .map(Map.Entry::getKey)
                .findFirst();
    }

    /**
     * Liefert den Zustand eines laufenden oder wartenden Streams.
     *
     * @param streamId Kennung
     * @return Zustand oder leer, wenn beendet bzw. unbekannt
     */
    public Optional<State> state(String streamId) {
        return Optional.ofNullable(live.get(streamId)).map(s -> s.state);
    }

    private static void move(String id, Stream stream, State state, List<Transition> out) {
        stream.state = state;
        out.add(new Transition(id, state));
    }
}
