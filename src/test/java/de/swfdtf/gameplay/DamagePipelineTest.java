package de.swfdtf.gameplay;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Akzeptanz {@code #4036}: Breakdown protokolliert jeden Zwischenfaktor und garantiert minDamage. */
class DamagePipelineTest {

    private static DamageRequest request(DamageType type, double power, double attack, double defense,
                                         double critChance, long minDamage) {
        return new DamageRequest("target", type, power, attack, defense, critChance, 2.0, minDamage);
    }

    @Test
    void breakdownRecordsEveryPhaseInOrderWithContinuousValues() {
        DamagePipeline pipeline = new DamagePipeline(new DamageTypeMatrix(), new SeededRandom(7));

        DamageBreakdown breakdown = pipeline.resolve(request(DamageType.PHYSICAL, 100, 50, 100, 0, 1));

        List<DamagePipeline.Phase> phases = breakdown.steps().stream().map(DamageBreakdown.Step::phase).toList();
        assertEquals(List.of(DamagePipeline.Phase.values()), phases, "alle sechs Phasen in Reihenfolge");
        for (int i = 1; i < breakdown.steps().size(); i++) {
            assertEquals(breakdown.steps().get(i - 1).after(), breakdown.steps().get(i).before(), 0.0,
                    "Ein- und Ausgang sind lückenlos verkettet");
        }
        assertEquals(100.0, breakdown.steps().get(0).after(), 0.0, "Grundstärke");
        assertEquals(150.0, breakdown.steps().get(1).after(), 1e-9, "Angriff 50 skaliert um 1,5");
        assertEquals(150.0, breakdown.steps().get(2).after(), 1e-9, "ohne Kritischen Treffer unverändert");
        assertEquals(75.0, breakdown.steps().get(4).after(), 1e-9, "Verteidigung 100 halbiert den Schaden");
        assertEquals(75, breakdown.finalDamage());
    }

    @Test
    void nonAbsorbingHitIsNeverBelowConfiguredMinDamage() {
        DamagePipeline pipeline = new DamagePipeline(new DamageTypeMatrix(), new SeededRandom(3));

        DamageBreakdown breakdown = pipeline.resolve(request(DamageType.PHYSICAL, 0.4, 0, 0, 0, 1));

        assertEquals(1, breakdown.finalDamage(), "Schaden 0,4 wird auf den Mindestschaden 1 angehoben");
    }

    @Test
    void immuneTargetTakesNoDamageDespiteMinDamage() {
        DamageTypeMatrix matrix = new DamageTypeMatrix();
        matrix.setAffinity("target", DamageType.FIRE, DamageTypeMatrix.Affinity.IMMUNITY);
        DamagePipeline pipeline = new DamagePipeline(matrix, new SeededRandom(3));

        DamageBreakdown breakdown = pipeline.resolve(request(DamageType.FIRE, 100, 0, 0, 0, 1));

        assertEquals(0, breakdown.finalDamage(), "Immunität schlägt den Mindestschaden");
    }

    @Test
    void fireAttackOnFireAbsorptionBecomesHealingCappedAtMaxHp() {
        DamageTypeMatrix matrix = new DamageTypeMatrix();
        matrix.setAffinity("golem", DamageType.FIRE, DamageTypeMatrix.Affinity.ABSORPTION);
        DamagePipeline pipeline = new DamagePipeline(matrix, new SeededRandom(11));

        DamageBreakdown breakdown = pipeline.resolve(
                new DamageRequest("golem", DamageType.FIRE, 40, 0, 0, 0, 2.0, 1));

        assertEquals(-40, breakdown.finalDamage(), "Absorption negiert den Schaden");
        assertEquals(100, DamageTypeMatrix.applyToHp(breakdown.finalDamage(), 70, 100), "Heilung bis MaxHP");
    }

    @Test
    void criticalCheckAppliesMultiplierOnlyWhenRollSucceeds() {
        DamagePipeline always = new DamagePipeline(new DamageTypeMatrix(), new SeededRandom(5));
        DamagePipeline never = new DamagePipeline(new DamageTypeMatrix(), new SeededRandom(5));

        assertEquals(200, always.resolve(request(DamageType.PHYSICAL, 100, 0, 0, 1.0, 1)).finalDamage());
        assertEquals(100, never.resolve(request(DamageType.PHYSICAL, 100, 0, 0, 0.0, 1)).finalDamage());
    }

    @Test
    void phaseCanBeReplacedWithoutTouchingTheOthers() {
        DamagePipeline pipeline = new DamagePipeline(new DamageTypeMatrix(), new SeededRandom(9));
        pipeline.replace(DamagePipeline.Phase.ARMOR_MITIGATION, (r, v, rng) -> v - 10);

        DamageBreakdown breakdown = pipeline.resolve(request(DamageType.PHYSICAL, 100, 0, 1000, 0, 1));

        assertEquals(90, breakdown.finalDamage(), "ersetzte Phase wirkt, übrige Phasen bleiben");
    }
}
