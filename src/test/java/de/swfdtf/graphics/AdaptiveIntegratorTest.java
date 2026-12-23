package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AdaptiveIntegratorTest {

    @Test
    void rk4SpringKeepsAmplitudeOverTenThousandTicks() {
        double dt = 1.0 / 60.0;
        for (double step : new double[] {0.1, 0.2, 0.5}) {
            double omega = step / dt;
            AdaptiveIntegrator.Method method = AdaptiveIntegrator.select(false, omega, dt);
            assertEquals(AdaptiveIntegrator.Method.RK4, method);
            AdaptiveIntegrator.State s = new AdaptiveIntegrator.State(1.0, 0, 0, 0);
            double worst = 0;
            for (int i = 0; i < 10_000; i++) {
                AdaptiveIntegrator.step(method, s, (x, y, vx, vy, out) -> out[0] = -omega * omega * x, omega, dt);
                worst = Math.max(worst, Math.abs(Math.hypot(s.x, s.vx / omega) - 1.0));
            }
            assertTrue(worst < 1e-4, "Amplitudenfehler " + worst + " bei " + step);
        }
    }

    @Test
    void orbitKeepsEnergy() {
        AdaptiveIntegrator.State s = new AdaptiveIntegrator.State(1, 0, 0, 1);
        for (int i = 0; i < 10_000; i++) {
            AdaptiveIntegrator.step(AdaptiveIntegrator.Method.RK4, s, (x, y, vx, vy, out) -> {
                double r3 = Math.pow(x * x + y * y, 1.5);
                out[0] = -x / r3;
                out[1] = -y / r3;
            }, 1.0, 1.0 / 60);
        }
        double energy = (s.vx * s.vx + s.vy * s.vy) / 2 - 1 / Math.hypot(s.x, s.y);
        assertEquals(-0.5, energy, 1e-6);
        assertEquals(1.0, Math.hypot(s.x, s.y), 1e-6);
    }

    @Test
    void selectionAndOtherMethodsStayBounded() {
        assertEquals(AdaptiveIntegrator.Method.SEMI_IMPLICIT_EULER, AdaptiveIntegrator.select(true, 1, 0.01));
        assertEquals(AdaptiveIntegrator.Method.VERLET, AdaptiveIntegrator.select(false, 100, 1.0 / 60));
        for (AdaptiveIntegrator.Method m : List.of(AdaptiveIntegrator.Method.VERLET,
                AdaptiveIntegrator.Method.SEMI_IMPLICIT_EULER)) {
            AdaptiveIntegrator.State s = new AdaptiveIntegrator.State(1.0, 0, 0, 0);
            for (int i = 0; i < 10_000; i++) {
                AdaptiveIntegrator.step(m, s, (x, y, vx, vy, out) -> out[0] = -x, 1.0, 0.01);
            }
            assertEquals(1.0, Math.hypot(s.x, s.vx), 0.02);
        }
    }
}
