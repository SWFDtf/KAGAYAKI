package de.swfdtf.platform;

/**
 * Eindimensionaler One-Euro-Filter (Casiez, Roussel, Vogel 2012) mit adaptiver Grenzfrequenz: bei ruhigem Signal
 * stark glättend ({@code minCutoff}), bei schneller Bewegung nimmt die Grenzfrequenz mit {@code beta} und der
 * geglätteten Geschwindigkeit zu. Die Abtastzeit wird aus den Zeitstempeln bestimmt (variable Abtastrate).
 * Nicht thread-sicher.
 */
public final class OneEuroFilter {

    private final double minCutoff;
    private final double beta;
    private final double derivativeCutoff;

    private boolean initialized;
    private long lastTimestampNanos;
    private double value;
    private double derivative;

    /**
     * Erstellt einen Filter.
     *
     * @param minCutoff Grenzfrequenz in Hz bei Stillstand ({@code > 0})
     * @param beta Geschwindigkeitskoeffizient ({@code >= 0}, Einheit s/Signaleinheit)
     * @param derivativeCutoff Grenzfrequenz der Geschwindigkeitsglättung in Hz ({@code > 0})
     */
    public OneEuroFilter(double minCutoff, double beta, double derivativeCutoff) {
        if (minCutoff <= 0 || derivativeCutoff <= 0 || beta < 0) {
            throw new IllegalArgumentException("minCutoff/derivativeCutoff müssen > 0, beta >= 0 sein");
        }
        this.minCutoff = minCutoff;
        this.beta = beta;
        this.derivativeCutoff = derivativeCutoff;
    }

    /**
     * Glättet einen Messwert.
     *
     * @param raw Rohwert
     * @param timestampNanos Zeitstempel in Nanosekunden (monoton steigend)
     * @return geglätteter Wert
     */
    public double filter(double raw, long timestampNanos) {
        if (!initialized) {
            reset(raw, timestampNanos);
            return raw;
        }
        double dt = (timestampNanos - lastTimestampNanos) / 1.0e9;
        lastTimestampNanos = timestampNanos;
        if (dt <= 0) {
            return value;
        }
        double rawDerivative = (raw - value) / dt;
        derivative += alpha(derivativeCutoff, dt) * (rawDerivative - derivative);
        double cutoff = minCutoff + beta * Math.abs(derivative);
        value += alpha(cutoff, dt) * (raw - value);
        return value;
    }

    /**
     * Setzt den Filterzustand hart auf einen Wert (z. B. nach einer Sakkade).
     *
     * @param newValue neuer Zustand
     * @param timestampNanos Zeitstempel in Nanosekunden
     */
    public void reset(double newValue, long timestampNanos) {
        initialized = true;
        value = newValue;
        derivative = 0;
        lastTimestampNanos = timestampNanos;
    }

    /**
     * Liefert den aktuellen Ausgabewert.
     *
     * @return letzter gefilterter Wert
     */
    public double value() {
        return value;
    }

    /**
     * Gibt an, ob bereits ein Wert verarbeitet wurde.
     *
     * @return {@code true} nach dem ersten {@link #filter}/{@link #reset}
     */
    public boolean isInitialized() {
        return initialized;
    }

    private static double alpha(double cutoff, double dt) {
        double tau = 1.0 / (2 * Math.PI * cutoff);
        return 1.0 / (1.0 + tau / dt);
    }
}
