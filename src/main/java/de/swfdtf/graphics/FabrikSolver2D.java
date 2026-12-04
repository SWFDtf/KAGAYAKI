package de.swfdtf.graphics;

import java.util.Arrays;

/**
 * FABRIK-Solver ({@code #1044}) für offene und verzweigte 2D-Gelenkketten (Tentakel, Arme, Seile).
 *
 * <p>Die Gelenke bilden einen Baum mit fester Wurzel (Gelenk 0); {@code parent[i] < i}. Segmentlängen ergeben sich
 * aus der Startgeometrie und bleiben erhalten. Ziele liegen an Blättern (Endeffektoren). Jede Iteration besteht aus
 * einem Backward-Pass (Blätter auf ihr Ziel, rückwärts zur Wurzel; an Verzweigungen wird der Mittelwert der
 * Kandidaten genommen) und einem Forward-Pass (Wurzel zurück an die Basis, vorwärts zu den Blättern).</p>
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
        double err = maxError();
        while (err > tolerance && it < maxIterations) {
            double before = checksum();
            backward();
            forward();
            it++;
            err = maxError();
            if (Math.abs(checksum() - before) < 1e-13) {
                break;
            }
        }
        return new Result(it, err <= tolerance, err);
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
