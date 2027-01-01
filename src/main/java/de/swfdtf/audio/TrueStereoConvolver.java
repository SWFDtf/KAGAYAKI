package de.swfdtf.audio;

/**
 * True-Stereo-Faltung mit vier Impulsantworten ({@code #2156}): links→links, links→rechts, rechts→links und
 * rechts→rechts, damit eine links stehende Quelle den Raum anders anregt als eine rechte.
 */
public final class TrueStereoConvolver {

    private final ZeroLatencyConvolver leftToLeft;
    private final ZeroLatencyConvolver leftToRight;
    private final ZeroLatencyConvolver rightToLeft;
    private final ZeroLatencyConvolver rightToRight;

    /**
     * Erzeugt den Prozessor.
     *
     * @param ll Antwort links nach links
     * @param lr Antwort links nach rechts
     * @param rl Antwort rechts nach links
     * @param rr Antwort rechts nach rechts
     */
    public TrueStereoConvolver(float[] ll, float[] lr, float[] rl, float[] rr) {
        leftToLeft = new ZeroLatencyConvolver(ll);
        leftToRight = new ZeroLatencyConvolver(lr);
        rightToLeft = new ZeroLatencyConvolver(rl);
        rightToRight = new ZeroLatencyConvolver(rr);
    }

    /**
     * Faltet einen Stereo-Block an Ort und Stelle.
     *
     * @param left   linker Kanal
     * @param right  rechter Kanal
     * @param frames Anzahl Frames
     */
    public void process(float[] left, float[] right, int frames) {
        float[] fromRight = new float[frames];
        float[] fromLeft = new float[frames];
        rightToLeft.process(right, fromRight, frames);
        leftToRight.process(left, fromLeft, frames);
        leftToLeft.process(left, left, frames);
        rightToRight.process(right, right, frames);
        for (int i = 0; i < frames; i++) {
            left[i] += fromRight[i];
            right[i] += fromLeft[i];
        }
    }
}
