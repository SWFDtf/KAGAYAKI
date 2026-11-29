package de.swfdtf.audio;

import java.util.Arrays;

/**
 * Lookahead-True-Peak-Limiter für den Master-Bus mit 4-fach-Oversampling-Detektion ({@code #2027}).
 *
 * <p>Ablauf pro Frame: {@link TruePeakDetector} (kanalgekoppelt) liefert den interpolierten Spitzenwert
 * je Sampleintervall; daraus folgt die benötigte Verstärkung {@code req = min(1, ceiling / peak)}, die
 * über beide angrenzenden Intervalle minimiert wird. Ein vorausschauendes Minimum über {@code L}
 * Samples gefolgt von einem gleitenden Mittel über {@code L} Samples ergibt eine glatte Gain-Kurve,
 * die an jeder Spitze garantiert {@code <= req} ist (kein Überschwingen, keine Sprünge). Die Freigabe
 * erfolgt exponentiell. Das Audiosignal wird um {@link #latencyFrames()} verzögert.</p>
 *
 * <p>Nach der Konstruktion allokationsfrei.</p>
 */
public final class TruePeakLimiter {

    /** Standard-Ceiling in dBTP. */
    public static final double DEFAULT_CEILING_DBTP = -1.0;

    private static final double SAFETY_DB = 0.1;

    private final int channels;
    private final int lookahead;
    private final double ceiling;
    private final double releaseCoef;
    private final TruePeakDetector detector;
    private final float[][] delay;
    private final int delayLength;
    private int delayPos;
    private final double[] minVal;
    private final long[] minIdx;
    private int minHead;
    private int minCount;
    private final double[] boxRing;
    private int boxPos;
    private double boxSum;
    private double prevReq = 1.0;
    private double gain = 1.0;
    private double minGain = 1.0;
    private long step;
    private final float[] frameIn;

    /**
     * Erzeugt einen Limiter.
     *
     * @param sampleRate   Abtastrate in Hz
     * @param channels     Kanalzahl (gekoppelt geregelt)
     * @param ceilingDbtp  Ziel-Obergrenze in dBTP (z. B. {@code -1.0})
     * @param lookaheadMs  Lookahead in Millisekunden
     * @param releaseMs    Freigabezeit in Millisekunden
     */
    public TruePeakLimiter(int sampleRate, int channels, double ceilingDbtp, double lookaheadMs, double releaseMs) {
        if (sampleRate <= 0 || channels <= 0 || !(lookaheadMs > 0.0) || !(releaseMs > 0.0)) {
            throw new IllegalArgumentException("Invalid limiter configuration");
        }
        this.channels = channels;
        this.lookahead = Math.max(1, (int) Math.round(lookaheadMs * sampleRate / 1000.0));
        this.ceiling = Math.pow(10.0, (ceilingDbtp - SAFETY_DB) / 20.0);
        this.releaseCoef = 1.0 - Math.exp(-1.0 / (releaseMs * sampleRate / 1000.0));
        this.detector = new TruePeakDetector(channels);
        this.delayLength = TruePeakDetector.DELAY_SAMPLES + lookahead - 1;
        this.delay = new float[channels][delayLength];
        this.minVal = new double[lookahead + 1];
        this.minIdx = new long[lookahead + 1];
        this.boxRing = new double[lookahead];
        Arrays.fill(boxRing, 1.0);
        this.boxSum = lookahead;
        this.frameIn = new float[channels];
    }

    /**
     * Erzeugt einen Limiter mit {@value #DEFAULT_CEILING_DBTP} dBTP, 2 ms Lookahead und 80 ms Release.
     *
     * @param sampleRate Abtastrate in Hz
     * @param channels   Kanalzahl
     */
    public TruePeakLimiter(int sampleRate, int channels) {
        this(sampleRate, channels, DEFAULT_CEILING_DBTP, 2.0, 80.0);
    }

    /**
     * Verarbeitet planare Kanaldaten in place (Ausgabe um {@link #latencyFrames()} verzögert).
     *
     * @param data   Kanal → Samples
     * @param offset Startindex
     * @param frames Anzahl Frames
     */
    public void processPlanar(float[][] data, int offset, int frames) {
        for (int i = offset; i < offset + frames; i++) {
            for (int c = 0; c < channels; c++) {
                frameIn[c] = data[c][i];
            }
            double g = stepFrame();
            int outPos = delayPos;
            for (int c = 0; c < channels; c++) {
                data[c][i] = (float) (delay[c][outPos] * g);
                delay[c][outPos] = frameIn[c];
            }
            delayPos = outPos + 1 == delayLength ? 0 : outPos + 1;
        }
    }

    /**
     * Verarbeitet einen Mono-Puffer in place (nur für {@code channels == 1}).
     *
     * @param data   Samples
     * @param offset Startindex
     * @param frames Anzahl Frames
     */
    public void processMono(float[] data, int offset, int frames) {
        if (channels != 1) {
            throw new IllegalStateException("processMono requires a mono limiter");
        }
        for (int i = offset; i < offset + frames; i++) {
            frameIn[0] = data[i];
            double g = stepFrame();
            int outPos = delayPos;
            data[i] = (float) (delay[0][outPos] * g);
            delay[0][outPos] = frameIn[0];
            delayPos = outPos + 1 == delayLength ? 0 : outPos + 1;
        }
    }

    /**
     * Berechnet die Verstärkung für das Sample, das in diesem Schritt den Verzögerungspuffer verlässt.
     */
    private double stepFrame() {
        double peak = 0.0;
        for (int c = 0; c < channels; c++) {
            double p = detector.process(c, frameIn[c]);
            if (p > peak) {
                peak = p;
            }
        }
        double req = peak > ceiling ? ceiling / peak : 1.0;
        double req2 = Math.min(req, prevReq);
        prevReq = req;
        long idx = step++;
        int cap = minVal.length;
        while (minCount > 0) {
            int last = (minHead + minCount - 1) % cap;
            if (minVal[last] >= req2) {
                minCount--;
            } else {
                break;
            }
        }
        int ins = (minHead + minCount) % cap;
        minVal[ins] = req2;
        minIdx[ins] = idx;
        minCount++;
        while (minIdx[minHead] <= idx - lookahead) {
            minHead = (minHead + 1) % cap;
            minCount--;
        }
        double h = minVal[minHead];
        boxSum += h - boxRing[boxPos];
        boxRing[boxPos] = h;
        boxPos = boxPos + 1 == lookahead ? 0 : boxPos + 1;
        double s = Math.min(1.0, boxSum / lookahead);
        double released = gain + (1.0 - gain) * releaseCoef;
        gain = Math.min(s, released);
        if (gain < minGain) {
            minGain = gain;
        }
        return gain;
    }

    /**
     * Gesamtlatenz des Limiters in Frames.
     *
     * @return Latenz
     */
    public int latencyFrames() {
        return delayLength;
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
     * Kleinste bisher angewendete Verstärkung (lineare Gain-Reduktion).
     *
     * @return minimale Verstärkung in {@code (0, 1]}
     */
    public double minimumGain() {
        return minGain;
    }
}
