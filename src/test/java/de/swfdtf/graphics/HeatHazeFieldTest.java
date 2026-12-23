package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HeatHazeFieldTest {

    private static final float NEAR = 5.0f;
    private static final float FAR = 10.0f;
    private static final float STRENGTH = 6.0f;

    @Test
    void foregroundInFrontOfTheVolumeStaysExactlyUndistorted() {
        HeatHazeField haze = new HeatHazeField(NEAR, FAR, STRENGTH, 16.0f);
        for (int px = 0; px < 64; px++) {
            for (int py = 0; py < 64; py++) {
                assertArrayEquals(new double[] {0.0, 0.0}, haze.offsetAt(px, py, 2.0f, 1.3),
                        "Vordergrund bei " + px + "," + py);
            }
        }
        assertArrayEquals(new double[] {0.0, 0.0}, haze.offsetAt(3, 3, NEAR, 0.0), "auf der Nahebene unverzerrt");
    }

    @Test
    void backgroundBehindTheVolumeIsDisplacedWithinStrength() {
        HeatHazeField haze = new HeatHazeField(NEAR, FAR, STRENGTH, 16.0f);
        boolean moved = false;
        for (int px = 0; px < 64; px++) {
            double[] o = haze.offsetAt(px, 20, 30.0f, 0.5);
            assertTrue(Math.abs(o[0]) <= STRENGTH && Math.abs(o[1]) <= STRENGTH, "Verschiebung überschreitet Stärke");
            moved |= o[0] != 0.0 || o[1] != 0.0;
        }
        assertTrue(moved, "Hintergrund muss tatsächlich verzerrt werden");
    }

    @Test
    void displacementGrowsWithDepthBetweenNearAndFar() {
        HeatHazeField haze = new HeatHazeField(NEAR, FAR, STRENGTH, 16.0f);
        double[] halfway = haze.offsetAt(7, 9, 7.5f, 0.0);
        assertTrue(Math.abs(halfway[0]) <= 0.5 * STRENGTH + 1e-9, "Gewicht bei halber Tiefe: " + halfway[0]);
    }

    @Test
    void animationChangesTheFieldDeterministically() {
        HeatHazeField haze = new HeatHazeField(NEAR, FAR, STRENGTH, 16.0f);
        assertArrayEquals(haze.offsetAt(9, 9, 20.0f, 2.0), haze.offsetAt(9, 9, 20.0f, 2.0));
        assertTrue(haze.offsetAt(9, 9, 20.0f, 2.0)[0] != haze.offsetAt(9, 9, 20.0f, 2.5)[0]);
    }

    @Test
    void valueNoiseStaysWithinUnitInterval() {
        for (int i = -50; i < 50; i++) {
            double n = HeatHazeField.valueNoise(i * 0.37, i * 0.91);
            assertTrue(n >= 0.0 && n <= 1.0, "Rauschwert außerhalb [0,1]: " + n);
        }
    }

    @Test
    void invalidParametersAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new HeatHazeField(10f, 5f, 1f, 1f));
        assertThrows(IllegalArgumentException.class, () -> new HeatHazeField(1f, 5f, 1f, 0f));
        assertEquals(0.0, new HeatHazeField(0f, 1f, 0f, 1f).offsetAt(1, 1, 5f, 0.0)[0], 0.0);
    }
}
