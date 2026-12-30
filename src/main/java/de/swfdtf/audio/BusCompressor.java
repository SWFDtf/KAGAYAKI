package de.swfdtf.audio;

/**
 * Bus-Kompressor mit automatischem Aufholpegel und Lookahead-Limiter ({@code #2100}). Der Aufholpegel
 * folgt dem gemessenen Verhältnis der mittleren Leistung vor und nach der Kompression, der
 * {@link TruePeakLimiter} verhindert Übersteuern. DC wird vorab entfernt. Verzögert um
 * {@link #latencyFrames()} Frames.
 */
public final class BusCompressor {

    private final DcBlocker[] dc;
    private final float[][] dcIn = new float[1][1];
    private final float[][] dcOut = new float[1][1];
    private final TruePeakLimiter limiter;
    private final double thresholdDb;
    private final double ratio;
    private final double attack;
    private final double release;
    private final double average;
    private double envelope;
    private double powerIn;
    private double powerOut;
    private double reductionDb;

    /**
     * Erzeugt den Kompressor.
     *
     * @param sampleRate  Abtastrate in Hz
     * @param channels    Anzahl verkoppelter Kanäle
     * @param thresholdDb Schwelle in dBFS
     * @param ratio       Verhältnis (mindestens 1)
     */
    public BusCompressor(int sampleRate, int channels, double thresholdDb, double ratio) {
        if (!(ratio >= 1)) {
            throw new IllegalArgumentException("ratio must be >= 1");
        }
        dc = new DcBlocker[channels];
        for (int c = 0; c < channels; c++) {
            dc[c] = new DcBlocker(sampleRate);
        }
        this.limiter = new TruePeakLimiter(sampleRate, channels);
        this.thresholdDb = thresholdDb;
        this.ratio = ratio;
        this.attack = EnvelopeFollower.coefficient(sampleRate, 0.005);
        this.release = EnvelopeFollower.coefficient(sampleRate, 0.15);
        this.average = EnvelopeFollower.coefficient(sampleRate, 1.0);
    }

    /**
     * Verarbeitet planare Kanaldaten an Ort und Stelle.
     *
     * @param data   Kanal, dann Sample
     * @param frames Anzahl Frames
     */
    public void process(float[][] data, int frames) {
        for (int i = 0; i < frames; i++) {
            double peak = 0;
            for (int c = 0; c < dc.length; c++) {
                dcIn[0][0] = data[c][i];
                dc[c].process(dcIn[0], dcOut[0], 1);
                data[c][i] = dcOut[0][0];
                peak = Math.max(peak, Math.abs(data[c][i]));
            }
            envelope += (peak - envelope) * (peak > envelope ? attack : release);
            double over = 20 * Math.log10(envelope + 1e-9) - thresholdDb;
            reductionDb = over > 0 ? over * (1 - 1 / ratio) : 0;
            double gain = Math.pow(10, -reductionDb / 20);
            double energy = 0;
            for (int c = 0; c < dc.length; c++) {
                energy += (double) data[c][i] * data[c][i];
            }
            powerIn += (energy - powerIn) * average;
            powerOut += (energy * gain * gain - powerOut) * average;
            double makeup = powerOut > 1e-12 ? Math.sqrt(powerIn / powerOut) : 1.0;
            for (int c = 0; c < dc.length; c++) {
                data[c][i] *= (float) (gain * makeup);
            }
        }
        limiter.processPlanar(data, 0, frames);
    }

    /**
     * Aktuelle Pegelabsenkung.
     *
     * @return Gain-Reduktion in dB (positiv)
     */
    public double gainReductionDb() {
        return reductionDb;
    }

    /**
     * Verzögerung durch den Limiter.
     *
     * @return Frames
     */
    public int latencyFrames() {
        return limiter.latencyFrames();
    }
}
