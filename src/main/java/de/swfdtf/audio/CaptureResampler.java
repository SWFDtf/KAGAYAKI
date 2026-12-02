package de.swfdtf.audio;

/**
 * Streaming-Resampler (Blackman-Harris-gefenstertes Sinc, 16 Nulldurchgänge je Seite) für die Mikrofonaufnahme
 * ({@code #2048}). Wandelt beliebige Geräteraten verlustarm auf die Pipeline-Rate; bei Abwärtswandlung wird die
 * Grenzfrequenz auf die neue Nyquist-Frequenz abgesenkt (Anti-Aliasing). Die Interpolation ist
 * nicht kausal verschoben: Ausgangssample {@code m} liegt exakt bei der Eingangszeit {@code m * in / out}; es
 * entsteht nur ein Vorlauf von {@link #lookaheadInputSamples()} Eingangssamples. Nicht thread-sicher.
 */
public final class CaptureResampler {

    private static final int ZERO_CROSSINGS = 16;

    private final int inRate;
    private final int outRate;
    private final double cutoff;
    private final int half;
    private float[] hist = new float[0];
    private long histBase;
    private long seen;
    private long nextOut;

    /**
     * Erzeugt einen Resampler.
     *
     * @param inRate  Eingangsrate in Hz
     * @param outRate Ausgangsrate in Hz
     */
    public CaptureResampler(int inRate, int outRate) {
        if (inRate <= 0 || outRate <= 0) {
            throw new IllegalArgumentException("rates must be > 0");
        }
        this.inRate = inRate;
        this.outRate = outRate;
        this.cutoff = Math.min(1.0, (double) outRate / inRate);
        this.half = (int) Math.ceil(ZERO_CROSSINGS / cutoff);
        this.histBase = -half;
        this.hist = new float[half];
    }

    /**
     * Vorlauf (Lookahead), bevor ein Ausgangssample berechnet werden kann.
     *
     * @return Vorlauf in Eingangssamples
     */
    public int lookaheadInputSamples() {
        return half;
    }

    /**
     * Obergrenze der Ausgabelänge für einen Eingangsblock.
     *
     * @param inLen Eingangssamples
     * @return maximale Zahl Ausgangssamples
     */
    public int maxOutput(int inLen) {
        return (int) ((long) inLen * outRate / inRate) + 2;
    }

    /**
     * Verarbeitet einen Block.
     *
     * @param in    Eingang (mono, normiert)
     * @param inLen Zahl der Eingangssamples
     * @param out   Ausgabe, Kapazität mindestens {@link #maxOutput(int)}
     * @return Zahl geschriebener Ausgangssamples
     */
    public int process(float[] in, int inLen, float[] out) {
        float[] merged = new float[hist.length + inLen];
        System.arraycopy(hist, 0, merged, 0, hist.length);
        System.arraycopy(in, 0, merged, hist.length, inLen);
        hist = merged;
        seen += inLen;
        int count = 0;
        while (true) {
            long pos = nextOut * inRate;
            long i0 = pos / outRate;
            if (i0 + half >= seen) {
                break;
            }
            double frac = (pos % outRate) / (double) outRate;
            out[count++] = convolve(i0, frac);
            nextOut++;
        }
        long keepFrom = nextOut * inRate / outRate - half + 1;
        int drop = (int) Math.max(0, Math.min(hist.length, keepFrom - histBase));
        if (drop > 0) {
            float[] trimmed = new float[hist.length - drop];
            System.arraycopy(hist, drop, trimmed, 0, trimmed.length);
            hist = trimmed;
            histBase += drop;
        }
        return count;
    }

    private float convolve(long i0, double frac) {
        double acc = 0;
        for (int k = -half + 1; k <= half; k++) {
            long idx = i0 + k;
            int h = (int) (idx - histBase);
            if (h < 0 || h >= hist.length) {
                continue;
            }
            double x = k - frac;
            double u = x / half;
            if (Math.abs(u) >= 1.0) {
                continue;
            }
            double arg = Math.PI * cutoff * x;
            double sinc = Math.abs(arg) < 1e-12 ? 1.0 : Math.sin(arg) / arg;
            double w = 0.35875 + 0.48829 * Math.cos(Math.PI * u) + 0.14128 * Math.cos(2 * Math.PI * u)
                    + 0.01168 * Math.cos(3 * Math.PI * u);
            acc += hist[h] * cutoff * sinc * w;
        }
        return (float) acc;
    }
}
