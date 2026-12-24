package de.swfdtf.ui;

/**
 * Gedämpfte Feder nach der Apple-Stil-Leitlinie (Dämpfung und Reaktionszeit), mit Anfangsgeschwindigkeit und
 * jederzeit änderbarem Ziel; Start immer vom angezeigten Wert.
 */
final class UiSpring {

    private static final double STEP = 1.0 / 720.0;

    private final double stiffness;
    private final double damping;
    private double value;
    private double velocity;
    private double target;
    private double rest;

    UiSpring(double dampingRatio, double responseSeconds, double start) {
        double omega = 2.0 * Math.PI / responseSeconds;
        this.stiffness = omega * omega;
        this.damping = 2.0 * dampingRatio * omega;
        this.value = start;
        this.target = start;
    }

    void retarget(double newTarget) {
        target = newTarget;
    }

    void snap(double newValue) {
        value = newValue;
        target = newValue;
        velocity = 0.0;
    }

    void kick(double newVelocity) {
        velocity = newVelocity;
    }

    void advance(double dt) {
        if (dt <= 0.0) {
            return;
        }
        rest += Math.min(dt, 1.0);
        while (rest >= STEP) {
            rest -= STEP;
            velocity += (stiffness * (target - value) - damping * velocity) * STEP;
            value += velocity * STEP;
        }
        if (Math.abs(target - value) < 0.001 && Math.abs(velocity) < 0.01) {
            value = target;
            velocity = 0.0;
        }
    }

    double value() {
        return value;
    }

    double velocity() {
        return velocity;
    }

    double target() {
        return target;
    }

    boolean atRest() {
        return value == target && velocity == 0.0;
    }
}
