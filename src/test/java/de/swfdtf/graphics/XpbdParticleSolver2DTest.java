package de.swfdtf.graphics;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft {@link XpbdParticleSolver2D} (Ziel {@code #1213}). */
class XpbdParticleSolver2DTest {

    private static final int PARTICLES = 500;
    private static final double FIELD = 20.0;

    /** 500 Partikel als Block nahe am Boden. */
    private static double[] block() {
        double[] pos = new double[2 * PARTICLES];
        for (int i = 0; i < PARTICLES; i++) {
            pos[2 * i] = 6.0 + (i % 25) * 0.5;
            pos[2 * i + 1] = 6.0 + (i / 25) * 0.5;
        }
        return pos;
    }

    /** Unter Schwerkraft bleiben alle Partikel endlich und im Feld; der Dichtefehler bleibt begrenzt. */
    @Test
    void particlesStayFiniteInsideFieldWithBoundedDensityError() {
        XpbdParticleSolver2D solver = new XpbdParticleSolver2D(block(), FIELD, FIELD, 1.0, 0.0, 9.8, 4, 2);
        for (int frame = 0; frame < 120; frame++) {
            solver.step(1.0 / 60.0);
        }
        double[] p = new double[2];
        for (int i = 0; i < solver.particleCount(); i++) {
            solver.position(i, p);
            assertTrue(Double.isFinite(p[0]) && Double.isFinite(p[1]), "Partikel " + i + " nicht endlich");
            assertTrue(p[1] >= 0.0 && p[1] <= FIELD, "Partikel " + i + " außerhalb des Feldes");
            assertTrue(p[0] >= 0.0 && p[0] <= FIELD, "Partikel " + i + " außerhalb des Feldes");
        }
        double error = solver.meanDensityError();
        assertTrue(Double.isFinite(error) && error < 3.0, "Mittlerer Dichtefehler " + error);
    }

    /**
     * Frame-Budget: 500 Partikel unter 1,5 ms pro Frame (Mittel über 60 Frames).
     * Wird nur ausgeführt, wenn mindestens acht Kerne vorliegen und die Last unter 3/4 der Kerne liegt.
     */
    @Test
    void fiveHundredParticlesStayUnderOneAndHalfMillisecondsPerFrame() {
        int cores = Runtime.getRuntime().availableProcessors();
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        Assumptions.assumeTrue(cores >= 8 && load >= 0 && load < 0.75 * cores,
                "Zeitmessung nur bei >= 8 Kernen und niedriger Last");
        XpbdParticleSolver2D solver = new XpbdParticleSolver2D(block(), FIELD, FIELD, 1.0, 0.0, 9.8, 4, 2);
        for (int warm = 0; warm < 30; warm++) {
            solver.step(1.0 / 60.0);
        }
        long start = System.nanoTime();
        for (int frame = 0; frame < 60; frame++) {
            solver.step(1.0 / 60.0);
        }
        double meanMs = (System.nanoTime() - start) / 60.0 / 1_000_000.0;
        assertTrue(meanMs < 1.5, "Mittel " + meanMs + " ms pro Frame");
    }
}
