package de.swfdtf.graphics;

import de.swfdtf.graphics.BoxProjectedProbes.Capture;
import de.swfdtf.graphics.BoxProjectedProbes.Probe;
import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1635}: Die Spiegelung einer Säule bleibt beim Bewegen der Kamera räumlich verankert, statt unendlich
 * weit mitzuwandern.
 *
 * <p>Szene: ein Thronsaal (AABB) mit einer Säule an der Rückwand und einem spiegelnden Boden. Die Probe sitzt in der
 * Raummitte; ihre Cubemap speichert Farbe und Trefferstrecke je Texel. Für viele Kamerapositionen und Bodenpunkte,
 * deren wahrer Spiegelstrahl die Säule trifft, wird die aus der Cubemap gelesene Trefferposition (Weltraum) mit der
 * wahren verglichen — mit und ohne Parallax-Korrektur.</p>
 */
class BoxProjectedProbesTest {

    private static final Vec3 ROOM_MIN = new Vec3(-10, 0, -6);
    private static final Vec3 ROOM_MAX = new Vec3(10, 6, 6);
    private static final Vec3 COLUMN_MIN = new Vec3(2.5, 0, -6);
    private static final Vec3 COLUMN_MAX = new Vec3(3.5, 6, -5.5);
    private static final Vec3 PILASTER_MAX = new Vec3(3.5, 6, -5.9);
    private static final double[] RED = {1, 0, 0};

    private static double[] trace(Vec3 origin, Vec3 dir) {
        return trace(origin, dir, COLUMN_MAX);
    }

    /** Strahlverfolgung: Säule (rot) vor den grauen Raumwänden, Raum als Innenbox. */
    private static double[] trace(Vec3 origin, Vec3 dir, Vec3 columnMax) {
        double tc = hitBoxOutside(origin, dir, COLUMN_MIN, columnMax);
        double tr = Double.POSITIVE_INFINITY;
        int wall = 0;
        for (int axis = 0; axis < 3; axis++) {
            double d = dir.component(axis);
            if (d != 0.0) {
                double t = ((d > 0 ? ROOM_MAX : ROOM_MIN).component(axis) - origin.component(axis)) / d;
                if (t < tr) {
                    tr = t;
                    wall = axis * 2 + (d > 0 ? 1 : 0);
                }
            }
        }
        if (tc < tr) {
            return new double[]{RED[0], RED[1], RED[2], tc};
        }
        double shade = 0.2 + 0.1 * wall;
        return new double[]{shade, shade, 1.0 - shade, tr};
    }

    private static double hitBoxOutside(Vec3 o, Vec3 d, Vec3 min, Vec3 max) {
        double tmin = 0.0;
        double tmax = Double.POSITIVE_INFINITY;
        for (int axis = 0; axis < 3; axis++) {
            double dir = d.component(axis);
            double lo = min.component(axis);
            double hi = max.component(axis);
            if (dir == 0.0) {
                if (o.component(axis) < lo || o.component(axis) > hi) {
                    return Double.POSITIVE_INFINITY;
                }
                continue;
            }
            double t1 = (lo - o.component(axis)) / dir;
            double t2 = (hi - o.component(axis)) / dir;
            tmin = Math.max(tmin, Math.min(t1, t2));
            tmax = Math.min(tmax, Math.max(t1, t2));
        }
        return tmin <= tmax ? tmin : Double.POSITIVE_INFINITY;
    }

    private static boolean isRed(double[] c) {
        return c[0] > 0.99 && c[1] < 0.01 && c[2] < 0.01;
    }

    @Test
    void columnReflectionStaysAnchoredInWorldSpaceWhileTheCameraMoves() {
        double[] half = anchoring(COLUMN_MAX);
        assertTrue(half[0] > 500, "genug Messpaare: " + half[0]);
        assertTrue(half[1] >= 0.85, "Spiegelung zeigt meist die Säule an der richtigen Stelle: " + half[1]);
        assertTrue(half[3] < 0.5, "verankert: mittlerer Weltfehler " + half[3]);
        assertTrue(half[4] < 1.0, "kein Ausreißer: " + half[4]);
        assertTrue(half[5] > 8 * half[3], "ohne Korrektur wandert das Spiegelbild: " + half[5]);
        assertTrue(half[2] < 0.25, "ohne Korrektur trifft der Lookup die Säule meist nicht");
        // Wandnahe Säule (Pilaster): der Proxy trifft fast exakt, die Verankerung ist nahezu perfekt.
        double[] flat = anchoring(PILASTER_MAX);
        assertTrue(flat[1] >= 0.97, "Pilaster: " + flat[1]);
        assertTrue(flat[3] < 0.1, "Pilaster: mittlerer Weltfehler " + flat[3]);
        assertTrue(flat[4] < 0.3, "Pilaster: Maximum " + flat[4]);
    }

    /** Liefert {Paare, Säule-gefunden-korrigiert, Säule-gefunden-ohne, Ø-Fehler-korrigiert, Max, Ø-Fehler-ohne}. */
    private static double[] anchoring(Vec3 columnMax) {
        Probe probe = new Probe(new Vec3(0, 3, 0), ROOM_MIN, ROOM_MAX, 2.0);
        Capture capture = BoxProjectedProbes.capture(probe, (o, d) -> trace(o, d, columnMax), 256);
        int pairs = 0;
        int correctedRed = 0;
        int uncorrectedRed = 0;
        double correctedErrSum = 0.0;
        double uncorrectedErrSum = 0.0;
        double correctedErrMax = 0.0;
        for (int c = 0; c < 40; c++) {
            Vec3 camera = new Vec3(-8.0 + 16.0 * c / 39.0, 1.7, 5.0 - 3.0 * (c % 7) / 6.0);
            for (double px = -8.0; px <= 8.0; px += 0.25) {
                for (double pz = -4.0; pz <= 4.0; pz += 0.25) {
                    Vec3 floor = new Vec3(px, 0, pz);
                    Vec3 v = floor.sub(camera);
                    Vec3 reflect = new Vec3(v.x(), -v.y(), v.z()).normalize();
                    double[] truth = trace(floor, reflect, columnMax);
                    if (!isRed(truth)) {
                        continue;
                    }
                    Vec3 trueHit = floor.addScaled(reflect, truth[3]);
                    Vec3 corrected = BoxProjectedProbes.parallaxCorrect(floor, reflect, probe);
                    Vec3 correctedHit = probe.position().addScaled(corrected, capture.sampleDistance(corrected));
                    Vec3 uncorrectedHit = probe.position().addScaled(reflect, capture.sampleDistance(reflect));
                    pairs++;
                    correctedRed += isRed(capture.sample(corrected)) ? 1 : 0;
                    uncorrectedRed += isRed(capture.sample(reflect)) ? 1 : 0;
                    double e = correctedHit.sub(trueHit).length();
                    double u = uncorrectedHit.sub(trueHit).length();
                    correctedErrSum += e;
                    uncorrectedErrSum += u;
                    correctedErrMax = Math.max(correctedErrMax, e);
                }
            }
        }
        double meanCorrected = correctedErrSum / pairs;
        double meanUncorrected = uncorrectedErrSum / pairs;
        System.out.printf("[#1635] Säulentiefe %.1f m, %d Kamera/Boden-Paare mit Säulentreffer: Säule gefunden "
                        + "korrigiert %.1f %% / ohne %.1f %%; Verankerungsfehler (Welt) korrigiert Ø %.3f m "
                        + "(max %.3f m), ohne Korrektur Ø %.3f m%n", columnMax.z() - COLUMN_MIN.z(), pairs,
                100.0 * correctedRed / pairs, 100.0 * uncorrectedRed / pairs, meanCorrected, correctedErrMax,
                meanUncorrected);
        double foundCorrected = (double) correctedRed / pairs;
        double foundUncorrected = (double) uncorrectedRed / pairs;
        return new double[]{pairs, foundCorrected, foundUncorrected, meanCorrected, correctedErrMax, meanUncorrected};
    }

    @Test
    void reflectedColumnAnchorMovesWithTheMirrorLawNotWithTheCamera() {
        // Die Säulen-Spiegelung erscheint dort, wo die Linie Kamera -> gespiegelte Säule den Boden trifft.
        Probe probe = new Probe(new Vec3(0, 3, 0), ROOM_MIN, ROOM_MAX, 2.0);
        Capture capture = BoxProjectedProbes.capture(probe, BoxProjectedProbesTest::trace, 256);
        Vec3 mirrorImage = new Vec3(3.0, -3.0, -5.75);
        int anchored = 0;
        int total = 0;
        for (int c = 0; c < 30; c++) {
            Vec3 camera = new Vec3(-6.0 + 12.0 * c / 29.0, 1.7, 3.0);
            double s = camera.y() / (camera.y() - mirrorImage.y());
            Vec3 floor = camera.lerp(mirrorImage, s);
            Vec3 v = floor.sub(camera);
            Vec3 reflect = new Vec3(v.x(), -v.y(), v.z()).normalize();
            total++;
            if (isRed(capture.sample(BoxProjectedProbes.parallaxCorrect(floor, reflect, probe)))) {
                anchored++;
            }
        }
        assertEquals(total, anchored, "an jeder Kameraposition erscheint die Säule am Spiegelgesetz-Ort");
    }

    @Test
    void overlappingProbesBlendSmoothlyWithNormalizedProxyWeights() {
        Probe hall = new Probe(new Vec3(0, 3, 0), new Vec3(-10, 0, -6), new Vec3(10, 6, 6), 3.0);
        Probe corridor = new Probe(new Vec3(14, 3, 0), new Vec3(8, 0, -2), new Vec3(20, 4, 2), 3.0);
        List<Probe> probes = List.of(hall, corridor);
        Capture hallCap = BoxProjectedProbes.capture(hall, (o, d) -> new double[]{1, 0, 0, 1}, 8);
        Capture corridorCap = BoxProjectedProbes.capture(corridor, (o, d) -> new double[]{0, 1, 0, 1}, 8);
        Capture sky = BoxProjectedProbes.capture(hall, (o, d) -> new double[]{0, 0, 1, 1}, 8);
        double previousRed = 1.0;
        double worstStep = 0.0;
        for (int i = 0; i <= 4000; i++) {
            Vec3 p = new Vec3(-12.0 + 34.0 * i / 4000.0, 1.0, 0.0);
            double[] w = BoxProjectedProbes.weights(probes, p);
            assertEquals(1.0, w[0] + w[1] + w[2], 1e-12, "Gewichte normiert");
            double[] rgb = BoxProjectedProbes.reflection(probes, List.of(hallCap, corridorCap), sky, p,
                    new Vec3(0, 1, 0));
            assertEquals(1.0, rgb[0] + rgb[1] + rgb[2], 1e-9);
            if (i > 0) {
                worstStep = Math.max(worstStep, Math.abs(rgb[0] - previousRed));
            }
            previousRed = rgb[0];
        }
        assertTrue(worstStep < 0.01, "kein Sprung beim Probe-Übergang: " + worstStep);
        assertEquals(1.0, BoxProjectedProbes.weights(probes, new Vec3(0, 3, 0))[0], 1e-12, "tief im Saal nur Saal");
        assertEquals(1.0, BoxProjectedProbes.weights(probes, new Vec3(-30, 3, 0))[2], 1e-12, "außerhalb: Fallback");
        assertEquals(0.0, BoxProjectedProbes.weight(new Vec3(-10, 3, 0), hall), 1e-12, "am AABB-Rand 0");
        double mid = BoxProjectedProbes.weight(new Vec3(-8.5, 3, 0), hall);
        assertTrue(mid > 0.0 && mid < 1.0, "glatter Verlauf im Überblendbereich");
        assertThrows(IllegalArgumentException.class,
                () -> new Probe(Vec3.ZERO, new Vec3(1, 0, 0), new Vec3(0, 1, 1), 1.0));
    }

    @Test
    void parallaxCorrectionIsIdentityAtProbeCenterAndHitsTheBoxElsewhere() {
        Probe probe = new Probe(new Vec3(0, 3, 0), ROOM_MIN, ROOM_MAX, 2.0);
        Vec3 dir = new Vec3(0.3, 0.2, -0.9).normalize();
        Vec3 atCenter = BoxProjectedProbes.parallaxCorrect(probe.position(), dir, probe);
        assertEquals(0.0, atCenter.sub(dir).length(), 1e-12);
        Vec3 shifted = BoxProjectedProbes.parallaxCorrect(new Vec3(5, 1, 0), dir, probe);
        assertTrue(shifted.sub(dir).length() > 0.05, "außerhalb des Zentrums wird die Richtung korrigiert");
        Vec3 outside = BoxProjectedProbes.parallaxCorrect(new Vec3(50, 1, 0), dir, probe);
        assertEquals(0.0, outside.sub(dir).length(), 1e-12, "außerhalb der AABB unverändert");
    }
}
