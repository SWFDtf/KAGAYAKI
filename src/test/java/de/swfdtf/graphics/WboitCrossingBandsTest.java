package de.swfdtf.graphics;

import de.swfdtf.graphics.WboitPass.Accumulator;
import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1650}: Sich kreuzende transparente Bänder zeigen über alle 360°-Kamerawinkel keine Sprungwechsel in
 * der Deckkraft. Die Kamera umkreist zwei sich schneidende Bänder in 1°-Schritten; je Winkel werden mehrere
 * Sondenstrahlen exakt gegen beide Bänder geschnitten und mit {@link WboitPass.Accumulator} (reihenfolgeunabhängig)
 * aufgelöst. Als Negativkontrolle dient ein Verfahren, bei dem nur das nächste Fragment zählt (Tiefenschreiben).
 */
class WboitCrossingBandsTest {

    private static final double TILT = Math.toRadians(20.0);
    private static final double RADIUS = 8.0;
    private static final double ELEVATION = Math.toRadians(45.0);

    /** Band als Parallelogramm {@code origin + s·u + t·v}, {@code s,t ∈ [−1, 1]}. */
    private record Band(Vector3d origin, Vector3d u, Vector3d v, float r, float g, float b, float a) {

        /** Schnitt des Strahls mit dem Band: Parameter {@code t} oder {@code NaN}. */
        double hit(Vector3d eye, Vector3d dir) {
            Vector3d n = new Vector3d(u).cross(v);
            double denom = n.dot(dir);
            if (Math.abs(denom) < 1e-12) {
                return Double.NaN;
            }
            double t = n.dot(new Vector3d(origin).sub(eye)) / denom;
            Vector3d p = new Vector3d(eye).fma(t, dir).sub(origin);
            // p = s*u + t2*v  -> Koeffizienten über Gram-Matrix
            double uu = u.dot(u);
            double uv = u.dot(v);
            double vv = v.dot(v);
            double pu = p.dot(u);
            double pv = p.dot(v);
            double det = uu * vv - uv * uv;
            double s = (pu * vv - pv * uv) / det;
            double t2 = (pv * uu - pu * uv) / det;
            return Math.abs(s) <= 1.0 && Math.abs(t2) <= 1.0 && t > 0 ? t : Double.NaN;
        }
    }

    private static Band[] bands() {
        // Band A: fast horizontal, um die X-Achse gekippt; Band B: fast horizontal, um die Z-Achse gekippt.
        Band a = new Band(new Vector3d(0, 0, 0), new Vector3d(3, 0, 0),
                new Vector3d(0, Math.sin(TILT), Math.cos(TILT)).mul(1.8), 1f, 0.1f, 0.1f, 0.6f);
        Band b = new Band(new Vector3d(0, 0, 0.9), new Vector3d(0, 0, 3),
                new Vector3d(Math.cos(TILT), Math.sin(TILT), 0).mul(1.8), 0.1f, 0.2f, 1f, 0.6f);
        return new Band[]{a, b};
    }

    /** Probenpunkte nahe der Schnittlinie beider Bänder (knapp oberhalb, damit die Tiefenreihenfolge kippt). */
    private static double[][] probes() {
        Band[] b = bands();
        Vector3d line = new Vector3d(b[0].u()).cross(b[0].v()).cross(new Vector3d(b[1].u()).cross(b[1].v()))
                .normalize();
        double[][] out = new double[8][];
        int k = 0;
        for (double s : new double[]{-0.5, -0.2, 0.2, 0.5}) {
            for (double lift : new double[]{0.03, -0.03}) {
                out[k++] = new double[]{line.x * s, line.y * s + lift, line.z * s};
            }
        }
        return out;
    }

    private record Sample(double[] rgb, double opacity, boolean nearestIsA) {
    }

    private static Sample wboit(Band[] bands, Vector3d eye, Vector3d forward, double[] probe, boolean nearestOnly) {
        Vector3d dir = new Vector3d(probe[0], probe[1], probe[2]).sub(eye).normalize();
        double[] rgb = new double[3];
        boolean nearestIsA = true;
        double best = Double.MAX_VALUE;
        Accumulator acc = new Accumulator(1, 1);
        Accumulator accWhite = new Accumulator(1, 1);
        for (int i = 0; i < bands.length; i++) {
            double t = bands[i].hit(eye, dir);
            assertTrue(!Double.isNaN(t), "Sondenstrahl trifft Band " + i);
            float depth = (float) (t * dir.dot(forward));
            if (t < best) {
                best = t;
                nearestIsA = i == 0;
            }
            if (!nearestOnly) {
                acc.add(0, 0, bands[i].r(), bands[i].g(), bands[i].b(), bands[i].a(), depth);
                accWhite.add(0, 0, bands[i].r(), bands[i].g(), bands[i].b(), bands[i].a(), depth);
            }
        }
        if (nearestOnly) {
            Band n = nearestIsA ? bands[0] : bands[1];
            acc.add(0, 0, n.r(), n.g(), n.b(), n.a(), 8.0f);
            accWhite.add(0, 0, n.r(), n.g(), n.b(), n.a(), 8.0f);
        }
        float[] onGray = acc.resolve(new float[]{0.5f, 0.5f, 0.5f, 1f});
        float[] onWhite = accWhite.resolve(new float[]{1f, 1f, 1f, 1f});
        float[] onBlack = accWhite.resolve(new float[]{0f, 0f, 0f, 1f});
        for (int c = 0; c < 3; c++) {
            rgb[c] = onGray[c];
        }
        double opacity = 1.0 - (onWhite[1] - onBlack[1]);
        return new Sample(rgb, opacity, nearestIsA);
    }

    @Test
    void opacityAndColourStayContinuousOverAll360DegreesWhileNearestOnlyJumps() {
        Band[] bands = bands();
        double expectedOpacity = 1.0 - 0.4 * 0.4;
        double maxStepWboit = 0;
        double maxStepNearest = 0;
        double maxOpacityError = 0;
        int swaps = 0;
        double[][] probes = probes();
        for (double[] probe : probes) {
            double[] prevW = null;
            double[] prevN = null;
            boolean prevNearest = false;
            for (int deg = 0; deg <= 360; deg++) {
                double az = Math.toRadians(deg);
                Vector3d eye = new Vector3d(Math.sin(az) * Math.cos(ELEVATION), Math.sin(ELEVATION),
                        Math.cos(az) * Math.cos(ELEVATION)).mul(RADIUS);
                Vector3d forward = new Vector3d(eye).negate().normalize();
                Sample w = wboit(bands, eye, forward, probe, false);
                Sample n = wboit(bands, eye, forward, probe, true);
                maxOpacityError = Math.max(maxOpacityError, Math.abs(w.opacity() - expectedOpacity));
                if (prevW != null) {
                    for (int c = 0; c < 3; c++) {
                        maxStepWboit = Math.max(maxStepWboit, Math.abs(w.rgb()[c] - prevW[c]));
                        maxStepNearest = Math.max(maxStepNearest, Math.abs(n.rgb()[c] - prevN[c]));
                    }
                    if (n.nearestIsA() != prevNearest) {
                        swaps++;
                    }
                }
                prevW = w.rgb();
                prevN = n.rgb();
                prevNearest = n.nearestIsA();
            }
        }
        System.out.printf("[#1650] 360 Winkel x %d Sonden: max. Farbsprung je 1 Grad WBOIT %.4f, Nur-Naechstes %.4f, "
                + "Reihenfolgewechsel %d, max. Deckkraft-Abweichung %.2e%n", probes.length, maxStepWboit,
                maxStepNearest, swaps, maxOpacityError);
        assertTrue(swaps >= 2, "Negativkontrolle erreicht Tiefenreihenfolgewechsel: " + swaps);
        assertTrue(maxStepNearest > 0.1, "Nur-Nächstes springt: " + maxStepNearest);
        assertTrue(maxStepWboit < 0.02, "WBOIT ohne Sprung: " + maxStepWboit);
        assertEquals(0.0, maxOpacityError, 1e-5, "Deckkraft bleibt 1-(1-a1)(1-a2)");
    }
}
