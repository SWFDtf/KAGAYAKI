package de.swfdtf.graphics;

import de.swfdtf.math.DollySpline;
import de.swfdtf.math.Vec3;

import java.util.Objects;

/**
 * Auto-Dolly ({@code #1659}): projiziert eine Zielposition auf den nächstgelegenen Punkt eines 3D-Dolly-Splines. Nach
 * der ersten (globalen) Suche wird nur in einem Fenster um die letzte Position gesucht, damit die Kamera in Kurven
 * nicht auf einen anderen Ast springt.
 */
public final class DollyCameraTracker {

    private static final int GLOBAL_SAMPLES = 512;
    private static final int LOCAL_SAMPLES = 32;

    private final DollySpline spline;
    private final double pathOffset;
    private final Vec3 cameraOffset;
    private final double window;
    private double distance = Double.NaN;

    /**
     * Erzeugt den Tracker.
     *
     * @param spline       3D-Schiene
     * @param pathOffset   Versatz entlang der Schiene (Bogenlänge; negativ = hinter dem Ziel)
     * @param cameraOffset Weltversatz vom Schienenpunkt zur Kamera
     * @param window       halbes Suchfenster in Bogenlänge je Aktualisierung
     * @throws IllegalArgumentException bei nicht-3D-Spline oder nicht positivem Fenster
     */
    public DollyCameraTracker(DollySpline spline, double pathOffset, Vec3 cameraOffset, double window) {
        this.spline = Objects.requireNonNull(spline, "spline");
        this.cameraOffset = Objects.requireNonNull(cameraOffset, "cameraOffset");
        if (spline.dimension() != 3 || !(window > 0.0)) {
            throw new IllegalArgumentException("Spline muss 3D und window positiv sein");
        }
        this.pathOffset = pathOffset;
        this.window = window;
    }

    /**
     * Liefert die Bogenlänge des zuletzt projizierten Zielpunkts.
     *
     * @return Bogenlänge; {@code NaN} vor der ersten Aktualisierung
     */
    public double distance() {
        return distance;
    }

    /**
     * Projiziert das Ziel und liefert die Kameraposition.
     *
     * @param target Zielposition
     * @return Kameraposition auf der Schiene plus Versatz
     */
    public Vec3 update(Vec3 target) {
        double length = spline.length();
        boolean first = Double.isNaN(distance);
        double low = first ? 0.0 : Math.max(0.0, distance - window);
        double high = first ? length : Math.min(length, distance + window);
        int samples = first ? GLOBAL_SAMPLES : LOCAL_SAMPLES;
        double step = (high - low) / samples;
        double best = low;
        double bestSq = Double.MAX_VALUE;
        for (int i = 0; i <= samples; i++) {
            double s = low + i * step;
            double sq = point(s).sub(target).lengthSquared();
            if (sq < bestSq) {
                bestSq = sq;
                best = s;
            }
        }
        double a = Math.max(low, best - step);
        double b = Math.min(high, best + step);
        for (int i = 0; i < 60; i++) {
            double m1 = a + (b - a) / 3.0;
            double m2 = b - (b - a) / 3.0;
            if (point(m1).sub(target).lengthSquared() < point(m2).sub(target).lengthSquared()) {
                b = m2;
            } else {
                a = m1;
            }
        }
        distance = 0.5 * (a + b);
        return point(Math.max(0.0, Math.min(length, distance + pathOffset))).add(cameraOffset);
    }

    private Vec3 point(double s) {
        double[] p = spline.positionAtDistance(s, new double[3]);
        return new Vec3(p[0], p[1], p[2]);
    }
}
