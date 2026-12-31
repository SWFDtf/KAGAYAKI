package de.swfdtf.audio;

/** Abrufbare Stimmverfremdungen ({@code #2135}). */
public enum VoiceChangerPreset {

    /** Funkgerät: auf 400 Hz bis 3 kHz begrenzt. */
    RADIO,
    /** Helm: kurzer Kammfilter. */
    HELMET,
    /** Dämon: 5 Halbtöne tiefere Zweitstimme und leises, rückwärts anschwellendes Echo 40 ms voraus. */
    DEMON,
    /** Holo: Ringmodulation mit 60 Hz. */
    HOLO;

    /**
     * Wendet die Verfremdung auf eine Aufnahme an.
     *
     * @param voice      Mono-Aufnahme
     * @param sampleRate Abtastrate in Hz
     * @return neue Aufnahme gleicher Länge
     */
    public float[] apply(float[] voice, float sampleRate) {
        float[] out = new float[voice.length];
        switch (this) {
            case RADIO -> {
                AudioDsp.BiquadFilter high = AudioDsp.BiquadFilter.createHighpass(sampleRate, 400.0f, 0.8f);
                AudioDsp.BiquadFilter low = AudioDsp.BiquadFilter.createLowpass(sampleRate, 3000.0f, 0.8f);
                for (int i = 0; i < voice.length; i++) {
                    out[i] = low.processSample(high.processSample(voice[i]));
                }
            }
            case HELMET -> {
                int delay = Math.round(sampleRate * 0.0025f);
                for (int i = 0; i < voice.length; i++) {
                    out[i] = 0.7f * voice[i] + (i >= delay ? 0.5f * out[i - delay] : 0);
                }
            }
            case DEMON -> {
                float[] deep = new float[voice.length];
                new PitchShifter(-5).process(voice, deep, voice.length);
                int lead = Math.round(sampleRate * 0.04f);
                float[] tail = new float[voice.length];
                // Hall auf der umgekehrten Aufnahme, zurückgedreht klingt er vor dem Wort.
                int comb = Math.round(sampleRate * 0.023f);
                for (int i = voice.length - 1; i >= 0; i--) {
                    tail[i] = (i + lead < voice.length ? voice[i + lead] : 0)
                            + (i + comb < voice.length ? 0.6f * tail[i + comb] : 0);
                }
                for (int i = 0; i < voice.length; i++) {
                    out[i] = 0.6f * voice[i] + 0.45f * deep[i] + 0.12f * tail[i];
                }
            }
            case HOLO -> {
                for (int i = 0; i < voice.length; i++) {
                    out[i] = (float) (voice[i] * (0.5 + 0.5 * Math.sin(2 * Math.PI * 60 * i / sampleRate)));
                }
            }
        }
        return out;
    }
}
