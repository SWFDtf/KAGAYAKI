package de.swfdtf.gameplay;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Hierarchische Attribut- und Stat-Pipeline ({@code #4022}).
 *
 * <p>Jeder Stat besitzt einen Basiswert — konstant ({@link #defineBase}) oder aus anderen Stats abgeleitet
 * ({@link #defineDerived}) — und eine Liste von {@link StatModifier}n in vier {@link ModifierLayer}n. Endwerte werden
 * gecacht; das Hinzufügen/Entfernen eines Modifiers oder das Ändern eines Basiswerts markiert den Stat und
 * transitiv alle von ihm abhängigen Stats als „dirty“. Zirkuläre Abhängigkeiten werden beim Definieren und
 * spätestens bei der Auswertung erkannt und mit {@link IllegalStateException} abgelehnt.</p>
 *
 * <p>Die Auswertung ist deterministisch: Modifier werden je Schicht in Einfügereihenfolge summiert bzw.
 * multipliziert. Nicht thread-sicher.</p>
 */
public final class StatContainer {

    /** Formel eines abgeleiteten Basiswerts. */
    @FunctionalInterface
    public interface DerivedFormula {
        /**
         * Berechnet den Basiswert aus den Endwerten der Abhängigkeiten.
         *
         * @param inputs Endwerte in der Reihenfolge der deklarierten Abhängigkeiten
         * @return Basiswert
         */
        double compute(double[] inputs);
    }

    private static final class Stat {
        private final String name;
        private double base;
        private List<String> dependencies = List.of();
        private DerivedFormula formula;
        private final List<StatModifier> modifiers = new ArrayList<>();
        private final Set<String> dependents = new LinkedHashSet<>();
        private double cached;
        private boolean dirty = true;
        private boolean evaluating;
        private boolean defined;

        private Stat(String name) {
            this.name = name;
        }
    }

    private final Map<String, Stat> stats = new LinkedHashMap<>();
    private long evaluations;

    /** Erzeugt einen leeren Container. */
    public StatContainer() {
    }

    /**
     * Definiert (oder überschreibt) einen Stat mit konstantem Basiswert.
     *
     * @param name Stat-Name
     * @param base Basiswert
     */
    public void defineBase(String name, double base) {
        Stat stat = stat(name);
        unlinkDependencies(stat);
        stat.formula = null;
        stat.dependencies = List.of();
        stat.base = base;
        stat.defined = true;
        invalidate(stat);
    }

    /**
     * Ändert den konstanten Basiswert eines Stats.
     *
     * @param name Stat-Name
     * @param base neuer Basiswert
     * @throws IllegalArgumentException wenn der Stat unbekannt oder abgeleitet ist
     */
    public void setBase(String name, double base) {
        Stat stat = require(name);
        if (stat.formula != null) {
            throw new IllegalArgumentException("Abgeleiteter Stat hat keinen setzbaren Basiswert: " + name);
        }
        stat.base = base;
        invalidate(stat);
    }

    /**
     * Definiert (oder überschreibt) einen abgeleiteten Stat. Abhängigkeiten dürfen auf noch nicht definierte Stats
     * zeigen (Vorwärtsreferenz); diese gelten bis zur Definition als 0.
     *
     * @param name         Stat-Name
     * @param dependencies Namen der Eingangs-Stats
     * @param formula      Formel für den Basiswert
     * @throws IllegalStateException wenn dadurch ein Abhängigkeitszyklus entstünde (der Container bleibt
     *                               unverändert)
     */
    public void defineDerived(String name, List<String> dependencies, DerivedFormula formula) {
        Objects.requireNonNull(formula, "formula");
        List<String> deps = List.copyOf(dependencies);
        List<String> cycle = findCycle(name, deps);
        if (cycle != null) {
            throw new IllegalStateException("Zirkuläre Stat-Abhängigkeit: " + String.join(" -> ", cycle));
        }
        Stat stat = stat(name);
        unlinkDependencies(stat);
        stat.dependencies = deps;
        stat.formula = formula;
        stat.defined = true;
        for (String dep : deps) {
            stat(dep).dependents.add(name);
        }
        invalidate(stat);
    }

    /**
     * Fügt einen Modifier hinzu und invalidiert den Stat samt Abhängigen.
     *
     * @param name     Stat-Name
     * @param modifier Modifier
     */
    public void addModifier(String name, StatModifier modifier) {
        Stat stat = require(name);
        stat.modifiers.add(Objects.requireNonNull(modifier, "modifier"));
        invalidate(stat);
    }

    /**
     * Entfernt einen Modifier (erstes gleiches Vorkommen).
     *
     * @param name     Stat-Name
     * @param modifier Modifier
     * @return {@code true}, wenn er vorhanden war
     */
    public boolean removeModifier(String name, StatModifier modifier) {
        Stat stat = require(name);
        boolean removed = stat.modifiers.remove(modifier);
        if (removed) {
            invalidate(stat);
        }
        return removed;
    }

    /**
     * Entfernt alle Modifier einer Herkunft aus allen Stats.
     *
     * @param source Herkunft
     * @return Anzahl entfernter Modifier
     */
    public int removeModifiersFrom(String source) {
        int removed = 0;
        for (Stat stat : stats.values()) {
            int before = stat.modifiers.size();
            stat.modifiers.removeIf(m -> m.source().equals(source));
            if (stat.modifiers.size() != before) {
                removed += before - stat.modifiers.size();
                invalidate(stat);
            }
        }
        return removed;
    }

    /**
     * Liefert den (gecachten) Endwert eines Stats.
     *
     * @param name Stat-Name
     * @return Endwert
     * @throws IllegalStateException bei zirkulärer Abhängigkeit
     */
    public double get(String name) {
        return evaluate(require(name));
    }

    /**
     * Liefert, ob der Stat definiert ist.
     *
     * @param name Stat-Name
     * @return {@code true}, wenn definiert
     */
    public boolean has(String name) {
        Stat stat = stats.get(name);
        return stat != null && stat.defined;
    }

    /**
     * Liefert, ob der Cache des Stats ungültig ist.
     *
     * @param name Stat-Name
     * @return {@code true}, wenn eine Neuberechnung aussteht
     */
    public boolean isDirty(String name) {
        return require(name).dirty;
    }

    /**
     * Liefert die Anzahl tatsächlich durchgeführter Stat-Neuberechnungen (für Cache-Tests).
     *
     * @return Zähler
     */
    public long evaluationCount() {
        return evaluations;
    }

    /**
     * Liefert die Modifier eines Stats in Einfügereihenfolge.
     *
     * @param name Stat-Name
     * @return unveränderliche Kopie
     */
    public List<StatModifier> modifiers(String name) {
        return List.copyOf(require(name).modifiers);
    }

    /**
     * Wendet die vier Schichten auf einen Basiswert an.
     *
     * @param base      Basiswert
     * @param modifiers Modifier in Einfügereihenfolge
     * @return Endwert
     */
    public static double applyLayers(double base, List<StatModifier> modifiers) {
        double flat = 0.0;
        double additive = 0.0;
        double multiplicative = 1.0;
        StatModifier override = null;
        for (StatModifier m : modifiers) {
            switch (m.layer()) {
                case FLAT -> flat += m.value();
                case ADDITIVE_PERCENT -> additive += m.value();
                case MULTIPLICATIVE_PERCENT -> multiplicative *= 1.0 + m.value();
                case OVERRIDE -> override = m;
                default -> throw new IllegalStateException("Unbekannte Schicht " + m.layer());
            }
        }
        if (override != null) {
            return override.value();
        }
        return (base + flat) * (1.0 + additive) * multiplicative;
    }

    private double evaluate(Stat stat) {
        if (!stat.dirty) {
            return stat.cached;
        }
        if (stat.evaluating) {
            throw new IllegalStateException("Zirkuläre Stat-Abhängigkeit bei " + stat.name);
        }
        stat.evaluating = true;
        try {
            double base = stat.base;
            if (stat.formula != null) {
                double[] inputs = new double[stat.dependencies.size()];
                for (int i = 0; i < inputs.length; i++) {
                    inputs[i] = evaluate(stat(stat.dependencies.get(i)));
                }
                base = stat.formula.compute(inputs);
            }
            stat.cached = applyLayers(base, stat.modifiers);
            stat.dirty = false;
            evaluations++;
            return stat.cached;
        } finally {
            stat.evaluating = false;
        }
    }

    private void invalidate(Stat root) {
        Deque<Stat> work = new ArrayDeque<>();
        work.push(root);
        Set<String> seen = new LinkedHashSet<>();
        while (!work.isEmpty()) {
            Stat stat = work.pop();
            if (!seen.add(stat.name)) {
                continue;
            }
            stat.dirty = true;
            for (String dependent : stat.dependents) {
                work.push(stats.get(dependent));
            }
        }
    }

    private void unlinkDependencies(Stat stat) {
        for (String dep : stat.dependencies) {
            Stat d = stats.get(dep);
            if (d != null) {
                d.dependents.remove(stat.name);
            }
        }
    }

    private List<String> findCycle(String name, List<String> newDeps) {
        for (String dep : newDeps) {
            List<String> path = new ArrayList<>();
            path.add(name);
            if (reaches(dep, name, path, new LinkedHashSet<>())) {
                return path;
            }
        }
        return null;
    }

    private boolean reaches(String current, String target, List<String> path, Set<String> visited) {
        path.add(current);
        if (current.equals(target)) {
            return true;
        }
        if (visited.add(current)) {
            Stat stat = stats.get(current);
            if (stat != null) {
                for (String dep : stat.dependencies) {
                    if (reaches(dep, target, path, visited)) {
                        return true;
                    }
                }
            }
        }
        path.remove(path.size() - 1);
        return false;
    }

    private Stat stat(String name) {
        Objects.requireNonNull(name, "name");
        return stats.computeIfAbsent(name, Stat::new);
    }

    private Stat require(String name) {
        Stat stat = stats.get(name);
        if (stat == null) {
            throw new IllegalArgumentException("Unbekannter Stat: " + name);
        }
        return stat;
    }
}
