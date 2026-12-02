package de.swfdtf.audio;

/**
 * Akustische Echounterdrückung mit adaptivem NLMS-Filter ({@code #2048}).
 *
 * <p>Der Filter schätzt den Pfad Lautsprecher → Mikrofon aus dem Spielaudio-Referenzsignal und subtrahiert das
 * geschätzte Echo vom Mikrofonsignal. Aktualisierung: {@code w += mu * e * x / (eps + ||x||²)}. Es gibt keine
 * Doppelsprech-Erkennung; bei gleichzeitigem Nahsprecher sollte {@code mu} klein gewählt oder extern eingefroren
 * werden ({@link #setAdaptationEnabled(boolean)}). Allokationsfrei nach der Konstruktion, nicht thread-sicher.</p>
 */
public final class NlmsEchoCanceller {

    private final int taps;
    private final double mu;
    private final double eps;
    private final double[] weights;
    private final double[] ref;
    private int head;
    private double energy;
    private long samples;
    private boolean adapt = true;

    /**
     * Erzeugt den Filter.
     *
     * @param taps Filterlänge in Samples (deckt Latenz plus Raumimpulsantwort ab)
     * @param mu   Schrittweite in {@code (0, 2)}, typisch 0,3 bis 0,8
     * @param eps  Regularisierung (Energie-Untergrenze), typisch {@code 1e-3}
     */
    public NlmsEchoCanceller(int taps, double mu, double eps) {
        if (taps < 1) {
            throw new IllegalArgumentException("taps must be >= 1");
        }
        if (mu <= 0.0 || mu >= 2.0) {
            throw new IllegalArgumentException("mu must be in (0, 2)");
        }
        this.taps = taps;
        this.mu = mu;
        this.eps = eps;
        this.weights = new double[taps];
        this.ref = new double[2 * taps];
    }

    /**
     * Friert die Adaption ein bzw. gibt sie frei (z. B. bei Doppelsprechen).
     *
     * @param enabled {@code false} friert die Koeffizienten ein
     */
    public void setAdaptationEnabled(boolean enabled) {
        this.adapt = enabled;
    }

    /**
     * Verarbeitet ein Sample.
     *
     * @param mic       Mikrofonsample (Echo plus Nahsprecher)
     * @param reference zeitgleiches Referenzsample (Lautsprecherausgabe)
     * @return echoreduziertes Sample (Fehlersignal)
     */
    public float process(float mic, float reference) {
        head = head == 0 ? taps - 1 : head - 1;
        double old = ref[head];
        ref[head] = reference;
        ref[head + taps] = reference;
        energy += (double) reference * reference - old * old;
        if (++samples % (64L * taps) == 0) {
            recomputeEnergy();
        }
        double y = 0;
        for (int k = 0; k < taps; k++) {
            y += weights[k] * ref[head + k];
        }
        double e = mic - y;
        if (adapt) {
            double g = mu * e / (eps + Math.max(0.0, energy));
            for (int k = 0; k < taps; k++) {
                weights[k] += g * ref[head + k];
            }
        }
        return (float) e;
    }

    private void recomputeEnergy() {
        double s = 0;
        for (int k = 0; k < taps; k++) {
            s += ref[head + k] * ref[head + k];
        }
        energy = s;
    }

    /**
     * Verarbeitet einen Block.
     *
     * @param mic       Mikrofonsamples
     * @param reference Referenzsamples
     * @param out       Ausgabe (darf {@code mic} sein)
     * @param n         Zahl der Samples
     */
    public void process(float[] mic, float[] reference, float[] out, int n) {
        for (int i = 0; i < n; i++) {
            out[i] = process(mic[i], reference[i]);
        }
    }

    /**
     * Echo-Return-Loss-Enhancement über einen Abschnitt in dB.
     *
     * @param mic  Mikrofonsignal vor der Unterdrückung
     * @param out  Signal nach der Unterdrückung
     * @param from erstes Sample (inklusive)
     * @param to   letztes Sample (exklusive)
     * @return {@code 10 * log10(E[mic²] / E[out²])}
     */
    public static double erleDb(float[] mic, float[] out, int from, int to) {
        double a = 0;
        double b = 0;
        for (int i = from; i < to; i++) {
            a += (double) mic[i] * mic[i];
            b += (double) out[i] * out[i];
        }
        return 10.0 * Math.log10((a + 1e-30) / (b + 1e-30));
    }
}
