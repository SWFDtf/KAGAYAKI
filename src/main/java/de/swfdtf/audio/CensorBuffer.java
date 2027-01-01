package de.swfdtf.audio;

import java.util.ArrayList;
import java.util.List;

/**
 * Streamer-Zensur ({@code #2182}): verzögert die Stimme um 200 ms; bis dahin markierte Abschnitte werden durch einen
 * gedämpften 1-kHz-Ton ersetzt. Positionen zählen in Frames des Eingangs.
 */
public final class CensorBuffer {

    private final int sampleRate;
    private final float[] delay;
    private final List<long[]> marks = new ArrayList<>();
    private long frame;

    /**
     * Erzeugt den Puffer.
     *
     * @param sampleRate Abtastrate in Hz
     */
    public CensorBuffer(int sampleRate) {
        this.sampleRate = sampleRate;
        this.delay = new float[sampleRate / 5];
    }

    /**
     * Verzögerung.
     *
     * @return Frames
     */
    public int latencyFrames() {
        return delay.length;
    }

    /**
     * Markiert einen Abschnitt des Eingangs; er darf höchstens 200 ms zurückliegen, sonst ist der Anfang schon
     * hörbar gewesen.
     *
     * @param from erster Frame
     * @param to   Frame nach dem letzten
     */
    public synchronized void censor(long from, long to) {
        marks.add(new long[] {from, to});
    }

    /**
     * Verzögert und zensiert einen Block an Ort und Stelle.
     *
     * @param voice  Stimme
     * @param frames Anzahl Frames
     */
    public synchronized void process(float[] voice, int frames) {
        for (int i = 0; i < frames; i++) {
            int slot = (int) (frame % delay.length);
            float out = delay[slot];
            delay[slot] = voice[i];
            long audible = frame - delay.length;
            for (long[] mark : marks) {
                if (audible >= mark[0] && audible < mark[1]) {
                    out = (float) (0.15 * Math.sin(2 * Math.PI * 1000 * audible / sampleRate));
                }
            }
            voice[i] = out;
            frame++;
        }
        marks.removeIf(mark -> mark[1] <= frame - delay.length);
    }
}
