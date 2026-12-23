package de.swfdtf.graphics;

import java.util.Objects;

/**
 * CCD-IK-Solver (Cyclic Coordinate Descent) für offene 2D-Ketten mit Winkel-Dämpfung ({@code #1079}) und
 * Gelenkschranken ({@code #1080}).
 *
 * <p>Jede Iteration dreht die Gelenke vom Endeffektor zur Wurzel in Richtung Ziel, je Gelenk um höchstens
 * {@code maxStepDeg}. Zusätzlich ändert sich jedes Gelenk je {@link #solve}-Aufruf (also je Frame) insgesamt um
 * höchstens {@code maxDeltaDeg}: springt das Ziel über die Gelenkachse, dreht die Kette weich nach, statt um 180°
 * umzuschlagen.</p>
 */
public final class CcdIkSolver2D {

    /**
     * Ergebnis eines Solver-Laufs.
     *
     * @param iterations ausgeführte Iterationen
     * @param converged  {@code true}, wenn die Spitze innerhalb der Toleranz liegt
     * @param error      Abstand der Spitze zum Ziel
     */
    public record Result(int iterations, boolean converged, double error) {
    }

    private final int segments;
    private final double baseX;
    private final double baseY;
    private final double[] length;
    private final double[] angle;
    private final double[] x;
    private final double[] y;
    private final HingeConstraint2D[] limits;
    private final double maxStep;
    private final double maxDelta;

    /**
     * Erzeugt eine Kette aus Gelenkpositionen.
     *
     * @param jointX      Gelenk-X, Index 0 ist die feste Wurzel
     * @param jointY      Gelenk-Y
     * @param maxStepDeg  größter Drehwinkel je Gelenk und Iteration in Grad (positiv)
     * @param maxDeltaDeg größte Gesamtänderung je Gelenk und Aufruf in Grad (positiv)
     * @throws IllegalArgumentException bei weniger als zwei Gelenken oder nicht positiven Winkeln
     */
    public CcdIkSolver2D(double[] jointX, double[] jointY, double maxStepDeg, double maxDeltaDeg) {
        if (jointX.length < 2 || jointY.length != jointX.length || !(maxStepDeg > 0.0) || !(maxDeltaDeg > 0.0)) {
            throw new IllegalArgumentException("Mindestens zwei Gelenke und positive Winkel erforderlich");
        }
        segments = jointX.length - 1;
        baseX = jointX[0];
        baseY = jointY[0];
        x = jointX.clone();
        y = jointY.clone();
        length = new double[segments];
        angle = new double[segments];
        limits = new HingeConstraint2D[segments];
        double previous = 0.0;
        for (int i = 0; i < segments; i++) {
            double dx = jointX[i + 1] - jointX[i];
            double dy = jointY[i + 1] - jointY[i];
            length[i] = Math.hypot(dx, dy);
            double absolute = Math.atan2(dy, dx);
            angle[i] = HingeConstraint2D.wrap(absolute - previous);
            previous = absolute;
        }
        maxStep = Math.toRadians(maxStepDeg);
        maxDelta = Math.toRadians(maxDeltaDeg);
    }

    /**
     * Begrenzt das Gelenk eines Segments; die Stellung wird sofort gültig gemacht.
     *
     * @param joint      Endgelenk des Segments ab 1
     * @param constraint Schranke relativ zum Elternsegment
     */
    public void setConstraint(int joint, HingeConstraint2D constraint) {
        limits[joint - 1] = Objects.requireNonNull(constraint, "constraint");
        angle[joint - 1] = constraint.clamp(angle[joint - 1]);
        forward();
    }

    /**
     * Relativer Winkel des Segments, das in {@code joint} endet.
     *
     * @param joint Gelenkindex ab 1
     * @return Winkel in Radiant
     */
    public double jointAngle(int joint) {
        return angle[joint - 1];
    }

    /**
     * X eines Gelenks.
     *
     * @param joint Gelenkindex
     * @return X
     */
    public double x(int joint) {
        return x[joint];
    }

    /**
     * Y eines Gelenks.
     *
     * @param joint Gelenkindex
     * @return Y
     */
    public double y(int joint) {
        return y[joint];
    }

    /**
     * Führt die Kette an das Ziel heran.
     *
     * @param tx            Ziel-X
     * @param ty            Ziel-Y
     * @param tolerance     zulässiger Abstand der Spitze
     * @param maxIterations Iterationsobergrenze
     * @return Ergebnis
     */
    public Result solve(double tx, double ty, double tolerance, int maxIterations) {
        double[] start = angle.clone();
        int iterations = 0;
        double error = Math.hypot(x[segments] - tx, y[segments] - ty);
        while (error > tolerance && iterations < maxIterations) {
            for (int j = segments - 1; j >= 0; j--) {
                double turn = HingeConstraint2D.wrap(Math.atan2(ty - y[j], tx - x[j])
                        - Math.atan2(y[segments] - y[j], x[segments] - x[j]));
                double next = angle[j] + Math.max(-maxStep, Math.min(maxStep, turn));
                double total = HingeConstraint2D.wrap(next - start[j]);
                next = start[j] + Math.max(-maxDelta, Math.min(maxDelta, total));
                angle[j] = limits[j] == null ? HingeConstraint2D.wrap(next) : limits[j].clamp(next);
                forward();
            }
            iterations++;
            error = Math.hypot(x[segments] - tx, y[segments] - ty);
        }
        return new Result(iterations, error <= tolerance, error);
    }

    private void forward() {
        double absolute = 0.0;
        x[0] = baseX;
        y[0] = baseY;
        for (int i = 0; i < segments; i++) {
            absolute += angle[i];
            x[i + 1] = x[i] + length[i] * Math.cos(absolute);
            y[i + 1] = y[i] + length[i] * Math.sin(absolute);
        }
    }
}
