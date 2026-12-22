package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft die Apple-Feder ({@code #5621d}): kein Überschwingen, Unterbrechbarkeit, Bildratenunabhängigkeit. */
class ResponseSpringTest {

    @Test
    void criticallyDampedSpringNeverOvershootsAndSettles() {
        ResponseSpring spring = new ResponseSpring(1.0, 0.4, 0.0);
        spring.setTarget(1.0);
        double previous = 0.0;
        for (int i = 0; i < 600; i++) {
            spring.step(1.0 / 240.0);
            assertTrue(spring.value() <= 1.0 + 1.0e-9, "Überschwingen bei ζ = 1: " + spring.value());
            assertTrue(spring.value() >= previous - 1.0e-9, "Rückwärtsbewegung bei ζ = 1");
            previous = spring.value();
        }
        assertTrue(spring.isAtRest());
        assertEquals(1.0, spring.value(), 0.0);
    }

    @Test
    void lowDampingOvershootsAsExpected() {
        ResponseSpring spring = new ResponseSpring(0.5, 0.4, 0.0);
        spring.setTarget(1.0);
        double max = 0.0;
        for (int i = 0; i < 480; i++) {
            spring.step(1.0 / 240.0);
            max = Math.max(max, spring.value());
        }
        assertTrue(max > 1.05, "ζ = 0,5 muss überschwingen, max = " + max);
    }

    @Test
    void retargetKeepsCurrentValueAndVelocity() {
        ResponseSpring spring = new ResponseSpring(1.0, 0.4, 0.0);
        spring.setTarget(1.0);
        for (int i = 0; i < 30; i++) {
            spring.step(1.0 / 240.0);
        }
        double value = spring.value();
        double velocity = spring.velocity();
        assertTrue(value > 0.0 && value < 1.0 && velocity > 0.0);

        spring.setTarget(0.0);

        assertEquals(value, spring.value(), 0.0, "Neues Ziel darf den Wert nicht sprunghaft ändern");
        assertEquals(velocity, spring.velocity(), 0.0, "Geschwindigkeit wird übergeben");
        spring.step(1.0 / 240.0);
        assertTrue(Math.abs(spring.value() - value) < 0.02, "Fortsetzung ohne Sprung: " + spring.value());
    }

    @Test
    void resultIsIndependentOfFrameRate() {
        double at60 = simulate(1.0 / 60.0);
        double at120 = simulate(1.0 / 120.0);
        double at30 = simulate(1.0 / 30.0);
        assertEquals(at60, at120, 1.0e-3);
        assertEquals(at60, at30, 1.0e-3);
    }

    @Test
    void invalidParametersAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new ResponseSpring(-0.1, 0.4, 0.0));
        assertThrows(IllegalArgumentException.class, () -> new ResponseSpring(1.0, 0.0, 0.0));
        assertThrows(IllegalArgumentException.class, () -> new ResponseSpring(Double.NaN, 0.4, 0.0));
    }

    private static double simulate(double dt) {
        ResponseSpring spring = new ResponseSpring(1.0, 0.45, 0.3);
        spring.setTarget(1.0);
        int steps = (int) Math.round(0.2 / dt);
        for (int i = 0; i < steps; i++) {
            spring.step(dt);
        }
        return spring.value();
    }
}
