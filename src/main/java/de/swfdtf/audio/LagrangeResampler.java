package de.swfdtf.audio;

import java.util.Objects;

/**
 * Kubische 4-Punkt-Lagrange-Interpolation für Sub-Sample-genaues Resampling ({@code #2023}).
 *
 * <p>Wird von der {@link StemClock}-Driftkorrektur genutzt, um Stems mit minimal veränderter
 * Rate (Micro-Adjustments im ppm-Bereich) ohne hörbare Artefakte abzuspielen. Alle Methoden
 * sind allokationsfrei.</p>
 */
public final class LagrangeResampler {

    private LagrangeResampler() {
    }

    /**
     * Interpoliert {@code source} an einer fraktionalen Position.
     *
     * @param source   Mono-Samples
     * @param position Position in Samples (darf fraktional sein)
     * @param loop     {@code true}: zyklische Indizierung, sonst Nullen außerhalb des Puffers
     * @return interpolierter Wert
     */
    public static float sample(float[] source, double position, boolean loop) {
        Objects.requireNonNull(source, "source must not be null");
        int n = source.length;
        if (n == 0) {
            return 0f;
        }
        double floor = Math.floor(position);
        long i = (long) floor;
        double f = position - floor;
        double ym1 = at(source, i - 1, loop);
        double y0 = at(source, i, loop);
        double y1 = at(source, i + 1, loop);
        double y2 = at(source, i + 2, loop);
        double cm1 = -f * (f - 1.0) * (f - 2.0) / 6.0;
        double c0 = (f + 1.0) * (f - 1.0) * (f - 2.0) / 2.0;
        double c1 = -(f + 1.0) * f * (f - 2.0) / 2.0;
        double c2 = (f + 1.0) * f * (f - 1.0) / 6.0;
        return (float) (cm1 * ym1 + c0 * y0 + c1 * y1 + c2 * y2);
    }

    /**
     * Resampelt einen Block mit konstanter Schrittweite.
     *
     * @param source        Mono-Quellsamples
     * @param startPosition Startposition in Quellsamples
     * @param step          Quellsamples pro Ausgabesample (1.0 = unverändert)
     * @param out           Ausgabepuffer
     * @param frames        Anzahl zu erzeugender Frames
     * @param loop          zyklische Indizierung
     * @return Position nach dem letzten erzeugten Frame
     */
    public static double resampleBlock(float[] source, double startPosition, double step, float[] out, int frames,
            boolean loop) {
        double pos = startPosition;
        for (int k = 0; k < frames; k++) {
            out[k] = sample(source, pos, loop);
            pos += step;
        }
        return pos;
    }

    private static double at(float[] source, long index, boolean loop) {
        int n = source.length;
        if (loop) {
            long m = index % n;
            return source[(int) (m < 0 ? m + n : m)];
        }
        return index < 0 || index >= n ? 0.0 : source[(int) index];
    }
}
