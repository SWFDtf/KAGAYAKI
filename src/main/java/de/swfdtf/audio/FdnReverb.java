package de.swfdtf.audio;

/**
 * Algorithmischer Hall aus acht rückgekoppelten Verzögerungen mit orthogonaler Matrix, der sich einfrieren lässt
 * ({@code #2196}). Eingefroren ist die Rückkopplung genau {@code 1}: der Hallteppich bleibt pegelstabil.
 */
public final class FdnReverb implements DspNode {

    private static final int[] DELAYS_48K = {1423, 1557, 1617, 1789, 1867, 1999, 2113, 2251};

    private final float[][] lines = new float[DELAYS_48K.length][];
    private final int[] positions = new int[DELAYS_48K.length];
    private float feedback = 0.84f;
    private boolean frozen;

    /**
     * Erzeugt den Hall.
     *
     * @param sampleRate Abtastrate in Hz
     */
    public FdnReverb(float sampleRate) {
        for (int i = 0; i < lines.length; i++) {
            lines[i] = new float[Math.max(1, Math.round(DELAYS_48K[i] * sampleRate / 48_000))];
        }
    }

    /**
     * Friert den Hall ein oder taut ihn auf.
     *
     * @param value {@code true} hält den Teppich, neuer Eingang wird ignoriert
     */
    public void setFrozen(boolean value) {
        frozen = value;
    }

    @Override
    public void process(float[] input, float[] output, int frames) {
        float[] y = new float[lines.length];
        for (int i = 0; i < frames; i++) {
            float x = frozen ? 0 : input[i];
            float sum = 0;
            for (int k = 0; k < lines.length; k++) {
                y[k] = lines[k][positions[k]];
                sum += y[k];
            }
            // Householder-Spiegelung: orthogonal, erhält die Energie.
            float share = sum * 2 / lines.length;
            float gain = frozen ? 1 : feedback;
            for (int k = 0; k < lines.length; k++) {
                lines[k][positions[k]] = x + gain * (y[k] - share);
                positions[k] = (positions[k] + 1) % lines[k].length;
            }
            output[i] = Math.clamp(sum / lines.length, -1, 1);
        }
    }

    /** Parameter 0: Rückkopplung {@code 0..0.98}. */
    @Override
    public void setParameter(int paramId, float value) {
        if (paramId == 0) {
            feedback = Math.clamp(value, 0, 0.98f);
        }
    }

    @Override
    public float getParameter(int paramId) {
        return paramId == 0 ? feedback : Float.NaN;
    }
}
