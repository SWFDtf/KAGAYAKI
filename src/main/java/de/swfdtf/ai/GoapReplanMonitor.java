package de.swfdtf.ai;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Überwacht einen laufenden GOAP-Plan ({@code #4433}). In jedem {@link #tick} wird der Restplan gegen den aktuellen
 * Weltzustand simuliert: verletzt er eine Vorbedingung oder erreicht er das Ziel nicht mehr, wird sofort im selben
 * Tick neu geplant. Zusätzlich wird im Abstand {@code checkInterval} nach einem günstigeren Alternativpfad gesucht;
 * gewechselt wird erst, wenn er mehr als {@code hysteresis} günstiger ist (gegen Plan-Flackern).
 */
public final class GoapReplanMonitor {

    /** Ergebnis eines Ticks. */
    public enum Event {
        /** Plan unverändert (ggf. um erledigte Aktionen gekürzt). */
        KEPT,
        /** Erstmals geplant. */
        PLANNED,
        /** Neu geplant, weil der Plan ungültig wurde. */
        INVALIDATED,
        /** Auf einen günstigeren Alternativpfad gewechselt. */
        CHEAPER,
        /** Ziel erfüllt. */
        DONE,
        /** Kein Plan möglich. */
        NO_PLAN
    }

    private final GoapPlanner planner;
    private final GoapState goal;
    private final int hysteresis;
    private final int checkInterval;
    private List<GoapAction> remaining = List.of();
    private int sinceCheck;

    /**
     * Erzeugt einen Monitor.
     *
     * @param planner       Planer
     * @param goal          Ziel
     * @param hysteresis    Mindestersparnis, die übertroffen werden muss ({@code >= 0})
     * @param checkInterval Ticks zwischen zwei Alternativsuchen ({@code >= 1})
     */
    public GoapReplanMonitor(GoapPlanner planner, GoapState goal, int hysteresis, int checkInterval) {
        this.planner = Objects.requireNonNull(planner, "planner");
        this.goal = Objects.requireNonNull(goal, "goal");
        if (hysteresis < 0 || checkInterval < 1) {
            throw new IllegalArgumentException("hysteresis >= 0 and checkInterval >= 1 required");
        }
        this.hysteresis = hysteresis;
        this.checkInterval = checkInterval;
    }

    /**
     * Gleicht den Plan mit dem Weltzustand ab. Erledigte Kopf-Aktionen (alle Effekte erfüllt) werden entfernt.
     *
     * @param world aktueller Weltzustand (unbelegte Bits gelten als {@code false})
     * @return was passiert ist
     */
    public Event tick(GoapState world) {
        if (satisfies(world, goal)) {
            remaining = List.of();
            return Event.DONE;
        }
        while (!remaining.isEmpty() && satisfies(world, remaining.get(0).effects())) {
            remaining = remaining.subList(1, remaining.size());
        }
        if (remaining.isEmpty()) {
            return replan(world, Event.PLANNED);
        }
        if (!reachesGoal(world)) {
            return replan(world, Event.INVALIDATED);
        }
        if (++sinceCheck >= checkInterval) {
            sinceCheck = 0;
            Optional<GoapPlan> other = planner.plan(world, goal, GoapPlanner.Direction.FORWARD);
            if (other.isPresent() && other.get().cost() + (long) hysteresis < remainingCost()) {
                remaining = other.get().actions();
                return Event.CHEAPER;
            }
        }
        return Event.KEPT;
    }

    /**
     * Die aktuell auszuführende Aktion.
     *
     * @return Aktion oder leer
     */
    public Optional<GoapAction> current() {
        return remaining.isEmpty() ? Optional.empty() : Optional.of(remaining.get(0));
    }

    /**
     * Restplan in Ausführungsreihenfolge.
     *
     * @return Aktionen
     */
    public List<GoapAction> remaining() {
        return List.copyOf(remaining);
    }

    private Event replan(GoapState world, Event success) {
        sinceCheck = 0;
        Optional<GoapPlan> plan = planner.plan(world, goal, GoapPlanner.Direction.FORWARD);
        remaining = plan.map(GoapPlan::actions).orElse(List.of());
        return plan.isPresent() ? success : Event.NO_PLAN;
    }

    private long remainingCost() {
        long cost = 0;
        for (GoapAction action : remaining) {
            cost += action.cost();
        }
        return cost;
    }

    private boolean reachesGoal(GoapState world) {
        int words = Math.max(world.words(), goal.words());
        for (GoapAction action : remaining) {
            words = Math.max(words, Math.max(action.preconditions().words(), action.effects().words()));
        }
        long[] state = world.values(words);
        for (GoapAction action : remaining) {
            if (!matches(state, action.preconditions(), words)) {
                return false;
            }
            long[] mask = action.effects().mask(words);
            long[] values = action.effects().values(words);
            for (int i = 0; i < words; i++) {
                state[i] = (state[i] & ~mask[i]) | values[i];
            }
        }
        return matches(state, goal, words);
    }

    private static boolean satisfies(GoapState world, GoapState condition) {
        int words = Math.max(world.words(), condition.words());
        return matches(world.values(words), condition, words);
    }

    private static boolean matches(long[] state, GoapState condition, int words) {
        long[] mask = condition.mask(words);
        long[] values = condition.values(words);
        for (int i = 0; i < words; i++) {
            if (((state[i] ^ values[i]) & mask[i]) != 0) {
                return false;
            }
        }
        return true;
    }
}
