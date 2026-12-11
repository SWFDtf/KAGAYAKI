package de.swfdtf.vfx;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.nio.FloatBuffer;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests zu {@code #1442}. */
class FluidSim2DTest {

    private static final int N = 48;

    @Test
    @Timeout(value = 120, unit = TimeUnit.SECONDS)
    void closedGridKeepsTotalDensityOverThousandSteps() {
        FluidSim2D sim = new FluidSim2D(N, N, 30, 4f);
        for (int y = 4; y < 16; y++) {
            for (int x = 4; x < 16; x++) {
                sim.addDensity(x, y, 1f);
            }
        }
        double initial = sim.totalDensity();
        double worst = 0;
        for (int step = 0; step < 1000; step++) {
            // Zwei Wirbelquellen halten die Strömung bis an die Wände in Bewegung (keine Dichtequellen).
            if (step < 300) {
                sim.addVelocity(10, 10, 1.5f, 1f);
                sim.addVelocity(36, 30, -1f, -0.5f);
            }
            sim.step(1f / 30f);
            worst = Math.max(worst, Math.abs(sim.totalDensity() - initial) / initial);
        }
        System.out.println("#1442 maximale relative Dichteabweichung: " + worst);
        assertTrue(worst <= 0.01, "Abweichung " + worst);
        double moved = 0;
        float min = 0f;
        for (int y = 0; y < N; y++) {
            for (int x = 0; x < N; x++) {
                if (x < 4 || x >= 16 || y < 4 || y >= 16) {
                    moved += sim.density(x, y);
                }
                min = Math.min(min, sim.density(x, y));
            }
        }
        assertTrue(moved > 0.5 * initial, "Dichte wurde transportiert: " + moved);
        assertTrue(min >= 0f, "keine negative Dichte: " + min);
    }

    @Test
    void jacobiProjectionReducesDivergenceAndWritesTexture() {
        FluidSim2D raw = new FluidSim2D(N, N, 1, 0f);
        FluidSim2D solved = new FluidSim2D(N, N, 200, 0f);
        for (FluidSim2D sim : new FluidSim2D[] {raw, solved}) {
            sim.addVelocity(20, 20, 10f, 0f);
            sim.step(0.01f);
        }
        assertTrue(solved.maxDivergence() < 0.25f * raw.maxDivergence(),
                solved.maxDivergence() + " vs " + raw.maxDivergence());
        solved.addDensity(3, 2, 5f);
        FloatBuffer texture = FloatBuffer.allocate(N * N * 4);
        solved.writeTexture(texture);
        assertEquals(0, texture.remaining());
        assertEquals(5f, texture.get((2 * N + 3) * 4 + 2), 1e-6f);
    }
}
