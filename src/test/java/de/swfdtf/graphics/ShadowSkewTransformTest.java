package de.swfdtf.graphics;

import de.swfdtf.math.KagayakiMath2D;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft {@link ShadowSkewTransform} (Ziel {@code #1187}). */
class ShadowSkewTransformTest {

    private static final double LIGHT_X = 1.0;
    private static final double LIGHT_Y = -2.0;

    /** Höherer Sprung macht den Schatten kleiner und verschiebt ihn entlang des Lichtstrahls. */
    @Test
    void higherJumpShrinksShadowAndShiftsAlongLightRay() {
        ShadowSkewTransform transform = new ShadowSkewTransform(0.1, 0.5, 0.0);
        KagayakiMath2D.Mat3x2 low = transform.compute(1.0, LIGHT_X, LIGHT_Y, 0, 0, new KagayakiMath2D.Mat3x2());
        KagayakiMath2D.Mat3x2 high = transform.compute(3.0, LIGHT_X, LIGHT_Y, 0, 0, new KagayakiMath2D.Mat3x2());

        assertTrue(high.m00 < low.m00, "Schatten muss bei höherem Sprung kleiner werden");
        assertEquals(low.m00 - 0.1 * 2.0, high.m00, 1e-12, "Linear in der Sprunghöhe");

        double lowShift = Math.hypot(low.tx, low.ty);
        double highShift = Math.hypot(high.tx, high.ty);
        assertEquals(0.5, lowShift, 1e-12, "Verschiebung = offset * h");
        assertEquals(1.5, highShift, 1e-12, "Verschiebung proportional zur Höhe");
        // Verschiebung ist parallel zur Lichtrichtung und zeigt in deren Richtung.
        assertEquals(0.0, high.tx * LIGHT_Y - high.ty * LIGHT_X, 1e-12);
        assertTrue(high.tx * LIGHT_X + high.ty * LIGHT_Y > 0);
    }

    /** Die Verkleinerung ist nach unten begrenzt. */
    @Test
    void shrinkIsClampedToMinimumScale() {
        ShadowSkewTransform transform = new ShadowSkewTransform(1.0, 0.0, 0.0);
        KagayakiMath2D.Mat3x2 out = transform.compute(100.0, LIGHT_X, LIGHT_Y, 0, 0, new KagayakiMath2D.Mat3x2());
        assertEquals(ShadowSkewTransform.MIN_SCALE, out.m00, 0.0);
    }

    /** Die Scherung zeigt entlang der Bewegungsrichtung und wächst mit der Höhe. */
    @Test
    void shearFollowsMovementDirectionAndHeight() {
        ShadowSkewTransform transform = new ShadowSkewTransform(0.0, 0.0, 0.2);
        KagayakiMath2D.Mat3x2 out = new KagayakiMath2D.Mat3x2();
        transform.compute(2.0, LIGHT_X, LIGHT_Y, 3.0, 4.0, out);
        assertEquals(0.2 * 2.0 * 0.6, out.m01, 1e-12);
        transform.compute(2.0, LIGHT_X, LIGHT_Y, 0.0, 0.0, out);
        assertEquals(0.0, out.m01, 0.0, "Ohne Bewegung keine Scherung");
    }

    /** Eine Lichtrichtung aus dem Nullvektor wird abgelehnt. */
    @Test
    void zeroLightDirectionIsRejected() {
        ShadowSkewTransform transform = new ShadowSkewTransform(0.1, 0.1, 0.1);
        assertThrows(IllegalArgumentException.class,
                () -> transform.compute(1.0, 0.0, 0.0, 0, 0, new KagayakiMath2D.Mat3x2()));
    }
}
