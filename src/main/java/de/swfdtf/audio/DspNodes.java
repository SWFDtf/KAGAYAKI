package de.swfdtf.audio;

/**
 * Allokationsfreie Standard-{@link DspNode}-Implementierungen für den Audio-Graphen ({@code #2022}).
 */
public final class DspNodes {

    /** Parameter-ID für lineare Verstärkung ({@link Gain}, {@link SoftClip}). */
    public static final int PARAM_GAIN = 0;
    /** Parameter-ID für Frequenz in Hz ({@link SineOscillator}) bzw. Cutoff ({@link Lowpass}). */
    public static final int PARAM_FREQUENCY = 1;

    private DspNodes() {
    }

    /**
     * Sinus-Oszillator mit Phasenakkumulator (Quellknoten, ignoriert den Eingang).
     */
    public static final class SineOscillator implements DspNode {
        private final float sampleRate;
        private double phase;
        private float frequencyHz;
        private float amplitude;

        /**
         * Erzeugt einen Oszillator.
         *
         * @param sampleRate  Abtastrate in Hz
         * @param frequencyHz Startfrequenz in Hz
         * @param amplitude   lineare Amplitude
         */
        public SineOscillator(float sampleRate, float frequencyHz, float amplitude) {
            if (!(sampleRate > 0f)) {
                throw new IllegalArgumentException("sampleRate must be > 0");
            }
            this.sampleRate = sampleRate;
            this.frequencyHz = frequencyHz;
            this.amplitude = amplitude;
        }

        @Override
        public void process(float[] input, float[] output, int frames) {
            double inc = 2.0 * Math.PI * frequencyHz / sampleRate;
            double p = phase;
            for (int i = 0; i < frames; i++) {
                output[i] = (float) (Math.sin(p) * amplitude);
                p += inc;
                if (p >= 2.0 * Math.PI) {
                    p -= 2.0 * Math.PI;
                }
            }
            phase = p;
        }

        @Override
        public void setParameter(int paramId, float value) {
            if (paramId == PARAM_FREQUENCY) {
                frequencyHz = value;
            } else if (paramId == PARAM_GAIN) {
                amplitude = value;
            }
        }

        @Override
        public float getParameter(int paramId) {
            if (paramId == PARAM_FREQUENCY) {
                return frequencyHz;
            }
            return paramId == PARAM_GAIN ? amplitude : Float.NaN;
        }
    }

    /**
     * Lineare Verstärkung bzw. Summierknoten (mehrere Eingänge werden vom Graphen summiert).
     */
    public static final class Gain implements DspNode {
        private float gain;

        /**
         * Erzeugt einen Gain-Knoten.
         *
         * @param gain lineare Startverstärkung
         */
        public Gain(float gain) {
            this.gain = gain;
        }

        @Override
        public void process(float[] input, float[] output, int frames) {
            float g = gain;
            for (int i = 0; i < frames; i++) {
                output[i] = input[i] * g;
            }
        }

        @Override
        public void setParameter(int paramId, float value) {
            if (paramId == PARAM_GAIN) {
                gain = value;
            }
        }

        @Override
        public float getParameter(int paramId) {
            return paramId == PARAM_GAIN ? gain : Float.NaN;
        }
    }

    /**
     * Biquad-Tiefpass (RBJ-Kochbuch, Direct Form II Transposed) mit zur Laufzeit änderbarem Cutoff;
     * Koeffizienten werden auf dem Render-Thread allokationsfrei neu berechnet.
     */
    public static final class Lowpass implements DspNode {
        private final float sampleRate;
        private final float q;
        private float cutoffHz;
        private double b0;
        private double b1;
        private double b2;
        private double a1;
        private double a2;
        private double z1;
        private double z2;

        /**
         * Erzeugt einen Tiefpass.
         *
         * @param sampleRate Abtastrate in Hz
         * @param cutoffHz   Grenzfrequenz in Hz
         * @param q          Güte
         */
        public Lowpass(float sampleRate, float cutoffHz, float q) {
            this.sampleRate = sampleRate;
            this.q = q;
            updateCoefficients(cutoffHz);
        }

        private void updateCoefficients(float newCutoff) {
            cutoffHz = Math.clamp(newCutoff, 10.0f, sampleRate * 0.49f);
            double w0 = 2.0 * Math.PI * cutoffHz / sampleRate;
            double alpha = Math.sin(w0) / (2.0 * q);
            double cos = Math.cos(w0);
            double a0 = 1.0 + alpha;
            b0 = (1.0 - cos) / 2.0 / a0;
            b1 = (1.0 - cos) / a0;
            b2 = b0;
            a1 = -2.0 * cos / a0;
            a2 = (1.0 - alpha) / a0;
        }

        @Override
        public void process(float[] input, float[] output, int frames) {
            double s1 = z1;
            double s2 = z2;
            for (int i = 0; i < frames; i++) {
                double in = input[i];
                double out = b0 * in + s1;
                s1 = b1 * in - a1 * out + s2;
                s2 = b2 * in - a2 * out;
                output[i] = (float) out;
            }
            z1 = s1;
            z2 = s2;
        }

        @Override
        public void setParameter(int paramId, float value) {
            if (paramId == PARAM_FREQUENCY) {
                updateCoefficients(value);
            }
        }

        @Override
        public float getParameter(int paramId) {
            return paramId == PARAM_FREQUENCY ? cutoffHz : Float.NaN;
        }
    }

    /**
     * Weicher {@code tanh}-Sättiger mit Eingangsverstärkung (Master-Schutz).
     */
    public static final class SoftClip implements DspNode {
        private float drive;

        /**
         * Erzeugt einen Soft-Clipper.
         *
         * @param drive lineare Eingangsverstärkung vor der Sättigung
         */
        public SoftClip(float drive) {
            this.drive = drive;
        }

        @Override
        public void process(float[] input, float[] output, int frames) {
            float d = drive;
            for (int i = 0; i < frames; i++) {
                output[i] = (float) Math.tanh(input[i] * d);
            }
        }

        @Override
        public void setParameter(int paramId, float value) {
            if (paramId == PARAM_GAIN) {
                drive = value;
            }
        }

        @Override
        public float getParameter(int paramId) {
            return paramId == PARAM_GAIN ? drive : Float.NaN;
        }
    }
}
