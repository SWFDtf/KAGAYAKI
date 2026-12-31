package de.swfdtf.audio;

/**
 * Übersprechen für hart gepannte Aufnahmen auf Kopfhörern ({@code #2152}): jedes Ohr hört den anderen Kanal
 * 300 µs später, tiefpassgefiltert und 8 dB leiser.
 */
public final class Crossfeed {

    private static final float GAIN = 0.4f;

    private final float[] delayedLeft;
    private final float[] delayedRight;
    private final AudioDsp.BiquadFilter leftFilter;
    private final AudioDsp.BiquadFilter rightFilter;
    private int position;

    /**
     * Erzeugt den Prozessor.
     *
     * @param sampleRate Abtastrate in Hz
     */
    public Crossfeed(float sampleRate) {
        int delay = Math.round(sampleRate * 0.0003f);
        delayedLeft = new float[delay];
        delayedRight = new float[delay];
        leftFilter = AudioDsp.BiquadFilter.createLowpass(sampleRate, 700.0f, 0.70710678f);
        rightFilter = AudioDsp.BiquadFilter.createLowpass(sampleRate, 700.0f, 0.70710678f);
    }

    /**
     * Verarbeitet einen Stereo-Block an Ort und Stelle.
     *
     * @param left   linker Kanal
     * @param right  rechter Kanal
     * @param frames Anzahl Frames
     */
    public void process(float[] left, float[] right, int frames) {
        for (int i = 0; i < frames; i++) {
            float toRight = leftFilter.processSample(delayedLeft[position]);
            float toLeft = rightFilter.processSample(delayedRight[position]);
            delayedLeft[position] = left[i];
            delayedRight[position] = right[i];
            position = (position + 1) % delayedLeft.length;
            left[i] += GAIN * toLeft;
            right[i] += GAIN * toRight;
        }
    }
}
