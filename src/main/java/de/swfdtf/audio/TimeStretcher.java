package de.swfdtf.audio;

/**
 * Ändert die Abspielgeschwindigkeit ohne die Tonhöhe (WSOLA, {@code #2101}), für schnelleren oder
 * langsameren Dialog.
 */
public final class TimeStretcher {

    private TimeStretcher() {
    }

    /**
     * Dehnt oder staucht ein Monosignal.
     *
     * @param in         Eingang
     * @param sampleRate Abtastrate in Hz
     * @param speed      Geschwindigkeit von 0,5 bis 2
     * @return Signal mit etwa {@code in.length / speed} Frames
     */
    public static float[] stretch(float[] in, int sampleRate, double speed) {
        if (!(speed >= 0.5 && speed <= 2.0)) {
            throw new IllegalArgumentException("speed must be between 0.5 and 2");
        }
        int window = sampleRate * 30 / 1000;
        int hop = window / 2;
        int search = sampleRate * 12 / 1000;
        float[] out = new float[(int) (in.length / speed)];
        int previous = 0;
        for (int k = 0; k * hop < out.length; k++) {
            int ideal = (int) Math.round(k * hop * speed);
            int best = ideal;
            if (k > 0) {
                // Die Stelle, die der natürlichen Fortsetzung des letzten Fensters am ähnlichsten ist.
                int natural = previous + hop;
                double bestScore = Double.NEGATIVE_INFINITY;
                for (int at = Math.max(0, ideal - search); at <= ideal + search; at++) {
                    double dot = 0;
                    double energy = 1e-12;
                    for (int i = 0; i < hop && at + i < in.length && natural + i < in.length; i++) {
                        dot += in[at + i] * in[natural + i];
                        energy += in[at + i] * in[at + i];
                    }
                    double score = dot / Math.sqrt(energy);
                    if (score > bestScore) {
                        bestScore = score;
                        best = at;
                    }
                }
            }
            for (int i = 0; i < window && k * hop + i < out.length && best + i < in.length; i++) {
                double w = k == 0 && i < hop ? 1 : 0.5 - 0.5 * Math.cos(2 * Math.PI * i / window);
                out[k * hop + i] += (float) (in[best + i] * w);
            }
            previous = best;
        }
        return out;
    }
}
