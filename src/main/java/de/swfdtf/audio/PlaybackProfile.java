package de.swfdtf.audio;

/** Ausgabeprofile für typische Wiedergabegeräte ({@code #2127}). */
public enum PlaybackProfile {

    /** Kopfhörer: Übersprechen zwischen den Ohren. */
    HEADPHONES,
    /** Fernseher: Hochpass bei 60 Hz und sanfte Verdichtung lauter Spitzen. */
    TV,
    /** Handheld-Lautsprecher: virtueller Bass und Hochpass bei 110 Hz. */
    HANDHELD_SPEAKER;

    /**
     * Erzeugt die Verarbeitung des Profils.
     *
     * @param sampleRate Abtastrate in Hz
     * @return Stereo-Prozessor mit eigenem Zustand
     */
    public Stereo create(float sampleRate) {
        if (this == HEADPHONES) {
            Crossfeed crossfeed = new Crossfeed(sampleRate);
            return crossfeed::process;
        }
        float cutoff = this == TV ? 60.0f : 110.0f;
        VirtualBass[] bass = {new VirtualBass(sampleRate), new VirtualBass(sampleRate)};
        AudioDsp.BiquadFilter[] highpass = {
            AudioDsp.BiquadFilter.createHighpass(sampleRate, cutoff, 0.70710678f),
            AudioDsp.BiquadFilter.createHighpass(sampleRate, cutoff, 0.70710678f)};
        boolean compress = this == TV;
        return (left, right, frames) -> {
            float[][] channels = {left, right};
            for (int c = 0; c < 2; c++) {
                float[] data = channels[c];
                if (!compress) {
                    bass[c].process(data, data, frames);
                }
                for (int i = 0; i < frames; i++) {
                    float x = highpass[c].processSample(data[i]);
                    float magnitude = Math.abs(x);
                    // Über -6 dBFS nur noch ein Drittel des Anstiegs.
                    data[i] = compress && magnitude > 0.5f ? Math.signum(x) * (0.5f + (magnitude - 0.5f) / 3) : x;
                }
            }
        };
    }

    /** Stereo-Verarbeitung eines Profils. */
    @FunctionalInterface
    public interface Stereo {
        /**
         * Verarbeitet einen Block an Ort und Stelle.
         *
         * @param left   linker Kanal
         * @param right  rechter Kanal
         * @param frames Anzahl Frames
         */
        void process(float[] left, float[] right, int frames);
    }
}
