package de.swfdtf.audio;

/**
 * Ducking mit Vorausschau ({@code #2140}): Stimme und Musik werden um 40 ms verzögert, die Absenkung beginnt beim
 * Eintreffen der Stimme und ist fertig, wenn ihr erstes Sample hörbar wird.
 */
public final class LookaheadDucker {

    private static final float THRESHOLD = 1e-3f;

    private final float[] voiceDelay;
    private final float[] musicDelay;
    private final float ducked;
    private final float step;
    private final float release;
    private final int hold;
    private float gain = 1;
    private int position;
    private int remaining;

    /**
     * Erzeugt den Ducker.
     *
     * @param sampleRate Abtastrate in Hz
     * @param duckedGain Musikpegel unter Sprache
     */
    public LookaheadDucker(int sampleRate, float duckedGain) {
        int lookahead = sampleRate * 40 / 1000;
        voiceDelay = new float[lookahead];
        musicDelay = new float[lookahead];
        ducked = Math.clamp(duckedGain, 0, 1);
        step = (1 - ducked) / lookahead;
        release = (1 - ducked) / (sampleRate * 0.3f);
        // Sprechpausen bis 200 ms halten die Absenkung.
        hold = lookahead + sampleRate / 5;
    }

    /**
     * Verzögerung beider Ausgänge.
     *
     * @return Frames
     */
    public int latencyFrames() {
        return voiceDelay.length;
    }

    /**
     * Verarbeitet einen Block an Ort und Stelle.
     *
     * @param voice  Stimme
     * @param music  Musik
     * @param frames Anzahl Frames
     */
    public void process(float[] voice, float[] music, int frames) {
        for (int i = 0; i < frames; i++) {
            float v = voice[i];
            if (Math.abs(v) > THRESHOLD) {
                remaining = hold;
            }
            gain = remaining > 0 ? Math.max(ducked, gain - step) : Math.min(1, gain + release);
            remaining = Math.max(0, remaining - 1);
            voice[i] = voiceDelay[position];
            voiceDelay[position] = v;
            float m = music[i];
            music[i] = musicDelay[position] * gain;
            musicDelay[position] = m;
            position = (position + 1) % voiceDelay.length;
        }
    }
}
