package de.swfdtf.math;

/**
 * Glättungsfilter für verrauschte Eingabesignale: 1D-Kalman mit konstanter Geschwindigkeit und
 * One-Euro-Filter mit geschwindigkeitsabhängiger Grenzfrequenz ({@code #1157}).
 *
 * <p>Der Kalman-Filter hält Position und Geschwindigkeit; der One-Euro-Filter erhöht die Grenzfrequenz bei schnellen
 * Bewegungen (Parameter {@code beta}), sodass Latenz bei raschen Gesten klein bleibt, und glättet bei Ruhe stark.</p>
 */
public final class SignalFilters {

    private SignalFilters() {
    }

    /** Einfacher 1D-Kalman-Filter mit konstanter Geschwindigkeit. */
    public static final class Kalman1D {

        private final double processNoise;
        private final double measurementNoise;
        private double pos;
        private double vel;
        private double p00 = 1.0;
        private double p01;
        private double p10;
        private double p11 = 1.0;
        private boolean initialized;

        /**
         * Erzeugt den Filter.
         *
         * @param processNoise     Prozessrauschen (positiv)
         * @param measurementNoise Messrauschen (positiv)
         * @throws IllegalArgumentException bei nicht positiven Rauschwerten
         */
        public Kalman1D(double processNoise, double measurementNoise) {
            if (!(processNoise > 0.0) || !(measurementNoise > 0.0)) {
                throw new IllegalArgumentException("noise values must be positive");
            }
            this.processNoise = processNoise;
            this.measurementNoise = measurementNoise;
        }

        /**
         * Verarbeitet eine Messung.
         *
         * @param z  Messwert
         * @param dt Zeitschritt (positiv)
         * @return geschätzte Position
         */
        public double update(double z, double dt) {
            if (!initialized) {
                pos = z;
                initialized = true;
                return pos;
            }
            double predPos = pos + vel * dt;
            double q = processNoise;
            double n00 = p00 + dt * (p10 + p01) + dt * dt * p11 + q * dt * dt * dt / 3.0;
            double n01 = p01 + dt * p11 + q * dt * dt / 2.0;
            double n10 = p10 + dt * p11 + q * dt * dt / 2.0;
            double n11 = p11 + q * dt;
            double s = n00 + measurementNoise;
            double k0 = n00 / s;
            double k1 = n10 / s;
            double innovation = z - predPos;
            pos = predPos + k0 * innovation;
            vel = vel + k1 * innovation;
            p00 = (1.0 - k0) * n00;
            p01 = (1.0 - k0) * n01;
            p10 = n10 - k1 * n00;
            p11 = n11 - k1 * n01;
            return pos;
        }
    }

    /** One-Euro-Filter (Casiez u. a., 2012) mit geschwindigkeitsabhängiger Grenzfrequenz. */
    public static final class OneEuro {

        private final double minCutoff;
        private final double beta;
        private final double dCutoff;
        private double prevRaw;
        private double prevFiltered;
        private double prevDeriv;
        private boolean initialized;

        /**
         * Erzeugt den Filter.
         *
         * @param minCutoff Grenzfrequenz im Ruhezustand in Hz (positiv)
         * @param beta      Geschwindigkeitsgewicht (nicht negativ)
         * @param dCutoff   Grenzfrequenz der Ableitungsglättung in Hz (positiv)
         * @throws IllegalArgumentException bei ungültigen Parametern
         */
        public OneEuro(double minCutoff, double beta, double dCutoff) {
            if (!(minCutoff > 0.0) || beta < 0.0 || !(dCutoff > 0.0)) {
                throw new IllegalArgumentException("invalid one-euro parameters");
            }
            this.minCutoff = minCutoff;
            this.beta = beta;
            this.dCutoff = dCutoff;
        }

        /**
         * Verarbeitet eine Messung.
         *
         * @param x  Messwert
         * @param dt Zeitschritt in Sekunden (positiv)
         * @return geglättete Ausgabe
         */
        public double filter(double x, double dt) {
            if (!initialized) {
                initialized = true;
                prevRaw = x;
                prevFiltered = x;
                prevDeriv = 0.0;
                return x;
            }
            double deriv = (x - prevRaw) / dt;
            double aD = alpha(dCutoff, dt);
            double dHat = aD * deriv + (1.0 - aD) * prevDeriv;
            double cutoff = minCutoff + beta * Math.abs(dHat);
            double a = alpha(cutoff, dt);
            double y = a * x + (1.0 - a) * prevFiltered;
            prevRaw = x;
            prevFiltered = y;
            prevDeriv = dHat;
            return y;
        }

        private static double alpha(double cutoff, double dt) {
            double tau = 1.0 / (2.0 * Math.PI * cutoff);
            return 1.0 / (1.0 + tau / dt);
        }
    }
}
