package de.swfdtf.audio;

/**
 * Beugung um eine Kante ({@code #2120}) nach der Schneidenformel von Maekawa (nicht UTD): je tiefer die Quelle im
 * Schallschatten liegt und je höher die Frequenz, desto stärker die Dämpfung. Parameter {@value #SHADOW}: Winkel in
 * den Schatten hinein in Grad ({@code 0} = freie Sicht). Drei Bänder mit Trennung bei 500 Hz und 4 kHz.
 */
public final class EdgeDiffraction implements DspNode {

    /** Parameter: Beugungswinkel in Grad. */
    public static final int SHADOW = 0;

    private final AudioDsp.BiquadFilter[] low = new AudioDsp.BiquadFilter[2];
    private final AudioDsp.BiquadFilter[] rest = new AudioDsp.BiquadFilter[2];
    private final AudioDsp.BiquadFilter[] mid = new AudioDsp.BiquadFilter[2];
    private final AudioDsp.BiquadFilter[] high = new AudioDsp.BiquadFilter[2];
    private float lowGain = 1;
    private float midGain = 1;
    private float highGain = 1;
    private float angle;

    /**
     * Erzeugt den Knoten.
     *
     * @param sampleRate Abtastrate in Hz
     */
    public EdgeDiffraction(float sampleRate) {
        for (int i = 0; i < 2; i++) {
            low[i] = AudioDsp.BiquadFilter.createLowpass(sampleRate, 500.0f, 0.70710678f);
            rest[i] = AudioDsp.BiquadFilter.createHighpass(sampleRate, 500.0f, 0.70710678f);
            mid[i] = AudioDsp.BiquadFilter.createLowpass(sampleRate, 4000.0f, 0.70710678f);
            high[i] = AudioDsp.BiquadFilter.createHighpass(sampleRate, 4000.0f, 0.70710678f);
        }
    }

    /**
     * Pegel einer Frequenz im Schatten einer Kante.
     *
     * @param shadowDegrees Beugungswinkel
     * @param hz            Frequenz
     * @return linearer Faktor, 1 bei freier Sicht
     */
    public static double gain(double shadowDegrees, double hz) {
        if (shadowDegrees <= 0) {
            return 1;
        }
        // Umweg bei je 1 m Abstand zur Kante.
        double detour = 2.0 * (1.0 - Math.cos(Math.toRadians(Math.min(shadowDegrees, 180)) / 2));
        double fresnel = 2.0 * detour * hz / SoundDelayLine.SPEED_OF_SOUND;
        double blend = Math.min(1.0, shadowDegrees / 10.0);
        return Math.pow(10.0, -blend * 10.0 * Math.log10(3.0 + 20.0 * fresnel) / 20.0);
    }

    @Override
    public void process(float[] input, float[] output, int frames) {
        for (int i = 0; i < frames; i++) {
            float x = input[i];
            float bass = low[1].processSample(low[0].processSample(x));
            float upper = rest[1].processSample(rest[0].processSample(x));
            float middle = mid[1].processSample(mid[0].processSample(upper));
            float treble = high[1].processSample(high[0].processSample(upper));
            output[i] = lowGain * bass + midGain * middle + highGain * treble;
        }
    }

    @Override
    public void setParameter(int paramId, float value) {
        if (paramId == SHADOW) {
            angle = value;
            lowGain = (float) gain(value, 125);
            midGain = (float) gain(value, 1500);
            highGain = (float) gain(value, 8000);
        }
    }

    @Override
    public float getParameter(int paramId) {
        return paramId == SHADOW ? angle : Float.NaN;
    }
}
