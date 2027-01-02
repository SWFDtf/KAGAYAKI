package de.swfdtf.ai;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Gestaffelte Wachsamkeit mit Abkling-Timern ({@code #4473}). Jeder Wechsel geht als {@link Transition} an die
 * Zuhörer (Musik, Animation, Barks).
 */
public final class AlertnessStateMachine {

    /** Wachsamkeitsstufen in aufsteigender Dringlichkeit; {@code SEARCHING} folgt auf den Kampf. */
    public enum State {
        /** Ahnungslos. */
        UNAWARE,
        /** Misstrauisch. */
        SUSPICIOUS,
        /** Untersucht eine Stelle. */
        INVESTIGATING,
        /** Im Kampf. */
        COMBAT,
        /** Sucht den verlorenen Gegner. */
        SEARCHING
    }

    /** Wahrnehmungen. */
    public enum Stimulus {
        /** Flüchtiger Blick. */
        GLIMPSE,
        /** Verdächtiges Geräusch. */
        NOISE,
        /** Gegner klar gesehen. */
        SIGHT
    }

    /**
     * Zustandswechsel.
     *
     * @param from vorher
     * @param to   nachher
     */
    public record Transition(State from, State to) {
    }

    private final Map<State, Double> decay = new EnumMap<>(State.class);
    private final List<Consumer<Transition>> listeners = new ArrayList<>();
    private State state = State.UNAWARE;
    private double quiet;

    /** Vorgabezeiten: 5 s misstrauisch, 10 s untersuchen, 3 s ohne Sicht bis zur Suche, 20 s Suche. */
    public AlertnessStateMachine() {
        decay.put(State.SUSPICIOUS, 5.0);
        decay.put(State.INVESTIGATING, 10.0);
        decay.put(State.COMBAT, 3.0);
        decay.put(State.SEARCHING, 20.0);
    }

    /**
     * Setzt die Abklingzeit einer Stufe.
     *
     * @param level   Stufe außer {@code UNAWARE}
     * @param seconds Sekunden ohne Reiz
     */
    public void setDecay(State level, double seconds) {
        if (level == State.UNAWARE || !(seconds > 0)) {
            throw new IllegalArgumentException("decay needs an alert state and a positive time");
        }
        decay.put(level, seconds);
    }

    /**
     * Meldet Zuhörer an.
     *
     * @param listener Zuhörer
     */
    public void addListener(Consumer<Transition> listener) {
        listeners.add(Objects.requireNonNull(listener, "listener"));
    }

    /**
     * Jetzige Stufe.
     *
     * @return Stufe
     */
    public State state() {
        return state;
    }

    /**
     * Verarbeitet eine Wahrnehmung; sie setzt die Abklingzeit zurück.
     *
     * @param stimulus Reiz
     */
    public void stimulus(Stimulus stimulus) {
        quiet = 0;
        State next = state;
        if (stimulus == Stimulus.SIGHT) {
            next = State.COMBAT;
        } else if (stimulus == Stimulus.NOISE && state != State.COMBAT) {
            next = State.INVESTIGATING;
        } else if (stimulus == Stimulus.GLIMPSE && state == State.UNAWARE) {
            next = State.SUSPICIOUS;
        } else if (stimulus == Stimulus.GLIMPSE && (state == State.SUSPICIOUS || state == State.SEARCHING)) {
            next = State.INVESTIGATING;
        }
        change(next);
    }

    /**
     * Lässt Zeit ohne Reiz vergehen.
     *
     * @param seconds Sekunden
     */
    public void update(double seconds) {
        if (state == State.UNAWARE) {
            return;
        }
        quiet += seconds;
        if (quiet >= decay.get(state)) {
            quiet = 0;
            State lower = State.UNAWARE;
            if (state == State.COMBAT) {
                lower = State.SEARCHING;
            } else if (state == State.INVESTIGATING) {
                lower = State.SUSPICIOUS;
            }
            change(lower);
        }
    }

    private void change(State next) {
        if (next == state) {
            return;
        }
        Transition transition = new Transition(state, next);
        state = next;
        listeners.forEach(l -> l.accept(transition));
    }
}
