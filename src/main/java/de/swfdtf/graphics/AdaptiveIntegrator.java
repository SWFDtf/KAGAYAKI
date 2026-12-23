package de.swfdtf.graphics;

/**
 * Umschaltbarer Integrator für eindimensionale Bewegungsgleichungen {@code x'' = a(x, v)} ({@code #1143}):
 * Velocity-Verlet, semi-implizites Euler oder RK4, wählbar je Akteur bzw. Kraftfeld über {@link #select}.
 */
public final class AdaptiveIntegrator {

    /** Verfahren. */
    public enum Method {
        /** Velocity-Verlet: symplektisch, für ortsabhängige Kräfte (Orbit). */
        VERLET,
        /** Semi-implizites Euler: billig und stabil, für gedämpfte oder stoßende Bewegung. */
        SEMI_IMPLICIT_EULER,
        /** Klassisches Runge-Kutta 4. Ordnung: höchste Genauigkeit für glatte, steife Federn. */
        RK4
    }

    /** Beschleunigung aus Ort und Geschwindigkeit. */
    @FunctionalInterface
    public interface Acceleration {
        /**
         * Wertet das Kraftfeld aus.
         *
         * @param x Ort
         * @param v Geschwindigkeit
         * @return Beschleunigung
         */
        double at(double x, double v);
    }

    /** Veränderlicher Zustand. */
    public static final class State {
        /** Ort. */
        public double x;
        /** Geschwindigkeit. */
        public double v;

        /**
         * Erzeugt einen Zustand.
         *
         * @param x Ort
         * @param v Geschwindigkeit
         */
        public State(double x, double v) {
            this.x = x;
            this.v = v;
        }
    }

    /** Grenze für {@code omega * dt}, bis zu der RK4 gewählt wird. */
    private static final double RK4_LIMIT = 0.5;

    private AdaptiveIntegrator() {
    }

    /**
     * Wählt das Verfahren: Dämpfung/Reibung → Euler; glatte, gut aufgelöste Feder → RK4; sonst Verlet.
     *
     * @param damped ob die Kraft von der Geschwindigkeit abhängt
     * @param omega höchste Eigenkreisfrequenz des Kraftfelds in rad/s
     * @param dt Zeitschritt in Sekunden
     * @return Verfahren
     */
    public static Method select(boolean damped, double omega, double dt) {
        if (damped) {
            return Method.SEMI_IMPLICIT_EULER;
        }
        return Math.abs(omega * dt) <= RK4_LIMIT ? Method.RK4 : Method.VERLET;
    }

    /**
     * Führt einen Schritt aus.
     *
     * @param method Verfahren
     * @param s Zustand (wird geändert)
     * @param a Kraftfeld
     * @param dt Zeitschritt
     */
    public static void step(Method method, State s, Acceleration a, double dt) {
        switch (method) {
            case SEMI_IMPLICIT_EULER -> {
                s.v += a.at(s.x, s.v) * dt;
                s.x += s.v * dt;
            }
            case VERLET -> {
                double a0 = a.at(s.x, s.v);
                s.x += s.v * dt + 0.5 * a0 * dt * dt;
                double a1 = a.at(s.x, s.v + a0 * dt);
                s.v += 0.5 * (a0 + a1) * dt;
            }
            case RK4 -> {
                double k1x = s.v;
                double k1v = a.at(s.x, s.v);
                double k2x = s.v + 0.5 * dt * k1v;
                double k2v = a.at(s.x + 0.5 * dt * k1x, k2x);
                double k3x = s.v + 0.5 * dt * k2v;
                double k3v = a.at(s.x + 0.5 * dt * k2x, k3x);
                double k4x = s.v + dt * k3v;
                double k4v = a.at(s.x + dt * k3x, k4x);
                s.x += dt / 6.0 * (k1x + 2 * k2x + 2 * k3x + k4x);
                s.v += dt / 6.0 * (k1v + 2 * k2v + 2 * k3v + k4v);
            }
        }
    }
}
