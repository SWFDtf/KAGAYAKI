package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests für {@link EraseRevealCanvas} (#1587, CPU-Referenz der Abdeckungsmessung). */
class EraseRevealCanvasTest {

    /** Akzeptanz #1587: die freigelegte Fläche wird exakt gemeldet (12 von 100 Pixeln sind 12,0 %). */
    @Test
    void revealedAreaIsReportedExactly() {
        EraseRevealCanvas canvas = new EraseRevealCanvas(10, 10);
        assertEquals(0.0, canvas.revealedPercent(), 0.0);
        canvas.brush(5.0, 5.0, 2.0);
        assertEquals(12.0, canvas.revealedPercent(), 0.0);
        assertEquals(255, canvas.valueAt(5, 5));
        assertEquals(0, canvas.valueAt(0, 0));
    }

    /** Ein großer Pinsel deckt die ganze Fläche auf, ein Radius 0 bewirkt nichts. */
    @Test
    void fullBrushRevealsEverythingAndZeroRadiusNothing() {
        EraseRevealCanvas canvas = new EraseRevealCanvas(8, 8);
        canvas.brush(4.0, 4.0, 0.0);
        assertEquals(0.0, canvas.revealedPercent(), 0.0);
        canvas.brush(4.0, 4.0, 100.0);
        assertEquals(100.0, canvas.revealedPercent(), 0.0);
        assertThrows(IllegalArgumentException.class, () -> canvas.brush(1.0, 1.0, -1.0));
    }
}
