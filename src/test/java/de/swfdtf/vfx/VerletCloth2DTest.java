package de.swfdtf.vfx;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests zu {@code #1480}. */
class VerletCloth2DTest {

    @Test
    void chainLengthStaysWithinTwoPercentOfRestLengthUnderHighWind() {
        VerletCloth2D cloth = new VerletCloth2D(14, 1f, 0f, 0f);
        double rest = cloth.restLength();
        double worst = 0;
        for (int frame = 0; frame < 600; frame++) {
            float wind = frame < 300 ? 30f : 90f;
            cloth.step(1f / 60f, wind, -10f, 40f, 9.8f);
            double ratio = cloth.chainLength() / rest;
            worst = Math.max(worst, Math.abs(ratio - 1.0));
        }
        assertTrue(worst <= 0.02, "Kettenlänge weicht um " + worst + " ab (Grenze 2 %)");
    }

    @Test
    void firstNodeStaysPinnedAndChainBlowsDownwindUnderWind() {
        VerletCloth2D cloth = new VerletCloth2D(10, 0.2f, 0f, 0f);
        for (int frame = 0; frame < 120; frame++) {
            cloth.step(1f / 60f, 120f, 0f, 30f, 0f);
        }
        assertTrue(Math.abs(cloth.nodeX(0)) < 1e-4f && Math.abs(cloth.nodeY(0)) < 1e-4f, "Fixpunkt bleibt");
        assertTrue(cloth.nodeX(9) > 0.2f, "Wind drückt die Kette in Windrichtung");
    }
}
