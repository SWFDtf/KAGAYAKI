package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FootPlanting2DTest {

    private static final double[] STAIRS = {0, 200, 100, 200, 100, 184, 140, 184, 140, 168, 180, 168, 180, 152,
        260, 152, 260, 168, 300, 168, 300, 200, 360, 200};
    private static final double[] SLOPE = {0, 200, 80, 200, 200, 140, 260, 140, 360, 210};

    @Test
    void feetNeverPenetrateStairsOrSlopes() {
        List<FootPlanting2D.Leg> biped = List.of(new FootPlanting2D.Leg(0, 30, 30, 12, 0),
                new FootPlanting2D.Leg(0, 30, 30, 12, 0.5));
        List<FootPlanting2D.Leg> quadruped = List.of(new FootPlanting2D.Leg(-25, 24, 24, 8, 0),
                new FootPlanting2D.Leg(-25, 24, 24, 8, 0.5), new FootPlanting2D.Leg(25, 24, 24, 8, 0.25),
                new FootPlanting2D.Leg(25, 24, 24, 8, 0.75));
        for (double[] ground : List.of(STAIRS, SLOPE)) {
            for (List<FootPlanting2D.Leg> legs : List.of(biped, quadruped)) {
                FootPlanting2D walk = new FootPlanting2D(ground, legs, 40, 20, 0.6);
                int planted = 0;
                int swinging = 0;
                for (double x = 20; x < 330; x += 0.7) {
                    for (FootPlanting2D.Pose p : walk.update(x, walk.groundAt(x) - 45)) {
                        for (int i = 0; i <= 200; i++) {
                            double t = i / 200.0;
                            double px = p.heelX() + (p.toeX() - p.heelX()) * t;
                            double py = p.heelY() + (p.toeY() - p.heelY()) * t;
                            assertTrue(py <= walk.groundAt(px) + 1e-9, "Durchdringung bei x=" + px);
                        }
                        planted += p.planted() ? 1 : 0;
                        swinging += p.planted() ? 0 : 1;
                    }
                }
                assertTrue(planted > 100 && swinging > 100);
            }
        }
    }

    @Test
    void stanceFootStaysPutAndLegsAlternate() {
        FootPlanting2D walk = new FootPlanting2D(new double[] {0, 100, 500, 100},
                List.of(new FootPlanting2D.Leg(0, 30, 30, 10, 0), new FootPlanting2D.Leg(0, 30, 30, 10, 0.5)),
                40, 10, 0.6);
        List<FootPlanting2D.Pose> a = walk.update(81, 50);
        List<FootPlanting2D.Pose> b = walk.update(85, 50);
        assertTrue(a.get(0).planted() && b.get(0).planted());
        assertEquals(a.get(0).heelX(), b.get(0).heelX(), 1e-9);
        assertEquals(100, a.get(0).heelY(), 1e-9);
        assertTrue(!walk.update(113, 50).get(0).planted() && walk.update(113, 50).get(1).planted());
    }
}
