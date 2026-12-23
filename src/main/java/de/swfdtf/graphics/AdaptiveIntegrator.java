package de.swfdtf.graphics;

/**
 * Umschaltbarer Integrator für ebene Bewegungsgleichungen {@code p'' = a(p, v)} ({@code #1143}):
 * Velocity-Verlet, semi-implizites Euler oder RK4, wählbar je Akteur bzw. Kraftfeld über {@link #select}.
 * RK4 unterteilt steife Schritte selbsttätig.
 */
public final class AdaptiveIntegrator {

    /** Verfahren. */
    public enum Method {
        /** Velocity-Verlet: symplektisch, für ortsabhängige Kräfte bei groben Schritten. */
        VERLET,
        /** Semi-implizites Euler: billig und stabil, für gedämpfte oder stoßende Bewegung. */
        SEMI_IMPLICIT_EULER,
        /** Klassisches Runge-Kutta 4. Ordnung: höchste Genauigkeit für glatte Feder- und Orbitalbahnen. */
        RK4
    }

    /** Beschleunigung aus Ort und Geschwindigkeit. */
    @FunctionalInterface
    public interface Acceleration {
        /**
         * Wertet das Kraftfeld aus.
         *
         * @param x Ort X
         * @param y Ort Y
         * @param vx Geschwindigkeit X
         * @param vy Geschwindigkeit Y
         * @param out Ergebnis {@code {ax, ay}}
         */
        void at(double x, double y, double vx, double vy, double[] out);
    }

    /** Veränderlicher Zustand. */
    public static final class State {
        /** Ort X. */
        public double x;
        /** Ort Y. */
        public double y;
        /** Geschwindigkeit X. */
        public double vx;
        /** Geschwindigkeit Y. */
        public double vy;

        /**
         * Erzeugt einen Zustand.
         *
         * @param x Ort X
         * @param y Ort Y
         * @param vx Geschwindigkeit X
         * @param vy Geschwindigkeit Y
         */
        public State(double x, double y, double vx, double vy) {
            this.x = x;
            this.y = y;
            this.vx = vx;
            this.vy = vy;
        }
    }

    /** Grenze für {@code omega * dt}, bis zu der RK4 gewählt wird. */
    private static final double RK4_LIMIT = 0.5;
    /** Größtes {@code omega * dt} eines RK4-Teilschritts. */
    private static final double RK4_SUBSTEP = 0.05;

    private AdaptiveIntegrator() {
    }

    /**
     * Wählt das Verfahren: Dämpfung/Reibung → Euler; gut aufgelöste Kraftfelder → RK4; sonst Verlet.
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
     * @param omega höchste Eigenkreisfrequenz (bestimmt die RK4-Unterteilung)
     * @param dt Zeitschritt
     */
    public static void step(Method method, State s, Acceleration a, double omega, double dt) {
        double[] k = new double[2];
        switch (method) {
            case SEMI_IMPLICIT_EULER -> {
                a.at(s.x, s.y, s.vx, s.vy, k);
                s.vx += k[0] * dt;
                s.vy += k[1] * dt;
                s.x += s.vx * dt;
                s.y += s.vy * dt;
            }
            case VERLET -> {
                a.at(s.x, s.y, s.vx, s.vy, k);
                double ax = k[0];
                double ay = k[1];
                s.x += s.vx * dt + 0.5 * ax * dt * dt;
                s.y += s.vy * dt + 0.5 * ay * dt * dt;
                a.at(s.x, s.y, s.vx + ax * dt, s.vy + ay * dt, k);
                s.vx += 0.5 * (ax + k[0]) * dt;
                s.vy += 0.5 * (ay + k[1]) * dt;
            }
            case RK4 -> {
                int n = Math.max(1, (int) Math.ceil(Math.abs(omega * dt) / RK4_SUBSTEP));
                for (int i = 0; i < n; i++) {
                    rk4(s, a, dt / n, k);
                }
            }
        }
    }

    private static void rk4(State s, Acceleration a, double h, double[] k) {
        double[] dx = new double[4];
        double[] dy = new double[4];
        double[] dvx = new double[4];
        double[] dvy = new double[4];
        for (int i = 0; i < 4; i++) {
            double f = i == 0 ? 0 : i == 3 ? h : h / 2;
            int p = Math.max(0, i - 1);
            dx[i] = s.vx + f * dvx[p];
            dy[i] = s.vy + f * dvy[p];
            a.at(s.x + f * dx[p], s.y + f * dy[p], dx[i], dy[i], k);
            dvx[i] = k[0];
            dvy[i] = k[1];
        }
        s.x += h / 6 * (dx[0] + 2 * dx[1] + 2 * dx[2] + dx[3]);
        s.y += h / 6 * (dy[0] + 2 * dy[1] + 2 * dy[2] + dy[3]);
        s.vx += h / 6 * (dvx[0] + 2 * dvx[1] + 2 * dvx[2] + dvx[3]);
        s.vy += h / 6 * (dvy[0] + 2 * dvy[1] + 2 * dvy[2] + dvy[3]);
    }
}
