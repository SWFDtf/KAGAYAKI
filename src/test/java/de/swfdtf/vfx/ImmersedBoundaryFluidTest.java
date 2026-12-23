package de.swfdtf.vfx;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests zu {@code #1612}. */
class ImmersedBoundaryFluidTest {

    private static final int W = 40;
    private static final int H = 24;

    private static FluidSim2D flowingFluid() {
        FluidSim2D fluid = new FluidSim2D(W, H, 40, 0f);
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                fluid.addVelocity(x, y, 1f, 0f);
            }
        }
        return fluid;
    }

    @Test
    void plankDriftsDownstreamAndSlowsTheWaterLocally() {
        FluidSim2D coupled = flowingFluid();
        FluidSim2D free = flowingFluid();
        ImmersedBoundaryFluid plank = new ImmersedBoundaryFluid(coupled, W, H, 12.5f, 12f, 3f, 2f, 40f, 3f);
        float startX = plank.x();
        for (int step = 0; step < 10; step++) {
            plank.step(0.01f);
            free.step(0.01f);
        }
        assertTrue(plank.x() > startX + 1e-4f, "Planke muss entlang der Strömung abdriften");
        assertTrue(plank.vx() > 0f, "Planke erhält Geschwindigkeit in Strömungsrichtung");
        float[] withBody = new float[2];
        float[] withoutBody = new float[2];
        coupled.velocity(12.5f, 12f, withBody);
        free.velocity(12.5f, 12f, withoutBody);
        assertTrue(withBody[0] < withoutBody[0] - 1e-3f,
                "Wasser im Körperbereich muss lokal abgebremst werden: " + withBody[0] + " vs " + withoutBody[0]);
    }

    @Test
    void rejectsInvalidBodyAndTimeStep() {
        FluidSim2D fluid = flowingFluid();
        assertThrows(IllegalArgumentException.class,
                () -> new ImmersedBoundaryFluid(fluid, W, H, 1f, 1f, 0f, 1f, 1f, 1f));
        ImmersedBoundaryFluid plank = new ImmersedBoundaryFluid(fluid, W, H, 5f, 5f, 1f, 1f, 1f, 1f);
        assertThrows(IllegalArgumentException.class, () -> plank.step(0f));
    }
}
