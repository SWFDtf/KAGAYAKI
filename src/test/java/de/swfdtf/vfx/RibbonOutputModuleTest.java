package de.swfdtf.vfx;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4959}: Band zeigt bei 180°-Drehungen keine Selbstüberschneidung durch Twist-Korrektur.
 */
class RibbonOutputModuleTest {

    @Test
    void parallelTransportRibbonAvoidsSelfIntersectionThroughOneEightyDegreeTurn() {
        int count = 21;
        float[] pts = new float[count * 3];
        for (int i = 0; i < count; i++) {
            double angle = Math.PI * i / (count - 1); // 180°-Bogen in der XY-Ebene
            pts[i * 3] = (float) Math.cos(angle);
            pts[i * 3 + 1] = (float) Math.sin(angle);
            pts[i * 3 + 2] = 0f;
        }

        RibbonOutputModule module = new RibbonOutputModule();
        BezierCurve width = BezierCurve.of(0.1f, 0.3f, 0.3f, 0.05f);
        List<RibbonOutputModule.RibbonVertexPair> ribbon = module.buildRibbon(pts, width, null);

        assertEquals(count, ribbon.size());
        assertEquals(0f, ribbon.get(0).u(), 1e-6f);
        assertEquals(1f, ribbon.get(count - 1).u(), 1e-6f);
        assertEquals(0.1f, ribbon.get(0).width(), 1e-5f);
        assertEquals(0.05f, ribbon.get(count - 1).width(), 1e-5f);
        assertTrue(RibbonOutputModule.isTwistFree(ribbon), "Band zeigt Twist-Umklappung / Selbstüberschneidung");
    }
}
