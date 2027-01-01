package de.swfdtf.audio;

/**
 * Senkt Atemgeräusche unter -42 dBFS um 15 dB ab ({@code #2157}). Die Ausgabe ist um 5 ms verzögert; in dieser
 * Vorschau öffnet das Gate, damit Wortanfänge vollständig bleiben.
 */
public final class BreathGate implements DspNode {

    private static final float THRESHOLD = (float) Math.pow(10.0, -42.0 / 20.0);
    private static final float CLOSED = (float) Math.pow(10.0, -15.0 / 20.0);

    private final float[] delay;
    private final int hold;
    private int position;
    private int open;
    private float gain = CLOSED;

    /**
     * Erzeugt das Gate.
     *
     * @param sampleRate Abtastrate in Hz
     */
    public BreathGate(float sampleRate) {
        delay = new float[Math.round(sampleRate * 0.005f)];
        hold = Math.round(sampleRate * 0.05f);
    }

    /**
     * Verzögerung der Ausgabe.
     *
     * @return Frames
     */
    public int latencyFrames() {
        return delay.length;
    }

    @Override
    public void process(float[] input, float[] output, int frames) {
        float step = (1 - CLOSED) / delay.length;
        for (int i = 0; i < frames; i++) {
            if (Math.abs(input[i]) >= THRESHOLD) {
                open = delay.length + hold;
            }
            float delayed = delay[position];
            delay[position] = input[i];
            position = (position + 1) % delay.length;
            gain = open > 0 ? Math.min(1, gain + step) : Math.max(CLOSED, gain - step / 4);
            open = Math.max(0, open - 1);
            output[i] = delayed * gain;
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
