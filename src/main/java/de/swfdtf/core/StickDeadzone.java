package de.swfdtf.core;

import de.swfdtf.core.InputDeviceAndAccessibilityServices.StickVector;

import java.util.Objects;

/**
 * Totzonenformen für Analog-Sticks mit optionaler Anti-Deadzone ({@code #2462}).
 *
 * @param shape        Form der Totzone
 * @param axial        Schwelle je Achse in {@code [0, 1)} (für {@code AXIAL} und {@code HYBRID})
 * @param radial       Schwelle des Betrags in {@code [0, 1)} (für {@code RADIAL} und {@code HYBRID})
 * @param antiDeadzone Mindestausschlag jenseits der Totzone in {@code [0, 1)}; gleicht eine Totzone des Ziels aus
 */
public record StickDeadzone(Shape shape, float axial, float radial, float antiDeadzone) {

    /** Form der Totzone. */
    public enum Shape {
        /** Kreisförmig: Betrag unter der Schwelle ergibt null, darüber bleibt der Wert erhalten. */
        RADIAL,
        /** Kreuzförmig: jede Achse wird für sich abgeschnitten. */
        AXIAL,
        /** Erst radial, dann je Achse. */
        HYBRID
    }

    /** Prüft die Wertebereiche. */
    public StickDeadzone {
        Objects.requireNonNull(shape, "shape");
        check(axial, "axial");
        check(radial, "radial");
        check(antiDeadzone, "antiDeadzone");
    }

    /**
     * Wendet Totzone und Anti-Deadzone an.
     *
     * @param x horizontale Rohachse
     * @param y vertikale Rohachse
     * @return bereinigter Vektor mit Betrag höchstens 1
     */
    public StickVector apply(float x, float y) {
        float vx = Float.isFinite(x) ? x : 0.0f;
        float vy = Float.isFinite(y) ? y : 0.0f;
        if (shape != Shape.AXIAL && Math.hypot(vx, vy) < radial) {
            vx = 0.0f;
            vy = 0.0f;
        }
        if (shape != Shape.RADIAL) {
            vx = Math.abs(vx) < axial ? 0.0f : vx;
            vy = Math.abs(vy) < axial ? 0.0f : vy;
        }
        float magnitude = (float) Math.hypot(vx, vy);
        if (magnitude == 0.0f) {
            return new StickVector(0.0f, 0.0f);
        }
        float target = antiDeadzone + (1.0f - antiDeadzone) * Math.min(1.0f, magnitude);
        return new StickVector(vx / magnitude * target, vy / magnitude * target);
    }

    private static void check(float value, String name) {
        if (!(value >= 0.0f && value < 1.0f)) {
            throw new IllegalArgumentException(name + " muss in [0, 1) liegen: " + value);
        }
    }
}
