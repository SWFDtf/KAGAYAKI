package de.swfdtf.tools;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.function.Predicate;

/**
 * Simuliert gewichtete Spieldurchläufe eines Dialogbaums und zählt die erreichten Endings ({@code #1378}).
 *
 * <p>Ein Durchlauf wählt in jedem {@link Step} zufällig eine {@link Option} nach Gewicht, wendet deren
 * Zustandsänderungen an und prüft danach die Endings in Reihenfolge. Das erste Ending, dessen Bedingung
 * zutrifft, wird gezählt. Endings ohne Treffer erzeugen eine Balance-Warnung. Der Zufall ist seed-basiert
 * und daher reproduzierbar.</p>
 */
public final class DialogTreeMonteCarlo {

    /** Standardanzahl an Durchläufen aus {@code #1378}. */
    public static final int DEFAULT_RUNS = 10_000;

    /** Schlüssel im Ergebnis für Durchläufe, die kein Ending erreichen. */
    public static final String NO_ENDING = "(kein Ending)";

    private DialogTreeMonteCarlo() {
    }

    /**
     * Wahlmöglichkeit mit Gewicht und Zustandsänderungen.
     *
     * @param weight relatives Gewicht, muss größer als 0 sein
     * @param effect Zustandsvariable auf Zuwachs (kann leer sein)
     */
    public record Option(double weight, Map<String, Integer> effect) {

        /** Macht die Wirkung unveränderlich. */
        public Option {
            if (!(weight > 0)) {
                throw new IllegalArgumentException("Gewicht muss größer als 0 sein");
            }
            effect = Map.copyOf(effect);
        }
    }

    /**
     * Entscheidungspunkt mit mindestens einer Option.
     *
     * @param options Optionen
     */
    public record Step(List<Option> options) {

        /** Macht die Optionsliste unveränderlich und prüft, dass sie nicht leer ist. */
        public Step {
            options = List.copyOf(options);
            if (options.isEmpty()) {
                throw new IllegalArgumentException("Schritt ohne Optionen");
            }
        }
    }

    /**
     * Ende des Dialogs mit Bedingung über den Endzustand.
     *
     * @param id        Kennung des Endings
     * @param condition Bedingung über die Zustandsvariablen
     */
    public record Ending(String id, Predicate<Map<String, Integer>> condition) {
    }

    /**
     * Ergebnis einer Simulation.
     *
     * @param runs     Anzahl der Durchläufe
     * @param hits     Trefferzahl je Ending in der Reihenfolge der Eingabe, zuletzt {@link #NO_ENDING}
     * @param warnings Balance-Warnungen für Endings ohne Treffer
     */
    public record Report(int runs, Map<String, Integer> hits, List<String> warnings) {

        /** Macht Trefferkarte und Warnungen unveränderlich. */
        public Report {
            hits = Map.copyOf(hits);
            warnings = List.copyOf(warnings);
        }
    }

    /**
     * Simuliert den Dialogbaum.
     *
     * @param steps   Entscheidungspunkte in Reihenfolge
     * @param endings mögliche Endings in Prioritätsreihenfolge
     * @param runs    Anzahl der Durchläufe
     * @param seed    Zufallsseed
     * @return Trefferkarte und Warnungen
     */
    public static Report simulate(List<Step> steps, List<Ending> endings, int runs, long seed) {
        Objects.requireNonNull(steps, "steps");
        Objects.requireNonNull(endings, "endings");
        if (runs <= 0) {
            throw new IllegalArgumentException("runs muss positiv sein");
        }
        Random random = new Random(seed);
        Map<String, Integer> hits = new LinkedHashMap<>();
        for (Ending ending : endings) {
            hits.put(ending.id(), 0);
        }
        hits.put(NO_ENDING, 0);
        for (int run = 0; run < runs; run++) {
            Map<String, Integer> state = new HashMap<>();
            for (Step step : steps) {
                Option chosen = pick(step, random);
                chosen.effect().forEach((key, delta) -> state.merge(key, delta, Integer::sum));
            }
            String reached = NO_ENDING;
            for (Ending ending : endings) {
                if (ending.condition().test(state)) {
                    reached = ending.id();
                    break;
                }
            }
            hits.merge(reached, 1, Integer::sum);
        }
        List<String> warnings = new ArrayList<>();
        for (Ending ending : endings) {
            if (hits.get(ending.id()) == 0) {
                warnings.add("Ending '" + ending.id() + "' in " + runs
                        + " Durchläufen nie erreicht: Bedingung unmöglich oder unbalanciert");
            }
        }
        return new Report(runs, hits, warnings);
    }

    private static Option pick(Step step, Random random) {
        double total = 0;
        for (Option option : step.options()) {
            total += option.weight();
        }
        double roll = random.nextDouble() * total;
        double acc = 0;
        for (Option option : step.options()) {
            acc += option.weight();
            if (roll < acc) {
                return option;
            }
        }
        return step.options().get(step.options().size() - 1);
    }
}
