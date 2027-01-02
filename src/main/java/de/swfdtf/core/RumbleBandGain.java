package de.swfdtf.core;

/**
 * Getrennte Verstärkung für tiefe und hohe Vibration ({@code #2574}).
 *
 * @param lowFreqGain  Faktor des großen Motors in {@code [0, 1]}
 * @param highFreqGain Faktor des kleinen Motors in {@code [0, 1]}
 */
public record RumbleBandGain(float lowFreqGain, float highFreqGain) {

    /** Prüft die Faktoren. */
    public RumbleBandGain {
        if (!(lowFreqGain >= 0.0f && lowFreqGain <= 1.0f && highFreqGain >= 0.0f && highFreqGain <= 1.0f)) {
            throw new IllegalArgumentException("Faktoren müssen in [0, 1] liegen");
        }
    }

    /**
     * Wendet die Faktoren an.
     *
     * @param motors {@code [lowFreq, highFreq]}, wird verändert
     */
    public void apply(float[] motors) {
        motors[0] *= lowFreqGain;
        motors[1] *= highFreqGain;
    }
}
