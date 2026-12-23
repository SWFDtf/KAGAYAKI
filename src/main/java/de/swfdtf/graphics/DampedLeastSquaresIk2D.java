package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Damped-Least-Squares-IK für verzweigte {@link Skeleton2D}-Rigs mit mehreren Zielen ({@code #1135}). Je Iteration
 * wird {@code (J·Jᵀ + λ²I)·y = e} über alle Effektoren gemeinsam gelöst und {@code Δθ = Jᵀ·y} angewandt; Fehler und
 * Winkelschritt sind begrenzt. Effektor ist die Knochenspitze, bewegt werden alle Vorfahren samt Knochen selbst.
 */
public final class DampedLeastSquaresIk2D {

    private static final double BEND_BIAS = 1e-3;

    private final Skeleton2D skeleton;
    private final Map<BoneNode2D, double[]> targets = new LinkedHashMap<>();
    private final double damping;
    private final double maxError;
    private final double maxStep;

    /**
     * Erzeugt den Solver.
     *
     * @param skeleton Rig
     * @param damping Dämpfung λ in Längeneinheiten (größer = ruhiger)
     * @param maxError größter je Iteration verarbeiteter Zielabstand
     * @param maxStep größte Winkeländerung je Gelenk und Iteration in rad
     */
    public DampedLeastSquaresIk2D(Skeleton2D skeleton, double damping, double maxError, double maxStep) {
        if (!(damping > 0) || !(maxError > 0) || !(maxStep > 0)) {
            throw new IllegalArgumentException("Parameter müssen positiv sein");
        }
        this.skeleton = skeleton;
        this.damping = damping;
        this.maxError = maxError;
        this.maxStep = maxStep;
    }

    /**
     * Setzt das Ziel eines Effektors.
     *
     * @param effector Knochen, dessen Spitze das Ziel anfährt
     * @param x Ziel X
     * @param y Ziel Y
     */
    public void setTarget(BoneNode2D effector, double x, double y) {
        targets.put(effector, new double[] {x, y});
    }

    /**
     * Führt Iterationen ausgehend von der aktuellen Pose aus.
     *
     * @param iterations Anzahl
     * @return größter Restabstand
     */
    public double solve(int iterations) {
        List<BoneNode2D> joints = skeleton.topologicalOrder();
        int m = targets.size() * 2;
        int n = joints.size();
        for (int iteration = 0; iteration < iterations; iteration++) {
            skeleton.update();
            double[][] jacobian = new double[m][n];
            double[] error = new double[m];
            int row = 0;
            for (Map.Entry<BoneNode2D, double[]> target : targets.entrySet()) {
                BoneNode2D end = target.getKey();
                double ex = target.getValue()[0] - end.tipX();
                double ey = target.getValue()[1] - end.tipY();
                double len = Math.hypot(ex, ey);
                double scale = len > maxError ? maxError / len : 1.0;
                error[row] = ex * scale;
                error[row + 1] = ey * scale;
                List<BoneNode2D> chain = new ArrayList<>();
                for (BoneNode2D b = end; b != null; b = b.parent()) {
                    chain.add(b);
                }
                for (BoneNode2D b : chain) {
                    int j = joints.indexOf(b);
                    jacobian[row][j] = -(end.tipY() - b.worldY());
                    jacobian[row + 1][j] = end.tipX() - b.worldX();
                }
                bendIfSingular(chain, end, ex, ey);
                row += 2;
            }
            double[][] a = new double[m][m + 1];
            for (int i = 0; i < m; i++) {
                for (int k = 0; k < m; k++) {
                    for (int j = 0; j < n; j++) {
                        a[i][k] += jacobian[i][j] * jacobian[k][j];
                    }
                }
                a[i][i] += damping * damping;
                a[i][m] = error[i];
            }
            double[] y = solveSpd(a);
            for (int j = 0; j < n; j++) {
                double delta = 0;
                for (int i = 0; i < m; i++) {
                    delta += jacobian[i][j] * y[i];
                }
                delta = Math.max(-maxStep, Math.min(maxStep, delta));
                joints.get(j).setRotation(joints.get(j).rotation() + delta);
            }
        }
        skeleton.update();
        double worst = 0;
        for (Map.Entry<BoneNode2D, double[]> t : targets.entrySet()) {
            worst = Math.max(worst,
                    Math.hypot(t.getValue()[0] - t.getKey().tipX(), t.getValue()[1] - t.getKey().tipY()));
        }
        return worst;
    }

    /**
     * Eine gestreckte Kette mit kollinearem Ziel innerhalb der Reichweite hat keinen Gradienten: kleiner,
     * deterministischer Knick im Effektorknochen.
     */
    private static void bendIfSingular(List<BoneNode2D> chain, BoneNode2D end, double ex, double ey) {
        if (chain.size() < 2 || Math.hypot(ex, ey) < 1e-3) {
            return;
        }
        BoneNode2D root = chain.get(chain.size() - 1);
        double dx = end.tipX() - root.worldX();
        double dy = end.tipY() - root.worldY();
        double cross = Math.abs(dx * ey - dy * ex);
        boolean straight = Math.abs(end.rotation()) < BEND_BIAS;
        if (straight && cross < 1e-9 && dx * ex + dy * ey < 0) {
            end.setRotation(end.rotation() + BEND_BIAS * 10);
        }
    }

    /** Gauß ohne Pivotsuche; die Matrix ist durch die Dämpfung positiv definit. */
    private static double[] solveSpd(double[][] a) {
        int m = a.length;
        for (int c = 0; c < m; c++) {
            for (int r = c + 1; r < m; r++) {
                double f = a[r][c] / a[c][c];
                for (int k = c; k <= m; k++) {
                    a[r][k] -= f * a[c][k];
                }
            }
        }
        double[] x = new double[m];
        for (int r = m - 1; r >= 0; r--) {
            double sum = a[r][m];
            for (int k = r + 1; k < m; k++) {
                sum -= a[r][k] * x[k];
            }
            x[r] = sum / a[r][r];
        }
        return x;
    }
}
