package de.swfdtf.math;

/**
 * Kritisch gedämpfter Feder-Dämpfer-Integrator ({@code SmoothDamp}, {@code #1100}) und Hermite-Polynome.
 *
 * <p>Die Näherung von {@code exp(-ω·dt)} ist eine rationale Funktion, die für jede Schrittweite positiv und
 * beschränkt bleibt; damit explodiert der Schritt bei niedrigen Framerates nicht. Zusätzlich wird ein Überschwingen
 * über das Ziel hinaus abgefangen: das Ergebnis wird auf das Ziel geklemmt, sobald es den Zielwert passiert.
 * Dämpfungsverhältnis {@code ζ = 1} (kritisch gedämpft) bei {@code ω = 2 / smoothTime}.</p>
 */
public final class SmoothDamp {

    /**
     * Zustand eines Integrators: aktueller Wert und Geschwindigkeit.
     *
     * @param value    aktueller Wert
     * @param velocity aktuelle Geschwindigkeit
     */
    public record State(double value, double velocity) {
    }

    private SmoothDamp() {
    }

    /**
     * Ein Integrationsschritt Richtung Ziel.
     *
     * @param state      aktueller Zustand
     * @param target     Zielwert
     * @param smoothTime Glättungszeit (Sekunden, positiv)
     * @param dt         Zeitschritt (Sekunden, positiv)
     * @return neuer Zustand
     * @throws IllegalArgumentException bei nicht positiver Glättungszeit oder nicht positivem Zeitschritt
     */
    public static State step(State state, double target, double smoothTime, double dt) {
        if (!(smoothTime > 0.0) || !(dt > 0.0)) {
            throw new IllegalArgumentException("smoothTime and dt must be positive");
        }
        double omega = 2.0 / smoothTime;
        double x = omega * dt;
        double exp = 1.0 / (1.0 + x + 0.48 * x * x + 0.235 * x * x * x);
        double change = state.value() - target;
        double temp = (state.velocity() + omega * change) * dt;
        double velocity = (state.velocity() - omega * temp) * exp;
        double value = target + (change + temp) * exp;
        if ((target - state.value() > 0.0) == (value > target)) {
            value = target;
            velocity = (value - target) / dt;
        }
        return new State(value, velocity);
    }

    /**
     * Kubisches Hermite-Smoothstep {@code 3t² − 2t³} auf {@code [0, 1]} (geklemmt).
     *
     * @param t Parameter
     * @return Wert in {@code [0, 1]}, Ableitung 0 an beiden Enden
     */
    public static double smoothstep(double t) {
        double c = clamp01(t);
        return c * c * (3.0 - 2.0 * c);
    }

    /**
     * Quintisches Hermite-Polynom {@code 6t⁵ − 15t⁴ + 10t³} auf {@code [0, 1]} (geklemmt); Ableitung und
     * zweite Ableitung verschwinden an beiden Enden.
     *
     * @param t Parameter
     * @return Wert in {@code [0, 1]}
     */
    public static double smootherstep(double t) {
        double c = clamp01(t);
        return c * c * c * (c * (c * 6.0 - 15.0) + 10.0);
    }

    private static double clamp01(double t) {
        return Math.min(1.0, Math.max(0.0, t));
    }
}
