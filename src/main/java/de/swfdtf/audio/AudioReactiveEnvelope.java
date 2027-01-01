package de.swfdtf.audio;

/**
 * Smoothed music energies and a beat envelope for audio-reactive shaders ({@code #2189}).
 *
 * <p>A beat sets {@link #beat()} to {@code 1}, after which it decays exponentially. Beats are detected from bass
 * onsets or announced with {@link #pulse()}.</p>
 */
public final class AudioReactiveEnvelope {

    private static final double SMOOTHING_SECONDS = 0.05;
    private static final double BEAT_DECAY_SECONDS = 0.15;
    private static final double REFRACTORY_SECONDS = 0.2;
    private static final float ONSET_RATIO = 1.4f;
    private static final float ONSET_FLOOR = 0.1f;

    private float bass;
    private float rms;
    private float beat;
    private float average;
    private double sinceBeat = REFRACTORY_SECONDS;
    private boolean pulsed;

    /** Creates a silent envelope. */
    public AudioReactiveEnvelope() {
    }

    /** Announces a beat; the next {@link #update} reports {@code 1}. */
    public void pulse() {
        pulsed = true;
    }

    /**
     * Advances one frame.
     *
     * @param rawBass current bass energy in {@code [0, 1]}
     * @param rawRms  current level in {@code [0, 1]}
     * @param dt      frame time in seconds
     */
    public void update(float rawBass, float rawRms, double dt) {
        double step = Math.max(0.0, dt);
        float follow = (float) (1.0 - Math.exp(-step / SMOOTHING_SECONDS));
        bass += (rawBass - bass) * follow;
        rms += (rawRms - rms) * follow;
        sinceBeat += step;
        boolean onset = rawBass > ONSET_FLOOR && rawBass > average * ONSET_RATIO && sinceBeat >= REFRACTORY_SECONDS;
        average += (rawBass - average) * (float) (1.0 - Math.exp(-step / 0.5));
        if (pulsed || onset) {
            beat = 1.0f;
            sinceBeat = 0.0;
            pulsed = false;
        } else {
            beat *= (float) Math.exp(-step / BEAT_DECAY_SECONDS);
        }
    }

    /**
     * Smoothed bass energy.
     *
     * @return {@code 0..1}
     */
    public float bass() {
        return bass;
    }

    /**
     * Smoothed level.
     *
     * @return {@code 0..1}
     */
    public float rms() {
        return rms;
    }

    /**
     * Beat envelope.
     *
     * @return {@code 1} on the beat frame, decaying towards {@code 0}
     */
    public float beat() {
        return beat;
    }
}
