package de.swfdtf.gameplay;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.PriorityQueue;

/**
 * Initiative- und ATB-Zeitleiste mit Vorschau der nächsten Züge ({@code #4039}).
 *
 * <p>Jeder Teilnehmer füllt seine Leiste mit {@code speed × Modifikator} Einheiten je Zeiteinheit; bei
 * {@link CombatEngine#ATB_THRESHOLD} ist er am Zug. Ändert ein Modifikator (z. B. {@link TimeModifier#HASTE})
 * die Rate, wird die verbleibende Zeit bis zum Zug sofort aus dem aktuellen Füllstand neu berechnet; die Vorschau
 * spiegelt das ohne weiteren Aufruf wider.
 */
public final class AtbTimeline {

    /** Zeitmodifikator eines Teilnehmers. Der Faktor multipliziert die Füllrate. */
    public enum TimeModifier {
        /** Normale Geschwindigkeit. */
        NORMAL(1.0),
        /** Beschleunigt ({@code Haste}): Faktor 1,5. */
        HASTE(1.5),
        /** Verlangsamt ({@code Slow}): Faktor 0,5. */
        SLOW(0.5);

        private final double factor;

        TimeModifier(double factor) {
            this.factor = factor;
        }

        /**
         * Liefert den Geschwindigkeitsfaktor.
         *
         * @return Faktor
         */
        public double factor() {
            return factor;
        }
    }

    /**
     * Ein Zug in der Zeitleiste.
     *
     * @param actorId Teilnehmer
     * @param time    Zeitpunkt, zu dem der Teilnehmer am Zug ist
     */
    public record Turn(String actorId, double time) {
        /** Prüft die Komponenten. */
        public Turn {
            Objects.requireNonNull(actorId, "actorId");
        }
    }

    /** Teilnehmer mit Füllstand am Anker-Zeitpunkt. */
    private static final class Actor {
        private final String id;
        private final double speed;
        private TimeModifier modifier = TimeModifier.NORMAL;
        private double gauge;
        private double anchor;

        private Actor(String id, double speed) {
            this.id = id;
            this.speed = speed;
        }

        private double rate() {
            return speed * modifier.factor();
        }

        private double gaugeAt(double time) {
            return gauge + rate() * (time - anchor);
        }

        private double period() {
            return CombatEngine.ATB_THRESHOLD / rate();
        }

        private double readyAt() {
            return anchor + (CombatEngine.ATB_THRESHOLD - gauge) / rate();
        }
    }

    private final Map<String, Actor> actors = new HashMap<>();
    private double now;

    /** Erzeugt eine leere Zeitleiste bei Zeit {@code 0}. */
    public AtbTimeline() {
        // Leerer Startzustand.
    }

    /**
     * Registriert einen Teilnehmer mit leerer Leiste.
     *
     * @param id    eindeutige Teilnehmer-ID
     * @param speed Geschwindigkeit ({@code > 0})
     */
    public void add(String id, double speed) {
        Objects.requireNonNull(id, "id");
        if (!(speed > 0.0)) {
            throw new IllegalArgumentException("speed muss > 0 sein");
        }
        if (actors.containsKey(id)) {
            throw new IllegalArgumentException("Teilnehmer bereits registriert: " + id);
        }
        actors.put(id, new Actor(id, speed));
    }

    /**
     * Setzt den Zeitmodifikator eines Teilnehmers. Der bisherige Füllstand bleibt erhalten; die Restzeit richtet sich
     * ab sofort nach der neuen Rate.
     *
     * @param id       Teilnehmer
     * @param modifier neuer Modifikator
     */
    public void setModifier(String id, TimeModifier modifier) {
        Actor actor = require(id);
        Objects.requireNonNull(modifier, "modifier");
        actor.gauge = actor.gaugeAt(now);
        actor.anchor = now;
        actor.modifier = modifier;
    }

    /**
     * Liefert die aktuelle Zeit (Zeitpunkt des letzten Zuges).
     *
     * @return Zeit
     */
    public double time() {
        return now;
    }

    /**
     * Liefert die Vorschau der nächsten Züge, ohne den Zustand zu verändern.
     *
     * @param count Anzahl Züge
     * @return die nächsten Züge in Reihenfolge
     */
    public List<Turn> preview(int count) {
        if (count < 0) {
            throw new IllegalArgumentException("count < 0");
        }
        PriorityQueue<Turn> queue = schedule();
        List<Turn> out = new ArrayList<>(count);
        while (out.size() < count && !queue.isEmpty()) {
            Turn turn = queue.poll();
            out.add(turn);
            queue.add(new Turn(turn.actorId(), turn.time() + actors.get(turn.actorId()).period()));
        }
        return List.copyOf(out);
    }

    /**
     * Führt den nächsten Zug aus und setzt den Füllstand des Teilnehmers zurück.
     *
     * @return der ausgeführte Zug
     * @throws IllegalStateException wenn keine Teilnehmer registriert sind
     */
    public Turn next() {
        if (actors.isEmpty()) {
            throw new IllegalStateException("Keine Teilnehmer in der Zeitleiste");
        }
        Turn turn = schedule().peek();
        Actor actor = actors.get(turn.actorId());
        actor.gauge = 0.0;
        actor.anchor = turn.time();
        now = turn.time();
        return turn;
    }

    private PriorityQueue<Turn> schedule() {
        PriorityQueue<Turn> queue = new PriorityQueue<>(
                Comparator.comparingDouble(Turn::time).thenComparing(Turn::actorId));
        for (Actor actor : actors.values()) {
            queue.add(new Turn(actor.id, actor.readyAt()));
        }
        return queue;
    }

    private Actor require(String id) {
        Actor actor = actors.get(Objects.requireNonNull(id, "id"));
        if (actor == null) {
            throw new IllegalArgumentException("Unbekannter Teilnehmer: " + id);
        }
        return actor;
    }
}
