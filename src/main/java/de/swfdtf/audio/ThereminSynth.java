package de.swfdtf.audio;

/**
 * Theremin ({@code #2192}): Tonhöhe und Vibrato folgen Maus, Finger oder Stick stufenlos. Parameter
 * {@value #PITCH}: {@code 0..1} über zwei Oktaven ab 220 Hz, {@value #VIBRATO}: Tiefe {@code 0..1}. Quelle ohne
 * Eingang.
 */
public final class ThereminSynth implements DspNode {

    /** Parameter: Tonhöhe. */
    public static final int PITCH = 0;
    /** Parameter: Vibrato-Tiefe. */
    public static final int VIBRATO = 1;
    /** Parameter: Lautstärke. */
    public static final int VOLUME = 2;

    private final float sampleRate;
    private double pitch;
    private double glide;
    private double vibrato;
    private double volume = 0.5;
    private double phase;
    private double lfo;

    /**
     * Erzeugt den Synthesizer.
     *
     * @param sampleRate Abtastrate in Hz
     */
    public ThereminSynth(float sampleRate) {
        this.sampleRate = sampleRate;
    }

    /**
     * Aktuelle Frequenz ohne Vibrato.
     *
     * @return Hz
     */
    public double frequency() {
        return 220 * Math.pow(4, glide);
    }

    @Override
    public void process(float[] input, float[] output, int frames) {
        double k = 1 - Math.exp(-1 / (0.05 * sampleRate));
        for (int i = 0; i < frames; i++) {
            glide += (pitch - glide) * k;
            lfo += 2 * Math.PI * 5.5 / sampleRate;
            phase += 2 * Math.PI * frequency() * Math.pow(2, vibrato * Math.sin(lfo) / 24) / sampleRate;
            output[i] = (float) (volume * Math.sin(phase));
        }
    }

    @Override
    public void setParameter(int paramId, float value) {
        double v = Math.clamp(value, 0, 1);
        if (paramId == PITCH) {
            pitch = v;
        } else if (paramId == VIBRATO) {
            vibrato = v;
        } else if (paramId == VOLUME) {
            volume = v;
        }
    }

    @Override
    public float getParameter(int paramId) {
        return switch (paramId) {
            case PITCH -> (float) pitch;
            case VIBRATO -> (float) vibrato;
            case VOLUME -> (float) volume;
            default -> Float.NaN;
        };
    }
}
