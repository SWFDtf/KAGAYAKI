package de.swfdtf.audio;

import java.util.SplittableRandom;

/**
 * Retro-Effekt aus Bit-Reduktion (1–16 Bit, optional TPDF-Dithering) und Zero-Order-Hold-Downsampling
 * ({@code #2066}). Bei gleichem Seed deterministisch, allokationsfrei.
 */
public final class Bitcrusher implements DspNode {

    /** Parameter-ID für die Bittiefe (1–16). */
    public static final int PARAM_BITS = 0;
    /** Parameter-ID für die Zielabtastrate in Hz. */
    public static final int PARAM_RATE = 1;

    private final float sampleRate;
    private final boolean dither;
    private final SplittableRandom random;
    private int bits;
    private float targetRate;
    private double phase = 1.0;
    private float held;

    /**
     * Erzeugt den Effekt.
     *
     * @param sampleRate Abtastrate des Signals in Hz
     * @param bits       Bittiefe (1–16)
     * @param targetRate simulierte Abtastrate in Hz
     * @param dither     TPDF-Dithering vor der Quantisierung
     * @param seed       Startwert des Dither-Rauschens
     */
    public Bitcrusher(float sampleRate, int bits, float targetRate, boolean dither, long seed) {
        this.sampleRate = sampleRate;
        this.dither = dither;
        this.random = new SplittableRandom(seed);
        setParameter(PARAM_BITS, bits);
        setParameter(PARAM_RATE, targetRate);
    }

    @Override
    public void process(float[] input, float[] output, int frames) {
        double step = targetRate / sampleRate;
        for (int i = 0; i < frames; i++) {
            if (phase >= 1.0) {
                phase -= 1.0;
                held = quantize(input[i]);
            }
            phase += step;
            output[i] = held;
        }
    }

    private float quantize(float x) {
        if (bits == 1) {
            return x >= 0f ? 1f : -1f;
        }
        float scale = 1 << (bits - 1);
        double noise = dither ? random.nextDouble() - random.nextDouble() : 0.0;
        double q = Math.floor(x * scale + noise + 0.5);
        return (float) (Math.clamp(q, -scale, scale - 1) / scale);
    }

    @Override
    public void setParameter(int paramId, float value) {
        if (paramId == PARAM_BITS) {
            bits = Math.clamp(Math.round(value), 1, 16);
        } else if (paramId == PARAM_RATE) {
            targetRate = Math.clamp(value, 1f, sampleRate);
        }
    }

    @Override
    public float getParameter(int paramId) {
        if (paramId == PARAM_BITS) {
            return bits;
        }
        return paramId == PARAM_RATE ? targetRate : Float.NaN;
    }
}
