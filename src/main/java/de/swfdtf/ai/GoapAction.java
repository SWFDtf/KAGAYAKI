package de.swfdtf.ai;

import java.util.Objects;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;

/**
 * GOAP-Aktion mit Vorbedingungen, Effekten und positiven Ganzzahlkosten ({@code #4425}).
 *
 * @param name          Name
 * @param cost          Kosten (&gt; 0)
 * @param preconditions Vorbedingungen
 * @param effects       Effekte
 * @param check         Prozedural-Check ({@code #4458}) oder {@code null}
 * @param dynamicCost   Kosten-Callback oder {@code null}
 */
public record GoapAction(String name, int cost, GoapState preconditions, GoapState effects,
                         Predicate<GoapState> check, ToIntFunction<GoapState> dynamicCost) {

    /**
     * Aktion ohne Prozedural-Check und Kosten-Callback.
     *
     * @param name          Name
     * @param cost          Kosten {@code > 0}
     * @param preconditions Vorbedingungen
     * @param effects       Wirkungen
     */
    public GoapAction(String name, int cost, GoapState preconditions, GoapState effects) {
        this(name, cost, preconditions, effects, null, null);
    }

    /**
     * Fluenter Aufbau ({@code #4458}).
     *
     * @param name Name der Aktion
     * @return Builder
     */
    public static GoapActionBuilder builder(String name) {
        return new GoapActionBuilder(name);
    }

    /**
     * Validiert die Aktion.
     *
     * @param name          Name
     * @param cost          Kosten (&gt; 0)
     * @param preconditions Vorbedingungen
     * @param effects       Effekte
     * @param check         Prozedural-Check oder {@code null}
     * @param dynamicCost   Kosten-Callback oder {@code null}
     */
    public GoapAction {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(preconditions, "preconditions");
        Objects.requireNonNull(effects, "effects");
        if (cost <= 0) {
            throw new IllegalArgumentException("cost must be positive");
        }
    }
}
