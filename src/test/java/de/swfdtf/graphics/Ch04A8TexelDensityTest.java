package de.swfdtf.graphics;

import de.swfdtf.graphics.TexelDensityChecker.Verdict;
import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests für {@link TexelDensityChecker} (Kapitel 4, Ziel #1780). */
class Ch04A8TexelDensityTest {

    private static final Vec3[] UNIT_TRIANGLE = {Vec3.ZERO, Vec3.UNIT_X, Vec3.UNIT_Y};
    private static final double[] FULL_UV = {0.0, 0.0, 1.0, 0.0, 0.0, 1.0};

    @Test
    void ch04a8_1780_exactlyOneTexelPerUnitIsOkAtBothBoundaries() {
        assertEquals(128.0, TexelDensityChecker.density(1.0, 128.0 * 128.0, 1.0), 1.0e-12);
        assertEquals(1024.0, TexelDensityChecker.density(1.0, 1024.0 * 1024.0, 1.0), 1.0e-12);
        assertEquals(Verdict.OK, TexelDensityChecker.classify(128.0));
        assertEquals(Verdict.OK, TexelDensityChecker.classify(1024.0));
    }

    @Test
    void ch04a8_1780_overAndUnderResolvedAreFlaggedWithRedAndBlue() {
        double over = TexelDensityChecker.density(1.0, 2048.0 * 2048.0, 1.0);
        double under = TexelDensityChecker.density(1.0, 64.0 * 64.0, 1.0);

        assertEquals(Verdict.OVER_RESOLVED, TexelDensityChecker.classify(over));
        assertEquals(Verdict.UNDER_RESOLVED, TexelDensityChecker.classify(under));
        assertEquals(Verdict.OVER_RESOLVED, TexelDensityChecker.classify(1024.0001));
        assertEquals(Verdict.UNDER_RESOLVED, TexelDensityChecker.classify(127.9999));
        assertEquals(0xFFE0242B, TexelDensityChecker.colorFor(over));
        assertEquals(0xFF2F6BE0, TexelDensityChecker.colorFor(under));
        assertEquals(0xFF2E9E4A, TexelDensityChecker.colorFor(512.0));
    }

    @Test
    void ch04a8_1780_modelScaleEntersTheWorldArea() {
        Vec3 scale2 = new Vec3(2.0, 2.0, 2.0);
        double unscaled = TexelDensityChecker.triangleDensity(UNIT_TRIANGLE, FULL_UV, Vec3.UNIT_X.add(
                Vec3.UNIT_Y).add(Vec3.UNIT_Z), 1024, 1024);
        double scaled = TexelDensityChecker.triangleDensity(UNIT_TRIANGLE, FULL_UV, scale2, 1024, 1024);

        assertEquals(1024.0, unscaled, 1.0e-9);
        assertEquals(512.0, scaled, 1.0e-9);
        assertEquals(Verdict.OK, TexelDensityChecker.classify(scaled));
    }

    @Test
    void ch04a8_1780_triangleWithOnlyPartOfTextureUsedUsesUvArea() {
        double[] quarterUv = {0.0, 0.0, 0.5, 0.0, 0.0, 0.5};
        double density = TexelDensityChecker.triangleDensity(UNIT_TRIANGLE, quarterUv, Vec3.UNIT_X.add(
                Vec3.UNIT_Y).add(Vec3.UNIT_Z), 1024, 1024);

        assertEquals(512.0, density, 1.0e-9);
    }

    @Test
    void ch04a8_1780_invalidInputsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> TexelDensityChecker.density(1.0, 1024.0, 0.0));
        assertThrows(IllegalArgumentException.class, () -> TexelDensityChecker.triangleDensity(
                new Vec3[]{Vec3.ZERO, Vec3.UNIT_X, Vec3.UNIT_X.scale(2.0)}, FULL_UV, Vec3.UNIT_X.add(
                        Vec3.UNIT_Y).add(Vec3.UNIT_Z), 1024, 1024));
    }
}
