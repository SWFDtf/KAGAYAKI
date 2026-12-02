package de.swfdtf.state;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Kombinierte Ziel-Bedingung einer {@link QuestDefinition.Transition} ({@code #4041}): {@link Done} (ein Ziel
 * abgeschlossen), {@link AllOf} (UND), {@link AnyOf} (ODER) und {@link AtLeastN} (mindestens {@code n} Terme).
 */
public sealed interface QuestCondition {

    /**
     * Wertet die Bedingung aus.
     *
     * @param done liefert, ob ein Ziel abgeschlossen ist
     * @return {@code true}, wenn erfüllt
     */
    boolean test(Predicate<String> done);

    /**
     * Sammelt alle referenzierten Ziel-IDs.
     *
     * @param out Zielmenge
     */
    void collectObjectives(Set<String> out);

    /**
     * Ein einzelnes Ziel ist abgeschlossen.
     *
     * @param objectiveId Ziel
     */
    record Done(String objectiveId) implements QuestCondition {
        /** Prüft die Komponenten. */
        public Done {
            Objects.requireNonNull(objectiveId, "objectiveId");
        }

        @Override
        public boolean test(Predicate<String> done) {
            return done.test(objectiveId);
        }

        @Override
        public void collectObjectives(Set<String> out) {
            out.add(objectiveId);
        }
    }

    /**
     * Alle Terme erfüllt.
     *
     * @param terms Terme
     */
    record AllOf(List<QuestCondition> terms) implements QuestCondition {
        /** Kopiert die Terme. */
        public AllOf {
            terms = List.copyOf(terms);
        }

        @Override
        public boolean test(Predicate<String> done) {
            return terms.stream().allMatch(t -> t.test(done));
        }

        @Override
        public void collectObjectives(Set<String> out) {
            terms.forEach(t -> t.collectObjectives(out));
        }
    }

    /**
     * Mindestens ein Term erfüllt.
     *
     * @param terms Terme
     */
    record AnyOf(List<QuestCondition> terms) implements QuestCondition {
        /** Kopiert die Terme. */
        public AnyOf {
            terms = List.copyOf(terms);
        }

        @Override
        public boolean test(Predicate<String> done) {
            return terms.stream().anyMatch(t -> t.test(done));
        }

        @Override
        public void collectObjectives(Set<String> out) {
            terms.forEach(t -> t.collectObjectives(out));
        }
    }

    /**
     * Mindestens {@code n} Terme erfüllt.
     *
     * @param n     Mindestanzahl ({@code 0..terms.size()})
     * @param terms Terme
     */
    record AtLeastN(int n, List<QuestCondition> terms) implements QuestCondition {
        /** Prüft und kopiert die Komponenten. */
        public AtLeastN {
            terms = List.copyOf(terms);
            if (n < 0 || n > terms.size()) {
                throw new IllegalArgumentException("n außerhalb 0.." + terms.size() + ": " + n);
            }
        }

        @Override
        public boolean test(Predicate<String> done) {
            return terms.stream().filter(t -> t.test(done)).count() >= n;
        }

        @Override
        public void collectObjectives(Set<String> out) {
            terms.forEach(t -> t.collectObjectives(out));
        }
    }

    /**
     * Kurzform für {@link Done}.
     *
     * @param objectiveId Ziel
     * @return Bedingung
     */
    static QuestCondition done(String objectiveId) {
        return new Done(objectiveId);
    }

    /**
     * Kurzform für {@link AllOf} über abgeschlossene Ziele.
     *
     * @param objectiveIds Ziele
     * @return Bedingung
     */
    static QuestCondition allOf(String... objectiveIds) {
        return new AllOf(List.of(objectiveIds).stream().map(QuestCondition::done).toList());
    }

    /**
     * Kurzform für {@link AnyOf} über abgeschlossene Ziele.
     *
     * @param objectiveIds Ziele
     * @return Bedingung
     */
    static QuestCondition anyOf(String... objectiveIds) {
        return new AnyOf(List.of(objectiveIds).stream().map(QuestCondition::done).toList());
    }

    /**
     * Kurzform für {@link AtLeastN} über abgeschlossene Ziele.
     *
     * @param n            Mindestanzahl
     * @param objectiveIds Ziele
     * @return Bedingung
     */
    static QuestCondition atLeast(int n, String... objectiveIds) {
        return new AtLeastN(n, List.of(objectiveIds).stream().map(QuestCondition::done).toList());
    }
}
