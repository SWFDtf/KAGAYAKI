package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link RoofOcclusionMap} (Ziel #1794) und {@link LensDropController} (Ziel #1797). */
class Ch04A8RoofOcclusionLensDropTest {

    private static RoofOcclusionMap roofAtCell22() {
        RoofOcclusionMap roof = new RoofOcclusionMap(8, 8, 0.0, 0.0, 1.0);
        roof.setRoof(2, 2, 3.0f);
        return roof;
    }

    @Test
    void ch04a81794ParticlesBelowRoofAreDiscardedAboveAndBesideAreKept() {
        RoofOcclusionMap roof = roofAtCell22();

        assertTrue(roof.discardParticle(2.5, 2.0, 2.5));
        assertFalse(roof.discardParticle(2.5, 3.5, 2.5));
        assertFalse(roof.discardParticle(0.5, 2.0, 0.5));
        assertFalse(roof.discardParticle(-4.0, 0.0, -4.0));
    }

    @Test
    void ch04a81794NearestSamplingDoesNotInventHeightsAtRoofEdges() {
        RoofOcclusionMap roof = roofAtCell22();

        assertTrue(roof.discardParticle(2.999, 2.0, 2.5), "letzter Punkt im Dach");
        assertFalse(roof.discardParticle(3.0, 2.0, 2.5), "Kante gehört zur Nachbarzelle ohne Dach");
        assertEquals(Float.NEGATIVE_INFINITY, roof.roofYAt(3.0, 2.5), 0.0f);
    }

    @Test
    void ch04a81797DropsStopSpawningUnderRoofAndFadeWithinTwoSecondsEvenIfSpawnedJustBeforeEntry() {
        RoofOcclusionMap roof = roofAtCell22();
        for (double before : new double[]{0.0, 0.5, 0.999, 0.9999}) {
            LensDropController drops = new LensDropController(roof);
            drops.updateCamera(0.0, 6.0, 1.0, 6.0);
            assertTrue(drops.trySpawn(before, 0.3, 0.4), "vor dem Betreten frei");

            drops.updateCamera(1.0, 2.5, 1.0, 2.5);
            assertFalse(drops.trySpawn(1.0001, 0.1, 0.1), "unter dem Dach kein Neu-Spawn");
            assertEquals(1, drops.dropCount());

            double previous = 1.0;
            for (double dt : new double[]{0.0, 0.5, 1.0, 1.5, 1.9999}) {
                double opacity = drops.opacity(1.0 + dt);
                assertTrue(opacity <= previous + 1.0e-12 && opacity >= 0.0, "Ausblendung monoton: " + dt);
                previous = opacity;
            }
            assertEquals(0.0, drops.totalOpacity(1.0 + LensDropController.FADE_SECONDS), 0.0,
                    "nach 2 s keine Wirkung mehr (Spawn bei " + before + ")");
        }
    }

    @Test
    void ch04a81797LeavingRoofClearsDropsSoTheyDoNotReappear() {
        RoofOcclusionMap roof = roofAtCell22();
        LensDropController drops = new LensDropController(roof);
        drops.updateCamera(0.0, 6.0, 1.0, 6.0);
        drops.trySpawn(0.0, 0.2, 0.2);
        drops.updateCamera(0.5, 2.5, 1.0, 2.5);
        drops.updateCamera(0.8, 6.0, 1.0, 6.0);

        assertEquals(0, drops.dropCount());
        assertTrue(drops.trySpawn(0.9, 0.5, 0.5));
    }
}
