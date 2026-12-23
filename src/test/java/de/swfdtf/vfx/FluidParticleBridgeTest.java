package de.swfdtf.vfx;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests zu {@code #1546}. */
class FluidParticleBridgeTest {

    private static FluidSim2D fluid() {
        return new FluidSim2D(32, 32, 60, 0f);
    }

    @Test
    void particleInsideJetFollowsFluidVelocityExactlyAlongFlowDirection() {
        FluidSim2D fluid = fluid();
        for (int y = 14; y < 18; y++) {
            for (int x = 4; x < 12; x++) {
                fluid.addVelocity(x, y, 1f, 0f);
            }
        }
        FluidParticleBridge bridge = new FluidParticleBridge(fluid);
        float[] particle = {8.5f, 16f};
        float[] sample = new float[2];
        fluid.velocity(particle[0], particle[1], sample);
        assertTrue(sample[0] > 0.5f, "Strömung im Jet muss nach +X zeigen");
        float startX = particle[0];
        for (int step = 0; step < 20; step++) {
            fluid.step(0.1f);
            bridge.advect(particle, 0.1f);
        }
        assertTrue(particle[0] > startX + 0.5f, "Partikel muss mit dem Jet mitwandern");
        assertEquals(16f, particle[1], 0.5f, "Quer zum Jet bleibt das Partikel nahezu auf seiner Linie");
    }

    @Test
    void particleCirculatesWithPositiveAngleAroundInducedVortex() {
        FluidSim2D fluid = fluid();
        float cx = 16f;
        float cy = 16f;
        for (int y = 8; y < 24; y++) {
            for (int x = 8; x < 24; x++) {
                float rx = x + 0.5f - cx;
                float ry = y + 0.5f - cy;
                fluid.addVelocity(x, y, -0.5f * ry, 0.5f * rx);
            }
        }
        FluidParticleBridge bridge = new FluidParticleBridge(fluid);
        float[] particle = {cx + 4f, cy};
        double startAngle = Math.atan2(particle[1] - cy, particle[0] - cx);
        double unwrapped = 0;
        double previous = startAngle;
        for (int step = 0; step < 40; step++) {
            fluid.step(0.05f);
            bridge.advect(particle, 0.05f);
            double angle = Math.atan2(particle[1] - cy, particle[0] - cx);
            double delta = angle - previous;
            if (delta > Math.PI) {
                delta -= 2 * Math.PI;
            } else if (delta < -Math.PI) {
                delta += 2 * Math.PI;
            }
            unwrapped += delta;
            previous = angle;
        }
        assertTrue(unwrapped > 0.2, "Wirbel muss den Winkel des Partikels in positiver Richtung drehen");
        double radius = Math.hypot(particle[0] - cx, particle[1] - cy);
        assertTrue(radius > 2.5 && radius < 5.5, "Radius bleibt nahezu erhalten, war " + radius);
    }

    @Test
    void rejectsOddLengthAndNonPositiveTimeStep() {
        FluidParticleBridge bridge = new FluidParticleBridge(fluid());
        assertThrows(IllegalArgumentException.class, () -> bridge.advect(new float[3], 0.1f));
        assertThrows(IllegalArgumentException.class, () -> bridge.advect(new float[2], 0f));
    }
}
