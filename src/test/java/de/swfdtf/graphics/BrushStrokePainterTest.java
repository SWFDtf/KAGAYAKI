package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BrushStrokePainterTest {

    private static final BrushStrokePainter.Sdf CIRCLE =
            (wx, wy) -> Math.hypot(wx - 16, wy - 16) - 12;

    @Test
    void strokeFieldIsAnchoredInWorldSpaceUnderCameraPan() {
        int w = 16;
        int h = 16;
        double[] atOrigin = BrushStrokePainter.paint(CIRCLE, w, h, 0, 0);
        double[] panned = BrushStrokePainter.paint(CIRCLE, w, h, 8, 0);
        for (int y = 0; y < h; y++) {
            for (int x = 8; x < w; x++) {
                assertEquals(atOrigin[y * w + x], panned[y * w + (x - 8)], 0.0,
                        "Strich verschiebt sich bei Schwenk an Pixel " + x + "," + y);
            }
        }
    }

    @Test
    void strokeValuesAreWithinUnitRangeAndNonTrivial() {
        double[] mask = BrushStrokePainter.paint(CIRCLE, 32, 32, 0, 0);
        int covered = 0;
        for (double v : mask) {
            assertTrue(v >= 0 && v < 1, "Wert außerhalb [0,1): " + v);
            if (v > 0) {
                covered++;
            }
        }
        assertTrue(covered > 0, "Keine Striche innerhalb der Form");
        assertEquals(0.0, mask[0], 0.0, "Ecke liegt außerhalb der Form");
    }
}
