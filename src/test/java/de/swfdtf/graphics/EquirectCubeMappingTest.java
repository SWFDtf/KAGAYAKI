package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link EquirectCubeMapping} (#1762). */
class EquirectCubeMappingTest {

    private static final double EPS = 1e-12;

    /** Round-Trip Equirectangular → Richtung → Equirectangular bewahrt die Koordinate. */
    @Test
    void roundTripPreservesCoordinates() {
        for (int i = 1; i < 40; i++) {
            for (int j = 1; j < 20; j++) {
                double u = i / 40.0;
                double v = j / 20.0;
                double[] d = EquirectCubeMapping.directionOf(u, v);
                double[] back = EquirectCubeMapping.uvOf(d[0], d[1], d[2]);
                assertEquals(u, back[0], 1e-9, "u bei (" + u + ", " + v + ")");
                assertEquals(v, back[1], 1e-9, "v bei (" + u + ", " + v + ")");
            }
        }
    }

    /** Die Naht bei −180° und +180° zeigt in dieselbe Richtung, also gibt es keinen Sprung. */
    @Test
    void seamAtPlusMinusPiIsContinuous() {
        for (int j = 0; j <= 20; j++) {
            double v = j / 20.0;
            double[] left = EquirectCubeMapping.directionOf(0.0, v);
            double[] right = EquirectCubeMapping.directionOf(1.0, v);
            for (int k = 0; k < 3; k++) {
                assertEquals(left[k], right[k], EPS, "Naht bei v=" + v + ", Komponente " + k);
            }
        }
    }

    /** Der Horizont (v = 0,5) liegt überall auf y = 0. */
    @Test
    void horizonRowStaysOnHorizontalPlane() {
        for (int i = 0; i <= 100; i++) {
            double[] d = EquirectCubeMapping.directionOf(i / 100.0, 0.5);
            assertEquals(0.0, d[1], EPS, "y am Horizont bei u=" + i / 100.0);
        }
    }

    /** Die Mitte des Bildes zeigt nach −z, das ist das OpenGL-Vorwärts. */
    @Test
    void centreOfImageLooksDownMinusZ() {
        double[] d = EquirectCubeMapping.directionOf(0.5, 0.5);
        assertEquals(-1.0, d[2], EPS);
        assertTrue(Math.abs(d[0]) < EPS);
    }
}
