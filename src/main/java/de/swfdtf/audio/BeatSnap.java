package de.swfdtf.audio;

/** Zieht Effekt-Auslöser auf das nächste Achtel oder Sechzehntel der Musik ({@code #2159}). */
public final class BeatSnap {

    private static final double WINDOW_SECONDS = 0.08;

    private BeatSnap() {
    }

    /**
     * Startframe eines Auslösers.
     *
     * @param requested  Frame der Eingabe, seit Musikbeginn
     * @param sampleRate Abtastrate in Hz
     * @param bpm        Tempo in Vierteln je Minute
     * @param division   {@code 8} für Achtel, {@code 16} für Sechzehntel
     * @return der nächste Rasterpunkt, wenn er höchstens 80 ms später liegt, sonst {@code requested}
     */
    public static long snap(long requested, int sampleRate, double bpm, int division) {
        double grid = sampleRate * 240.0 / (bpm * division);
        long next = Math.round(Math.ceil(requested / grid - 1e-9) * grid);
        return next - requested <= WINDOW_SECONDS * sampleRate ? next : requested;
    }
}
