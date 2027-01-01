package de.swfdtf.audio;

/**
 * Psychoakustischer Bass ({@code #2136}): erzeugt zu Grundtönen unter 90 Hz die 2. und 3. Harmonische bei -18 dB,
 * damit kleine Lautsprecher den Tiefton hörbar machen. Das Original bleibt erhalten.
 */
public final class VirtualBass implements DspNode {

    private static final double LEVEL = Math.pow(10.0, -18.0 / 20.0);

    private final AudioDsp.BiquadFilter detector;
    private final int shortestPeriod;
    private float previous;
    private float peak;
    private float envelope;
    private int sinceCrossing;
    private boolean active;

    /**
     * Erzeugt den Knoten.
     *
     * @param sampleRate Abtastrate in Hz
     */
    public VirtualBass(float sampleRate) {
        detector = AudioDsp.BiquadFilter.createLowpass(sampleRate, 120.0f, 0.70710678f);
        shortestPeriod = (int) (sampleRate / 90);
    }

    @Override
    public void process(float[] input, float[] output, int frames) {
        for (int i = 0; i < frames; i++) {
            float low = detector.processSample(input[i]);
            sinceCrossing++;
            if (previous < 0 && low >= 0) {
                active = sinceCrossing >= shortestPeriod && sinceCrossing < 4 * shortestPeriod && peak > 1e-3f;
                envelope = peak;
                peak = 0;
                sinceCrossing = 0;
            }
            previous = low;
            peak = Math.max(peak, Math.abs(low));
            float added = 0;
            if (active && sinceCrossing < 4 * shortestPeriod) {
                double x = Math.clamp(low / envelope, -1.0f, 1.0f);
                added = (float) (envelope * LEVEL * ((2 * x * x - 1) + (4 * x * x * x - 3 * x)));
            }
            output[i] = input[i] + added;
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
