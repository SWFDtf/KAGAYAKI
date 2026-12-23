package de.swfdtf.graphics;

/**
 * Zielgenaue 2D-IK ({@code #1484}) für Arme, Beine und Blicke: zwei Knochen analytisch über {@link TwoBoneIk2D},
 * längere Ketten mit {@link FabrikSolver2D} in höchstens {@value #MAX_ITERATIONS} Iterationen. Konvergiert FABRIK
 * nicht (Ziele nahe der Wurzel oder an der Reichweitengrenze), wird die Kette analytisch Knochen für Knochen
 * aufgebaut; das trifft jedes erreichbare Ziel exakt.
 */
public final class InverseKinematics2D {

    /** Iterationsobergrenze. */
    public static final int MAX_ITERATIONS = 4;

    private static final double TOLERANCE = 0.05;

    /**
     * Gelöste Pose.
     *
     * @param x          X der Gelenke, Index 0 ist die Wurzel
     * @param y          Y der Gelenke
     * @param iterations verbrauchte Iterationen (0 bei analytischer Zwei-Knochen-Lösung)
     * @param reached    {@code true}, wenn die Kettenspitze auf unter 0,1 px am Ziel liegt
     */
    public record Pose(double[] x, double[] y, int iterations, boolean reached) {
    }

    private InverseKinematics2D() {
    }

    /**
     * Löst eine Kette mit den Knochenlängen {@code lengths} auf ein Ziel (Mauszeiger, Item, Terrainhöhe).
     *
     * @param rootX    Wurzel-X
     * @param rootY    Wurzel-Y
     * @param lengths  Knochenlängen in Pixeln, mindestens zwei, alle positiv
     * @param targetX  Ziel-X
     * @param targetY  Ziel-Y
     * @param bendSign {@code +1} oder {@code -1}: Beugerichtung
     * @return Pose
     * @throws IllegalArgumentException bei weniger als zwei Knochen oder nicht positiven Längen
     */
    public static Pose solve(double rootX, double rootY, double[] lengths, double targetX, double targetY,
                             int bendSign) {
        if (lengths.length < 2) {
            throw new IllegalArgumentException("mindestens zwei Knochen erwartet");
        }
        for (double length : lengths) {
            if (!(length > 0.0)) {
                throw new IllegalArgumentException("Knochenlängen müssen positiv sein");
            }
        }
        int n = lengths.length;
        double[] x = new double[n + 1];
        double[] y = new double[n + 1];
        x[0] = rootX;
        y[0] = rootY;
        if (n == 2) {
            TwoBoneIk2D.Solution s = TwoBoneIk2D.solve(rootX, rootY, lengths[0], lengths[1], targetX, targetY,
                    bendSign);
            x[1] = s.jointX();
            y[1] = s.jointY();
            x[2] = s.endX();
            y[2] = s.endY();
            return new Pose(x, y, 0, reached(x, y, targetX, targetY));
        }
        // Leicht gebeugte Startpose, damit FABRIK nicht kollinear festhängt.
        double angle = aim(rootX, rootY, targetX, targetY) + (bendSign < 0 ? -0.3 : 0.3);
        double bend = (bendSign < 0 ? 0.6 : -0.6) / (n - 1);
        for (int i = 1; i <= n; i++) {
            x[i] = x[i - 1] + lengths[i - 1] * Math.cos(angle);
            y[i] = y[i - 1] + lengths[i - 1] * Math.sin(angle);
            angle += bend;
        }
        FabrikSolver2D fabrik = FabrikSolver2D.chain(x, y);
        fabrik.setTarget(n, targetX, targetY);
        FabrikSolver2D.Result result = fabrik.solve(TOLERANCE, MAX_ITERATIONS);
        if (result.converged()) {
            for (int i = 1; i <= n; i++) {
                x[i] = fabrik.x(i);
                y[i] = fabrik.y(i);
            }
        } else {
            fold(x, y, lengths, targetX, targetY, bendSign);
        }
        return new Pose(x, y, result.iterations(), reached(x, y, targetX, targetY));
    }

    /**
     * Richtwinkel für Blick oder Einzelknochen.
     *
     * @param rootX   Ursprung X
     * @param rootY   Ursprung Y
     * @param targetX Ziel X
     * @param targetY Ziel Y
     * @return Winkel in Radiant ({@code atan2})
     */
    public static double aim(double rootX, double rootY, double targetX, double targetY) {
        return Math.atan2(targetY - rootY, targetX - rootX);
    }

    /** Setzt jedes Gelenk so, dass der Restabstand im Reichweitenring der übrigen Knochen liegt. */
    private static void fold(double[] x, double[] y, double[] lengths, double tx, double ty, int bendSign) {
        int n = lengths.length;
        for (int i = 0; i < n - 1; i++) {
            double sum = 0.0;
            double longest = 0.0;
            for (int k = i + 1; k < n; k++) {
                sum += lengths[k];
                longest = Math.max(longest, lengths[k]);
            }
            double distance = Math.hypot(tx - x[i], ty - y[i]);
            double low = Math.max(Math.max(0.0, 2.0 * longest - sum), Math.abs(distance - lengths[i]));
            double high = Math.min(sum, distance + lengths[i]);
            double preferred = distance * sum / (sum + lengths[i]);
            double rest = Math.max(Math.min(preferred, high), Math.min(low, high));
            TwoBoneIk2D.Solution s = TwoBoneIk2D.solve(x[i], y[i], lengths[i], Math.max(rest, 1e-9), tx, ty, bendSign);
            x[i + 1] = s.jointX();
            y[i + 1] = s.jointY();
        }
        double angle = aim(x[n - 1], y[n - 1], tx, ty);
        x[n] = x[n - 1] + lengths[n - 1] * Math.cos(angle);
        y[n] = y[n - 1] + lengths[n - 1] * Math.sin(angle);
    }

    private static boolean reached(double[] x, double[] y, double tx, double ty) {
        return Math.hypot(x[x.length - 1] - tx, y[y.length - 1] - ty) < 0.1;
    }
}
