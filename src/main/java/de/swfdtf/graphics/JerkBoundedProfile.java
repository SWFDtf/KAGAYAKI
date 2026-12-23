package de.swfdtf.graphics;

/**
 * Ruckbegrenzte S-Kurven-Bewegung von Ruhe zu Ruhe entlang einer Geraden (Ziel {@code #1212}).
 *
 * <p>Das Profil besteht aus sieben Phasen mit konstantem Ruck {@code +jMax}, {@code 0} oder {@code −jMax}:
 * Anlauf (Ruck +, konstant, Ruck −), Gleitflug mit der Spitzengeschwindigkeit, Abbremsen (Ruck −, konstant,
 * Ruck +). Ist {@code vMax} auf der Strecke nicht erreichbar, entfällt der Gleitflug und die Spitzengeschwindigkeit
 * wird per Bisektion so bestimmt, dass genau die Strecke zurückgelegt wird. Beschleunigung und Ruck bleiben
 * über das ganze Profil innerhalb von {@code aMax} und {@code jMax}. Die Strecke ist eindimensional; Krümmung
 * und Zentripetalbeschleunigung werden nicht betrachtet.
 */
public final class JerkBoundedProfile {

    private static final int BISECTION_STEPS = 200;

    private final double[] jerks = new double[7];
    private final double[] durations = new double[7];
    private final double distance;

    /**
     * Berechnet das Profil für eine Strecke.
     *
     * @param distance Strecke, nicht negativ
     * @param vMax Geschwindigkeitsgrenze, größer als 0
     * @param aMax Beschleunigungsgrenze, größer als 0
     * @param jMax Ruckgrenze, größer als 0
     * @throws IllegalArgumentException bei ungültigen Grenzen
     */
    public JerkBoundedProfile(double distance, double vMax, double aMax, double jMax) {
        if (!(distance >= 0) || !(vMax > 0) || !(aMax > 0) || !(jMax > 0)) {
            throw new IllegalArgumentException("Strecke >= 0, vMax, aMax und jMax müssen größer als 0 sein");
        }
        this.distance = distance;
        if (distance == 0) {
            return;
        }
        double dHalfMax = halfDistance(vMax, aMax, jMax);
        if (distance >= 2.0 * dHalfMax) {
            double cruise = (distance - 2.0 * dHalfMax) / vMax;
            setPhases(vMax, aMax, jMax, cruise);
        } else {
            double lo = 0.0;
            double hi = vMax;
            for (int i = 0; i < BISECTION_STEPS; i++) {
                double mid = 0.5 * (lo + hi);
                if (2.0 * halfDistance(mid, aMax, jMax) < distance) {
                    lo = mid;
                } else {
                    hi = mid;
                }
            }
            setPhases(0.5 * (lo + hi), aMax, jMax, 0.0);
        }
    }

    /**
     * Belegt die sieben Phasen aus Anlauf, Gleitflug und spiegelbildlichem Abbremsen.
     *
     * @param vPeak Spitzengeschwindigkeit
     * @param aMax Beschleunigungsgrenze
     * @param jMax Ruckgrenze
     * @param cruise Dauer des Gleitflugs mit konstanter Spitzengeschwindigkeit
     */
    private void setPhases(double vPeak, double aMax, double jMax, double cruise) {
        double[] accel = accelDurations(vPeak, aMax, jMax);
        jerks[0] = jMax;
        durations[0] = accel[0];
        jerks[1] = 0;
        durations[1] = accel[1];
        jerks[2] = -jMax;
        durations[2] = accel[0];
        jerks[3] = 0;
        durations[3] = cruise;
        jerks[4] = -jMax;
        durations[4] = accel[0];
        jerks[5] = 0;
        durations[5] = accel[1];
        jerks[6] = jMax;
        durations[6] = accel[0];
    }

    /**
     * Liefert die Gesamtdauer des Profils.
     *
     * @return Dauer in Sekunden
     */
    public double duration() {
        double sum = 0;
        for (double d : durations) {
            sum += d;
        }
        return sum;
    }

    /**
     * Liefert die Strecke des Profils.
     *
     * @return Strecke
     */
    public double distance() {
        return distance;
    }

    /**
     * Wertet das Profil zur Zeit {@code t} aus.
     *
     * @param t Zeit in Sekunden, wird auf {@code [0, duration()]} geklemmt
     * @param out Ziel mit mindestens vier Elementen: Position, Geschwindigkeit, Beschleunigung, Ruck
     */
    public void sample(double t, double[] out) {
        double remaining = Math.max(0.0, Math.min(t, duration()));
        double[] state = {0.0, 0.0, 0.0};
        double jerk = 0.0;
        for (int i = 0; i < durations.length; i++) {
            double d = durations[i];
            if (d <= 0) {
                continue;
            }
            jerk = jerks[i];
            if (remaining <= d) {
                advance(state, jerk, remaining);
                remaining = 0;
                break;
            }
            advance(state, jerk, d);
            remaining -= d;
        }
        out[0] = state[0];
        out[1] = state[1];
        out[2] = state[2];
        out[3] = jerk;
    }

    /**
     * Integriert eine Phase konstanten Rucks in geschlossener Form.
     *
     * @param state Zustand {@code {x, v, a}}, wird verändert
     * @param jerk Ruck der Phase
     * @param tau Phasendauer
     */
    private static void advance(double[] state, double jerk, double tau) {
        double x = state[0];
        double v = state[1];
        double a = state[2];
        state[0] = x + v * tau + a * tau * tau / 2.0 + jerk * tau * tau * tau / 6.0;
        state[1] = v + a * tau + jerk * tau * tau / 2.0;
        state[2] = a + jerk * tau;
    }

    /**
     * Berechnet die Dauern des Anlaufs bis zur Spitzengeschwindigkeit {@code vPeak}.
     *
     * @param vPeak Spitzengeschwindigkeit
     * @param aMax Beschleunigungsgrenze
     * @param jMax Ruckgrenze
     * @return {@code {t1, t2}}: Dauer je Ruckphase und Dauer der konstanten Beschleunigung
     */
    private static double[] accelDurations(double vPeak, double aMax, double jMax) {
        if (vPeak * jMax <= aMax * aMax) {
            return new double[] {Math.sqrt(vPeak / jMax), 0.0};
        }
        double t1 = aMax / jMax;
        double t2 = vPeak / aMax - aMax / jMax;
        return new double[] {t1, t2};
    }

    /**
     * Berechnet die Strecke eines Anlaufs von Ruhe bis {@code vPeak}.
     *
     * @param vPeak Spitzengeschwindigkeit
     * @param aMax Beschleunigungsgrenze
     * @param jMax Ruckgrenze
     * @return zurückgelegte Strecke bis zum Erreichen von {@code vPeak}
     */
    private static double halfDistance(double vPeak, double aMax, double jMax) {
        double[] d = accelDurations(vPeak, aMax, jMax);
        double[] state = {0.0, 0.0, 0.0};
        advance(state, jMax, d[0]);
        advance(state, 0.0, d[1]);
        advance(state, -jMax, d[0]);
        return state[0];
    }
}
