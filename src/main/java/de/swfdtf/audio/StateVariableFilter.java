package de.swfdtf.audio;

/**
 * Topology-Preserving-Transform-State-Variable-Filter (Zavalishin/Simper) als kaskadierbarer {@link DspNode}
 * ({@code #2036}). Unterstützt Lowpass, Highpass, Bandpass, Notch, Bell und Low-/High-Shelf mit 12, 24 oder
 * 48 dB/Oktave. Cutoff und Gain werden pro Sample (Cutoff logarithmisch) geglättet, damit Modulation keine
 * Zipper-Geräusche erzeugt; die TPT-Struktur bleibt auch bei sprunghaften Cutoff-Änderungen stabil.
 *
 * <p>Nicht thread-sicher; Parameteränderungen gehören in den Audio-Thread (oder über einen
 * {@link SpscParameterRing}).</p>
 */
public final class StateVariableFilter implements DspNode {

    /** Parameter-ID für die Cutoff-/Mittenfrequenz in Hz (identisch zu {@link DspNodes#PARAM_FREQUENCY}). */
    public static final int PARAM_FREQUENCY = DspNodes.PARAM_FREQUENCY;
    /** Parameter-ID für die Güte Q (Bandpass, Notch, Bell, Shelf; bei Lowpass/Highpass ab 12 dB ohne Wirkung). */
    public static final int PARAM_Q = 2;
    /** Parameter-ID für den Gewinn in dB (Bell, Shelf). */
    public static final int PARAM_GAIN_DB = 3;

    /** Filtercharakteristik. */
    public enum Mode {
        /** Tiefpass. */
        LOWPASS,
        /** Hochpass. */
        HIGHPASS,
        /** Bandpass mit Spitzenverstärkung 1. */
        BANDPASS,
        /** Bandsperre. */
        NOTCH,
        /** Glockenfilter mit Gain in dB. */
        BELL,
        /** Tiefen-Shelf mit Gain in dB. */
        LOW_SHELF,
        /** Höhen-Shelf mit Gain in dB. */
        HIGH_SHELF
    }

    /** Flankensteilheit; entspricht der Anzahl kaskadierter Zweipol-Stufen. */
    public enum Slope {
        /** 12 dB/Oktave (eine Stufe). */
        DB_12(1),
        /** 24 dB/Oktave (zwei Stufen). */
        DB_24(2),
        /** 48 dB/Oktave (vier Stufen). */
        DB_48(4);

        private final int stages;

        Slope(int stages) {
            this.stages = stages;
        }

        /**
         * Liefert die Anzahl kaskadierter Stufen.
         *
         * @return Stufenzahl (1, 2 oder 4)
         */
        public int stages() {
            return stages;
        }
    }

    private static final double[][] BUTTERWORTH_Q = {
        {},
        {0.7071067811865476},
        {0.5411961001461970, 1.3065629648763766},
        {},
        {0.5097955791041592, 0.6013448869350453, 0.8999762231364156, 2.5629154477415055}
    };
    private static final double MIN_HZ = 5.0;
    private static final double SMOOTHING_SECONDS = 0.002;

    private final double sampleRate;
    private final Mode mode;
    private final int stages;
    private final double smoothingCoeff;
    private final double[] ic1;
    private final double[] ic2;
    private final double[] m0;
    private final double[] m1;
    private final double[] m2;
    private final double[] a1;
    private final double[] a2;
    private final double[] a3;

    private double targetLogHz;
    private double currentLogHz;
    private double targetGainDb;
    private double currentGainDb;
    private double q;
    private boolean dirty = true;

    /**
     * Erzeugt einen Filter.
     *
     * @param sampleRate  Abtastrate in Hz ({@code > 0})
     * @param mode        Charakteristik
     * @param slope       Flankensteilheit
     * @param frequencyHz Start-Cutoff bzw. Mittenfrequenz in Hz
     * @param q           Güte ({@code > 0}); bei Lowpass/Highpass wird Butterworth verwendet
     * @param gainDb      Gewinn in dB (nur Bell und Shelf)
     */
    public StateVariableFilter(float sampleRate, Mode mode, Slope slope, float frequencyHz, float q,
                               float gainDb) {
        if (!(sampleRate > 0f)) {
            throw new IllegalArgumentException("sampleRate must be > 0");
        }
        this.sampleRate = sampleRate;
        this.mode = java.util.Objects.requireNonNull(mode, "mode");
        this.stages = java.util.Objects.requireNonNull(slope, "slope").stages();
        this.smoothingCoeff = 1.0 - Math.exp(-1.0 / (SMOOTHING_SECONDS * sampleRate));
        ic1 = new double[stages];
        ic2 = new double[stages];
        m0 = new double[stages];
        m1 = new double[stages];
        m2 = new double[stages];
        a1 = new double[stages];
        a2 = new double[stages];
        a3 = new double[stages];
        setQ(q);
        targetLogHz = Math.log(clampHz(frequencyHz));
        currentLogHz = targetLogHz;
        targetGainDb = gainDb;
        currentGainDb = gainDb;
    }

    private double clampHz(double hz) {
        double max = 0.49 * sampleRate;
        if (!Double.isFinite(hz)) {
            return max;
        }
        return Math.min(max, Math.max(MIN_HZ, hz));
    }

    private void setQ(double newQ) {
        if (!(newQ > 0.0) || !Double.isFinite(newQ)) {
            throw new IllegalArgumentException("q must be finite and > 0");
        }
        this.q = newQ;
        dirty = true;
    }

    /**
     * Setzt das Ziel der Frequenz; der Filter gleitet innerhalb weniger Millisekunden dorthin.
     *
     * @param frequencyHz Ziel-Cutoff in Hz (wird auf 5 Hz … 0,49·fs begrenzt)
     */
    public void setFrequency(float frequencyHz) {
        targetLogHz = Math.log(clampHz(frequencyHz));
    }

    /**
     * Setzt die Frequenz ohne Glättung (z. B. beim Initialisieren).
     *
     * @param frequencyHz Cutoff in Hz
     */
    public void jumpToFrequency(float frequencyHz) {
        targetLogHz = Math.log(clampHz(frequencyHz));
        currentLogHz = targetLogHz;
        dirty = true;
    }

    /**
     * Setzt das Ziel des Gewinns (Bell/Shelf).
     *
     * @param gainDb Gewinn in dB
     */
    public void setGainDb(float gainDb) {
        targetGainDb = gainDb;
    }

    /**
     * Liefert die aktuell (geglättet) wirksame Frequenz.
     *
     * @return Frequenz in Hz
     */
    public double currentFrequencyHz() {
        return Math.exp(currentLogHz);
    }

    /** Setzt die Filterzustände zurück. */
    public void reset() {
        java.util.Arrays.fill(ic1, 0.0);
        java.util.Arrays.fill(ic2, 0.0);
    }

    @Override
    public void process(float[] input, float[] output, int frames) {
        for (int i = 0; i < frames; i++) {
            if (currentLogHz != targetLogHz) {
                currentLogHz += (targetLogHz - currentLogHz) * smoothingCoeff;
                if (Math.abs(targetLogHz - currentLogHz) < 1e-9) {
                    currentLogHz = targetLogHz;
                }
                dirty = true;
            }
            if (currentGainDb != targetGainDb) {
                currentGainDb += (targetGainDb - currentGainDb) * smoothingCoeff;
                if (Math.abs(targetGainDb - currentGainDb) < 1e-9) {
                    currentGainDb = targetGainDb;
                }
                dirty = true;
            }
            if (dirty) {
                updateCoefficients();
                dirty = false;
            }
            double x = input[i];
            for (int s = 0; s < stages; s++) {
                double v3 = x - ic2[s];
                double v1 = a1[s] * ic1[s] + a2[s] * v3;
                double v2 = ic2[s] + a2[s] * ic1[s] + a3[s] * v3;
                ic1[s] = 2.0 * v1 - ic1[s];
                ic2[s] = 2.0 * v2 - ic2[s];
                x = m0[s] * x + m1[s] * v1 + m2[s] * v2;
            }
            output[i] = (float) x;
        }
    }

    private void updateCoefficients() {
        double hz = Math.exp(currentLogHz);
        double warp = Math.tan(Math.PI * hz / sampleRate);
        double stageGainDb = currentGainDb / stages;
        double amp = Math.pow(10.0, stageGainDb / 40.0);
        for (int s = 0; s < stages; s++) {
            double stageQ = (mode == Mode.LOWPASS || mode == Mode.HIGHPASS) ? BUTTERWORTH_Q[stages][s] : q;
            double gs = warp;
            double ks = 1.0 / stageQ;
            switch (mode) {
                case LOWPASS -> setMix(s, 0.0, 0.0, 1.0);
                case HIGHPASS -> setMix(s, 1.0, -ks, -1.0);
                case BANDPASS -> setMix(s, 0.0, ks, 0.0);
                case NOTCH -> setMix(s, 1.0, -ks, 0.0);
                case BELL -> {
                    ks = 1.0 / (stageQ * amp);
                    setMix(s, 1.0, ks * (amp * amp - 1.0), 0.0);
                }
                case LOW_SHELF -> {
                    gs = warp / Math.sqrt(amp);
                    setMix(s, 1.0, ks * (amp - 1.0), amp * amp - 1.0);
                }
                case HIGH_SHELF -> {
                    gs = warp * Math.sqrt(amp);
                    setMix(s, amp * amp, ks * (1.0 - amp) * amp, 1.0 - amp * amp);
                }
                default -> throw new IllegalStateException("mode");
            }
            a1[s] = 1.0 / (1.0 + gs * (gs + ks));
            a2[s] = gs * a1[s];
            a3[s] = gs * a2[s];
        }
    }

    private void setMix(int s, double c0, double c1, double c2) {
        m0[s] = c0;
        m1[s] = c1;
        m2[s] = c2;
    }

    @Override
    public void setParameter(int paramId, float value) {
        switch (paramId) {
            case PARAM_FREQUENCY -> setFrequency(value);
            case PARAM_Q -> setQ(value);
            case PARAM_GAIN_DB -> setGainDb(value);
            default -> { }
        }
    }

    @Override
    public float getParameter(int paramId) {
        return switch (paramId) {
            case PARAM_FREQUENCY -> (float) Math.exp(targetLogHz);
            case PARAM_Q -> (float) q;
            case PARAM_GAIN_DB -> (float) targetGainDb;
            default -> 0f;
        };
    }
}
