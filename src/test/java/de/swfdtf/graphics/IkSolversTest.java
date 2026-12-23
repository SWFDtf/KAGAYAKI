package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanztests für {@code #1044}, {@code #1079} und {@code #1080}. */
class IkSolversTest {

    private static double[][] straight(int segments) {
        double[] x = new double[segments + 1];
        for (int i = 0; i <= segments; i++) {
            x[i] = 20.0 * i;
        }
        return new double[][] {x, new double[segments + 1]};
    }

    @Test
    void everyReachableTargetConvergesWithinTwelveIterations() {
        Random random = new Random(1044);
        double[] radii = {0.0, 0.5, 5.0, 159.9, 160.0};
        for (int n = 0; n < 3000; n++) {
            double[][] p = straight(8);
            for (int i = 1; i < 9; i++) {
                p[0][i] = p[0][i - 1] + 20.0 * Math.cos(0.3 * i);
                p[1][i] = p[1][i - 1] + 20.0 * Math.sin(0.3 * i);
            }
            FabrikSolver2D solver = FabrikSolver2D.chain(p[0], p[1]);
            double r = n < radii.length ? radii[n] : random.nextDouble() * 160.0;
            double a = random.nextDouble() * 2.0 * Math.PI;
            solver.setTarget(8, r * Math.cos(a), r * Math.sin(a));
            FabrikSolver2D.Result result = solver.solve(0.049, 12);
            assertTrue(result.converged() && result.iterations() <= 12, "r=" + r + " Fehler " + result.maxError());
            for (int i = 1; i < 9; i++) {
                assertEquals(20.0, Math.hypot(solver.x(i) - solver.x(i - 1), solver.y(i) - solver.y(i - 1)), 1e-9);
            }
        }
    }

    @Test
    void ccdDoesNotFlipWhenTargetJumpsAcrossTheJointAxis() {
        double[][] p = straight(4);
        CcdIkSolver2D solver = new CcdIkSolver2D(p[0], p[1], 5.0, 15.0);
        double limit = Math.toRadians(15.0) + 1e-9;
        double[] before = new double[5];
        double error = Double.MAX_VALUE;
        for (int frame = 0; frame < 120; frame++) {
            for (int i = 1; i < 5; i++) {
                before[i] = solver.jointAngle(i);
            }
            error = solver.solve(-60.0, 1.0, 0.5, 10).error();
            for (int i = 1; i < 5; i++) {
                double change = Math.abs(HingeConstraint2D.wrap(solver.jointAngle(i) - before[i]));
                assertTrue(change <= limit, "Frame " + frame + " Gelenk " + i + ": " + Math.toDegrees(change));
            }
        }
        assertTrue(error < 0.5, "Ziel wird weich erreicht: " + error);
    }

    @Test
    void hingeLimitsHoldAfterConvergenceForFabrikAndCcd() {
        HingeConstraint2D limit = new HingeConstraint2D(-10.0, 40.0);
        double[][] p = straight(6);
        FabrikSolver2D fabrik = FabrikSolver2D.chain(p[0], p[1]);
        CcdIkSolver2D ccd = new CcdIkSolver2D(p[0], p[1], 10.0, 180.0);
        for (int i = 1; i <= 6; i++) {
            fabrik.setConstraint(i, limit);
            ccd.setConstraint(i, limit);
        }
        // Ziel aus einer gültigen Stellung (20 Grad je Gelenk)
        double tx = 0.0;
        double ty = 0.0;
        for (int i = 1; i <= 6; i++) {
            tx += 20.0 * Math.cos(Math.toRadians(20.0 * i));
            ty += 20.0 * Math.sin(Math.toRadians(20.0 * i));
        }
        fabrik.setTarget(6, tx, ty);
        assertTrue(fabrik.solve(0.05, 2000).converged());
        assertTrue(ccd.solve(tx, ty, 0.05, 2000).converged());
        for (int i = 1; i <= 6; i++) {
            for (double angle : new double[] {fabrik.jointAngle(i), ccd.jointAngle(i)}) {
                double deg = Math.toDegrees(angle);
                assertTrue(deg >= -10.0 - 1e-6 && deg <= 40.0 + 1e-6, "Gelenk " + i + ": " + deg);
            }
        }
    }
}
