package de.swfdtf.ui;

import de.swfdtf.audio.AudioDecoder;

import java.util.Objects;

/**
 * Min/Max-Hüllkurve je Kanal einer Musikspur für den Dope-Sheet-Hintergrund ({@code #1267}).
 */
public final class TimelineWaveform {

    /** Hüllkurven-Abschnitte je Sekunde. */
    public static final int BUCKETS_PER_SECOND = 100;

    private final float[][] min;
    private final float[][] max;

    private TimelineWaveform(float[][] min, float[][] max) {
        this.min = min;
        this.max = max;
    }

    /**
     * Berechnet die Hüllkurve; Mono-Spuren liefern einen, alle anderen zwei Kanäle (links, rechts).
     *
     * @param audio dekodierte Spur
     * @return Wellenform
     */
    public static TimelineWaveform of(AudioDecoder.DecodedAudio audio) {
        Objects.requireNonNull(audio, "audio");
        float[] samples = audio.monoOrInterleavedFloat();
        int channels = audio.channels();
        int frames = samples.length / channels;
        int perBucket = Math.max(1, audio.sampleRate() / BUCKETS_PER_SECOND);
        int buckets = (frames + perBucket - 1) / perBucket;
        int shown = Math.min(2, channels);
        float[][] low = new float[shown][buckets];
        float[][] high = new float[shown][buckets];
        for (int f = 0; f < frames; f++) {
            for (int c = 0; c < shown; c++) {
                float v = samples[f * channels + c];
                int b = f / perBucket;
                low[c][b] = Math.min(low[c][b], v);
                high[c][b] = Math.max(high[c][b], v);
            }
        }
        return new TimelineWaveform(low, high);
    }

    /**
     * Kanalzahl.
     *
     * @return {@code 1} oder {@code 2}
     */
    public int channels() {
        return min.length;
    }

    /**
     * Anzahl der Abschnitte.
     *
     * @return Abschnitte
     */
    public int buckets() {
        return min[0].length;
    }

    /**
     * Minimum eines Abschnitts.
     *
     * @param channel Kanal
     * @param bucket  Abschnitt
     * @return Wert {@code <= 0}
     */
    public float min(int channel, int bucket) {
        return min[channel][bucket];
    }

    /**
     * Maximum eines Abschnitts.
     *
     * @param channel Kanal
     * @param bucket  Abschnitt
     * @return Wert {@code >= 0}
     */
    public float max(int channel, int bucket) {
        return max[channel][bucket];
    }
}
