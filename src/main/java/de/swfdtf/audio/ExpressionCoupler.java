package de.swfdtf.audio;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Leitet aus Stimm-Energie und Tonhöhe Augenbrauen-Impulse für betonte Silben ab ({@code #2128}).
 */
public final class ExpressionCoupler {

    private static final double WINDOW = 0.04;
    private static final double HOP = 0.01;
    private static final double MINIMUM_GAP = 0.25;

    private ExpressionCoupler() {
    }

    /**
     * Impuls für das Rig.
     *
     * @param seconds  Zeitpunkt in der Aufnahme
     * @param strength {@code 0..1}
     */
    public record Impulse(double seconds, float strength) {
    }

    /**
     * Rig-Parameter der Augenbrauen zu einem Zeitpunkt: jeder Impuls hebt sie und klingt in 0,3 s ab.
     *
     * @param impulses Impulse aus {@link #impulses(float[], int)}
     * @param seconds  Wiedergabezeit
     * @return {@code ParamBrowLY} und {@code ParamBrowRY}, je {@code 0..1}
     */
    public static Map<String, Float> live2d(List<Impulse> impulses, double seconds) {
        float lift = 0;
        for (Impulse impulse : impulses) {
            double age = seconds - impulse.seconds();
            if (age >= 0 && age < 0.3) {
                lift = Math.max(lift, (float) (impulse.strength() * (1 - age / 0.3)));
            }
        }
        return Map.of("ParamBrowLY", lift, "ParamBrowRY", lift);
    }

    /**
     * Sucht Betonungen: lokale Energiespitzen, die deutlich über dem Mittel der stimmhaften Abschnitte liegen.
     *
     * @param voice      Mono-Aufnahme
     * @param sampleRate Abtastrate in Hz
     * @return Impulse in Zeitfolge
     */
    public static List<Impulse> impulses(float[] voice, int sampleRate) {
        int window = (int) (WINDOW * sampleRate);
        int hop = (int) (HOP * sampleRate);
        int count = Math.max(0, (voice.length - window) / hop + 1);
        double[] energy = new double[count];
        double[] pitch = new double[count];
        double voicedEnergy = 0;
        double voicedPitch = 0;
        int voiced = 0;
        for (int i = 0; i < count; i++) {
            float[] frame = java.util.Arrays.copyOfRange(voice, i * hop, i * hop + window);
            energy[i] = AudioDsp.computeRms(frame);
            pitch[i] = energy[i] > 0.01 ? PitchDetector.detect(frame, sampleRate, 70, 500) : 0;
            if (pitch[i] > 0) {
                voicedEnergy += energy[i];
                voicedPitch += pitch[i];
                voiced++;
            }
        }
        List<Impulse> impulses = new ArrayList<>();
        if (voiced == 0) {
            return impulses;
        }
        double meanEnergy = voicedEnergy / voiced;
        double meanPitch = voicedPitch / voiced;
        for (int i = 0; i < count; i++) {
            boolean peak = pitch[i] > 0 && energy[i] > 1.3 * meanEnergy;
            for (int k = Math.max(0, i - 5); peak && k <= Math.min(count - 1, i + 5); k++) {
                peak = energy[k] <= energy[i] * 1.001;
            }
            double seconds = i * HOP + WINDOW / 2;
            if (peak && (impulses.isEmpty() || seconds - impulses.getLast().seconds() >= MINIMUM_GAP)) {
                double strength = (energy[i] / meanEnergy - 1) * Math.max(1, pitch[i] / meanPitch);
                impulses.add(new Impulse(seconds, (float) Math.clamp(strength, 0.1, 1.0)));
            }
        }
        return impulses;
    }
}
