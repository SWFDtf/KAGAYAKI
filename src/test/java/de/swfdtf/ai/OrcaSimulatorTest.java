package de.swfdtf.ai;

import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * RVO2/ORCA-Crowd-Avoidance ({@code #4427}).
 */
class OrcaSimulatorTest {

    private static final double RADIUS = 0.3;
    private static final double SPACING = 0.7;
    private static final double LANE = 3.0;
    private static final int ROWS = 10;
    private static final int COLS = 25;
    private static final double TIME_STEP = 1.0 / 30.0;
    private static final int MAX_TICKS = 1_500;

    /** Zwei Blöcke à 250 Agenten (25 × 10, verzahnte Bahnen) durchqueren sich in einer 40×40-m-Arena. */
    private static OrcaSimulator crossingScenario() {
        OrcaSimulator sim = new OrcaSimulator(TIME_STEP, 3.0, 10, 2.0);
        for (int side = 0; side < 2; side++) {
            double sign = side == 0 ? -1.0 : 1.0;
            for (int row = 0; row < ROWS; row++) {
                for (int col = 0; col < COLS; col++) {
                    double x = sign * (2.2 + col * SPACING);
                    double z = -14.25 + row * LANE + (side == 0 ? 0.0 : LANE / 2);
                    int id = sim.addAgent(x, z, RADIUS, 1.5);
                    sim.setGoal(id, x - sign * 20.0, z);
                }
            }
        }
        return sim;
    }

    @Test
    void fiveHundredAgentsCrossWithoutOverlapUnderOnePointTwoMillisecondsPerTick() {
        OrcaSimulator warm = crossingScenario();
        for (int t = 0; t < 400; t++) {
            warm.step();
        }
        OrcaSimulator sim = crossingScenario();
        assertEquals(500, sim.agentCount());
        double minDistance = Double.MAX_VALUE;
        long totalNanos = 0;
        long worstTick = 0;
        int ticks = 0;
        double extent = 0;
        while (ticks < MAX_TICKS && !allArrived(sim)) {
            long t0 = System.nanoTime();
            sim.step();
            long dt = System.nanoTime() - t0;
            totalNanos += dt;
            worstTick = Math.max(worstTick, dt);
            ticks++;
            minDistance = Math.min(minDistance, minPairDistance(sim));
            for (int i = 0; i < sim.agentCount(); i++) {
                extent = Math.max(extent, Math.max(Math.abs(sim.x(i)), Math.abs(sim.y(i))));
            }
        }
        double avgMs = totalNanos / 1e6 / ticks;
        System.out.println("ORCA 500 Agenten: " + ticks + " Ticks, Mittel " + avgMs + " ms/Tick, schlechtester "
                + worstTick / 1e6 + " ms, minimaler Abstand " + minDistance + " (2r = " + 2 * RADIUS + "), Ausdehnung "
                + extent);
        assertTrue(extent <= 20.0, "Agent verlässt die 40×40-m-Arena: " + extent);
        int missing = 0;
        double far = 0;
        for (int i = 0; i < sim.agentCount(); i++) {
            double gx = goalX(sim, i);
            if (Math.abs(sim.x(i) - gx) > 0.1) {
                missing++;
                far = Math.max(far, Math.abs(sim.x(i) - gx));
            }
        }
        assertTrue(allArrived(sim), "alle Agenten erreichen ihr Ziel: fehlend " + missing + ", max " + far);
        assertTrue(minDistance >= 2 * RADIUS, "Überlappung: minimaler Abstand " + minDistance);
        assertTrue(avgMs < 1.2, "Mittel " + avgMs + " ms/Tick >= 1,2 ms");
    }

    @Test
    void steadyStateTickDoesNotAllocateAndIsDeterministic() {
        java.lang.management.ThreadMXBean bean = ManagementFactory.getThreadMXBean();
        OrcaSimulator a = crossingScenario();
        OrcaSimulator b = crossingScenario();
        for (int t = 0; t < 50; t++) {
            a.step();
            b.step();
        }
        if (bean instanceof com.sun.management.ThreadMXBean hotspot && hotspot.isThreadAllocatedMemorySupported()) {
            hotspot.setThreadAllocatedMemoryEnabled(true);
            long id = Thread.currentThread().threadId();
            long before = hotspot.getThreadAllocatedBytes(id);
            for (int t = 0; t < 50; t++) {
                a.step();
            }
            long allocated = hotspot.getThreadAllocatedBytes(id) - before;
            assertEquals(0L, allocated, "Tick allokiert nicht");
        } else {
            for (int t = 0; t < 50; t++) {
                a.step();
            }
        }
        for (int t = 0; t < 50; t++) {
            b.step();
        }
        for (int i = 0; i < a.agentCount(); i++) {
            assertEquals(Double.doubleToLongBits(a.x(i)), Double.doubleToLongBits(b.x(i)));
            assertEquals(Double.doubleToLongBits(a.y(i)), Double.doubleToLongBits(b.y(i)));
        }
    }

    @Test
    void kdTreeReturnsTheSameNeighborsAsBruteForce() {
        int n = 300;
        double[] x = new double[n];
        double[] y = new double[n];
        long s = 42;
        for (int i = 0; i < n; i++) {
            s = s * 6364136223846793005L + 1442695040888963407L;
            x[i] = ((s >>> 11) % 40_000) / 1000.0 - 20.0;
            y[i] = ((s >>> 35) % 40_000) / 1000.0 - 20.0;
        }
        AgentKdTree tree = new AgentKdTree();
        tree.build(x, y, n);
        int[] idx = new int[8];
        double[] dsq = new double[8];
        for (int a = 0; a < n; a++) {
            int found = tree.queryNeighbors(a, 9.0, 8, idx, dsq);
            double[] all = new double[n];
            int m = 0;
            for (int o = 0; o < n; o++) {
                double d = (x[o] - x[a]) * (x[o] - x[a]) + (y[o] - y[a]) * (y[o] - y[a]);
                if (o != a && d < 9.0) {
                    all[m++] = d;
                }
            }
            java.util.Arrays.sort(all, 0, m);
            assertEquals(Math.min(8, m), found);
            for (int k = 0; k < found; k++) {
                assertEquals(all[k], dsq[k], 0.0);
            }
        }
    }

    private static boolean allArrived(OrcaSimulator sim) {
        for (int i = 0; i < sim.agentCount(); i++) {
            double gx = goalX(sim, i);
            if (Math.abs(sim.x(i) - gx) > 0.1) {
                return false;
            }
        }
        return true;
    }

    private static double goalX(OrcaSimulator sim, int i) {
        double sign = i < sim.agentCount() / 2 ? -1.0 : 1.0;
        return sign * (2.2 + (i % COLS) * SPACING) - sign * 20.0;
    }

    private static double minPairDistance(OrcaSimulator sim) {
        double min = Double.MAX_VALUE;
        int n = sim.agentCount();
        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {
                double dx = sim.x(i) - sim.x(j);
                double dy = sim.y(i) - sim.y(j);
                min = Math.min(min, dx * dx + dy * dy);
            }
        }
        return Math.sqrt(min);
    }
}
