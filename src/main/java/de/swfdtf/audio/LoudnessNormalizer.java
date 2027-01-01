package de.swfdtf.audio;

/**
 * Gleicht dekodierte Titel auf eine Ziel-Lautheit an ({@code #2089}): aus der Messung nach
 * ITU-R BS.1770 oder aus einem ReplayGain-Wert. Spitzen werden auf -1 dBFS begrenzt.
 */
public final class LoudnessNormalizer {

    /** ReplayGain 2.0 bezieht sich auf diese Lautheit. */
    public static final double REPLAY_GAIN_REFERENCE_LUFS = -18.0;

    private static final float CEILING = 0.891f;

    private LoudnessNormalizer() {
    }

    /**
     * Misst die integrierte Lautheit.
     *
     * @param audio Titel mit einem oder mehr Kanälen
     * @return LUFS, bei Stille oder sehr kurzen Klängen ein nicht endlicher Wert
     */
    public static double measure(AudioDecoder.DecodedAudio audio) {
        LoudnessMeter meter = new LoudnessMeter(audio.sampleRate(), audio.channels());
        meter.processInterleaved(audio.monoOrInterleavedFloat(), audio.frameCount());
        return meter.integratedLufs();
    }

    /**
     * Verstärkung aus einem ReplayGain-Metadatenwert.
     *
     * @param replayGainDb Wert des Tags {@code REPLAYGAIN_TRACK_GAIN}
     * @param targetLufs   Ziel
     * @return linearer Faktor
     */
    public static float gainFromReplayGain(double replayGainDb, double targetLufs) {
        return (float) Math.pow(10, (replayGainDb + targetLufs - REPLAY_GAIN_REFERENCE_LUFS) / 20);
    }

    /**
     * Liefert den Titel auf der Ziel-Lautheit.
     *
     * @param audio      Titel
     * @param targetLufs Ziel
     * @return neuer Puffer, oder der alte, wenn sich die Lautheit nicht messen lässt
     */
    public static AudioDecoder.DecodedAudio apply(AudioDecoder.DecodedAudio audio, double targetLufs) {
        double measured = measure(audio);
        if (!Double.isFinite(measured)) {
            return audio;
        }
        float[] in = audio.monoOrInterleavedFloat();
        float peak = 0;
        for (float v : in) {
            peak = Math.max(peak, Math.abs(v));
        }
        float gain = (float) Math.pow(10, (targetLufs - measured) / 20);
        if (peak * gain > CEILING) {
            gain = CEILING / peak;
        }
        float[] out = new float[in.length];
        for (int i = 0; i < in.length; i++) {
            out[i] = in[i] * gain;
        }
        return new AudioDecoder.DecodedAudio(out, AudioDecoder.floatToPcm16(out), audio.channels(),
                audio.sampleRate(), audio.durationSeconds());
    }
}
