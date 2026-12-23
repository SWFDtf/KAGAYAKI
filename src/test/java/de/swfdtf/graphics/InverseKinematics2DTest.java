package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Ziel {@code #1484}. */
class InverseKinematics2DTest {

    @Test
    void reachableTargetsAreHitWithinFourIterations() {
        Random random = new Random(1484);
        for (int run = 0; run < 20_000; run++) {
            double[] lengths = new double[2 + random.nextInt(4)];
            double sum = 0;
            double longest = 0;
            for (int i = 0; i < lengths.length; i++) {
                lengths[i] = 5 + random.nextDouble() * 100;
                sum += lengths[i];
                longest = Math.max(longest, lengths[i]);
            }
            double min = Math.max(0, 2 * longest - sum);
            double edge = run % 10;
            double d = edge == 0 ? min : edge == 1 ? sum : min + random.nextDouble() * (sum - min);
            double a = random.nextDouble() * 2 * Math.PI;
            double tx = 30 + d * Math.cos(a);
            double ty = -20 + d * Math.sin(a);
            InverseKinematics2D.Pose pose = InverseKinematics2D.solve(30, -20, lengths, tx, ty, run % 2 == 0 ? 1 : -1);
            int n = lengths.length;
            assertTrue(pose.iterations() <= InverseKinematics2D.MAX_ITERATIONS);
            assertTrue(Math.hypot(pose.x()[n] - tx, pose.y()[n] - ty) < 0.1, "Lauf " + run);
            assertTrue(pose.reached());
            for (int i = 0; i < n; i++) {
                assertEquals(lengths[i], Math.hypot(pose.x()[i + 1] - pose.x()[i], pose.y()[i + 1] - pose.y()[i]),
                        1e-6, "Knochenlänge bleibt");
            }
        }
    }

    @Test
    void unreachableTargetStretchesTowardsIt() {
        InverseKinematics2D.Pose pose = InverseKinematics2D.solve(0, 0, new double[] {10, 10, 10}, 100, 0, 1);
        assertEquals(30, pose.x()[3], 0.5);
        assertTrue(!pose.reached());
    }
}
