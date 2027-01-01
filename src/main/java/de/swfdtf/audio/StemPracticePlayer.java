package de.swfdtf.audio;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/** Musikraum ({@code #2176}): Stems einzeln stumm schalten und einen Abschnitt A/B wiederholen. */
public final class StemPracticePlayer {

    private final Map<String, float[]> stems = new LinkedHashMap<>();
    private final Map<String, Float> gains = new LinkedHashMap<>();
    private final Map<String, Float> targets = new LinkedHashMap<>();
    private final float step;
    private int position;
    private int loopStart;
    private int loopEnd;
    private int length;

    /**
     * Erzeugt den Spieler.
     *
     * @param stems      Spuren gleicher Länge je Name
     * @param sampleRate Abtastrate in Hz
     */
    public StemPracticePlayer(Map<String, float[]> stems, int sampleRate) {
        stems.forEach((name, data) -> {
            this.stems.put(name, data);
            gains.put(name, 1f);
            targets.put(name, 1f);
            length = Math.max(length, data.length);
        });
        step = 100f / sampleRate;
        loopEnd = length;
    }

    /**
     * Nur diese Spuren spielen.
     *
     * @param audible Namen; leer spielt nichts
     */
    public void playOnly(Set<String> audible) {
        targets.replaceAll((name, gain) -> audible.contains(name) ? 1f : 0f);
    }

    /** Alle Spuren wieder an. */
    public void playAll() {
        targets.replaceAll((name, gain) -> 1f);
    }

    /**
     * Setzt die Schleife.
     *
     * @param a erster Frame
     * @param b Frame nach dem letzten
     */
    public void loop(int a, int b) {
        loopStart = Math.clamp(a, 0, Math.max(0, length - 1));
        loopEnd = Math.clamp(b, loopStart + 1, length);
        position = loopStart;
    }

    /**
     * Abspielposition.
     *
     * @return Frame
     */
    public int position() {
        return position;
    }

    /**
     * Mischt den nächsten Block; Schalter werden in 10 ms überblendet.
     *
     * @param out    Ausgang, wird überschrieben
     * @param frames Anzahl Frames
     */
    public void render(float[] out, int frames) {
        for (int i = 0; i < frames; i++) {
            float sum = 0;
            for (Map.Entry<String, float[]> stem : stems.entrySet()) {
                float gain = gains.get(stem.getKey());
                float target = targets.get(stem.getKey());
                gain = gain < target ? Math.min(target, gain + step) : Math.max(target, gain - step);
                gains.put(stem.getKey(), gain);
                sum += position < stem.getValue().length ? gain * stem.getValue()[position] : 0;
            }
            out[i] = sum;
            if (++position >= loopEnd) {
                position = loopStart;
            }
        }
    }
}
