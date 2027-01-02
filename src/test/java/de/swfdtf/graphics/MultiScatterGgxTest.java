package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4703}: {@link MultiScatterGgx} besteht den weißen Furnace-Test bei Roughness 1,0 mit
 * 98–100 % reflektierter Energie und kompensiert damit den massiven Energieverlust von Single-Scatter-GGX.
 */
class MultiScatterGgxTest {

    @Test
    void whiteFurnaceAtRoughnessOneReflectsBetween98And100PercentEnergy() {
        MultiScatterGgx brdf = new MultiScatterGgx();

        // Senkrechter Blick (cosThetaV = 1,0) bei maximaler Rauheit (1,0):
        // Analytisches Single-Scatter-GGX verliert ~69,3 % Energie (1 - ln 2 ≈ 0,307).
        double singleScatter = brdf.whiteFurnaceTest(1.0, 1.0, 90, 90, false);
        assertEquals(1.0 - Math.log(2.0), singleScatter, 0.005,
                "Single-Scatter-GGX muss deutlichen Energieverlust zeigen");

        double multiScatterNormal = brdf.whiteFurnaceTest(1.0, 1.0, 90, 90, true);
        assertTrue(multiScatterNormal >= 0.98 && multiScatterNormal <= 1.00,
                "Furnace-Test bei Roughness 1,0 (N·V=1,0) muss in [0,98; 1,00] liegen, war " + multiScatterNormal);

        // Auch unter schrägen Blickwinkeln bleibt die Energieerhaltung strikt in [0,98; 1,00].
        double[] viewAngles = {0.8, 0.6, 0.4, 0.25};
        for (double cosV : viewAngles) {
            double energy = brdf.whiteFurnaceTest(cosV, 1.0, 90, 90, true);
            assertTrue(energy >= 0.98 && energy <= 1.00,
                    "Furnace-Test bei Roughness 1,0 und cosV=" + cosV + " war " + energy);
        }

        // Auch mittlere Rauheit (0,5) bleibt energieerhaltend ohne Energiezuwachs.
        double midRough = brdf.whiteFurnaceTest(0.7, 0.5, 90, 90, true);
        assertTrue(midRough >= 0.98 && midRough <= 1.00,
                "Furnace-Test bei Roughness 0,5 war " + midRough);
    }

    @Test
    void lutDimensionsAndReciprocityHold() {
        MultiScatterGgx brdf = new MultiScatterGgx();
        assertEquals(MultiScatterGgx.DEFAULT_LUT_SIZE * MultiScatterGgx.DEFAULT_LUT_SIZE,
                brdf.directionalAlbedoLutCopy().length);
        assertEquals(MultiScatterGgx.DEFAULT_LUT_SIZE, brdf.averageAlbedoLutCopy().length);

        // Helmholtz-Reziprozität: f_ms(mu_o, mu_i) == f_ms(mu_i, mu_o).
        double forward = brdf.evaluateMultiScatterTerm(0.85, 0.35, 0.9, 0.9);
        double reverse = brdf.evaluateMultiScatterTerm(0.35, 0.85, 0.9, 0.9);
        assertEquals(forward, reverse, 1e-12);
        assertTrue(forward > 0.0);
    }
}
