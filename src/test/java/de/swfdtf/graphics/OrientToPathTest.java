package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft {@link OrientToPath} gegen das Akzeptanzkriterium von {@code #1049}. */
class OrientToPathTest {

    private static final double DT = 1.0 / 60.0;

    private static double[] oval(int n, double a, double b) {
        double[] pts = new double[n * 2];
        for (int i = 0; i < n; i++) {
            double t = 2.0 * Math.PI * i / n;
            pts[2 * i] = a * Math.cos(t);
            pts[2 * i + 1] = b * Math.sin(t);
        }
        return pts;
    }

    @Test
    void spriteOnClosedOvalSweeps360DegreesWithoutAngleJumpAtSeam() {
        OrientToPath.ClosedPath path = OrientToPath.closedLoop(oval(16, 300.0, 150.0));
        OrientToPath orient = new OrientToPath(path.spline(), 0.0, 0.0, 0.0, 0.0);
        double uSpeed = path.period() / 4.0; // eine Runde in 4 s, zwei Runden werden durchlaufen
        double prevUnwrapped = Double.NaN;
        double prevNorm = Double.NaN;
        double prevNaive = Double.NaN;
        double first = Double.NaN;
        double maxStep = 0.0;
        double maxNaiveStep = 0.0;
        double minNorm = 360.0;
        double maxNorm = 0.0;
        int frames = (int) Math.round(8.0 / DT);
        for (int i = 0; i < frames; i++) {
            double u = path.wrap(path.uStart() + uSpeed * i * DT);
            OrientToPath.Pose pose = orient.update(u, DT);
            double naive = orient.tangentAngleDeg(u);
            if (!Double.isNaN(prevUnwrapped)) {
                maxStep = Math.max(maxStep, Math.abs(pose.angleDeg() - prevUnwrapped));
                double circ = Math.abs(OrientToPath.shortestDelta(pose.normalizedDeg() - prevNorm));
                assertTrue(circ < 10.0, "Winkelsprung " + circ);
                maxNaiveStep = Math.max(maxNaiveStep, Math.abs(naive - prevNaive));
            } else {
                first = pose.angleDeg();
            }
            prevUnwrapped = pose.angleDeg();
            prevNorm = pose.normalizedDeg();
            prevNaive = naive;
            minNorm = Math.min(minNorm, pose.normalizedDeg());
            maxNorm = Math.max(maxNorm, pose.normalizedDeg());
        }
        assertTrue(maxStep < 10.0, "größter Einzelschritt " + maxStep);
        assertTrue(maxNaiveStep > 180.0, "ungeglätteter atan2-Winkel springt an der Nahtstelle");
        assertEquals(720.0, prevUnwrapped - first, 10.0, "zwei volle Umläufe entfaltet");
        assertTrue(minNorm < 5.0 && maxNorm > 355.0, "normalisierter Winkel deckt 0..360 ab");
    }

    @Test
    void tangentIsContinuousAcrossLoopSeam() {
        OrientToPath.ClosedPath path = OrientToPath.closedLoop(oval(12, 100.0, 60.0));
        OrientToPath orient = new OrientToPath(path.spline(), 0.0, 0.0, 0.0, 0.0);
        double atStart = orient.tangentAngleDeg(path.uStart());
        double atEnd = orient.tangentAngleDeg(path.uEnd());
        assertEquals(0.0, OrientToPath.shortestDelta(atStart - atEnd), 1.0e-9);
    }

    @Test
    void angleOffsetShiftsOrientationAndSmoothingLagsBehindTangent() {
        OrientToPath.ClosedPath path = OrientToPath.closedLoop(oval(16, 200.0, 200.0));
        OrientToPath exact = new OrientToPath(path.spline(), -90.0, 0.0, 0.0, 0.0);
        OrientToPath smooth = new OrientToPath(path.spline(), -90.0, 0.0, 0.0, 0.2);
        double u0 = path.uStart();
        double expected = exact.tangentAngleDeg(u0) - 90.0;
        assertEquals(expected, exact.update(u0, DT).angleDeg(), 1.0e-9);
        smooth.update(u0, DT);
        double u1 = u0 + path.period() / 4.0; // Tangente um 90° gedreht
        double target = exact.tangentAngleDeg(u1) - 90.0;
        double lagged = smooth.update(u1, DT).angleDeg();
        double start = expected;
        assertTrue(lagged > start && lagged < start + OrientToPath.shortestDelta(target - start),
                "Glättung bleibt zwischen Start und Ziel");
        double last = lagged;
        for (int i = 0; i < 300; i++) {
            last = smooth.update(u1, DT).angleDeg();
        }
        assertEquals(start + OrientToPath.shortestDelta(target - start), last, 0.01);
    }

    @Test
    void bankingFollowsCurvatureSignAndIsClamped() {
        OrientToPath.ClosedPath path = OrientToPath.closedLoop(oval(24, 100.0, 100.0));
        OrientToPath left = new OrientToPath(path.spline(), 0.0, 3000.0, 25.0, 0.0);
        double bank = left.update(path.uStart() + path.period() * 0.3, DT).bankDeg();
        assertTrue(bank > 0.0 && bank <= 25.0, "Linkskurve (gegen den Uhrzeigersinn) = positives Banking");
        OrientToPath none = new OrientToPath(path.spline(), 0.0, 0.0, 25.0, 0.0);
        assertEquals(0.0, none.update(path.uStart(), DT).bankDeg(), 0.0);
        OrientToPath strong = new OrientToPath(path.spline(), 0.0, 1.0e9, 25.0, 0.0);
        assertEquals(25.0, strong.update(path.uStart(), DT).bankDeg(), 1.0e-9);
    }
}
