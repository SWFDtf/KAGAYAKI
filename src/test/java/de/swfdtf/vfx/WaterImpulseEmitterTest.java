package de.swfdtf.vfx;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests zu {@code #1473}. */
class WaterImpulseEmitterTest {

    private static final int N = 96;

    @Test
    void dipoleImpulseIsDirectionalForwardPositiveBehindNegative() {
        WaterImpulseEmitter water = new WaterImpulseEmitter(N, N, 0.5f, 10);
        water.characterStep(48, 48, 1f, 0f, false);
        assertTrue(water.h(50, 48) > 0f, "vorne positiv");
        assertTrue(water.h(46, 48) < 0f, "hinten negativ");
    }

    @Test
    void absorbingEdgesDrainTheEnergyWithoutReflection() {
        WaterImpulseEmitter water = new WaterImpulseEmitter(N, N, 0.5f, 12);
        water.characterStep(48, 48, 0f, 0f, true);
        for (int i = 0; i < 40; i++) {
            water.step();
        }
        double early = water.energy();
        for (int i = 0; i < 900; i++) {
            water.step();
        }
        double late = water.energy();
        assertTrue(early > 0.0, "Impuls muss Energie erzeugen");
        assertTrue(late < early * 0.2,
                "Randdämpfung muss mindestens 80 % der Energie abbauen: " + early + " -> " + late);
    }

    @Test
    void fastCrossingLeavesWakeBehindTheCharacter() {
        WaterImpulseEmitter water = new WaterImpulseEmitter(N, N, 0.3f, 10);
        int y0 = N / 2;
        for (int x = 14; x <= 82; x += 2) {
            water.characterStep(x, y0, 2f, 0f, false);
            water.step();
            water.step();
        }
        double wakeBehind = 0;
        double ahead = 0;
        for (int x = 20; x < N - 12; x++) {
            for (int y = 0; y < N; y++) {
                double v = water.h(x, y);
                if (Math.abs(y - y0) < 4) {
                    continue;
                }
                if (x < 80) {
                    wakeBehind += v * v;
                } else {
                    ahead += v * v;
                }
            }
        }
        assertTrue(wakeBehind > 0.0, "Ein schneller Durchgang erzeugt seitliche Wellen");
        assertTrue(wakeBehind > ahead, "Die V-Welle liegt hinter dem Charakter: " + wakeBehind + " / " + ahead);
        assertEquals(N, water.width());
    }
}
