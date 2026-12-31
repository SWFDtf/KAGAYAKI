package de.swfdtf.audio;

/**
 * Gitarrenbox ({@code #2166}): Sättigung und Faltung mit einer kurzen, minimalphasigen Impulsantwort; drei
 * Boxen sind eingebaut, eigene lassen sich laden. Beim Umschalten wird über 20 ms überblendet.
 */
public final class CabinetSimulator {

    /** Eingebaute Boxen mit unterschiedlicher Mittenresonanz. */
    public enum Cabinet {
        /** Kleine Combo, Resonanz bei 1,8 kHz. */
        COMBO(1800),
        /** 4x12-Stack, Resonanz bei 700 Hz. */
        STACK(700),
        /** Kofferradio, Resonanz bei 3 kHz. */
        RADIO(3000);

        private final float resonance;

        Cabinet(float resonance) {
            this.resonance = resonance;
        }
    }

    private static final int TAPS = 512;

    private final float sampleRate;
    private final float[] history = new float[TAPS];
    private float[] current;
    private float[] previous;
    private int fade;
    private int position;
    private float drive = 1;

    /**
     * Erzeugt die Kette mit der Combo.
     *
     * @param sampleRate Abtastrate in Hz
     */
    public CabinetSimulator(float sampleRate) {
        this.sampleRate = sampleRate;
        this.current = impulse(Cabinet.COMBO);
    }

    private float[] impulse(Cabinet cabinet) {
        float[] ir = new float[TAPS];
        ir[0] = 1;
        new PeakingEq(sampleRate, cabinet.resonance, 9, 1.5f).process(ir, ir, TAPS);
        AudioDsp.BiquadFilter low = AudioDsp.BiquadFilter.createLowpass(sampleRate, 5000.0f, 0.70710678f);
        AudioDsp.BiquadFilter high = AudioDsp.BiquadFilter.createHighpass(sampleRate, 80.0f, 0.70710678f);
        for (int i = 0; i < TAPS; i++) {
            ir[i] = high.processSample(low.processSample(ir[i]));
        }
        return ir;
    }

    /**
     * Wählt eine eingebaute Box.
     *
     * @param cabinet Box
     */
    public void select(Cabinet cabinet) {
        load(impulse(cabinet));
    }

    /**
     * Lädt eine eigene Impulsantwort (etwa eine andere Mikrofonposition); höchstens 512 Werte.
     *
     * @param ir Impulsantwort
     */
    public void load(float[] ir) {
        previous = current;
        current = java.util.Arrays.copyOf(ir, TAPS);
        fade = (int) (sampleRate / 50);
    }

    /**
     * Übersteuerung.
     *
     * @param value {@code 1} fast sauber, größer verzerrter
     */
    public void setDrive(float value) {
        drive = Math.max(0.1f, value);
    }

    /**
     * Verarbeitet einen Block an Ort und Stelle.
     *
     * @param samples Signal
     * @param frames  Anzahl Frames
     */
    public void process(float[] samples, int frames) {
        int fadeLength = (int) (sampleRate / 50);
        for (int i = 0; i < frames; i++) {
            history[position] = (float) (Math.tanh(drive * samples[i]) / Math.tanh(drive));
            float out = convolve(current);
            if (fade > 0) {
                float old = (float) fade / fadeLength;
                out = old * convolve(previous) + (1 - old) * out;
                fade--;
            }
            samples[i] = out;
            position = (position + 1) % TAPS;
        }
    }

    private float convolve(float[] ir) {
        float sum = 0;
        for (int k = 0; k < TAPS; k++) {
            sum += ir[k] * history[(position - k + TAPS) % TAPS];
        }
        return sum;
    }
}
