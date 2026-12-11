package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * 1D-Blend-Space ({@code #4828}): Clips auf einer Parameterachse, linear zwischen den beiden Nachbarn gemischt.
 *
 * <p>Außerhalb des Bereichs wird geklemmt; auf einem Sample-Wert wird ausschließlich dessen Clip abgetastet.
 * Nicht thread-sicher.</p>
 */
public final class BlendSpace1D {

    /**
     * Clip an einer Parameterposition.
     *
     * @param x Parameterwert
     * @param clip Clip
     */
    public record Sample(float x, PoseSource clip) {
    }

    /**
     * Gewichte zweier Nachbarn; die Summe ist 1.
     *
     * @param a unterer Sample-Index (in Parameterreihenfolge)
     * @param b oberer Sample-Index
     * @param wa Gewicht von {@code a}
     * @param wb Gewicht von {@code b}
     */
    public record Weights(int a, int b, double wa, double wb) {
    }

    private final List<Sample> samples;
    private final BlendSpace2D.Mixer mixer;

    /**
     * Erzeugt einen Blend-Space.
     *
     * @param skeleton Skelett aller Clips
     * @param samples mindestens ein Sample mit paarweise verschiedenen Werten (wird nach {@code x} sortiert)
     * @throws IllegalArgumentException bei leerer Liste oder doppelten Werten
     */
    public BlendSpace1D(SkeletonAsset skeleton, List<Sample> samples) {
        this.mixer = new BlendSpace2D.Mixer(Objects.requireNonNull(skeleton, "skeleton"));
        List<Sample> sorted = new ArrayList<>(samples);
        sorted.sort(Comparator.comparingDouble(Sample::x));
        if (sorted.isEmpty()) {
            throw new IllegalArgumentException("Keine Samples");
        }
        for (int i = 0; i < sorted.size(); i++) {
            mixer.check(sorted.get(i).clip());
            if (i > 0 && sorted.get(i - 1).x() == sorted.get(i).x()) {
                throw new IllegalArgumentException("Doppelter Sample-Wert");
            }
        }
        this.samples = List.copyOf(sorted);
    }

    /**
     * Berechnet die Gewichte für einen Parameterwert.
     *
     * @param x Parameter
     * @return Gewichte
     */
    public Weights weights(float x) {
        int last = samples.size() - 1;
        if (x <= samples.get(0).x()) {
            return new Weights(0, 0, 1.0, 0.0);
        }
        if (x >= samples.get(last).x()) {
            return new Weights(last, last, 1.0, 0.0);
        }
        int i = 0;
        while (samples.get(i + 1).x() <= x) {
            i++;
        }
        double wb = ((double) x - samples.get(i).x()) / ((double) samples.get(i + 1).x() - samples.get(i).x());
        return new Weights(i, i + 1, 1.0 - wb, wb);
    }

    /**
     * Mischt die Pose für einen Parameterwert.
     *
     * @param x Parameter
     * @param phase normierte Zeit {@code 0..1}
     * @param out Zielpuffer
     * @param pose Zielpose
     */
    public void evaluate(float x, float phase, PoseBuffer out, int pose) {
        Weights w = weights(x);
        mixer.begin();
        mixer.add(samples.get(w.a()).clip(), w.wa(), phase);
        mixer.add(samples.get(w.b()).clip(), w.wb(), phase);
        mixer.finish(phase, out, pose);
    }
}
