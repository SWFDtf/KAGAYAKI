package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.List;

/**
 * Verknüpft gemischte Bezier-, Hermite- und B-Spline-Segmente zu einer Bahn und prüft die Übergänge
 * ({@code #1077}).
 */
public final class SplinePathStitcher {

    private static final double GAP_EPS = 1.0e-6;
    private static final double MAX_ANGLE_DEG = 0.5;
    private static final double C2_EPS = 1.0e-6;

    /** Art eines Stetigkeitsbruchs. */
    public enum Kind {
        /** Die Segmente berühren sich nicht. */
        G0_DISCONTINUITY,
        /** Die Tangentenrichtungen weichen um mehr als 0,5° ab. */
        G1_DISCONTINUITY,
        /** Die zweiten Ableitungen weichen ab. */
        C2_DISCONTINUITY
    }

    /**
     * Befund an einer Segmentgrenze.
     *
     * @param joint Grenze zwischen Segment {@code joint} und {@code joint + 1}
     * @param kind  Art
     * @param value Lücke (G0), Winkel in Grad (G1) oder Betrag der Differenz (C2)
     */
    public record Finding(int joint, Kind kind, double value) {
    }

    private final List<PathSegment2D> segments;

    /**
     * Erzeugt eine Bahn.
     *
     * @param segments Segmente in Laufrichtung (mindestens eines)
     * @throws IllegalArgumentException bei leerer Liste
     */
    public SplinePathStitcher(List<PathSegment2D> segments) {
        if (segments.isEmpty()) {
            throw new IllegalArgumentException("Mindestens ein Segment erforderlich");
        }
        this.segments = List.copyOf(segments);
    }

    /**
     * Punkt der Gesamtbahn; jedes Segment belegt den gleichen Parameteranteil.
     *
     * @param t Parameter in {@code [0, 1]}
     * @return {@code {x, y}}
     */
    public double[] point(double t) {
        double scaled = Math.max(0.0, Math.min(1.0, t)) * segments.size();
        int i = Math.min(segments.size() - 1, (int) scaled);
        return segments.get(i).point(scaled - i);
    }

    /**
     * Prüft alle Segmentgrenzen. Ein G0-Bruch überdeckt die höheren Stufen derselben Grenze, ein G1-Bruch den
     * C2-Befund.
     *
     * @return Befunde in Bahnreihenfolge
     */
    public List<Finding> audit() {
        List<Finding> findings = new ArrayList<>();
        for (int i = 0; i + 1 < segments.size(); i++) {
            PathSegment2D a = segments.get(i);
            PathSegment2D b = segments.get(i + 1);
            double[] end = a.point(1.0);
            double[] start = b.point(0.0);
            double gap = Math.hypot(end[0] - start[0], end[1] - start[1]);
            if (gap > GAP_EPS) {
                findings.add(new Finding(i, Kind.G0_DISCONTINUITY, gap));
                continue;
            }
            double[] in = tangent(a, 1.0, 1.0 - 1.0e-6);
            double[] out = tangent(b, 0.0, 1.0e-6);
            double angle = Math.toDegrees(Math.abs(Math.atan2(in[0] * out[1] - in[1] * out[0],
                    in[0] * out[0] + in[1] * out[1])));
            if (angle > MAX_ANGLE_DEG) {
                findings.add(new Finding(i, Kind.G1_DISCONTINUITY, angle));
                continue;
            }
            double[] ca = a.secondDerivative(1.0);
            double[] cb = b.secondDerivative(0.0);
            double diff = Math.hypot(ca[0] - cb[0], ca[1] - cb[1]);
            if (diff > C2_EPS * Math.max(1.0, Math.hypot(ca[0], ca[1]))) {
                findings.add(new Finding(i, Kind.C2_DISCONTINUITY, diff));
            }
        }
        return findings;
    }

    /** Ableitung am Rand, bei verschwindender Ableitung die Sehne zum Nachbarpunkt. */
    private static double[] tangent(PathSegment2D segment, double at, double near) {
        double[] d = segment.derivative(at);
        if (Math.hypot(d[0], d[1]) > 1.0e-9) {
            return d;
        }
        double[] p = segment.point(at);
        double[] q = segment.point(near);
        double sign = at > near ? 1.0 : -1.0;
        return new double[] {sign * (p[0] - q[0]), sign * (p[1] - q[1])};
    }
}
