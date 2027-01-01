package de.swfdtf.audio;

import java.util.Random;

/** MPC-Swing und Humanisierung für Sechzehntel-Muster ({@code #2124}). */
public final class SwingQuantizer {

    private SwingQuantizer() {
    }

    /**
     * Zeitpunkt einer Sechzehntel mit Swing.
     *
     * @param sixteenth Index der Sechzehntel ab 0
     * @param percent   Anteil der ersten Note am Sechzehntelpaar, 50 (gerade) bis 75; 66 meint das Triolenraster
     * @return Position in Vierteln
     */
    public static double beatOf(int sixteenth, double percent) {
        double ratio = percent == 66 ? 2.0 / 3.0 : Math.clamp(percent, 50, 75) / 100.0;
        double pair = (sixteenth / 2) * 0.5;
        return sixteenth % 2 == 0 ? pair : pair + 0.5 * ratio;
    }

    /**
     * Variiert Anschlagstärken und Zeitpunkte reproduzierbar.
     *
     * @param beats          Positionen in Vierteln, wird verändert
     * @param velocities     Anschlagstärken 1–127, wird verändert
     * @param timingBeats    größte Zeitabweichung in Vierteln
     * @param velocitySpread größte Stärkenabweichung
     * @param seed           Startwert
     */
    public static void humanize(double[] beats, int[] velocities, double timingBeats, int velocitySpread, long seed) {
        Random random = new Random(seed);
        for (int i = 0; i < beats.length; i++) {
            beats[i] = Math.max(0, beats[i] + (random.nextDouble() * 2 - 1) * timingBeats);
            velocities[i] = Math.clamp(velocities[i] + random.nextInt(2 * velocitySpread + 1) - velocitySpread, 1, 127);
        }
    }
}
