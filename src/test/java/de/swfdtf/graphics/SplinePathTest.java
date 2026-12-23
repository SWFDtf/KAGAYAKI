package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanztests für {@code #1076}, {@code #1077} und {@code #1078}. */
class SplinePathTest {

    @Test
    void clampedKnotVectorHitsTheOuterControlPointsExactly() {
        double[] points = {1.0, 2.0, 4.0, 9.0, 7.0, -3.0, 11.0, 5.0};
        BSplinePath2D spline = new BSplinePath2D(points, 2, new double[] {0, 0, 0, 0.5, 1, 1, 1});
        assertArrayEquals(new double[] {1.0, 2.0}, spline.evaluate(0.0), 0.0);
        assertArrayEquals(new double[] {11.0, 5.0}, spline.evaluate(1.0), 0.0);
        assertArrayEquals(new double[] {5.5, 3.0}, spline.evaluate(0.5), 1e-12);
    }

    @Test
    void auditorReportsKinksAboveHalfADegreeAsG1Discontinuity() {
        PathSegment2D first = PathSegment2D.hermite(0, 0, 10, 0, 10, 0, 10, 0);
        for (double deg : new double[] {0.4, 0.6, 30.0}) {
            double dx = 10 * Math.cos(Math.toRadians(deg));
            double dy = 10 * Math.sin(Math.toRadians(deg));
            PathSegment2D second = PathSegment2D.bezier(10, 0, 10 + dx / 3, dy / 3, 16, 2, 20, 2);
            boolean kink = new SplinePathStitcher(List.of(first, second)).audit().stream()
                    .anyMatch(f -> f.kind() == SplinePathStitcher.Kind.G1_DISCONTINUITY);
            assertEquals(deg > 0.5, kink, "Winkel " + deg);
        }
        PathSegment2D gap = PathSegment2D.bezier(11, 0, 12, 0, 13, 0, 14, 0);
        assertEquals(SplinePathStitcher.Kind.G0_DISCONTINUITY,
                new SplinePathStitcher(List.of(first, gap)).audit().get(0).kind());
        PathSegment2D line = PathSegment2D.bezier(10, 0, 40.0 / 3, 0, 50.0 / 3, 0, 20, 0);
        assertTrue(new SplinePathStitcher(List.of(first, line)).audit().isEmpty());
    }

    @Test
    void threeZoneProfileReachesTheEndExactlyAtTheComputedDuration() {
        SpeedEnvelope envelope = new SpeedEnvelope(1000.0, List.of(new SpeedEnvelope.Zone(0.0, 0.3, 50.0),
                new SpeedEnvelope.Zone(0.3, 0.7, 200.0), new SpeedEnvelope.Zone(0.7, 1.0, 50.0)), 100.0);
        // Rampen je (200² - 50²) / 200 = 187,5 px in der schnellen Zone, Rest (25 px) mit 200 px/s
        double expected = 300.0 / 50 + 2 * 1.5 + 25.0 / 200 + 300.0 / 50;
        assertEquals(expected, envelope.totalDuration(), 1e-9);
        int steps = 200_000;
        double h = envelope.totalDuration() / steps;
        double distance = 0.0;
        for (int i = 0; i < steps; i++) {
            distance += envelope.speedAt((i + 0.5) * h) * h;
        }
        assertEquals(1.0, distance / 1000.0, 1e-6);
        assertEquals(1.0, envelope.positionAt(envelope.totalDuration()), 1e-12);
        assertTrue(envelope.positionAt(envelope.totalDuration() - 0.01) < 1.0);
    }
}
