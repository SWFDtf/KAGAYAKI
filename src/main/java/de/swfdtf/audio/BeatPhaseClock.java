package de.swfdtf.audio;

/**
 * Takt-Zeitstempel für Rhythmusspiele unter Berücksichtigung der Ausgabelatenz ({@code #2106}): Der
 * sichtbare Schlag ist der, den man gerade hört, nicht der, der gerade gemischt wird.
 */
public final class BeatPhaseClock {

    private final int sampleRate;
    private final double bpm;
    private double latencySeconds;

    /**
     * Erzeugt die Uhr.
     *
     * @param sampleRate     Abtastrate in Hz
     * @param bpm            Tempo
     * @param latencySeconds gemessene Ausgabelatenz
     */
    public BeatPhaseClock(int sampleRate, double bpm, double latencySeconds) {
        this.sampleRate = sampleRate;
        this.bpm = bpm;
        this.latencySeconds = latencySeconds;
    }

    /**
     * Setzt die Latenz, etwa aus einer Kalibrierung.
     *
     * @param seconds Latenz
     */
    public void setLatency(double seconds) {
        latencySeconds = seconds;
    }

    /**
     * Hörbare Position in Schlägen.
     *
     * @param mixedFrames bisher an den Treiber übergebene Frames
     * @return Schläge seit dem Start, mit Nachkommaphase
     */
    public double audibleBeat(long mixedFrames) {
        return Math.max(0, (double) mixedFrames / sampleRate - latencySeconds) * bpm / 60;
    }

    /**
     * Zeit bis zum nächsten hörbaren Schlag.
     *
     * @param mixedFrames bisher übergebene Frames
     * @return Sekunden
     */
    public double secondsToNextBeat(long mixedFrames) {
        double beat = audibleBeat(mixedFrames);
        return (Math.floor(beat) + 1 - beat) * 60 / bpm;
    }
}
