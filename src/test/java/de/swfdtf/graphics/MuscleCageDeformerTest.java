package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft {@link MuscleCageDeformer} (Ziel {@code #1215}). */
class MuscleCageDeformerTest {

    private static final int POINTS = 64;
    private static final int MUSCLE = 16;

    /** Ellipse gegen den Uhrzeigersinn, Ausgangs-Cage. */
    private static double[] ellipse() {
        double[] ring = new double[2 * POINTS];
        for (int i = 0; i < POINTS; i++) {
            double t = 2.0 * Math.PI * i / POINTS;
            ring[2 * i] = 2.0 * Math.cos(t);
            ring[2 * i + 1] = 1.2 * Math.sin(t);
        }
        return ring;
    }

    /** Verhältnis des Muskelpunkt-Radius zum mittleren Radius der übrigen Punkte. */
    private static double muscleRatio(double[] p) {
        double cx = 0;
        double cy = 0;
        for (int i = 0; i < POINTS; i++) {
            cx += p[2 * i] / POINTS;
            cy += p[2 * i + 1] / POINTS;
        }
        double muscle = Math.hypot(p[2 * MUSCLE] - cx, p[2 * MUSCLE + 1] - cy);
        double others = 0;
        for (int i = 0; i < POINTS; i++) {
            if (i != MUSCLE) {
                others += Math.hypot(p[2 * i] - cx, p[2 * i + 1] - cy) / (POINTS - 1);
            }
        }
        return muscle / others;
    }

    /** Ohne Beugung bleibt der Cage unverändert. */
    @Test
    void noFlexionKeepsCageUnchanged() {
        double[] base = ellipse();
        MuscleCageDeformer deformer = new MuscleCageDeformer(base, MUSCLE, 6.0, 0.3);
        double[] out = new double[2 * POINTS];
        deformer.deform(0.0, out);
        for (int i = 0; i < base.length; i++) {
            assertEquals(base[i], out[i], 1e-6);
        }
    }

    /** Bei 120° Beugung bleibt die Gesamtfläche innerhalb von ±2 % und kein Fächer klappt um. */
    @Test
    void areaStaysWithinTwoPercentAndNoFlippedTriangles() {
        double[] base = ellipse();
        MuscleCageDeformer deformer = new MuscleCageDeformer(base, MUSCLE, 6.0, 0.3);
        double[] out = new double[2 * POINTS];
        deformer.deform(120.0, out);
        double relative = Math.abs(MuscleCageDeformer.areaOf(out) - deformer.baseArea()) / deformer.baseArea();
        assertTrue(relative <= 0.02, "Flächenabweichung " + relative);
        assertTrue(MuscleCageDeformer.hasNoFlippedFan(out), "Umgeklapptes Dreieck");
    }

    /** Die Bizeps-Kontur hebt sich mit wachsender Beugung monoton und glatt an. */
    @Test
    void muscleBulgeRisesMonotonicallyAndSmoothly() {
        double[] base = ellipse();
        MuscleCageDeformer deformer = new MuscleCageDeformer(base, MUSCLE, 6.0, 0.3);
        double[] out = new double[2 * POINTS];
        double previous = Double.NEGATIVE_INFINITY;
        for (int deg = 0; deg <= 120; deg += 10) {
            deformer.deform(deg, out);
            double ratio = muscleRatio(out);
            assertTrue(ratio >= previous - 1e-9, "Nicht monoton bei " + deg + "°");
            previous = ratio;
        }
        deformer.deform(120.0, out);
        double baseRatio = muscleRatio(base);
        assertTrue(previous > baseRatio, "Muskel hebt sich nicht an");
        double maxJump = 0;
        double[] rad = new double[POINTS];
        for (int i = 0; i < POINTS; i++) {
            rad[i] = Math.hypot(out[2 * i], out[2 * i + 1]);
        }
        for (int i = 0; i < POINTS; i++) {
            int prev = (i - 1 + POINTS) % POINTS;
            int next = (i + 1) % POINTS;
            maxJump = Math.max(maxJump, Math.abs(rad[next] - 2 * rad[i] + rad[prev]));
        }
        assertTrue(maxJump < 0.2, "Kontur nicht glatt, Sprung " + maxJump);
    }
}
