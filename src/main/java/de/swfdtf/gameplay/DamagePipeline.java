package de.swfdtf.gameplay;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Erweiterbare Schadensformel ({@code #4036}) aus den Phasen {@link Phase#BASE_POWER}, {@link Phase#STAT_SCALING},
 * {@link Phase#CRIT_CHECK}, {@link Phase#ELEMENTAL_MULTIPLIER}, {@link Phase#ARMOR_MITIGATION} und
 * {@link Phase#FINAL_CLAMP}. Jede Phase lässt sich über {@link #replace(Phase, PhaseFunction)} austauschen.
 *
 * <p>Die letzte Phase rundet auf eine Ganzzahl und setzt für nicht absorbierende Treffer (Wert {@code >= 0}) den
 * {@link DamageRequest#minDamage()} als Untergrenze;
 * immune Ziele (Faktor 0) erhalten dagegen 0. Absorbierende Treffer (negativer Wert) bleiben negativ und
 * werden von {@link DamageTypeMatrix#applyToHp(long, long, long)} als Heilung angewendet. Der Kritische-Treffer-Wurf
 * nutzt den übergebenen {@link SeededRandom}. Nicht thread-sicher.</p>
 */
public final class DamagePipeline {

    /** Phasen der Schadensformel in Auswertungsreihenfolge. */
    public enum Phase {
        /** Grundstärke. */
        BASE_POWER,
        /** Skalierung mit dem Angriffswert. */
        STAT_SCALING,
        /** Kritischer Treffer. */
        CRIT_CHECK,
        /** Elementar-Multiplikator aus der Matrix. */
        ELEMENTAL_MULTIPLIER,
        /** Verteidigungs-Minderung. */
        ARMOR_MITIGATION,
        /** Rundung und Mindestschaden. */
        FINAL_CLAMP
    }

    /** Austauschbare Phasenfunktion. */
    @FunctionalInterface
    public interface PhaseFunction {
        /**
         * Berechnet den Wert nach der Phase.
         *
         * @param request Eingabe
         * @param value   Wert vor der Phase
         * @param random  deterministischer Zufallsstrom
         * @return Wert nach der Phase
         */
        double apply(DamageRequest request, double value, SeededRandom random);
    }

    private final Map<Phase, PhaseFunction> phases = new EnumMap<>(Phase.class);
    private final SeededRandom random;

    /**
     * Erzeugt die Standard-Pipeline.
     *
     * @param matrix Elementar-Matrix
     * @param random deterministischer Zufallsstrom für Kritische Treffer
     */
    public DamagePipeline(DamageTypeMatrix matrix, SeededRandom random) {
        Objects.requireNonNull(matrix, "matrix");
        this.random = Objects.requireNonNull(random, "random");
        phases.put(Phase.BASE_POWER, (r, v, rng) -> r.basePower());
        phases.put(Phase.STAT_SCALING, (r, v, rng) -> v * (1.0 + r.attack() / 100.0));
        phases.put(Phase.CRIT_CHECK, (r, v, rng) -> {
            double roll = (rng.nextLong() >>> 11) * 0x1.0p-53;
            return roll < r.critChance() ? v * r.critMultiplier() : v;
        });
        phases.put(Phase.ELEMENTAL_MULTIPLIER,
                (r, v, rng) -> r.type() == DamageType.TRUE ? v : v * matrix.factor(r.targetId(), r.type()));
        phases.put(Phase.ARMOR_MITIGATION, (r, v, rng) -> v > 0 ? v * 100.0 / (100.0 + r.defense()) : v);
        phases.put(Phase.FINAL_CLAMP, (r, v, rng) -> {
            if (r.type() != DamageType.TRUE && matrix.factor(r.targetId(), r.type()) == 0.0) {
                return 0;
            }
            long rounded = Math.round(v);
            return v >= 0 ? Math.max(r.minDamage(), rounded) : rounded;
        });
    }

    /**
     * Ersetzt die Funktion einer Phase.
     *
     * @param phase    Phase
     * @param function neue Funktion
     */
    public void replace(Phase phase, PhaseFunction function) {
        phases.put(Objects.requireNonNull(phase, "phase"), Objects.requireNonNull(function, "function"));
    }

    /**
     * Wertet die Schadensformel aus und liefert das vollständige Protokoll.
     *
     * @param request Eingabe
     * @return Protokoll mit allen Phasen und Endschaden
     */
    public DamageBreakdown resolve(DamageRequest request) {
        Objects.requireNonNull(request, "request");
        List<DamageBreakdown.Step> steps = new ArrayList<>();
        double value = 0;
        for (Phase phase : Phase.values()) {
            double before = value;
            value = phases.get(phase).apply(request, value, random);
            steps.add(new DamageBreakdown.Step(phase, before, value));
        }
        return new DamageBreakdown(request.targetId(), steps, (long) value);
    }
}
