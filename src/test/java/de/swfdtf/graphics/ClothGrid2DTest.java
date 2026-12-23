package de.swfdtf.graphics;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft {@code #1179}: Stoffgitter mit Struktur-, Scher- und Biegefedern unter Windkräften.
 */
class ClothGrid2DTest {

    private static final int SIZE = 10;
    private static final double SPACING = 0.1;

    private static ClothGrid2D pinnedCloth() {
        ClothGrid2D cloth = new ClothGrid2D(SIZE, SIZE, SPACING, 0.0, 0.0, 0.01);
        for (int col = 0; col < SIZE; col++) {
            cloth.pin(0, col);
        }
        return cloth;
    }

    @Test
    @DisplayName("#1179 10x10-Stoffgitter bleibt bei starker Böe ohne Explosions-Artefakte")
    void strongGustDoesNotExplode() {
        ClothGrid2D cloth = pinnedCloth();
        double maxAbs = 0.0;
        double maxStretch = 0.0;
        for (int frame = 0; frame < 600; frame++) {
            cloth.step(1.0 / 60.0, 40.0 * Math.sin(frame * 0.05), 0.0);
            maxStretch = Math.max(maxStretch, cloth.maxStretch());
            for (int r = 0; r < SIZE; r++) {
                for (int c = 0; c < SIZE; c++) {
                    double xx = cloth.x(r, c);
                    double yy = cloth.y(r, c);
                    assertTrue(Double.isFinite(xx) && Double.isFinite(yy), "Position muss endlich bleiben");
                    maxAbs = Math.max(maxAbs, Math.abs(xx));
                }
            }
        }
        assertTrue(maxAbs < 2.0, "Stoff darf nicht aus dem Bild explodieren, max |x| = " + maxAbs);
        assertTrue(maxStretch < SPACING, "Dehnung je Feder muss unter dem Gitterabstand bleiben, war " + maxStretch);
    }

    @Test
    @DisplayName("#1179 Gitter hat Struktur-, Scher- und Biegefedern")
    void springsIncludeStructuralShearAndBend() {
        ClothGrid2D cloth = new ClothGrid2D(SIZE, SIZE, SPACING, 0.0, 0.0, 0.0);
        int structural = 2 * SIZE * (SIZE - 1);
        int shear = 2 * (SIZE - 1) * (SIZE - 1);
        int bend = 2 * SIZE * (SIZE - 2);
        assertEquals(structural + shear + bend, cloth.springCount());
    }

    @Test
    @DisplayName("#1179 Gitter-Verlet läuft mit unter 0,4 ms pro Frame (Zeitgrenze nur bei freier Last)")
    void frameTimeStaysBelowBudgetOnIdleMachine() {
        int cores = Runtime.getRuntime().availableProcessors();
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        Assumptions.assumeTrue(cores >= 8 && load >= 0.0 && load < 0.75 * cores,
                "Zeitgrenze nur bei >= 8 Kernen und Last unter 3/4 der Kerne");
        ClothGrid2D cloth = pinnedCloth();
        for (int frame = 0; frame < 5000; frame++) {
            cloth.step(1.0 / 60.0, 20.0 * Math.sin(frame * 0.01), 0.0);
        }
        long start = System.nanoTime();
        int frames = 2000;
        for (int frame = 0; frame < frames; frame++) {
            cloth.step(1.0 / 60.0, 20.0 * Math.sin(frame * 0.01), 0.0);
        }
        double msPerFrame = (System.nanoTime() - start) / (double) frames / 1.0e6;
        assertTrue(msPerFrame < 0.4, "Erwartet unter 0,4 ms pro Frame, gemessen " + msPerFrame);
    }
}
