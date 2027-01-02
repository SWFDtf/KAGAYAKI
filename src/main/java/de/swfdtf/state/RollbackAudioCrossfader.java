package de.swfdtf.state;

/**
 * Crossfades voice or music when the timeline jumps, with a Hann window shorter than 25 ms ({@code #2316}). Every
 * output sample is a weighted mean of two earlier samples, so no jump can push it above the source peaks.
 */
public final class RollbackAudioCrossfader {

    private final float[] tail;
    private float[] source = new float[0];
    private int position;
    private int faded;

    /**
     * Creates a crossfader.
     *
     * @param sampleRate samples per second
     * @param millis     fade length, 1 to 24
     */
    public RollbackAudioCrossfader(int sampleRate, int millis) {
        if (millis < 1 || millis > 24) {
            throw new IllegalArgumentException("fade must be 1 to 24 ms");
        }
        this.tail = new float[sampleRate * millis / 1000];
        this.faded = tail.length;
    }

    /**
     * Sample position that belongs to a logic tick.
     *
     * @param tick           tick since the start of the voice or track
     * @param ticksPerSecond logic rate
     * @param sampleRate     samples per second
     * @return sample index
     */
    public static long sampleOffset(long tick, int ticksPerSecond, int sampleRate) {
        return tick * sampleRate / ticksPerSecond;
    }

    /**
     * Continues at another place, also while an earlier fade still runs.
     *
     * @param samples mono samples of the target
     * @param offset  start index in them
     */
    public void jump(float[] samples, int offset) {
        float[] rest = new float[tail.length];
        render(rest);
        System.arraycopy(rest, 0, tail, 0, tail.length);
        source = samples;
        position = offset;
        faded = 0;
    }

    /**
     * Produces the next samples; silence behind the end of the source.
     *
     * @param out receives the samples
     */
    public void render(float[] out) {
        for (int i = 0; i < out.length; i++) {
            float next = position < source.length ? source[position++] : 0;
            if (faded < tail.length) {
                float weight = (float) (0.5 - 0.5 * Math.cos(Math.PI * (faded + 1) / tail.length));
                next = tail[faded] + (next - tail[faded]) * weight;
                faded++;
            }
            out[i] = next;
        }
    }
}
