package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link ShadowCaster2D} ({@code #1432}): Schattenwinkel verbreitern sich proportional zum Lichtradius
 * und schließen nahtlos an Occluder-Kanten an.
 */
class ShadowCaster2DTest {

    /** Silhouettenpunkt, Strahlrichtung vom Licht und Querrichtung (zeigt zur beleuchteten Seite). */
    private static final double VX = 30;
    private static final double VY = 40;
    private static final double D = Math.hypot(VX, VY);
    private static final double RX = VX / D;
    private static final double RY = VY / D;
    private static final double NX = RY;
    private static final double NY = -RX;

    private static ShadowCaster2D box() {
        // Licht im Ursprung; rechte Silhouette = (30, 40), linke = (10, 50)
        return new ShadowCaster2D().addOccluder(10, 40, 30, 40, 30, 50, 10, 50);
    }

    /** Sichtbarkeit am Punkt {@code V + s·r + λ·n}. */
    private static double visAt(ShadowCaster2D c, ShadowCaster2D.Light light, double s, double lambda) {
        return c.visibility(light, VX + s * RX + lambda * NX, VY + s * RY + lambda * NY);
    }

    /** Findet {@code λ}, bei dem die Sichtbarkeit {@code level} erreicht (monoton steigend in λ). */
    private static double lambdaAt(ShadowCaster2D c, ShadowCaster2D.Light light, double s, double level) {
        double lo = -40;
        double hi = 40;
        for (int i = 0; i < 80; i++) {
            double mid = 0.5 * (lo + hi);
            if (visAt(c, light, s, mid) < level) {
                lo = mid;
            } else {
                hi = mid;
            }
        }
        return 0.5 * (lo + hi);
    }

    private static double penumbraWidth(ShadowCaster2D c, ShadowCaster2D.Light light, double s) {
        return lambdaAt(c, light, s, 0.9) - lambdaAt(c, light, s, 0.1);
    }

    @Test
    void penumbraAngleGrowsProportionallyToLightRadius() {
        ShadowCaster2D c = box();
        double depth = 60;
        double[] radii = {0.5, 1, 2, 4};
        double[] angle = new double[radii.length];
        for (int i = 0; i < radii.length; i++) {
            ShadowCaster2D.Light light = ShadowCaster2D.Light.point(0, 0, radii[i]);
            // Winkel am Silhouettenpunkt zwischen den 10 %- und 90 %-Linien
            double l1 = lambdaAt(c, light, depth, 0.1);
            double l9 = lambdaAt(c, light, depth, 0.9);
            angle[i] = Math.atan2(l9, depth) - Math.atan2(l1, depth);
            double expected = ShadowCaster2D.penumbraAngle(light, VX, VY);
            assertTrue(angle[i] > 0 && angle[i] < expected, "10-90-%-Winkel liegt in der Gesamtpenumbra");
        }
        for (int i = 1; i < radii.length; i++) {
            double ratio = angle[i] / angle[0];
            double want = radii[i] / radii[0];
            assertEquals(want, ratio, want * 0.05, "Winkel proportional zum Radius: R=" + radii[i]);
        }
        System.out.printf("[#1432] Penumbra-Winkel (10-90 %%) bei R=0,5/1/2/4: %.3f/%.3f/%.3f/%.3f Grad%n",
                Math.toDegrees(angle[0]), Math.toDegrees(angle[1]), Math.toDegrees(angle[2]),
                Math.toDegrees(angle[3]));
    }

    @Test
    void fullPenumbraEqualsAnalyticAngleOfTheLightDisc() {
        ShadowCaster2D c = box();
        for (double r : new double[]{1, 2, 4}) {
            ShadowCaster2D.Light light = ShadowCaster2D.Light.point(0, 0, r);
            double depth = 80;
            double l0 = lambdaAt(c, light, depth, 1e-6);
            double l1 = lambdaAt(c, light, depth, 1 - 1e-6);
            double measured = Math.atan2(l1, depth) - Math.atan2(l0, depth);
            double expected = ShadowCaster2D.penumbraAngle(light, VX, VY);
            assertEquals(expected, measured, expected * 0.06, "gemessener = analytischer Penumbrawinkel, R=" + r);
        }
    }

    @Test
    void shadowStartsExactlyAtTheOccluderEdge() {
        ShadowCaster2D c = box();
        ShadowCaster2D.Light light = ShadowCaster2D.Light.point(0, 0, 2);
        // Die 50-%-Linie beginnt am Silhouettenpunkt: auf der Geraden Licht-Kante bleibt die Sichtbarkeit ~0,5
        for (double s : new double[]{0.001, 0.05, 1, 10, 60}) {
            assertEquals(0.5, visAt(c, light, s, 0), 0.03, "Halbschatten auf der Silhouettenlinie, s=" + s);
        }
        // Breite → 0 mit dem Abstand zur Kante, proportional zu s
        double w1 = penumbraWidth(c, light, 1);
        for (double s : new double[]{0.02, 0.1, 0.5, 2}) {
            double w = penumbraWidth(c, light, s);
            assertEquals(w1 * s, w, w1 * s * 0.06, "Penumbrabreite ∝ Abstand zur Kante, s=" + s);
        }
        assertTrue(penumbraWidth(c, light, 1e-4) < 1e-3, "kein Spalt an der Kante");
    }

    @Test
    void visibilityIsContinuousAcrossTheShadowAndTouchesUmbraOnTheBackFace() {
        ShadowCaster2D c = box();
        ShadowCaster2D.Light light = ShadowCaster2D.Light.point(0, 0, 3);
        double prev = c.visibility(light, 30.5, 120);
        double maxStep = 0;
        int steps = 0;
        for (double x = 30.5; x < 120 && steps < 20000; x += 0.01, steps++) {
            double v = c.visibility(light, x, 120);
            maxStep = Math.max(maxStep, Math.abs(v - prev));
            prev = v;
        }
        assertTrue(maxStep < 0.01, "stetiger Verlauf, größter Sprung " + maxStep);
        // direkt hinter der Rückseite (Kante y = 50) zwischen den Silhouetten liegt die Kernschatten-Zone
        assertEquals(0.0, c.visibility(light, 22, 50.001), 1e-9, "Kernschatten schließt an die Rückkante an");
        assertEquals(0.0, c.visibility(light, 20, 50.001), 1e-9);
        // weit außerhalb: volles Licht
        assertEquals(1.0, c.visibility(light, 100, 60), 1e-9);
        assertEquals(1.0, c.visibility(light, -50, 60), 1e-9);
    }

    @Test
    void directionalLightHasConstantAnglePenumbraProportionalToItsRadius() {
        ShadowCaster2D c = new ShadowCaster2D().addOccluder(0, 0, 10, 0, 10, 10, 0, 10);
        double[] rho = {0.01, 0.02, 0.04};
        double[] width = new double[3];
        for (int i = 0; i < 3; i++) {
            // Licht kommt von oben (Richtung zum Licht = -y); Schatten fällt nach +y, rechte Kante bei x = 10
            ShadowCaster2D.Light light = ShadowCaster2D.Light.directional(0, -1, rho[i]);
            double y = 110;
            double lo = 5;
            double hi = 40;
            double a = lo;
            double b = hi;
            for (int k = 0; k < 80; k++) {
                double m = 0.5 * (a + b);
                if (c.visibility(light, m, y) < 0.1) {
                    a = m;
                } else {
                    b = m;
                }
            }
            double l1 = 0.5 * (a + b);
            a = lo;
            b = hi;
            for (int k = 0; k < 80; k++) {
                double m = 0.5 * (a + b);
                if (c.visibility(light, m, y) < 0.9) {
                    a = m;
                } else {
                    b = m;
                }
            }
            width[i] = 0.5 * (a + b) - l1;
            assertEquals(10.0, 0.5 * (l1 + 0.5 * (a + b)), 0.2, "50-%-Linie liegt auf der Kante x=10");
        }
        assertEquals(2.0, width[1] / width[0], 0.1);
        assertEquals(4.0, width[2] / width[0], 0.2);
        // Breite wächst linear mit dem Abstand hinter der Kante
        ShadowCaster2D.Light light = ShadowCaster2D.Light.directional(0, -1, 0.03);
        double near = edgeWidthDirectional(c, light, 20);
        double far = edgeWidthDirectional(c, light, 100);
        assertEquals(5.0, far / near, 0.1, "Halbbreite ∝ Abstand zur Silhouettenecke (10,0): 100/20 = 5");
    }

    /** Halbbreite der Penumbra auf der beleuchteten Seite (Linien 50 % und 90 %) bei Tiefe {@code y}. */
    private static double edgeWidthDirectional(ShadowCaster2D c, ShadowCaster2D.Light light, double y) {
        double[] lv = new double[2];
        double[] levels = {0.5, 0.9};
        for (int i = 0; i < 2; i++) {
            double a = 5;
            double b = 60;
            for (int k = 0; k < 80; k++) {
                double m = 0.5 * (a + b);
                if (c.visibility(light, m, y) < levels[i]) {
                    a = m;
                } else {
                    b = m;
                }
            }
            lv[i] = 0.5 * (a + b);
        }
        return lv[1] - lv[0];
    }

    @Test
    void hardShadowForZeroRadiusAndInteriorIsFullyShadowed() {
        ShadowCaster2D c = box();
        ShadowCaster2D.Light hard = ShadowCaster2D.Light.point(0, 0, 0);
        assertEquals(0.0, c.visibility(hard, 40, 100), 1e-12);
        assertEquals(1.0, c.visibility(hard, 120, 100), 1e-12);
        assertEquals(0.0, c.visibility(hard, 20, 45), 1e-12, "im Occluder");
        assertEquals(1.0, c.visibility(ShadowCaster2D.Light.point(20, 100, 10), 20.5, 100.5), 1e-12,
                "Empfänger in der Lichtscheibe");
    }

    @Test
    void multipleOccludersMergeTheirIntervalsAndConcaveInputIsRejected() {
        ShadowCaster2D c = new ShadowCaster2D()
                .addOccluder(-5, 40, 0, 40, 0, 45, -5, 45)
                .addOccluder(-3, 50, 3, 50, 3, 55, -3, 55);
        ShadowCaster2D.Light light = ShadowCaster2D.Light.point(0, 0, 2);
        double both = c.visibility(light, 0, 100);
        double firstOnly = new ShadowCaster2D().addOccluder(-5, 40, 0, 40, 0, 45, -5, 45).visibility(light, 0, 100);
        assertTrue(both <= firstOnly + 1e-12, "weiterer Occluder verdunkelt nie");
        assertEquals(2, c.occluderCount());
        assertThrows(IllegalArgumentException.class,
                () -> new ShadowCaster2D().addOccluder(0, 0, 10, 0, 5, 2, 10, 10, 0, 10));
        assertThrows(IllegalArgumentException.class, () -> new ShadowCaster2D().addOccluder(0, 0, 1, 1));
    }

    @Test
    void jumpFloodingMatchesBruteForceDistance() {
        ShadowCaster2D c = new ShadowCaster2D()
                .addOccluder(20, 20, 40, 22, 38, 40, 18, 36)
                .addOccluder(70, 60, 90, 60, 80, 90);
        int n = 128;
        double cell = 1.0;
        ShadowCaster2D.DistanceField f = c.buildDistanceField(n, n, cell);
        assertTrue(f.cellDistance(30, 30) < 0, "Occluder-Inneres: negativer Abstand");
        assertTrue(f.cellDistance(100, 10) > 0, "außerhalb: positiver Abstand");
        // Brute Force über alle belegten Zellen (Zellmittelpunkt in Polygon)
        boolean[] solid = new boolean[n * n];
        double[][] polys = {{20, 20, 40, 22, 38, 40, 18, 36}, {70, 60, 90, 60, 80, 90}};
        for (int y = 0; y < n; y++) {
            for (int x = 0; x < n; x++) {
                for (double[] p : polys) {
                    solid[y * n + x] |= inside(p, x + 0.5, y + 0.5);
                }
            }
        }
        int exact = 0;
        double worst = 0;
        for (int y = 0; y < n; y++) {
            for (int x = 0; x < n; x++) {
                boolean here = solid[y * n + x];
                double best = Double.MAX_VALUE;
                for (int sy = 0; sy < n; sy++) {
                    for (int sx = 0; sx < n; sx++) {
                        if (solid[sy * n + sx] != here) {
                            best = Math.min(best, Math.hypot(sx - x, sy - y));
                        }
                    }
                }
                double expected = (here ? -1 : 1) * (best - 0.5) * cell;
                double err = Math.abs(f.cellDistance(x, y) - expected);
                worst = Math.max(worst, err);
                if (err < 1e-4) {
                    exact++;
                }
            }
        }
        double share = (double) exact / (n * n);
        System.out.printf("[#1432] JFA(+1) vs. Brute Force: %.2f %% exakt, größter Fehler %.3f Zellen%n",
                share * 100, worst);
        assertTrue(share > 0.98, "JFA+1 ist für über 98 % der Zellen exakt: " + share);
        assertTrue(worst < 2.0, "größter Fehler unter 2 Zellen: " + worst);
    }

    private static boolean inside(double[] poly, double px, double py) {
        int n = poly.length / 2;
        double sign = 0;
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            double cross = (poly[2 * j] - poly[2 * i]) * (py - poly[2 * i + 1])
                    - (poly[2 * j + 1] - poly[2 * i + 1]) * (px - poly[2 * i]);
            if (cross != 0) {
                if (sign == 0) {
                    sign = Math.signum(cross);
                } else if (Math.signum(cross) != sign) {
                    return false;
                }
            }
        }
        return true;
    }

    @Test
    void raymarchedSoftShadowMatchesAnalyticShadowAndWidensWithRadius() {
        ShadowCaster2D c = new ShadowCaster2D().addOccluder(40, 30, 60, 30, 60, 40, 40, 40);
        ShadowCaster2D.DistanceField field = c.buildDistanceField(256, 256, 0.5);
        double[] width = new double[2];
        double[] radii = {2, 4};
        for (int r = 0; r < 2; r++) {
            ShadowCaster2D.Light light = ShadowCaster2D.Light.point(50, 5, radii[r]);
            double sumDiff = 0;
            int count = 0;
            double y = 90;
            double edge90 = Double.NaN;
            double edge10 = Double.NaN;
            for (double x = 20; x <= 100; x += 0.25) {
                double a = c.visibility(light, x, y);
                double m = c.raymarchedVisibility(field, light, x, y, 512);
                sumDiff += Math.abs(a - m);
                count++;
                if (x > 50 && Double.isNaN(edge10) && m > 0.1) {
                    edge10 = x;
                }
                if (x > 50 && Double.isNaN(edge90) && m > 0.9) {
                    edge90 = x;
                }
            }
            double mean = sumDiff / count;
            System.out.printf("[#1432] Raymarching vs. analytisch, R=%.0f: mittlere Abweichung %.3f%n",
                    radii[r], mean);
            assertTrue(mean < 0.08, "Raymarching nähert die analytische Lösung an: " + mean);
            width[r] = edge90 - edge10;
        }
        assertEquals(2.0, width[1] / width[0], 0.5, "Penumbra wächst mit dem Radius (Raymarching)");
        // an den Kanten: Raymarching ist im Occluder-Inneren und direkt dahinter dunkel
        ShadowCaster2D.Light light = ShadowCaster2D.Light.point(50, 5, 2);
        assertEquals(0.0, c.raymarchedVisibility(field, light, 50, 41, 512), 1e-9);
        assertEquals(1.0, c.raymarchedVisibility(field, light, 5, 60, 512), 1e-9);
    }

    @Test
    void randomReceiversStayWithinUnitRange() {
        ShadowCaster2D c = box();
        Random rnd = new Random(1432);
        for (int i = 0; i < 5000; i++) {
            ShadowCaster2D.Light light = rnd.nextBoolean()
                    ? ShadowCaster2D.Light.point(rnd.nextDouble() * 20 - 10, rnd.nextDouble() * 10,
                            rnd.nextDouble() * 5)
                    : ShadowCaster2D.Light.directional(rnd.nextDouble() - 0.5, -1, rnd.nextDouble() * 0.1);
            double v = c.visibility(light, rnd.nextDouble() * 200 - 50, rnd.nextDouble() * 200);
            assertTrue(v >= 0 && v <= 1 && !Double.isNaN(v), "Sichtbarkeit in [0,1]: " + v);
        }
    }
}
