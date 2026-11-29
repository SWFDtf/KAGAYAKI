package de.swfdtf.audio;

import java.util.Arrays;

/**
 * Streaming-True-Peak-Detektor nach ITU-R BS.1770-4 Annex 2 mit 4-fach-Oversampling über ein
 * polyphases 97-Tap-Interpolationsfilter (Blackman-gefenstertes Sinc) ({@code #2027}).
 *
 * <p>{@link #process(int, float)} liefert den Betragsmaximalwert der vier interpolierten Werte im
 * Intervall {@code [m, m + 1)} für das um {@link #DELAY_SAMPLES} Samples verzögerte Eingangssample
 * {@code m}. Die Phase 0 reproduziert das Originalsample exakt. Allokationsfrei nach der Konstruktion.</p>
 */
public final class TruePeakDetector {

    /** Oversampling-Faktor. */
    public static final int OVERSAMPLING = 4;
    /** Gruppenlaufzeit in Eingangssamples. */
    public static final int DELAY_SAMPLES = 12;

    private static final int TAPS = 8 * DELAY_SAMPLES + 1;
    private static final int HISTORY = DELAY_SAMPLES * 2 + 1;
    private static final double[][] PHASES = buildPhases();

    private final int channels;
    private final double[][] history;
    private final int[] channelPos;
    private double maxPeak;

    /**
     * Erzeugt einen Detektor.
     *
     * @param channels Kanalzahl
     */
    public TruePeakDetector(int channels) {
        if (channels <= 0) {
            throw new IllegalArgumentException("channels must be > 0");
        }
        this.channels = channels;
        this.history = new double[channels][HISTORY];
        this.channelPos = new int[channels];
    }

    private static double[][] buildPhases() {
        int center = OVERSAMPLING * DELAY_SAMPLES;
        double[] h = new double[TAPS];
        for (int i = 0; i < TAPS; i++) {
            double x = (i - center) / (double) OVERSAMPLING;
            double sinc = x == 0.0 ? 1.0 : Math.sin(Math.PI * x) / (Math.PI * x);
            double w = 0.42 - 0.5 * Math.cos(2.0 * Math.PI * i / (TAPS - 1))
                    + 0.08 * Math.cos(4.0 * Math.PI * i / (TAPS - 1));
            h[i] = sinc * w;
        }
        double[][] phases = new double[OVERSAMPLING][];
        for (int p = 0; p < OVERSAMPLING; p++) {
            int count = (TAPS - p + OVERSAMPLING - 1) / OVERSAMPLING;
            phases[p] = new double[count];
            double sum = 0.0;
            for (int k = 0; k < count; k++) {
                phases[p][k] = h[p + OVERSAMPLING * k];
                sum += phases[p][k];
            }
            for (int k = 0; k < count; k++) {
                phases[p][k] /= sum;
            }
        }
        return phases;
    }

    /**
     * Schiebt ein Sample eines Kanals in den Detektor.
     *
     * @param channel Kanalindex
     * @param sample  Eingangssample
     * @return True-Peak-Betrag im Intervall des um {@link #DELAY_SAMPLES} verzögerten Samples
     */
    public float process(int channel, float sample) {
        double[] hist = history[channel];
        int p = channelPos[channel];
        hist[p] = Float.isFinite(sample) ? sample : 0.0;
        double peak = 0.0;
        for (int phase = 0; phase < OVERSAMPLING; phase++) {
            double[] c = PHASES[phase];
            double acc = 0.0;
            int idx = p;
            for (int k = 0; k < c.length; k++) {
                acc += c[k] * hist[idx];
                idx = idx == 0 ? HISTORY - 1 : idx - 1;
            }
            double a = Math.abs(acc);
            if (a > peak) {
                peak = a;
            }
        }
        channelPos[channel] = p + 1 == HISTORY ? 0 : p + 1;
        if (peak > maxPeak) {
            maxPeak = peak;
        }
        return (float) peak;
    }

    /**
     * Schiebt {@link #DELAY_SAMPLES} Nullen in alle Kanäle, um das Signalende vollständig zu erfassen.
     */
    public void flush() {
        for (int i = 0; i < DELAY_SAMPLES; i++) {
            for (int c = 0; c < channels; c++) {
                process(c, 0f);
            }
        }
    }

    /**
     * Bisheriger maximaler True-Peak (linear).
     *
     * @return linearer Spitzenwert
     */
    public double maxTruePeak() {
        return maxPeak;
    }

    /**
     * Bisheriger maximaler True-Peak in dBTP.
     *
     * @return dBTP ({@code -Infinity} bei Stille)
     */
    public double maxTruePeakDbtp() {
        return 20.0 * Math.log10(maxPeak);
    }

    /** Setzt Historie und Maximum zurück. */
    public void reset() {
        for (double[] h : history) {
            Arrays.fill(h, 0.0);
        }
        Arrays.fill(channelPos, 0);
        maxPeak = 0.0;
    }

    /**
     * Kanalzahl.
     *
     * @return Kanäle
     */
    public int channels() {
        return channels;
    }

    /**
     * Misst den True-Peak planarer Kanaldaten in dBTP.
     *
     * @param channelData Kanal → Samples (gleiche Länge)
     * @return maximaler True-Peak in dBTP
     */
    public static double measureDbtp(float[][] channelData) {
        TruePeakDetector d = new TruePeakDetector(channelData.length);
        int len = channelData[0].length;
        for (int i = 0; i < len; i++) {
            for (int c = 0; c < channelData.length; c++) {
                d.process(c, channelData[c][i]);
            }
        }
        d.flush();
        return d.maxTruePeakDbtp();
    }
}
