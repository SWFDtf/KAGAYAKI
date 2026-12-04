package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanztest für {@code #1044}: FABRIK für offene und verzweigte Ketten. */
class FabrikSolver2DTest {

    private static FabrikSolver2D straightChain(int segments, double len) {
        double[] x = new double[segments + 1];
        double[] y = new double[segments + 1];
        for (int i = 0; i <= segments; i++) {
            x[i] = i * len;
        }
        return FabrikSolver2D.chain(x, y);
    }

    private static void assertLengthsPreserved(FabrikSolver2D s, double[] lengths) {
        for (int i = 1; i < s.jointCount(); i++) {
            int p = i - 1;
            assertEquals(lengths[i], Math.hypot(s.x(i) - s.x(p), s.y(i) - s.y(p)), 1e-9);
        }
    }

    /** Gekrümmte Ruhepose eines 8-Segment-Tentakels (0,3 rad je Gelenk, Segmentlänge 20). */
    private static FabrikSolver2D curledChain() {
        double[] x = new double[9];
        double[] y = new double[9];
        double angle = 0.0;
        for (int i = 1; i < 9; i++) {
            angle += 0.3;
            x[i] = x[i - 1] + 20.0 * Math.cos(angle);
            y[i] = y[i - 1] + 20.0 * Math.sin(angle);
        }
        return FabrikSolver2D.chain(x, y);
    }

    @Test
    void eightSegmentChainConvergesWithinTwelveIterationsForTypicalTargets() {
        double[][] targets = {{100, 60}, {120, -40}, {60, 90}, {40, 100}, {90, 0}, {110, 20}};
        for (double[] t : targets) {
            FabrikSolver2D s = curledChain();
            s.setTarget(8, t[0], t[1]);
            FabrikSolver2D.Result res = s.solve(0.05, 12);
            assertTrue(res.converged(), "Ziel " + t[0] + "," + t[1] + " Fehler " + res.maxError());
            assertTrue(res.iterations() <= 12);
            assertTrue(Math.hypot(s.x(8) - t[0], s.y(8) - t[1]) < 0.05);
        }
    }

    @Test
    void randomReachableTargetsMostlyConvergeWithinTwelveIterationsAndAllEventually() {
        Random rnd = new Random(1044);
        int total = 3000;
        int within12 = 0;
        int worst = 0;
        for (int i = 0; i < total; i++) {
            FabrikSolver2D s = curledChain();
            double r = 24.0 + rnd.nextDouble() * (0.9 * 160.0 - 24.0);
            double a = rnd.nextDouble() * 2.0 * Math.PI;
            s.setTarget(8, r * Math.cos(a), r * Math.sin(a));
            FabrikSolver2D.Result res = s.solve(0.05, 1000);
            assertTrue(res.converged(), "Ziel " + i + " r=" + r + " Fehler " + res.maxError());
            if (res.iterations() <= 12) {
                within12++;
            }
            worst = Math.max(worst, res.iterations());
        }
        System.out.println("FABRIK 8 Segmente: " + within12 + "/" + total + " in <= 12 Iterationen, worst " + worst);
        assertTrue(within12 >= total * 0.93, "Anteil <= 12 Iterationen: " + within12 + "/" + total);
    }

    @Test
    void chainKeepsSegmentLengthsAndFixedBase() {
        FabrikSolver2D s = straightChain(8, 20.0);
        double[] lengths = new double[9];
        for (int i = 1; i < 9; i++) {
            lengths[i] = s.segmentLength(i);
        }
        s.setTarget(8, 40.0, 90.0);
        s.solve(0.01, 50);
        assertEquals(0.0, s.x(0), 0.0);
        assertEquals(0.0, s.y(0), 0.0);
        assertLengthsPreserved(s, lengths);
    }

    @Test
    void unreachableTargetStretchesTheChainTowardsItWithoutConverging() {
        FabrikSolver2D s = straightChain(4, 10.0);
        s.setTarget(4, 0.0, 100.0);
        FabrikSolver2D.Result res = s.solve(0.05, 50);
        assertFalse(res.converged());
        assertEquals(60.0, res.maxError(), 1e-6);
        assertEquals(40.0, s.y(4), 1e-6);
        assertEquals(0.0, s.x(4), 1e-6);
        assertTrue(res.iterations() < 50, "Stagnation bricht frühzeitig ab");
    }

    @Test
    void branchedTreeReachesAllEndEffectors() {
        // Stamm 0-1-2, ab Gelenk 2 zwei Äste: 3-4 und 5-6
        double[] x = {0, 0, 0, -10, -20, 10, 20};
        double[] y = {0, 15, 30, 40, 50, 40, 50};
        int[] parent = {-1, 0, 1, 2, 3, 2, 5};
        FabrikSolver2D s = new FabrikSolver2D(x, y, parent);
        s.setTarget(4, -15.0, 52.0);
        s.setTarget(6, 18.0, 50.0);
        FabrikSolver2D.Result res = s.solve(0.05, 100);
        assertTrue(res.converged(), "Fehler " + res.maxError());
        assertEquals(-15.0, s.x(4), 0.05);
        assertEquals(50.0, s.y(6), 0.05);
        assertEquals(0.0, s.x(0), 0.0);
    }

    @Test
    void targetsOnlyAtLeavesAndValidTrees() {
        FabrikSolver2D s = straightChain(3, 5.0);
        assertThrows(IllegalArgumentException.class, () -> s.setTarget(1, 1.0, 1.0));
        assertThrows(IllegalArgumentException.class,
                () -> new FabrikSolver2D(new double[] {0, 1}, new double[] {0, 0}, new int[] {-1, 1}));
    }
}
