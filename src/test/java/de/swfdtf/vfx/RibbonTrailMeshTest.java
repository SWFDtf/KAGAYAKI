package de.swfdtf.vfx;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests zu {@code #1476}. */
class RibbonTrailMeshTest {

    @Test
    void fastNinetyDegreeSwingHasNoBowTieTriangles() {
        // Schneller 90°-Schwung über einen Bogen mit Radius 0.5, nur vier Kontrollpunkte.
        float[] pts = new float[8];
        for (int i = 0; i < 4; i++) {
            double a = Math.PI / 2 * i / 3.0;
            pts[2 * i] = (float) (0.5 * Math.cos(a));
            pts[2 * i + 1] = (float) (0.5 * Math.sin(a));
        }
        RibbonTrailMesh mesh = RibbonTrailMesh.build(pts, 0.05f, 0f, 1f, 16);
        float[] v = mesh.vertices();
        int[] idx = mesh.indices();
        int positive = 0;
        int negative = 0;
        for (int t = 0; t < idx.length; t += 3) {
            double ax = v[4 * idx[t + 1]] - v[4 * idx[t]];
            double ay = v[4 * idx[t + 1] + 1] - v[4 * idx[t] + 1];
            double bx = v[4 * idx[t + 2]] - v[4 * idx[t]];
            double by = v[4 * idx[t + 2] + 1] - v[4 * idx[t] + 1];
            double area = ax * by - ay * bx;
            if (area > 1e-9) {
                positive++;
            } else if (area < -1e-9) {
                negative++;
            }
        }
        assertTrue(positive == 0 || negative == 0,
                "Dreiecke müssen einheitlich orientiert sein: +" + positive + " / -" + negative);
    }

    @Test
    void uvCoordinatesFollowArcLengthAndStayOnRibbonEdges() {
        float[] pts = {0f, 0f, 1f, 0f, 2f, 0f};
        RibbonTrailMesh mesh = RibbonTrailMesh.build(pts, 0.2f, 0f, 0.5f, 4);
        float[] v = mesh.vertices();
        int last = v.length / 4 - 2;
        assertEquals(0f, v[3], 0f, "linker Rand hat v = 0");
        assertEquals(1f, v[7], 0f, "rechter Rand hat v = 1");
        assertEquals(1.0f, v[4 * last + 2], 1e-4f, "Bogenlänge 2 mal uvStretch 0.5");
    }
}
