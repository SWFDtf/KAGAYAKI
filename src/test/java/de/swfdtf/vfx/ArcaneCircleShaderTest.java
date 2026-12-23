package de.swfdtf.vfx;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests zu {@code #1599}. */
class ArcaneCircleShaderTest {

    private static ArcaneCircleShader circle() {
        ArcaneCircleShader circle = new ArcaneCircleShader(100f, 100f);
        circle.addRing(new ArcaneCircleShader.Ring(40f, 1.0f, 3, 2f, 0));
        circle.addRing(new ArcaneCircleShader.Ring(70f, -0.5f, 5, 1.5f, 1));
        circle.addRing(new ArcaneCircleShader.Ring(90f, 2.0f, 4, 3f, 2));
        return circle;
    }

    @Test
    void concentricRingsRotateWithIndependentSpeedsInOneBatch() {
        ArcaneCircleShader circle = circle();
        assertEquals(1, circle.drawCalls(), "alle Ringe in genau einem Instanz-Aufruf");
        assertEquals(12, circle.instanceCount());
        float[] out = new float[12 * ArcaneCircleShader.FLOATS_PER_INSTANCE];
        assertEquals(12, circle.writeInstances(1f, out));
        float innerAngle = out[0 * ArcaneCircleShader.FLOATS_PER_INSTANCE + 2];
        float middleAngle = out[3 * ArcaneCircleShader.FLOATS_PER_INSTANCE + 2];
        float outerAngle = out[8 * ArcaneCircleShader.FLOATS_PER_INSTANCE + 2];
        assertEquals(1.0f, innerAngle, 1e-4f, "innerer Ring dreht mit 1 rad/s");
        assertEquals(-0.5f, middleAngle, 1e-4f, "mittlerer Ring dreht gegenläufig mit 0,5 rad/s");
        assertEquals(2.0f, outerAngle, 1e-4f, "äußerer Ring dreht mit 2 rad/s");
    }

    @Test
    void runesStayOnTheirRingRadiusAroundCenter() {
        ArcaneCircleShader circle = circle();
        float[] out = new float[12 * ArcaneCircleShader.FLOATS_PER_INSTANCE];
        circle.writeInstances(0.3f, out);
        float[] radii = {40f, 70f, 90f};
        int[] counts = {3, 5, 4};
        int index = 0;
        for (int ring = 0; ring < 3; ring++) {
            for (int r = 0; r < counts[ring]; r++) {
                float dx = out[index] - 100f;
                float dy = out[index + 1] - 100f;
                assertEquals(radii[ring], Math.hypot(dx, dy), 1e-3, "Rune liegt auf dem Ringradius");
                index += ArcaneCircleShader.FLOATS_PER_INSTANCE;
            }
        }
    }

    @Test
    void rejectsInvalidRingsAndSmallTargets() {
        assertThrows(IllegalArgumentException.class,
                () -> new ArcaneCircleShader.Ring(0f, 1f, 1, 1f, 0));
        ArcaneCircleShader circle = circle();
        assertThrows(IllegalArgumentException.class, () -> circle.writeInstances(0f, new float[3]));
    }
}
