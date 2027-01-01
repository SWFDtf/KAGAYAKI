package de.swfdtf.audio;

/**
 * De-Esser ({@code #2139}): trennt bei 4 kHz in zwei Bänder und senkt Zischlaute im oberen um rund 6 dB ab,
 * solange sie das Signal beherrschen. Vokale bleiben unverändert.
 */
public final class DeEsser implements DspNode {

    private static final float REDUCTION = 0.45f;

    private final AudioDsp.BiquadFilter[] low = new AudioDsp.BiquadFilter[2];
    private final AudioDsp.BiquadFilter[] high = new AudioDsp.BiquadFilter[2];
    private final float attack;
    private final float release;
    private float lowLevel;
    private float highLevel;
    private float gain = 1;

    /**
     * Erzeugt den Knoten.
     *
     * @param sampleRate Abtastrate in Hz
     */
    public DeEsser(float sampleRate) {
        for (int i = 0; i < 2; i++) {
            low[i] = AudioDsp.BiquadFilter.createLowpass(sampleRate, 4000.0f, 0.70710678f);
            high[i] = AudioDsp.BiquadFilter.createHighpass(sampleRate, 4000.0f, 0.70710678f);
        }
        attack = (float) Math.exp(-1.0 / (0.002 * sampleRate));
        release = (float) Math.exp(-1.0 / (0.05 * sampleRate));
    }

    @Override
    public void process(float[] input, float[] output, int frames) {
        for (int i = 0; i < frames; i++) {
            float bass = low[1].processSample(low[0].processSample(input[i]));
            float treble = high[1].processSample(high[0].processSample(input[i]));
            lowLevel = Math.max(Math.abs(bass), lowLevel * release);
            highLevel = Math.max(Math.abs(treble), highLevel * release);
            float wanted = highLevel > lowLevel && highLevel > 0.03f ? REDUCTION : 1;
            float speed = wanted < gain ? attack : release;
            gain = wanted + (gain - wanted) * speed;
            output[i] = bass + gain * treble;
        }
    }

    @Override
    public void setParameter(int paramId, float value) {
        // Keine Parameter.
    }

    @Override
    public float getParameter(int paramId) {
        return Float.NaN;
    }
}
