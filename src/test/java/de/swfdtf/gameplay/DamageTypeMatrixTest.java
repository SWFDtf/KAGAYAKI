package de.swfdtf.gameplay;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Akzeptanz {@code #4035}: Fire auf FireAbsorption heilt bis maximal MaxHP. */
class DamageTypeMatrixTest {

    @Test
    void fireOnFireAbsorptionHealsByCalculatedDamageButNeverAboveMaxHp() {
        DamageTypeMatrix matrix = new DamageTypeMatrix();
        matrix.setAffinity("golem", DamageType.FIRE, DamageTypeMatrix.Affinity.ABSORPTION);
        long maxHp = 100;
        long hp = 70;

        long calculated = Math.round(40 * matrix.factor("golem", DamageType.FIRE));

        assertEquals(-40, calculated, "Absorption wandelt 40 Schaden in -40 um");
        assertEquals(100, DamageTypeMatrix.applyToHp(calculated, hp, maxHp), "Heilung auf MaxHP begrenzt");
        assertEquals(90, DamageTypeMatrix.applyToHp(calculated, 50, maxHp), "volle Heilung ohne Begrenzung");
    }

    @Test
    void weaknessResistanceAndImmunityUseTheirDocumentedFactors() {
        DamageTypeMatrix matrix = new DamageTypeMatrix();
        matrix.setAffinity("a", DamageType.ICE, DamageTypeMatrix.Affinity.WEAKNESS);
        matrix.setAffinity("a", DamageType.LIGHTNING, DamageTypeMatrix.Affinity.RESISTANCE);
        matrix.setAffinity("a", DamageType.PHYSICAL, DamageTypeMatrix.Affinity.IMMUNITY);

        assertEquals(1.5, matrix.factor("a", DamageType.ICE), 0.0);
        assertEquals(0.5, matrix.factor("a", DamageType.LIGHTNING), 0.0);
        assertEquals(0.0, matrix.factor("a", DamageType.PHYSICAL), 0.0);
        assertEquals(1.0, matrix.factor("a", DamageType.FIRE), 0.0, "ohne Eintrag neutral");
        assertEquals(1.0, matrix.factor("unbekannt", DamageType.ICE), 0.0);
    }

    @Test
    void trueDamageIgnoresTheMatrixAndCannotBeConfigured() {
        DamageTypeMatrix matrix = new DamageTypeMatrix();
        matrix.setAffinity("golem", DamageType.PHYSICAL, DamageTypeMatrix.Affinity.IMMUNITY);

        assertEquals(1.0, matrix.factor("golem", DamageType.TRUE), 0.0);
        assertThrows(IllegalArgumentException.class,
                () -> matrix.setAffinity("golem", DamageType.TRUE, DamageTypeMatrix.Affinity.IMMUNITY));
    }
}
