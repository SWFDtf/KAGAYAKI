package de.swfdtf.ai;

import java.util.Objects;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;

/**
 * Fluenter Aufbau einer {@link GoapAction} ({@code #4458}).
 */
public final class GoapActionBuilder {

    private final String name;
    private final GoapState preconditions = new GoapState();
    private final GoapState effects = new GoapState();
    private int cost = 1;
    private Predicate<GoapState> check;
    private ToIntFunction<GoapState> dynamicCost;

    GoapActionBuilder(String name) {
        this.name = Objects.requireNonNull(name, "name");
    }

    /**
     * Symbolische Vorbedingung.
     *
     * @param bit   Fakt
     * @param value verlangter Wert
     * @return dieser Builder
     */
    public GoapActionBuilder require(int bit, boolean value) {
        preconditions.set(bit, value);
        return this;
    }

    /**
     * Wirkung.
     *
     * @param bit   Fakt
     * @param value neuer Wert
     * @return dieser Builder
     */
    public GoapActionBuilder effect(int bit, boolean value) {
        effects.set(bit, value);
        return this;
    }

    /**
     * Grundkosten; sie sind zugleich die Untergrenze für den Kosten-Callback.
     *
     * @param value Kosten {@code > 0}
     * @return dieser Builder
     */
    public GoapActionBuilder cost(int value) {
        this.cost = value;
        return this;
    }

    /**
     * Kosten-Callback; Werte unter den Grundkosten werden angehoben, damit die A*-Heuristik zulässig bleibt.
     *
     * @param callback Kosten im Zustand der Suche
     * @return dieser Builder
     */
    public GoapActionBuilder dynamicCost(ToIntFunction<GoapState> callback) {
        this.dynamicCost = Objects.requireNonNull(callback, "callback");
        return this;
    }

    /**
     * Prozedurale Vorbedingung (etwa Sichtlinie); sie wird schon bei der Expansion geprüft.
     *
     * @param predicate Prüfung gegen den Zustand der Suche
     * @return dieser Builder
     */
    public GoapActionBuilder check(Predicate<GoapState> predicate) {
        this.check = Objects.requireNonNull(predicate, "predicate");
        return this;
    }

    /**
     * Baut die Aktion.
     *
     * @return Aktion
     */
    public GoapAction build() {
        return new GoapAction(name, cost, preconditions, effects, check, dynamicCost);
    }
}
