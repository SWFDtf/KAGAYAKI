package de.swfdtf.audio;

import java.util.Arrays;
import java.util.SplittableRandom;

/**
 * Headless Referenz-{@link StemPlaybackSource}: simuliert eine Stem-Quelle mit eigener, leicht
 * abweichender Taktquelle (Skew in ppm), 32.32-Festkomma-Positionsmeldung wie
 * {@code AL_SAMPLE_OFFSET_LATENCY_SOFT} und optionalem Messjitter ({@code #2023}).
 *
 * <p>Mit hinterlegten Samples rendert {@link #render(float[], int)} per {@link LagrangeResampler}
 * an der korrigierten Position; {@link #advance(int)} bewegt nur die Position (Langzeit-Simulation).</p>
 */
public final class SimulatedStemSource implements StemPlaybackSource {

    private final float[] samples;
    private final int nativeRate;
    private final int masterRate;
    private final double skew;
    private final double jitterSamples;
    private final SplittableRandom random;
    private double position;
    private double ratio = 1.0;

    /**
     * Erzeugt eine simulierte Quelle.
     *
     * @param samples       Mono-Samples (darf {@code null} sein, wenn nur simuliert wird)
     * @param nativeRate    native Abtastrate des Stems
     * @param masterRate    Abtastrate der Master-Uhr
     * @param skewPpm       Taktabweichung der Quelle in ppm
     * @param jitterSamples maximaler Messjitter der Positionsmeldung in Samples
     * @param seed          Seed für deterministischen Jitter
     */
    public SimulatedStemSource(float[] samples, int nativeRate, int masterRate, double skewPpm,
            double jitterSamples, long seed) {
        if (nativeRate <= 0 || masterRate <= 0) {
            throw new IllegalArgumentException("sample rates must be > 0");
        }
        this.samples = samples;
        this.nativeRate = nativeRate;
        this.masterRate = masterRate;
        this.skew = skewPpm * 1.0e-6;
        this.jitterSamples = jitterSamples;
        this.random = new SplittableRandom(seed);
    }

    /**
     * Schrittweite in nativen Samples pro Master-Frame inklusive Skew und Korrektur.
     *
     * @return Schrittweite
     */
    public double step() {
        return (double) nativeRate / masterRate * ratio * (1.0 + skew);
    }

    /**
     * Bewegt die Wiedergabeposition um {@code masterFrames} Master-Frames weiter.
     *
     * @param masterFrames Anzahl Master-Frames
     */
    public void advance(int masterFrames) {
        position += masterFrames * step();
    }

    /**
     * Rendert {@code frames} Master-Frames per Lagrange-Resampling und bewegt die Position weiter.
     *
     * @param out    Ausgabepuffer
     * @param frames Anzahl Frames
     */
    public void render(float[] out, int frames) {
        if (samples == null) {
            Arrays.fill(out, 0, frames, 0f);
            advance(frames);
            return;
        }
        position = LagrangeResampler.resampleBlock(samples, position, step(), out, frames, true);
    }

    /**
     * Exakte (ungemessene) interne Position in nativen Samples.
     *
     * @return wahre Position
     */
    public double truePosition() {
        return position;
    }

    @Override
    public double playbackPositionSamples() {
        long fixed = (long) Math.floor(position * 4294967296.0);
        double measured = StemClock.fixed32ToSamples(fixed);
        if (jitterSamples > 0.0) {
            measured += (random.nextDouble() * 2.0 - 1.0) * jitterSamples;
        }
        return measured;
    }

    @Override
    public void setRateCorrection(double newRatio) {
        ratio = newRatio;
    }

    /**
     * Aktuell gesetzter Korrekturfaktor.
     *
     * @return Ratenfaktor
     */
    public double rateCorrection() {
        return ratio;
    }

    @Override
    public int nativeSampleRate() {
        return nativeRate;
    }
}
