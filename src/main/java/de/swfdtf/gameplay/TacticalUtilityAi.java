package de.swfdtf.gameplay;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Utility-AI-Zugplaner für Taktik-Gegner in {@code TURN_TACTICS} ({@code #3057}): bewertet erreichbare
 * Zielkacheln nach Schadenserwartung, eigener Deckung, Heilbedarf und Fokus-Feuer auf geschwächte Helden.
 * Wählt bei gleichem Seed deterministisch denselben Zug. Nicht thread-sicher.
 */
public final class TacticalUtilityAi {

    /**
     * Gewichtungsfaktoren der Utility-Bewertung.
     *
     * @param expectedDamage Gewicht der Schadenserwartung
     * @param selfCover      Gewicht der eigenen Deckung
     * @param healNeed       Gewicht des Heilbedarfs
     * @param focusFire      Gewicht für Fokus-Feuer auf geschwächte Ziele
     * @param approach       Gewicht der Annäherung außerhalb der Angriffsreichweite
     */
    public record Weights(
            double expectedDamage,
            double selfCover,
            double healNeed,
            double focusFire,
            double approach
    ) {
        /** Standardgewichtung für ausgewogene Taktik-Gegner. */
        public static final Weights DEFAULT = new Weights(2.0, 1.5, 2.8, 2.2, 0.8);
    }

    /**
     * Zustand der planenden Einheit.
     *
     * @param id         Einheiten-Kennung
     * @param x          aktuelle Spalte
     * @param y          aktuelle Zeile
     * @param hp         aktuelle Lebenspunkte
     * @param maxHp      maximale Lebenspunkte ({@code >= 1})
     * @param attack     Basisangriff ({@code >= 1})
     * @param range      Angriffsreichweite in Manhattan-Feldern ({@code >= 1})
     * @param moveBudget Bewegungsbudget in Schrittkosten-Einheiten des {@link TacticalGridSolver} ({@code >= 0})
     * @param healPower  Heilmenge bei Heilaktion ({@code >= 0})
     * @param canHeal    {@code true}, wenn die Einheit heilen kann
     * @param facing     aktuelle Blickrichtung (optional {@code null})
     */
    public record ActorState(
            String id,
            int x,
            int y,
            int hp,
            int maxHp,
            int attack,
            int range,
            int moveBudget,
            int healPower,
            boolean canHeal,
            TacticalLineOfSight.Facing facing
    ) {
        /** Prüft die Pflichtangaben. */
        public ActorState {
            if (id == null || id.isBlank()) {
                throw new IllegalArgumentException("Actor-ID darf nicht leer sein");
            }
            if (maxHp < 1 || attack < 1 || range < 1 || moveBudget < 0 || healPower < 0) {
                throw new IllegalArgumentException("Ungültige Actor-Werte für " + id);
            }
        }
    }

    /**
     * Zustand einer gegnerischen oder verbündeten Zieleinheit.
     *
     * @param id     Einheiten-Kennung
     * @param x      Spalte
     * @param y      Zeile
     * @param hp     aktuelle Lebenspunkte
     * @param maxHp  maximale Lebenspunkte ({@code >= 1})
     * @param facing Blickrichtung (optional {@code null})
     */
    public record TargetState(
            String id,
            int x,
            int y,
            int hp,
            int maxHp,
            TacticalLineOfSight.Facing facing
    ) {
        /** Prüft die Pflichtangaben. */
        public TargetState {
            if (id == null || id.isBlank()) {
                throw new IllegalArgumentException("Target-ID darf nicht leer sein");
            }
            if (maxHp < 1) {
                throw new IllegalArgumentException("maxHp < 1 für " + id);
            }
        }
    }

    /** Gewählte Folgeaktion am Zielort. */
    public enum PlanAction {
        /** Ziel angreifen. */
        ATTACK,
        /** Sich selbst oder einen Verbündeten heilen. */
        HEAL,
        /** Nur bewegen (z. B. Annäherung oder Deckung). */
        MOVE_ONLY,
        /** Auf dem aktuellen Feld warten. */
        WAIT
    }

    /**
     * Bewerteter Zugvorschlag.
     *
     * @param destination Zielkachel
     * @param action      geplante Aktion
     * @param targetId    Ziel-ID bei Angriff/Heilung (sonst leer)
     * @param score       Gesamtwert
     * @param damageScore Teilwert Schadenserwartung
     * @param coverScore  Teilwert eigene Deckung
     * @param healScore   Teilwert Heilbedarf
     * @param focusScore  Teilwert Fokus-Feuer
     */
    public record MovePlan(
            TacticalGridSolver.Cell destination,
            PlanAction action,
            String targetId,
            double score,
            double damageScore,
            double coverScore,
            double healScore,
            double focusScore
    ) {
    }

    private final Weights weights;

    /** Erzeugt den Zugplaner mit Standardgewichtung. */
    public TacticalUtilityAi() {
        this(Weights.DEFAULT);
    }

    /**
     * Erzeugt den Zugplaner mit eigener Gewichtung.
     *
     * @param weights Utility-Gewichte
     */
    public TacticalUtilityAi(Weights weights) {
        this.weights = Objects.requireNonNull(weights, "weights");
    }

    /**
     * Bewertet alle erreichbaren freien Zielkacheln und liefert sie absteigend nach Nutzen sortiert zurück.
     *
     * @param actor   handelnde Einheit
     * @param enemies feindliche Ziele (aus Sicht des {@code actor})
     * @param allies  verbündete Einheiten (ohne {@code actor} oder optional mit {@code actor})
     * @param solver  Pfadfindungs- und Reichweitensolver
     * @param los     Sichtlinien- und Deckungskarte
     * @param seed    deterministischer Zufalls-Seed für Gleichstands-Auflösung
     * @return absteigend sortierte Liste aller bewerteten Züge
     */
    public List<MovePlan> evaluateMoves(
            ActorState actor,
            List<TargetState> enemies,
            List<TargetState> allies,
            TacticalGridSolver solver,
            TacticalLineOfSight los,
            long seed
    ) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(enemies, "enemies");
        Objects.requireNonNull(allies, "allies");
        Objects.requireNonNull(solver, "solver");
        Objects.requireNonNull(los, "los");

        int width = solver.width();
        int height = solver.height();
        TacticalGridSolver.Cell origin = new TacticalGridSolver.Cell(actor.x(), actor.y());
        BitSet reachable = solver.movementRange(origin, actor.moveBudget());

        // Belegte Felder anderer Einheiten ausschließen
        BitSet occupied = new BitSet(width * height);
        List<TargetState> aliveEnemies = new ArrayList<>();
        for (TargetState e : enemies) {
            if (e.hp() > 0) {
                aliveEnemies.add(e);
                occupied.set(e.y() * width + e.x());
            }
        }
        List<TargetState> aliveAllies = new ArrayList<>();
        for (TargetState a : allies) {
            if (a.hp() > 0 && !a.id().equals(actor.id())) {
                aliveAllies.add(a);
                occupied.set(a.y() * width + a.x());
            }
        }
        occupied.clear(origin.y() * width + origin.x());

        SeededRandom rng = SeededRandom.derive(seed, "tactical-ai:" + actor.id());
        List<MovePlan> plans = new ArrayList<>();

        for (int idx = reachable.nextSetBit(0); idx >= 0; idx = reachable.nextSetBit(idx + 1)) {
            if (occupied.get(idx)) {
                continue;
            }
            int cx = idx % width;
            int cy = idx / width;
            TacticalGridSolver.Cell dest = new TacticalGridSolver.Cell(cx, cy);
            double coverScore = evaluateCover(dest, aliveEnemies, los) * weights.selfCover();
            double tieBreak = (rng.nextInt(1000)) * 1.0e-9;

            // 1. Bestes Angriffsziel von dieser Kachel
            MovePlan bestAttack = null;
            for (TargetState foe : aliveEnemies) {
                int dist = Math.abs(cx - foe.x()) + Math.abs(cy - foe.y());
                if (dist < 1 || dist > actor.range()) {
                    continue;
                }
                TacticalGridSolver.Cell foeCell = new TacticalGridSolver.Cell(foe.x(), foe.y());
                TacticalLineOfSight.ShotEvaluation shot = los.evaluateShot(
                        dest, foeCell, foe.facing(), actor.attack());
                if (!shot.lineOfSight()) {
                    continue;
                }
                double damageScore = weights.expectedDamage() * shot.finalDamage();
                double missingRatio = 1.0 - (foe.hp() / (double) foe.maxHp());
                double killBonus = shot.finalDamage() >= foe.hp() ? 4.0 : 0.0;
                double focusScore = weights.focusFire() * (missingRatio * shot.finalDamage() + killBonus);
                double total = damageScore + coverScore + focusScore + tieBreak;
                if (bestAttack == null || total > bestAttack.score()) {
                    bestAttack = new MovePlan(dest, PlanAction.ATTACK, foe.id(), total,
                            damageScore, coverScore, 0.0, focusScore);
                }
            }

            // 2. Heilaktion bewerten (Selbstheilung oder verletzter Verbündeter)
            MovePlan bestHeal = evaluateHeal(actor, dest, aliveAllies, coverScore, tieBreak);

            // 3. Fallback: Annäherung an geschwächten/nächsten Gegner oder Warten
            MovePlan moveFallback = evaluateApproach(origin, dest, aliveEnemies, coverScore, tieBreak);

            MovePlan chosen = pickBest(bestAttack, bestHeal, moveFallback);
            plans.add(chosen);
        }

        if (plans.isEmpty()) {
            plans.add(new MovePlan(origin, PlanAction.WAIT, "", 0.0, 0.0, 0.0, 0.0, 0.0));
        }

        plans.sort(Comparator.comparingDouble(MovePlan::score).reversed()
                .thenComparingInt(p -> p.destination().y())
                .thenComparingInt(p -> p.destination().x()));
        return List.copyOf(plans);
    }

    /**
     * Wählt den am höchsten bewerteten deterministischen Zug.
     *
     * @param actor   handelnde Einheit
     * @param enemies feindliche Ziele
     * @param allies  verbündete Einheiten
     * @param solver  Pfadfindungs- und Reichweitensolver
     * @param los     Sichtlinien- und Deckungskarte
     * @param seed    deterministischer Zufalls-Seed
     * @return gewählter Zug
     */
    public MovePlan chooseMove(
            ActorState actor,
            List<TargetState> enemies,
            List<TargetState> allies,
            TacticalGridSolver solver,
            TacticalLineOfSight los,
            long seed
    ) {
        return evaluateMoves(actor, enemies, allies, solver, los, seed).get(0);
    }

    private double evaluateCover(
            TacticalGridSolver.Cell dest,
            List<TargetState> enemies,
            TacticalLineOfSight los
    ) {
        if (enemies.isEmpty()) {
            return 0.0;
        }
        double sum = 0.0;
        for (TargetState foe : enemies) {
            TacticalGridSolver.Cell foeCell = new TacticalGridSolver.Cell(foe.x(), foe.y());
            TacticalLineOfSight.CoverType cover = los.coverAgainst(foeCell, dest);
            if (cover == TacticalLineOfSight.CoverType.FULL) {
                sum += 2.0;
            } else if (cover == TacticalLineOfSight.CoverType.HALF) {
                sum += 1.0;
            }
        }
        return sum / enemies.size();
    }

    private MovePlan evaluateHeal(
            ActorState actor,
            TacticalGridSolver.Cell dest,
            List<TargetState> allies,
            double coverScore,
            double tieBreak
    ) {
        if (!actor.canHeal() || actor.healPower() <= 0) {
            return null;
        }
        MovePlan best = null;
        int selfMissing = Math.max(0, actor.maxHp() - actor.hp());
        if (selfMissing > 0) {
            double ratio = selfMissing / (double) actor.maxHp();
            double effectiveHeal = Math.min(selfMissing, actor.healPower());
            double healScore = weights.healNeed() * ratio * effectiveHeal * 2.0;
            best = new MovePlan(dest, PlanAction.HEAL, actor.id(),
                    healScore + coverScore + tieBreak, 0.0, coverScore, healScore, 0.0);
        }
        int healRange = Math.max(1, actor.range());
        for (TargetState ally : allies) {
            int dist = Math.abs(dest.x() - ally.x()) + Math.abs(dest.y() - ally.y());
            int missing = Math.max(0, ally.maxHp() - ally.hp());
            if (dist > healRange || missing <= 0) {
                continue;
            }
            double ratio = missing / (double) ally.maxHp();
            double effectiveHeal = Math.min(missing, actor.healPower());
            double healScore = weights.healNeed() * ratio * effectiveHeal * 1.8;
            double total = healScore + coverScore + tieBreak;
            if (best == null || total > best.score()) {
                best = new MovePlan(dest, PlanAction.HEAL, ally.id(), total,
                        0.0, coverScore, healScore, 0.0);
            }
        }
        return best;
    }

    private MovePlan evaluateApproach(
            TacticalGridSolver.Cell origin,
            TacticalGridSolver.Cell dest,
            List<TargetState> enemies,
            double coverScore,
            double tieBreak
    ) {
        double bestApproach = 0.0;
        for (TargetState foe : enemies) {
            int dist = Math.abs(dest.x() - foe.x()) + Math.abs(dest.y() - foe.y());
            double missingRatio = 1.0 - (foe.hp() / (double) foe.maxHp());
            double candidate = weights.approach() * (1.0 + missingRatio) / (1.0 + dist);
            if (candidate > bestApproach) {
                bestApproach = candidate;
            }
        }
        PlanAction action = dest.equals(origin) ? PlanAction.WAIT : PlanAction.MOVE_ONLY;
        return new MovePlan(dest, action, "", bestApproach + coverScore + tieBreak,
                0.0, coverScore, 0.0, 0.0);
    }

    private static MovePlan pickBest(MovePlan a, MovePlan b, MovePlan fallback) {
        MovePlan best = fallback;
        if (a != null && a.score() > best.score()) {
            best = a;
        }
        if (b != null && b.score() > best.score()) {
            best = b;
        }
        return best;
    }
}
