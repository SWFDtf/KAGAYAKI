package de.swfdtf.audio;

/**
 * Multiband-Dynamikprozessor mit 4-Band-Linkwitz-Riley-Crossover (24 dB/Oktave) ({@code #2037}). Das Signal wird
 * über drei Trennfrequenzen phasenstarr in vier Bänder geteilt; jedes Band besitzt einen eigenen Kompressor,
 * Downward-Expander und Noise-Gate. Die Bänder 0/1 laufen durch Allpass-Kompensation bei der oberen, die Bänder
 * 2/3 bei der unteren Trennfrequenz, sodass die Summe ohne Bandeingriff den Betragsgang des Eingangs
 * (Allpass) wiederherstellt.
 */
public final class MultibandLinkwitzRileyDynamics {

    /** Anzahl Bänder. */
    public static final int BANDS = 4;

    /**
     * Dynamikparameter eines Bands.
     *
     * @param compressorThresholdDb Kompressor-Schwelle in dBFS
     * @param compressorRatio       Kompressor-Ratio ({@code >= 1}; 1 = aus)
     * @param expanderThresholdDb   Expander-Schwelle in dBFS
     * @param expanderRatio         Expander-Ratio ({@code >= 1}; 1 = aus)
     * @param gateThresholdDb       Gate-Schwelle in dBFS ({@code -Infinity} = aus)
     * @param attackMs              Attack der Gain-Änderung in ms ({@code > 0})
     * @param releaseMs             Release der Gain-Änderung in ms ({@code > 0})
     * @param makeupDb              Ausgleichsverstärkung in dB
     */
    public record BandSettings(double compressorThresholdDb, double compressorRatio, double expanderThresholdDb,
                               double expanderRatio, double gateThresholdDb, double attackMs, double releaseMs,
                               double makeupDb) {
        /** Alle Dynamikpfade deaktiviert. */
        public static final BandSettings BYPASS = new BandSettings(0.0, 1.0, -120.0, 1.0,
                Double.NEGATIVE_INFINITY, 5.0, 100.0, 0.0);

        /** Prüft die Parameter. */
        public BandSettings {
            if (compressorRatio < 1.0 || expanderRatio < 1.0 || !(attackMs > 0.0) || !(releaseMs > 0.0)) {
                throw new IllegalArgumentException("ratios must be >= 1 and times > 0");
            }
        }

        /**
         * Reiner Kompressor.
         *
         * @param thresholdDb Schwelle in dBFS
         * @param ratio       Ratio
         * @param attackMs    Attack in ms
         * @param releaseMs   Release in ms
         * @return Einstellungen
         */
        public static BandSettings compressor(double thresholdDb, double ratio, double attackMs, double releaseMs) {
            return new BandSettings(thresholdDb, ratio, -120.0, 1.0, Double.NEGATIVE_INFINITY,
                    attackMs, releaseMs, 0.0);
        }
    }

    private static final double GATE_FLOOR_DB = -90.0;
    private static final double DETECTOR_SECONDS = 0.02;

    private final double sampleRate;
    private final Lr4 split2;
    private final Lr4 split1;
    private final Lr4 split3;
    private final Lr4[] allpass;
    private final Band[] bands = new Band[BANDS];
    private final double detectorCoeff;

    /**
     * Erzeugt den Prozessor.
     *
     * @param sampleRate Abtastrate in Hz
     * @param lowMidHz   Trennfrequenz Band 0/1
     * @param midHz      Trennfrequenz Band 1/2 (Hauptteilung)
     * @param midHighHz  Trennfrequenz Band 2/3
     */
    public MultibandLinkwitzRileyDynamics(float sampleRate, double lowMidHz, double midHz, double midHighHz) {
        if (!(lowMidHz > 0.0 && lowMidHz < midHz && midHz < midHighHz && midHighHz < 0.45 * sampleRate)) {
            throw new IllegalArgumentException("crossover frequencies must ascend and stay below 0.45 * fs");
        }
        this.sampleRate = sampleRate;
        this.detectorCoeff = 1.0 - Math.exp(-1.0 / (DETECTOR_SECONDS * sampleRate));
        split1 = new Lr4(sampleRate, lowMidHz);
        split2 = new Lr4(sampleRate, midHz);
        split3 = new Lr4(sampleRate, midHighHz);
        allpass = new Lr4[] {
            new Lr4(sampleRate, midHighHz), new Lr4(sampleRate, midHighHz),
            new Lr4(sampleRate, lowMidHz), new Lr4(sampleRate, lowMidHz)};
        for (int i = 0; i < BANDS; i++) {
            bands[i] = new Band();
            setBand(i, BandSettings.BYPASS);
        }
    }

    /**
     * Setzt die Dynamik eines Bands.
     *
     * @param band     Bandindex 0 (tief) bis 3 (hoch)
     * @param settings Einstellungen
     */
    public void setBand(int band, BandSettings settings) {
        Band b = bands[band];
        b.settings = settings;
        b.attackCoeff = 1.0 - Math.exp(-1.0 / (settings.attackMs() * 0.001 * sampleRate));
        b.releaseCoeff = 1.0 - Math.exp(-1.0 / (settings.releaseMs() * 0.001 * sampleRate));
    }

    /**
     * Liefert die aktuelle Gain-Änderung eines Bands.
     *
     * @param band Bandindex
     * @return Gain in dB (negativ = Reduktion)
     */
    public double bandGainDb(int band) {
        return bands[band].gainDb;
    }

    /**
     * Verarbeitet einen Block (Mono; Ein- und Ausgabe dürfen identisch sein).
     *
     * @param input  Eingang
     * @param output Ausgang
     * @param frames Anzahl Frames
     */
    public void process(float[] input, float[] output, int frames) {
        for (int i = 0; i < frames; i++) {
            double x = input[i];
            double low = split2.lowpass(x);
            double high = split2.highpass(x);
            double b0 = allpass[0].allpass(split1.lowpass(low));
            double b1 = allpass[1].allpass(split1.highpass(low));
            double b2 = allpass[2].allpass(split3.lowpass(high));
            double b3 = allpass[3].allpass(split3.highpass(high));
            output[i] = (float) (bands[0].apply(b0, detectorCoeff) + bands[1].apply(b1, detectorCoeff)
                    + bands[2].apply(b2, detectorCoeff) + bands[3].apply(b3, detectorCoeff));
        }
    }

    private static final class Band {
        private BandSettings settings;
        private double attackCoeff;
        private double releaseCoeff;
        private double meanSquare;
        private double gainDb;

        double apply(double x, double detectorCoeff) {
            meanSquare += detectorCoeff * (x * x - meanSquare);
            double level = 10.0 * Math.log10(meanSquare + 1e-20) + 3.0103;
            double target = settings.makeupDb();
            if (settings.compressorRatio() > 1.0 && level > settings.compressorThresholdDb()) {
                target -= (level - settings.compressorThresholdDb()) * (1.0 - 1.0 / settings.compressorRatio());
            }
            if (settings.expanderRatio() > 1.0 && level < settings.expanderThresholdDb()) {
                target -= (settings.expanderThresholdDb() - level) * (settings.expanderRatio() - 1.0);
            }
            if (level < settings.gateThresholdDb()) {
                target = GATE_FLOOR_DB;
            }
            gainDb += (target - gainDb) * (target < gainDb ? attackCoeff : releaseCoeff);
            return x * Math.pow(10.0, gainDb / 20.0);
        }
    }

    /** Linkwitz-Riley 4. Ordnung aus zwei kaskadierten Butterworth-Biquads. */
    private static final class Lr4 {
        private final double[] lpCoef;
        private final double[] hpCoef;
        private final double[] lpState = new double[4];
        private final double[] hpState = new double[4];

        Lr4(double sampleRate, double hz) {
            double w0 = 2.0 * Math.PI * hz / sampleRate;
            double cos = Math.cos(w0);
            double alpha = Math.sin(w0) / (2.0 * Math.sqrt(0.5));
            double a0 = 1.0 + alpha;
            double a1 = -2.0 * cos / a0;
            double a2 = (1.0 - alpha) / a0;
            double lb = (1.0 - cos) / 2.0 / a0;
            double hb = (1.0 + cos) / 2.0 / a0;
            lpCoef = new double[] {lb, 2.0 * lb, lb, a1, a2};
            hpCoef = new double[] {hb, -2.0 * hb, hb, a1, a2};
        }

        double lowpass(double x) {
            return biquad(lpCoef, lpState, biquad(lpCoef, lpState, x, 0), 2);
        }

        double highpass(double x) {
            return biquad(hpCoef, hpState, biquad(hpCoef, hpState, x, 0), 2);
        }

        /** Allpass = Lowpass + Highpass (jede Instanz nur für genau einen Signalpfad verwenden). */
        double allpass(double x) {
            return lowpass(x) + highpass(x);
        }

        private static double biquad(double[] c, double[] s, double x, int o) {
            double y = c[0] * x + s[o];
            s[o] = c[1] * x - c[3] * y + s[o + 1];
            s[o + 1] = c[2] * x - c[4] * y;
            return y;
        }
    }
}
