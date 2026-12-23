package de.swfdtf.graphics;

import java.util.Arrays;
import java.util.Objects;

/**
 * FABRIK-Solver ({@code #1044}) für offene und verzweigte 2D-Gelenkketten (Tentakel, Arme, Seile).
 *
 * <p>Die Gelenke bilden einen Baum mit fester Wurzel (Gelenk 0); {@code parent[i] < i}. Segmentlängen ergeben sich
 * aus der Startgeometrie und bleiben erhalten. Ziele liegen an Blättern (Endeffektoren). Jede Iteration besteht aus
 * einem Backward-Pass (Blätter auf ihr Ziel, rückwärts zur Wurzel; an Verzweigungen wird der Mittelwert der
 * Kandidaten genommen) und einem Forward-Pass (Wurzel zurück an die Basis, vorwärts zu den Blättern).</p>
 *
 * <p>Bei unverzweigten Ketten ohne Gelenkschranken ist die letzte Iteration des Budgets eine Rückfalllösung:
 * konvergiert FABRIK bis dahin nicht (z. B. Ziele nahe der Wurzel oder an der Reichweitengrenze), wird die Kette als
 * Kreisbogen analytisch auf das Ziel gelegt. Mit Gelenkschranken ({@code #1080}) klemmt der Forward-Pass jeden
 * Winkel.</p>
 */
public final class FabrikSolver2D {

    /**
     * Ergebnis eines Solver-Laufs.
     *
     * @param iterations Anzahl ausgeführter Backward/Forward-Iterationen
     * @param converged  {@code true}, wenn alle Endeffektoren innerhalb der Toleranz liegen
     * @param maxError   größter Abstand eines Endeffektors zu seinem Ziel
     */
    public record Result(int iterations, boolean converged, double maxError) {
    }

    private final int count;
    private final int[] parent;
    private final double[] x;
    private final double[] y;
    private final double[] segment;
    private final boolean[] hasChild;
    private final double[] targetX;
    private final double[] targetY;
    private final boolean[] hasTarget;
    private final double[] accX;
    private final double[] accY;
    private final int[] accCount;
    private final double baseX;
    private final double baseY;
    private final HingeConstraint2D[] limits;
    private boolean constrained;

    /**
     * Erzeugt einen Baum aus Gelenkpositionen.
     *
     * @param jointX Gelenk-X (Kopie)
     * @param jointY Gelenk-Y (Kopie)
     * @param parent Elternindex je Gelenk ({@code parent[0] = -1}, sonst {@code parent[i] < i})
     * @throws IllegalArgumentException bei inkonsistenten Arrays oder Elternindizes
     */
    public FabrikSolver2D(double[] jointX, double[] jointY, int[] parent) {
        count = jointX.length;
        if (count < 2 || jointY.length != count || parent.length != count || parent[0] != -1) {
            throw new IllegalArgumentException("Mindestens zwei Gelenke, gleiche Array-Längen, parent[0] = -1");
        }
        this.parent = parent.clone();
        x = jointX.clone();
        y = jointY.clone();
        segment = new double[count];
        hasChild = new boolean[count];
        for (int i = 1; i < count; i++) {
            if (parent[i] < 0 || parent[i] >= i) {
                throw new IllegalArgumentException("parent[" + i + "] muss in [0, i) liegen");
            }
            segment[i] = Math.hypot(x[i] - x[parent[i]], y[i] - y[parent[i]]);
            hasChild[parent[i]] = true;
        }
        targetX = new double[count];
        targetY = new double[count];
        hasTarget = new boolean[count];
        accX = new double[count];
        accY = new double[count];
        accCount = new int[count];
        baseX = x[0];
        baseY = y[0];
        limits = new HingeConstraint2D[count];
    }

    /**
     * Erzeugt eine offene Kette (Gelenk {@code i} hängt an {@code i - 1}).
     *
     * @param jointX Gelenk-X
     * @param jointY Gelenk-Y
     * @return Solver
     */
    public static FabrikSolver2D chain(double[] jointX, double[] jointY) {
        int[] parent = new int[jointX.length];
        for (int i = 0; i < parent.length; i++) {
            parent[i] = i - 1;
        }
        return new FabrikSolver2D(jointX, jointY, parent);
    }

    /**
     * Setzt das Ziel eines Endeffektors.
     *
     * @param joint Blattgelenk
     * @param tx    Ziel-X
     * @param ty    Ziel-Y
     * @throws IllegalArgumentException wenn das Gelenk kein Blatt ist
     */
    public void setTarget(int joint, double tx, double ty) {
        if (joint < 1 || joint >= count || hasChild[joint]) {
            throw new IllegalArgumentException("Ziel nur an Blattgelenken: " + joint);
        }
        targetX[joint] = tx;
        targetY[joint] = ty;
        hasTarget[joint] = true;
    }

    /**
     * Begrenzt den Winkel des Segments {@code parent[joint] -> joint} relativ zum Elternsegment (bei Segmenten an der
     * Wurzel relativ zur X-Achse).
     *
     * @param joint      Gelenkindex ab 1
     * @param constraint Schranke
     * @throws IllegalArgumentException bei ungültigem Gelenkindex
     */
    public void setConstraint(int joint, HingeConstraint2D constraint) {
        if (joint < 1 || joint >= count) {
            throw new IllegalArgumentException("Ungültiges Gelenk: " + joint);
        }
        limits[joint] = Objects.requireNonNull(constraint, "constraint");
        constrained = true;
    }

    /**
     * Relativer Winkel des Segments {@code parent[joint] -> joint} zum Elternsegment.
     *
     * @param joint Gelenkindex ab 1
     * @return Winkel in Radiant in {@code (-pi, pi]}
     */
    public double jointAngle(int joint) {
        int p = parent[joint];
        double own = Math.atan2(y[joint] - y[p], x[joint] - x[p]);
        return HingeConstraint2D.wrap(own - parentDirection(p));
    }

    private double parentDirection(int p) {
        return p == 0 ? 0.0 : Math.atan2(y[p] - y[parent[p]], x[p] - x[parent[p]]);
    }

    /**
     * Anzahl der Gelenke.
     *
     * @return Anzahl
     */
    public int jointCount() {
        return count;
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
     * Länge des Segments zwischen Gelenk und Elterngelenk.
     *
     * @param joint Gelenkindex ab 1
     * @return Länge
     */
    public double segmentLength(int joint) {
        return segment[joint];
    }

    /**
     * Löst iterativ bis zur Konvergenzschwelle.
     *
     * @param tolerance     maximaler Endeffektor-Abstand zum Ziel
     * @param maxIterations Iterationsobergrenze
     * @return Ergebnis (bei unerreichbarem Ziel {@code converged = false})
     */
    public Result solve(double tolerance, int maxIterations) {
        int it = 0;
        if (constrained) {
            forward();
        }
        double err = maxError();
        int budget = arcEligible() ? maxIterations - 1 : maxIterations;
        while (err > tolerance && it < budget) {
            double before = checksum();
            backward();
            forward();
            it++;
            err = maxError();
            if (Math.abs(checksum() - before) < 1e-13) {
                break;
            }
        }
        if (err > tolerance && it < maxIterations && arcEligible() && seedArc()) {
            it++;
            err = maxError();
        }
        return new Result(it, err <= tolerance, err);
    }

    private boolean arcEligible() {
        if (constrained || !hasTarget[count - 1]) {
            return false;
        }
        for (int i = 1; i < count; i++) {
            if (parent[i] != i - 1) {
                return false;
            }
        }
        return true;
    }

    /** Legt die Kette mit konstantem Knickwinkel so, dass die Spitze das (erreichbare) Ziel trifft. */
    private boolean seedArc() {
        double dx = targetX[count - 1] - baseX;
        double dy = targetY[count - 1] - baseY;
        double distance = Math.hypot(dx, dy);
        double lo = 0.0;
        double hi = 2.0 * Math.PI / (count - 1);
        if (distance > chord(0.0)[0] || distance < chord(hi)[0]) {
            return false;
        }
        for (int i = 0; i < 80; i++) {
            double mid = (lo + hi) / 2.0;
            if (chord(mid)[0] > distance) {
                lo = mid;
            } else {
                hi = mid;
            }
        }
        // Auf der Seite der bisherigen Pose bleiben, damit die Kette nicht umschlägt.
        int middle = (count - 1) / 2;
        double side = dx * (y[middle] - baseY) - dy * (x[middle] - baseX);
        double bend = side > 0.0 ? -lo : lo;
        double angle = Math.atan2(dy, dx) - chord(bend)[1];
        for (int i = 1; i < count; i++) {
            double a = angle + (i - 1) * bend;
            x[i] = x[i - 1] + segment[i] * Math.cos(a);
            y[i] = y[i - 1] + segment[i] * Math.sin(a);
        }
        return true;
    }

    /** Länge und Richtung der Sehne eines Bogens mit dem Knickwinkel {@code bend}. */
    private double[] chord(double bend) {
        double sx = 0.0;
        double sy = 0.0;
        for (int i = 1; i < count; i++) {
            sx += segment[i] * Math.cos((i - 1) * bend);
            sy += segment[i] * Math.sin((i - 1) * bend);
        }
        return new double[] {Math.hypot(sx, sy), Math.atan2(sy, sx)};
    }

    private double checksum() {
        double s = 0.0;
        for (int i = 0; i < count; i++) {
            s += x[i] * (i + 1) + y[i] * (i + 2);
        }
        return s;
    }

    private double maxError() {
        double e = 0.0;
        for (int i = 1; i < count; i++) {
            if (hasTarget[i]) {
                e = Math.max(e, Math.hypot(x[i] - targetX[i], y[i] - targetY[i]));
            }
        }
        return e;
    }

    private void backward() {
        Arrays.fill(accCount, 0);
        for (int i = count - 1; i >= 1; i--) {
            if (hasTarget[i]) {
                x[i] = targetX[i];
                y[i] = targetY[i];
            } else if (accCount[i] > 0) {
                x[i] = accX[i] / accCount[i];
                y[i] = accY[i] / accCount[i];
            }
            int p = parent[i];
            double[] d = unit(x[p] - x[i], y[p] - y[i]);
            if (accCount[p] == 0) {
                accX[p] = 0.0;
                accY[p] = 0.0;
            }
            accX[p] += x[i] + d[0] * segment[i];
            accY[p] += y[i] + d[1] * segment[i];
            accCount[p]++;
        }
        x[0] = baseX;
        y[0] = baseY;
    }

    private void forward() {
        for (int i = 1; i < count; i++) {
            int p = parent[i];
            double[] d = unit(x[i] - x[p], y[i] - y[p]);
            if (limits[i] != null) {
                double base = parentDirection(p);
                double angle = base + limits[i].clamp(Math.atan2(d[1], d[0]) - base);
                d = new double[] {Math.cos(angle), Math.sin(angle)};
            }
            x[i] = x[p] + d[0] * segment[i];
            y[i] = y[p] + d[1] * segment[i];
        }
    }

    private static double[] unit(double dx, double dy) {
        double len = Math.hypot(dx, dy);
        if (len < 1e-12) {
            return new double[] {1.0, 0.0};
        }
        return new double[] {dx / len, dy / len};
    }
}
