package de.swfdtf.ai;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.ToDoubleFunction;

/**
 * Wählt vor der Planersuche das dringendste Ziel ({@code #4459}).
 *
 * @param <C> Kontext, aus dem die Relevanz berechnet wird
 */
public final class GoapGoalArbitrator<C> {

    /**
     * Ein Ziel mit dynamischer Relevanz.
     *
     * @param name      Name
     * @param state     Zielzustand
     * @param relevance Relevanz im Kontext; {@code <= 0} heißt inaktiv
     * @param <C>       Kontext
     */
    public record Goal<C>(String name, GoapState state, ToDoubleFunction<C> relevance) {

        /**
         * Prüft die Bestandteile.
         */
        public Goal {
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(state, "state");
            Objects.requireNonNull(relevance, "relevance");
        }
    }

    /**
     * Gewähltes Ziel mit Plan.
     *
     * @param goal Ziel
     * @param plan Plan dorthin
     * @param <C>  Kontext
     */
    public record Choice<C>(Goal<C> goal, GoapPlan plan) {
    }

    private final List<Goal<C>> goals;

    /**
     * Legt die Ziele fest; bei gleicher Relevanz gewinnt das zuerst genannte.
     *
     * @param goals Ziele
     */
    public GoapGoalArbitrator(List<Goal<C>> goals) {
        this.goals = List.copyOf(goals);
    }

    /**
     * Relevantestes aktives Ziel.
     *
     * @param context Kontext
     * @return Ziel, falls eines aktiv ist
     */
    public Optional<Goal<C>> select(C context) {
        return ranked(context).stream().findFirst();
    }

    /**
     * Plant für das relevanteste Ziel; ist es unerreichbar, kommt das nächste an die Reihe.
     *
     * @param context Kontext
     * @param world   Weltzustand
     * @param planner Planer
     * @return Ziel und Plan
     */
    public Optional<Choice<C>> plan(C context, GoapState world, GoapPlanner planner) {
        for (Goal<C> goal : ranked(context)) {
            Optional<GoapPlan> plan = planner.plan(world, goal.state(), GoapPlanner.Direction.FORWARD);
            if (plan.isPresent()) {
                return Optional.of(new Choice<>(goal, plan.get()));
            }
        }
        return Optional.empty();
    }

    private List<Goal<C>> ranked(C context) {
        record Scored<T>(Goal<T> goal, double score) {
        }

        return goals.stream().map(g -> new Scored<>(g, g.relevance().applyAsDouble(context)))
                .filter(s -> s.score() > 0)
                .sorted(Comparator.comparingDouble((Scored<C> s) -> s.score()).reversed())
                .map(Scored::goal).toList();
    }
}
