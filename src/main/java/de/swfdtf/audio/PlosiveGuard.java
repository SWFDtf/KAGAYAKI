package de.swfdtf.audio;

/**
 * Pop-Schutz ({@code #2195}): teilt bei 90 Hz (Linkwitz-Riley 4. Ordnung) und regelt das Tiefband nur ab, solange
 * unter 70 Hz ein Stoß liegt. Tiefe Grundstimmen darüber bleiben unberührt.
 */
public final class PlosiveGuard implements DspNode {

    private final AudioDsp.BiquadFilter[] low = new AudioDsp.BiquadFilter[2];
    private final AudioDsp.BiquadFilter[] high = new AudioDsp.BiquadFilter[2];
    private final AudioDsp.BiquadFilter[] detect = new AudioDsp.BiquadFilter[4];
    private final float decay;
    private final float attack;
    private float envelope;
    private float gain = 1;
    private float threshold = 0.1f;

    /**
     * Erzeugt den Filter.
     *
     * @param sampleRate Abtastrate in Hz
     */
    public PlosiveGuard(float sampleRate) {
        for (int i = 0; i < 2; i++) {
            low[i] = AudioDsp.BiquadFilter.createLowpass(sampleRate, 90.0f, 0.70710678f);
            high[i] = AudioDsp.BiquadFilter.createHighpass(sampleRate, 90.0f, 0.70710678f);
        }
        for (int i = 0; i < detect.length; i++) {
            detect[i] = AudioDsp.BiquadFilter.createLowpass(sampleRate, 70.0f, 0.70710678f);
        }
        decay = (float) Math.exp(-1.0 / (0.06 * sampleRate));
        attack = (float) (1 - Math.exp(-1.0 / (0.003 * sampleRate)));
    }

    @Override
    public void process(float[] input, float[] output, int frames) {
        for (int i = 0; i < frames; i++) {
            float x = input[i];
            float probe = x;
            for (AudioDsp.BiquadFilter filter : detect) {
                probe = filter.processSample(probe);
            }
            envelope = Math.max(Math.abs(probe), envelope * decay);
            float wanted = envelope > threshold ? 0.02f : 1;
            gain += (wanted - gain) * attack;
            float bass = low[1].processSample(low[0].processSample(x));
            float rest = high[1].processSample(high[0].processSample(x));
            output[i] = rest + gain * bass;
        }
    }

    /** Parameter 0: Schwelle des Stoßes (linear). */
    @Override
    public void setParameter(int paramId, float value) {
        if (paramId == 0) {
            threshold = Math.max(0.001f, value);
        }
    }

    @Override
    public float getParameter(int paramId) {
        return paramId == 0 ? threshold : Float.NaN;
    }
}
