package de.swfdtf.graphics;

import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Tests für {@link BookPageCurl3D} (Kapitel 4, Ziel #1782). */
class Ch04A8BookPageCurlTest {

    private static final int SAMPLES = 4000;
    private static final double TOL = 1.0e-6;

    @Test
    void ch04a8_1782_edgeArcLengthEqualsPageWidthForAllProgressAndRows() {
        double[] widths = {1.0, 3.7};
        double[] rows = {-1.0, 0.0, 2.5};
        for (double width : widths) {
            for (double y : rows) {
                for (int k = 0; k <= 100; k++) {
                    double t = k / 100.0;
                    assertEquals(width, BookPageCurl3D.arcLength(width, t, y, SAMPLES), width * TOL,
                            "W=" + width + " y=" + y + " t=" + t);
                }
            }
        }
    }

    @Test
    void ch04a8_1782_spineStaysFixedAndFullyTurnedEdgeComesBackOverSpine() {
        double width = 2.0;
        Vec3 spine = BookPageCurl3D.bend(0.0, 1.0, width, 0.6);
        assertEquals(0.0, spine.x(), 1.0e-12);
        assertEquals(0.0, spine.z(), 1.0e-12);

        Vec3 edge = BookPageCurl3D.bend(width, 1.0, width, 1.0);
        double radius = width / Math.PI;
        assertEquals(0.0, edge.x(), 1.0e-9);
        assertEquals(2.0 * radius, edge.z(), 1.0e-9);
        assertEquals(1.0, edge.y(), 1.0e-12);
    }

    @Test
    void ch04a8_1782_zeroProgressKeepsPageFlat() {
        Vec3 p = BookPageCurl3D.bend(0.75, -0.5, 1.0, 0.0);
        assertEquals(0.75, p.x(), 1.0e-12);
        assertEquals(0.0, p.z(), 1.0e-12);
    }
}
