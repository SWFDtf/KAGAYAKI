package de.swfdtf.audio;

/**
 * Mid/Side-Verarbeitung ({@code #2068}): Der Seitenanteil wird unter 120 Hz entfernt (Bass mono) und
 * darüber skaliert. Die Monosumme {@code L+R} bleibt dabei unverändert. Allokationsfrei.
 */
public final class StereoWidthProcessor {

    /** Grenzfrequenz, unter der das Signal mono ist. */
    public static final float BASS_MONO_HZ = 120.0f;

    private final AudioDsp.BiquadFilter first;
    private final AudioDsp.BiquadFilter second;
    private float width;

    /**
     * Erzeugt den Prozessor.
     *
     * @param sampleRate Abtastrate in Hz
     * @param width      Basisbreite (0 = mono, 1 = unverändert)
     */
    public StereoWidthProcessor(float sampleRate, float width) {
        first = AudioDsp.BiquadFilter.createHighpass(sampleRate, BASS_MONO_HZ, 0.70710678f);
        second = AudioDsp.BiquadFilter.createHighpass(sampleRate, BASS_MONO_HZ, 0.70710678f);
        setWidth(width);
    }

    /**
     * Setzt die Basisbreite.
     *
     * @param width Faktor für den Seitenanteil (0 bis 3)
     */
    public void setWidth(float width) {
        this.width = Math.clamp(width, 0f, 3f);
    }

    /**
     * Verarbeitet einen Stereoblock an Ort und Stelle.
     *
     * @param left   linker Kanal
     * @param right  rechter Kanal
     * @param frames Anzahl Frames
     */
    public void processStereo(float[] left, float[] right, int frames) {
        for (int i = 0; i < frames; i++) {
            float mid = (left[i] + right[i]) * 0.5f;
            float side = second.processSample(first.processSample((left[i] - right[i]) * 0.5f)) * width;
            left[i] = mid + side;
            right[i] = mid - side;
        }
    }
}
