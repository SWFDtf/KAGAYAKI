package de.swfdtf.audio;

/**
 * Bass-Management ({@code #2098}): Linkwitz-Riley-Weiche achter Ordnung, deren Tiefenanteil entweder in
 * den LFE-Kanal eines 5.1-Signals geleitet oder bei Stereo phasengleich mono summiert wird.
 */
public final class SubBassRouter {

    /** Index des LFE-Kanals in der 5.1-Reihenfolge L, R, C, LFE, Ls, Rs. */
    public static final int LFE = 3;

    private static final int CHANNELS = 6;
    private static final float[] QS = {0.5411961f, 1.306563f, 0.5411961f, 1.306563f};

    private final AudioDsp.BiquadFilter[][] low = new AudioDsp.BiquadFilter[CHANNELS][QS.length];
    private final AudioDsp.BiquadFilter[][] high = new AudioDsp.BiquadFilter[CHANNELS][QS.length];

    /**
     * Erzeugt die Weiche.
     *
     * @param sampleRate  Abtastrate in Hz
     * @param crossoverHz Trennfrequenz, typisch 80 Hz
     */
    public SubBassRouter(float sampleRate, float crossoverHz) {
        for (int c = 0; c < CHANNELS; c++) {
            for (int s = 0; s < QS.length; s++) {
                low[c][s] = AudioDsp.BiquadFilter.createLowpass(sampleRate, crossoverHz, QS[s]);
                high[c][s] = AudioDsp.BiquadFilter.createHighpass(sampleRate, crossoverHz, QS[s]);
            }
        }
    }

    /**
     * Leitet die Tiefen aller Hauptkanäle in den LFE-Kanal (an Ort und Stelle).
     *
     * @param channels sechs Kanäle in der Reihenfolge L, R, C, LFE, Ls, Rs
     * @param frames   Anzahl Frames
     */
    public void routeToLfe(float[][] channels, int frames) {
        if (channels.length != CHANNELS) {
            throw new IllegalArgumentException("expected 5.1 (6 channels)");
        }
        for (int i = 0; i < frames; i++) {
            float bass = 0f;
            for (int c = 0; c < CHANNELS; c++) {
                if (c != LFE) {
                    float x = channels[c][i];
                    bass += filter(low[c], x);
                    channels[c][i] = filter(high[c], x);
                }
            }
            channels[LFE][i] += bass;
        }
    }

    /**
     * Summiert die Tiefen eines Stereosignals mono (an Ort und Stelle).
     *
     * @param left   linker Kanal
     * @param right  rechter Kanal
     * @param frames Anzahl Frames
     */
    public void sumBassMono(float[] left, float[] right, int frames) {
        for (int i = 0; i < frames; i++) {
            float l = left[i];
            float r = right[i];
            float bass = (filter(low[0], l) + filter(low[1], r)) * 0.5f;
            left[i] = filter(high[0], l) + bass;
            right[i] = filter(high[1], r) + bass;
        }
    }

    private static float filter(AudioDsp.BiquadFilter[] chain, float x) {
        float y = x;
        for (AudioDsp.BiquadFilter stage : chain) {
            y = stage.processSample(y);
        }
        return y;
    }
}
