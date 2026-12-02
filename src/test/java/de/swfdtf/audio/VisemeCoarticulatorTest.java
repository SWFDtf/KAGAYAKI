package de.swfdtf.audio;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link VisemeCoarticulator} ({@code #2045}).
 */
class VisemeCoarticulatorTest {

    private static final double RATE = 240.0;

    private static float[] jaw(List<VisemeCoarticulator.Pose> poses) {
        float[] x = new float[poses.size()];
        for (int i = 0; i < x.length; i++) {
            x[i] = (float) poses.get(i).jaw();
        }
        return x;
    }

    /** Magnitude (Goertzel) bei 30 Hz nach Entfernen des Mittelwerts. */
    private static double magnitude30Hz(float[] x, int from, int length) {
        double mean = 0.0;
        for (int i = from; i < from + length; i++) {
            mean += x[i];
        }
        mean /= length;
        float[] c = new float[length];
        for (int i = 0; i < length; i++) {
            c[i] = (float) (x[from + i] - mean);
        }
        return AudioDsp.computeGoertzelMagnitude(c, 0, length, 30.0f, (float) RATE);
    }

    /** Akzeptanz: schnelle Konsonantenfolgen erzeugen kein hochfrequentes 30-Hz-Kiefer-Flackern. */
    @Test
    void fastConsonantSequencesDoNotFlickerJawAt30Hz() {
        // Wechsel AI/MBP bei jedem 60-fps-Frame (16,7 ms) = 30-Hz-Grundschwingung
        List<VisemeCoarticulator.Key> keys = new ArrayList<>();
        double frame = 1.0 / 60.0;
        for (int i = 0; i < 120; i++) {
            keys.add(new VisemeCoarticulator.Key(i * frame, i % 2 == 0 ? Viseme.AI : Viseme.MBP));
        }
        double duration = 2.0;
        float[] raw = jaw(VisemeCoarticulator.bakeRaw(keys, RATE, duration));
        float[] smooth = jaw(new VisemeCoarticulator().bake(keys, RATE, duration));
        int from = 120;
        int len = 240;
        double rawMag = magnitude30Hz(raw, from, len);
        double smoothMag = magnitude30Hz(smooth, from, len);
        double attenuationDb = 20.0 * Math.log10(rawMag / smoothMag);
        double peakToPeak = 0.0;
        double lo = 1.0;
        double hi = 0.0;
        for (int i = from; i < smooth.length; i++) {
            lo = Math.min(lo, smooth[i]);
            hi = Math.max(hi, smooth[i]);
        }
        peakToPeak = hi - lo;
        System.out.printf("#2045 Kiefer 30 Hz: %.1f dB Daempfung, Rest-Spitze-Spitze %.4f%n", attenuationDb,
                peakToPeak);
        assertTrue(attenuationDb >= 30.0, "Dämpfung " + attenuationDb + " dB");
        assertTrue(peakToPeak < 0.05, "Kiefer-Flackern " + peakToPeak);
    }

    @Test
    void slowSyllablesStillReachTheirTargets() {
        List<VisemeCoarticulator.Key> keys = List.of(new VisemeCoarticulator.Key(0.0, Viseme.REST),
                new VisemeCoarticulator.Key(0.2, Viseme.AI), new VisemeCoarticulator.Key(0.6, Viseme.U));
        List<VisemeCoarticulator.Pose> p = new VisemeCoarticulator().bake(keys, RATE, 1.2);
        assertTrue(p.get((int) (0.58 * RATE)).jaw() > 0.85, "Kiefer erreicht AI");
        assertTrue(p.get((int) (1.19 * RATE)).lipRound() > 0.95, "Rundung erreicht U");
    }

    @Test
    void jawIsFasterThanLipRoundingAndOpeningFasterThanClosing() {
        VisemeCoarticulator c = new VisemeCoarticulator();
        // Zeit bis 50 % Zielwert: Kiefer (AI) gegenüber Rundung (U)
        double jawHalf = timeToHalf(c, Viseme.AI, true);
        double roundHalf = timeToHalf(c, Viseme.U, false);
        assertTrue(jawHalf < roundHalf, "Kiefer " + jawHalf + " s, Rundung " + roundHalf + " s");
        // Öffnen vs. Schließen des Kiefers
        List<VisemeCoarticulator.Key> keys = List.of(new VisemeCoarticulator.Key(0.0, Viseme.AI),
                new VisemeCoarticulator.Key(0.5, Viseme.REST));
        List<VisemeCoarticulator.Pose> p = c.bake(keys, 1000.0, 1.0);
        double open = firstIndexAbove(p, 0.45, 0, 500);
        double close = firstIndexBelow(p, 0.45, 500);
        assertTrue(open - 0 < close - 500, "Öffnen " + open + " ms, Schließen " + (close - 500) + " ms");
    }

    private static double timeToHalf(VisemeCoarticulator c, Viseme v, boolean jaw) {
        List<VisemeCoarticulator.Pose> p = c.bake(List.of(new VisemeCoarticulator.Key(0.0, v)), 1000.0, 1.0);
        double target = jaw ? p.get(999).jaw() : p.get(999).lipRound();
        for (int i = 0; i < p.size(); i++) {
            double value = jaw ? p.get(i).jaw() : p.get(i).lipRound();
            if (value >= 0.5 * target) {
                return i / 1000.0;
            }
        }
        return Double.MAX_VALUE;
    }

    private static int firstIndexAbove(List<VisemeCoarticulator.Pose> p, double v, int from, int to) {
        for (int i = from; i < to; i++) {
            if (p.get(i).jaw() >= v) {
                return i;
            }
        }
        return Integer.MAX_VALUE;
    }

    private static int firstIndexBelow(List<VisemeCoarticulator.Pose> p, double v, int from) {
        for (int i = from; i < p.size(); i++) {
            if (p.get(i).jaw() <= v) {
                return i;
            }
        }
        return Integer.MAX_VALUE;
    }

    @Test
    void plosiveClosureIsAnticipatedByFiftyMilliseconds() {
        List<VisemeCoarticulator.Key> keys = List.of(new VisemeCoarticulator.Key(0.0, Viseme.AI),
                new VisemeCoarticulator.Key(0.5, Viseme.MBP), new VisemeCoarticulator.Key(0.7, Viseme.AI));
        VisemeCoarticulator c = new VisemeCoarticulator();
        List<VisemeCoarticulator.Pose> p = c.bake(keys, 1000.0, 1.0);
        // Vor dem Lautbeginn (t = 0,5 s) hat die Anbahnung schon begonnen, bei Lautbeginn ist der Schluss fast voll.
        assertTrue(p.get(449).lipClosure() < 0.01, "vor dem Vorlauf kein Schluss");
        assertTrue(p.get(480).lipClosure() > 0.2, "Schluss beginnt im 50-ms-Fenster");
        assertTrue(p.get(500).lipClosure() > 0.8, "bei Lautbeginn geschlossen: " + p.get(500).lipClosure());
        assertEquals(0.05, VisemeCoarticulator.LOOKAHEAD_SEC, 1.0e-12);
    }
}
