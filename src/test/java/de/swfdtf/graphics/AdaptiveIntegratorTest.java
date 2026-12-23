package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AdaptiveIntegratorTest {

    @Test
    void rk4SpringKeepsAmplitudeOverTenThousandTicks() {
        double omega = 2 * Math.PI;
        double dt = 1.0 / 60.0;
        AdaptiveIntegrator.Method method = AdaptiveIntegrator.select(false, omega, dt);
        assertEquals(AdaptiveIntegrator.Method.RK4, method);
        AdaptiveIntegrator.State s = new AdaptiveIntegrator.State(1.0, 0.0);
        double worst = 0;
        for (int i = 0; i < 10_000; i++) {
            AdaptiveIntegrator.step(method, s, (x, v) -> -omega * omega * x, dt);
            worst = Math.max(worst, Math.abs(Math.hypot(s.x, s.v / omega) - 1.0));
        }
        assertTrue(worst < 1e-4, "Amplitudenfehler " + worst);
    }

    @Test
    void selectionAndOtherMethodsStayBounded() {
        assertEquals(AdaptiveIntegrator.Method.SEMI_IMPLICIT_EULER, AdaptiveIntegrator.select(true, 1, 0.01));
        assertEquals(AdaptiveIntegrator.Method.VERLET, AdaptiveIntegrator.select(false, 100, 1.0 / 60));
        for (AdaptiveIntegrator.Method m : new AdaptiveIntegrator.Method[] {
                AdaptiveIntegrator.Method.VERLET, AdaptiveIntegrator.Method.SEMI_IMPLICIT_EULER}) {
            AdaptiveIntegrator.State s = new AdaptiveIntegrator.State(1.0, 0.0);
            for (int i = 0; i < 10_000; i++) {
                AdaptiveIntegrator.step(m, s, (x, v) -> -x, 0.01);
            }
            assertEquals(1.0, Math.hypot(s.x, s.v), 0.02);
        }
    }
}
