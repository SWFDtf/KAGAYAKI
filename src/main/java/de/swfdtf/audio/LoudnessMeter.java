package de.swfdtf.audio;

import java.util.Arrays;

/**
 * Echtzeit-Lautheitsmesser nach ITU-R BS.1770-4 / EBU R 128 ({@code #2027}).
 *
 * <p>K-Weighting als zweistufige Biquad-Kaskade (High-Shelf + RLB-Hochpass, Koeffizienten aus den
 * analogen Prototypen für beliebige Abtastraten – bei 48 kHz identisch mit den Tabellenwerten der
 * Empfehlung), kanalgewichtete Energiesumme ({@code G = 1.0} für L/R/C, {@code 1.41} für Surround,
 * {@code 0} für LFE), 100-ms-Teilblöcke, Momentary-Lautheit (400 ms), Short-Term-Lautheit (3 s) und
 * gegatete integrierte Lautheit (400-ms-Blöcke mit 75 % Überlappung, absolutes Gate −70 LUFS,
 * relatives Gate −10 LU). Zusätzlich misst ein {@link TruePeakDetector} den True-Peak in dBTP.</p>
 */
public final class LoudnessMeter {

    private static final double LUFS_OFFSET = -0.691;
    private static final double ABSOLUTE_GATE_LUFS = -70.0;
    private static final double RELATIVE_GATE_LU = -10.0;
    private static final int SHORT_TERM_SUBBLOCKS = 30;
    private static final int MOMENTARY_SUBBLOCKS = 4;

    private final int channels;
    private final double[] weights;
    private final double[][] coeffs;
    private final double[][] state;
    private final int subBlockFrames;
    private final double[] subBlockRing = new double[SHORT_TERM_SUBBLOCKS];
    private int subBlockCount;
    private int subFill;
    private double subAccum;
    private double[] gatingBlocks = new double[256];
    private int gatingCount;
    private double maxMomentary = Double.NEGATIVE_INFINITY;
    private double maxShortTerm = Double.NEGATIVE_INFINITY;
    private final TruePeakDetector truePeak;

    /**
     * Erzeugt einen Messer mit Standard-Kanalgewichten (1–3 Kanäle: 1.0; 5 Kanäle L/R/C/Ls/Rs;
     * 6 Kanäle L/R/C/LFE/Ls/Rs).
     *
     * @param sampleRate Abtastrate in Hz
     * @param channels   Kanalzahl
     */
    public LoudnessMeter(int sampleRate, int channels) {
        this(sampleRate, defaultWeights(channels));
    }

    /**
     * Erzeugt einen Messer mit expliziten Kanalgewichten.
     *
     * @param sampleRate     Abtastrate in Hz
     * @param channelWeights Gewicht {@code G_i} pro Kanal
     */
    public LoudnessMeter(int sampleRate, double[] channelWeights) {
        if (sampleRate < 8000 || channelWeights.length == 0) {
            throw new IllegalArgumentException("sampleRate >= 8000 and at least one channel required");
        }
        this.channels = channelWeights.length;
        this.weights = channelWeights.clone();
        this.coeffs = kWeightingCoefficients(sampleRate);
        this.state = new double[channels][4];
        this.subBlockFrames = sampleRate / 10;
        this.truePeak = new TruePeakDetector(channels);
    }

    private static double[] defaultWeights(int channels) {
        return switch (channels) {
            case 5 -> new double[] {1.0, 1.0, 1.0, 1.41, 1.41};
            case 6 -> new double[] {1.0, 1.0, 1.0, 0.0, 1.41, 1.41};
            default -> {
                if (channels <= 0) {
                    throw new IllegalArgumentException("channels must be > 0");
                }
                double[] w = new double[channels];
                Arrays.fill(w, 1.0);
                yield w;
            }
        };
    }

    /**
     * Berechnet die K-Weighting-Koeffizienten für eine Abtastrate.
     *
     * @param sampleRate Abtastrate in Hz
     * @return zwei Stufen je {@code {b0, b1, b2, a1, a2}} (Shelf, Hochpass)
     */
    public static double[][] kWeightingCoefficients(int sampleRate) {
        double fs = sampleRate;
        double f0 = 1681.974450955533;
        double gainDb = 3.999843853973347;
        double q = 0.7071752369554196;
        double k = Math.tan(Math.PI * f0 / fs);
        double vh = Math.pow(10.0, gainDb / 20.0);
        double vb = Math.pow(vh, 0.4996667741545416);
        double a0 = 1.0 + k / q + k * k;
        double[] shelf = {
            (vh + vb * k / q + k * k) / a0,
            2.0 * (k * k - vh) / a0,
            (vh - vb * k / q + k * k) / a0,
            2.0 * (k * k - 1.0) / a0,
            (1.0 - k / q + k * k) / a0
        };
        double f1 = 38.13547087602444;
        double q1 = 0.5003270373238773;
        double k1 = Math.tan(Math.PI * f1 / fs);
        double d = 1.0 + k1 / q1 + k1 * k1;
        double[] highpass = {
            1.0, -2.0, 1.0,
            2.0 * (k1 * k1 - 1.0) / d,
            (1.0 - k1 / q1 + k1 * k1) / d
        };
        return new double[][] {shelf, highpass};
    }

    /**
     * Verarbeitet planare Kanaldaten.
     *
     * @param data   Kanal → Samples
     * @param offset Startindex
     * @param frames Anzahl Frames
     */
    public void processPlanar(float[][] data, int offset, int frames) {
        if (data.length != channels) {
            throw new IllegalArgumentException("Expected " + channels + " channels, got " + data.length);
        }
        double[] s1 = coeffs[0];
        double[] s2 = coeffs[1];
        for (int i = offset; i < offset + frames; i++) {
            double energy = 0.0;
            for (int c = 0; c < channels; c++) {
                float raw = data[c][i];
                truePeak.process(c, raw);
                double x = Float.isFinite(raw) ? raw : 0.0;
                double[] st = state[c];
                double y1 = s1[0] * x + st[0];
                st[0] = s1[1] * x - s1[3] * y1 + st[1];
                st[1] = s1[2] * x - s1[4] * y1;
                double y2 = s2[0] * y1 + st[2];
                st[2] = s2[1] * y1 - s2[3] * y2 + st[3];
                st[3] = s2[2] * y1 - s2[4] * y2;
                energy += weights[c] * y2 * y2;
            }
            subAccum += energy;
            if (++subFill == subBlockFrames) {
                completeSubBlock();
            }
        }
    }

    /**
     * Verarbeitet interleavte Kanaldaten.
     *
     * @param interleaved interleavte Samples
     * @param frames      Anzahl Frames
     */
    public void processInterleaved(float[] interleaved, int frames) {
        float[][] planar = new float[channels][frames];
        for (int i = 0; i < frames; i++) {
            for (int c = 0; c < channels; c++) {
                planar[c][i] = interleaved[i * channels + c];
            }
        }
        processPlanar(planar, 0, frames);
    }

    private void completeSubBlock() {
        subBlockRing[subBlockCount % SHORT_TERM_SUBBLOCKS] = subAccum / subBlockFrames;
        subBlockCount++;
        subAccum = 0.0;
        subFill = 0;
        if (subBlockCount >= MOMENTARY_SUBBLOCKS) {
            double m = meanOfLast(MOMENTARY_SUBBLOCKS);
            if (gatingCount == gatingBlocks.length) {
                gatingBlocks = Arrays.copyOf(gatingBlocks, gatingCount * 2);
            }
            gatingBlocks[gatingCount++] = m;
            maxMomentary = Math.max(maxMomentary, toLufs(m));
        }
        if (subBlockCount >= SHORT_TERM_SUBBLOCKS) {
            maxShortTerm = Math.max(maxShortTerm, toLufs(meanOfLast(SHORT_TERM_SUBBLOCKS)));
        }
    }

    private double meanOfLast(int count) {
        double sum = 0.0;
        for (int k = 1; k <= count; k++) {
            sum += subBlockRing[(subBlockCount - k) % SHORT_TERM_SUBBLOCKS];
        }
        return sum / count;
    }

    private static double toLufs(double meanEnergy) {
        return meanEnergy <= 0.0 ? Double.NEGATIVE_INFINITY : LUFS_OFFSET + 10.0 * Math.log10(meanEnergy);
    }

    /**
     * Momentary-Lautheit der letzten 400 ms.
     *
     * @return LUFS ({@code -Infinity}, solange weniger als 400 ms gemessen wurden)
     */
    public double momentaryLufs() {
        return subBlockCount < MOMENTARY_SUBBLOCKS ? Double.NEGATIVE_INFINITY
                : toLufs(meanOfLast(MOMENTARY_SUBBLOCKS));
    }

    /**
     * Short-Term-Lautheit der letzten 3 s.
     *
     * @return LUFS ({@code -Infinity}, solange weniger als 3 s gemessen wurden)
     */
    public double shortTermLufs() {
        return subBlockCount < SHORT_TERM_SUBBLOCKS ? Double.NEGATIVE_INFINITY
                : toLufs(meanOfLast(SHORT_TERM_SUBBLOCKS));
    }

    /**
     * Maximale bisherige Momentary-Lautheit.
     *
     * @return LUFS
     */
    public double maxMomentaryLufs() {
        return maxMomentary;
    }

    /**
     * Maximale bisherige Short-Term-Lautheit.
     *
     * @return LUFS
     */
    public double maxShortTermLufs() {
        return maxShortTerm;
    }

    /**
     * Gegatete integrierte Lautheit (BS.1770-4: absolutes Gate −70 LUFS, relatives Gate −10 LU).
     *
     * @return LUFS ({@code -Infinity}, wenn kein Block das absolute Gate passiert)
     */
    public double integratedLufs() {
        double sum = 0.0;
        int n = 0;
        for (int i = 0; i < gatingCount; i++) {
            if (toLufs(gatingBlocks[i]) > ABSOLUTE_GATE_LUFS) {
                sum += gatingBlocks[i];
                n++;
            }
        }
        if (n == 0) {
            return Double.NEGATIVE_INFINITY;
        }
        double relativeGate = toLufs(sum / n) + RELATIVE_GATE_LU;
        double gatedSum = 0.0;
        int gated = 0;
        for (int i = 0; i < gatingCount; i++) {
            double l = toLufs(gatingBlocks[i]);
            if (l > ABSOLUTE_GATE_LUFS && l > relativeGate) {
                gatedSum += gatingBlocks[i];
                gated++;
            }
        }
        return gated == 0 ? Double.NEGATIVE_INFINITY : toLufs(gatedSum / gated);
    }

    /**
     * Maximaler True-Peak aller Kanäle in dBTP (die letzten {@link TruePeakDetector#DELAY_SAMPLES}
     * Samples werden erst nach weiteren Eingaben berücksichtigt).
     *
     * @return dBTP
     */
    public double truePeakDbtp() {
        return truePeak.maxTruePeakDbtp();
    }

    /**
     * Kanalzahl.
     *
     * @return Kanäle
     */
    public int channels() {
        return channels;
    }
}
