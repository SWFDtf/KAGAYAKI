package de.swfdtf.audio;

/**
 * Entfernt Gleichanteil und Rumpeln unter 20 Hz (Butterworth-Hochpass zweiter Ordnung, {@code #2103});
 * gehört vor Dynamik- und Hallstufen. Allokationsfrei.
 */
public final class DcBlocker implements DspNode {

    /** Grenzfrequenz in Hz. */
    public static final float CUTOFF_HZ = 20.0f;

    private final AudioDsp.BiquadFilter highpass;

    /**
     * Erzeugt den Filter.
     *
     * @param sampleRate Abtastrate in Hz
     */
    public DcBlocker(float sampleRate) {
        highpass = AudioDsp.BiquadFilter.createHighpass(sampleRate, CUTOFF_HZ, 0.70710678f);
    }

    @Override
    public void process(float[] input, float[] output, int frames) {
        for (int i = 0; i < frames; i++) {
            output[i] = highpass.processSample(input[i]);
        }
    }

    /** Setzt den Filterzustand zurück. */
    public void reset() {
        highpass.reset();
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
