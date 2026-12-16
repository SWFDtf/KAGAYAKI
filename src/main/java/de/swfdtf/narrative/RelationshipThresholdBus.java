package de.swfdtf.narrative;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Schwellenwert-Trigger-Bus über dem {@link RelationshipGraph} ({@code #4241}).
 *
 * <p>Ein mit {@link #onThresholdCrossed} registrierter Rückruf feuert beim Überschreiten genau einmal und wird erst
 * wieder scharf, wenn der Wert die Rückfallschwelle ({@code value} ∓ {@code hysteresis}) <em>echt</em> verlassen hat.
 * Ist die Bedingung schon bei der Registrierung erfüllt, gilt das nicht als Überschreiten. Ein Rollback des Graphen
 * stellt den Scharf-Zustand des Ziel-Ticks wieder her, ohne zu feuern. Bewertet wird der Stand nach jeder
 * Transaktion. Nicht threadsicher.</p>
 */
public final class RelationshipThresholdBus implements RelationshipGraph.ChangeListener {

    /** Vergleichsoperator der Schwelle. */
    public enum Op {
        /** Wert ≥ Schwelle; scharf wieder bei Wert &lt; Schwelle − Hysterese. */
        GREATER_OR_EQUAL,
        /** Wert &gt; Schwelle; scharf wieder bei Wert ≤ Schwelle − Hysterese. */
        GREATER,
        /** Wert ≤ Schwelle; scharf wieder bei Wert &gt; Schwelle + Hysterese. */
        LESS_OR_EQUAL,
        /** Wert &lt; Schwelle; scharf wieder bei Wert ≥ Schwelle + Hysterese. */
        LESS
    }

    /**
     * Ausgelöstes Ereignis.
     *
     * @param charA Quellcharakter
     * @param charB Zielcharakter
     * @param axis  Achse
     * @param op    Operator
     * @param value Schwelle in Punkten
     * @param now   aktueller Wert in Punkten
     * @param tick  Tick der auslösenden Transaktion
     */
    public record Crossing(CharacterId charA, CharacterId charB, RelationAxis axis, Op op, double value,
                           double now, long tick) {
    }

    private static final class Watch {
        private final CharacterId from;
        private final CharacterId to;
        private final RelationAxis axis;
        private final Op op;
        private final long limit;
        private final long release;
        private final Consumer<Crossing> action;
        private boolean armed;

        private Watch(CharacterId from, CharacterId to, RelationAxis axis, Op op, long limit, long release,
                      Consumer<Crossing> action) {
            this.from = from;
            this.to = to;
            this.axis = axis;
            this.op = op;
            this.limit = limit;
            this.release = release;
            this.action = action;
        }

        private boolean met(long v) {
            return switch (op) {
                case GREATER_OR_EQUAL -> v >= limit;
                case GREATER -> v > limit;
                case LESS_OR_EQUAL -> v <= limit;
                case LESS -> v < limit;
            };
        }

        private boolean released(long v) {
            return switch (op) {
                case GREATER_OR_EQUAL -> v < release;
                case GREATER -> v <= release;
                case LESS_OR_EQUAL -> v > release;
                case LESS -> v >= release;
            };
        }
    }

    private record Flip(long tick, Watch watch) {
    }

    private final RelationshipGraph graph;
    private final List<Watch> watches = new ArrayList<>();
    private final List<Flip> flips = new ArrayList<>();

    /**
     * Erzeugt den Bus und meldet ihn am Graphen an.
     *
     * @param graph beobachteter Graph
     */
    public RelationshipThresholdBus(RelationshipGraph graph) {
        this.graph = Objects.requireNonNull(graph, "graph");
        graph.addChangeListener(this);
    }

    /**
     * Registriert eine Schwelle.
     *
     * @param charA      Quellcharakter
     * @param charB      Zielcharakter
     * @param axis       Achse
     * @param op         Operator
     * @param value      Schwelle in Punkten
     * @param hysteresis Abstand der Rückfallschwelle in Punkten ({@code ≥ 0})
     * @param action     Rückruf beim Überschreiten
     */
    public void onThresholdCrossed(CharacterId charA, CharacterId charB, RelationAxis axis, Op op, double value,
                                   double hysteresis, Consumer<Crossing> action) {
        Objects.requireNonNull(charA, "charA");
        Objects.requireNonNull(charB, "charB");
        Objects.requireNonNull(axis, "axis");
        Objects.requireNonNull(op, "op");
        Objects.requireNonNull(action, "action");
        if (!Double.isFinite(value) || !Double.isFinite(hysteresis) || hysteresis < 0) {
            throw new IllegalArgumentException("ungültige Schwelle: " + value + " / " + hysteresis);
        }
        long limit = Math.round(value * RelationshipGraph.UNITS_PER_POINT);
        long band = Math.round(hysteresis * RelationshipGraph.UNITS_PER_POINT);
        boolean upward = op == Op.GREATER || op == Op.GREATER_OR_EQUAL;
        Watch watch = new Watch(charA, charB, axis, op, limit, upward ? limit - band : limit + band, action);
        watch.armed = !watch.met(graph.value(charA, charB, axis));
        watches.add(watch);
    }

    @Override
    public void onApplied(RelationshipGraph.Batch batch) {
        for (Watch w : List.copyOf(watches)) {
            long v = graph.value(w.from, w.to, w.axis);
            boolean fire = w.armed && w.met(v);
            if (fire || !w.armed && w.released(v)) {
                w.armed = !w.armed;
                flips.add(new Flip(batch.tick(), w));
            }
            if (fire) {
                w.action.accept(new Crossing(w.from, w.to, w.axis, w.op,
                        w.limit / (double) RelationshipGraph.UNITS_PER_POINT,
                        v / (double) RelationshipGraph.UNITS_PER_POINT, batch.tick()));
            }
        }
    }

    @Override
    public void onRolledBack(long tick) {
        flips.removeIf(flip -> {
            boolean undo = flip.tick() > tick;
            if (undo) {
                flip.watch().armed = !flip.watch().armed;
            }
            return undo;
        });
    }
}
