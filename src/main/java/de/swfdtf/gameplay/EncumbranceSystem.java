package de.swfdtf.gameplay;

import java.util.Objects;

/**
 * Gewichts- und Überladungssystem ({@code #4031}). Das Gesamtgewicht aus Inventar und Ausrüstung wird gegen die
 * Tragekapazität des Stats {@value #CARRY_CAPACITY} geprüft. Über dem Schwellenwert {@code encumberedAbove} wirkt
 * die Stufe {@link Load#ENCUMBERED}, strikt über {@code overburdenedAbove} die Stufe {@link Load#OVERBURDENED}.
 * Die Stufen sind exklusiv: Ein Wechsel entfernt die Debuffs der alten Stufe, bevor die neue gebunden wird. Die
 * Debuffs wirken multiplikativ auf {@value #MOVE_SPEED} und {@value #EVASION} und tragen die Herkunft der Stufe
 * ({@code Encumbered} oder {@code Overburdened}). Nicht thread-sicher.
 */
public final class EncumbranceSystem {

    /** Stat der Tragekapazität. */
    public static final String CARRY_CAPACITY = "CarryCapacity";
    /** Stat der Bewegungsgeschwindigkeit. */
    public static final String MOVE_SPEED = "MoveSpeed";
    /** Stat der Ausweichchance. */
    public static final String EVASION = "Evasion";

    private static final String SOURCE_ENCUMBERED = "Encumbered";
    private static final String SOURCE_OVERBURDENED = "Overburdened";

    /** Überladungsstufe. */
    public enum Load {
        /** Unter dem Schwellenwert, ohne Debuffs. */
        NORMAL,
        /** Über {@code encumberedAbove}. */
        ENCUMBERED,
        /** Strikt über {@code overburdenedAbove}. */
        OVERBURDENED
    }

    /**
     * Schwellenwerte und Debuffs. Schwellenwerte sind Anteile der Tragekapazität, Debuffs Anteile der Basiswerte.
     *
     * @param encumberedAbove          Anteil, ab dem {@link Load#ENCUMBERED} gilt (exklusiv)
     * @param overburdenedAbove        Anteil, ab dem {@link Load#OVERBURDENED} gilt (exklusiv)
     * @param encumberedMovePenalty    Minderung von {@value #MOVE_SPEED} bei {@link Load#ENCUMBERED}
     * @param overburdenedMovePenalty  Minderung von {@value #MOVE_SPEED} bei {@link Load#OVERBURDENED}
     * @param encumberedEvasionPenalty Minderung von {@value #EVASION} bei {@link Load#ENCUMBERED}
     * @param overburdenedEvasionPenalty Minderung von {@value #EVASION} bei {@link Load#OVERBURDENED}
     */
    public record Rules(
            double encumberedAbove,
            double overburdenedAbove,
            double encumberedMovePenalty,
            double overburdenedMovePenalty,
            double encumberedEvasionPenalty,
            double overburdenedEvasionPenalty) {

        /** Standardwerte: 75 % / 100 %, Bewegung −10 % / −25 %, Ausweichen −5 % / −15 %. */
        public static final Rules DEFAULT = new Rules(0.75, 1.0, 0.10, 0.25, 0.05, 0.15);

        /** Prüft Schwellen (aufsteigend, nicht negativ) und Minderungen (in {@code [0, 1)}). */
        public Rules {
            if (encumberedAbove < 0.0 || overburdenedAbove <= encumberedAbove) {
                throw new IllegalArgumentException("Schwellen müssen 0 <= encumbered < overburdened sein");
            }
            double[] penalties = {
                encumberedMovePenalty, overburdenedMovePenalty, encumberedEvasionPenalty, overburdenedEvasionPenalty
            };
            for (double penalty : penalties) {
                if (!(penalty >= 0.0 && penalty < 1.0)) {
                    throw new IllegalArgumentException("Minderung muss in [0, 1) liegen: " + penalty);
                }
            }
        }
    }

    private final StatContainer stats;
    private final Rules rules;
    private Load current = Load.NORMAL;

    /**
     * Erzeugt das System. Die Stats {@value #CARRY_CAPACITY}, {@value #MOVE_SPEED} und {@value #EVASION} müssen
     * im Container definiert sein.
     *
     * @param stats Stat-Container des Trägers
     * @param rules Schwellen und Debuffs
     * @throws IllegalArgumentException wenn einer der Stats fehlt
     */
    public EncumbranceSystem(StatContainer stats, Rules rules) {
        this.stats = Objects.requireNonNull(stats, "stats");
        this.rules = Objects.requireNonNull(rules, "rules");
        for (String stat : new String[] {CARRY_CAPACITY, MOVE_SPEED, EVASION}) {
            if (!stats.has(stat)) {
                throw new IllegalArgumentException("Stat fehlt im Container: " + stat);
            }
        }
    }

    /**
     * Summiert das Gewicht von Inventar und angelegter Ausrüstung.
     *
     * @param inventory Inventar
     * @param loadout   Ausrüstung
     * @return Gesamtgewicht
     */
    public static double totalWeight(InventoryContainer inventory, EquipmentLoadout loadout) {
        double total = 0.0;
        for (ItemInstance item : inventory.contents()) {
            total += item.weight();
        }
        for (ItemInstance item : loadout.equippedItems()) {
            total += item.weight();
        }
        return total;
    }

    /**
     * Berechnet die Stufe für ein Gesamtgewicht und bindet bzw. entfernt die Debuffs bei einem Wechsel.
     *
     * @param totalWeight Gesamtgewicht ({@code >= 0})
     * @return neue Stufe
     */
    public Load update(double totalWeight) {
        if (!(totalWeight >= 0.0) || Double.isInfinite(totalWeight)) {
            throw new IllegalArgumentException("Gewicht muss endlich und >= 0 sein: " + totalWeight);
        }
        double capacity = stats.get(CARRY_CAPACITY);
        if (!(capacity > 0.0)) {
            throw new IllegalStateException("Tragekapazität muss > 0 sein: " + capacity);
        }
        double ratio = totalWeight / capacity;
        Load next;
        if (ratio > rules.overburdenedAbove()) {
            next = Load.OVERBURDENED;
        } else if (ratio > rules.encumberedAbove()) {
            next = Load.ENCUMBERED;
        } else {
            next = Load.NORMAL;
        }
        if (next != current) {
            apply(next);
        }
        return current;
    }

    /**
     * Liefert die aktuelle Stufe.
     *
     * @return Stufe
     */
    public Load load() {
        return current;
    }

    private void apply(Load next) {
        stats.removeModifiersFrom(SOURCE_ENCUMBERED);
        stats.removeModifiersFrom(SOURCE_OVERBURDENED);
        if (next == Load.ENCUMBERED) {
            bind(SOURCE_ENCUMBERED, rules.encumberedMovePenalty(), rules.encumberedEvasionPenalty());
        } else if (next == Load.OVERBURDENED) {
            bind(SOURCE_OVERBURDENED, rules.overburdenedMovePenalty(), rules.overburdenedEvasionPenalty());
        }
        current = next;
    }

    private void bind(String source, double movePenalty, double evasionPenalty) {
        stats.addModifier(MOVE_SPEED, new StatModifier(source, ModifierLayer.MULTIPLICATIVE_PERCENT, -movePenalty));
        stats.addModifier(EVASION, new StatModifier(source, ModifierLayer.MULTIPLICATIVE_PERCENT, -evasionPenalty));
    }
}
