package de.swfdtf.math;

/**
 * Eng anliegende, rotierte Bounding-Box (OBB) per Hauptachsenanalyse der Hülle ({@code #1747}).
 *
 * <p>Die Achsen sind die Eigenvektoren der flächengewichteten Kovarianz der Hüllendreiecke, also der Oberfläche und
 * nicht nur der Eckpunkte. Dadurch ist die Ausrichtung auch bei unregelmäßig verteilten Eckpunkten stabil. Die
 * Ausdehnung ergibt sich aus den Projektionen der Hüllenecken auf die drei Achsen.</p>
 *
 * @param center      Mittelpunkt der Box im Weltraum
 * @param axes        drei orthonormale Achsen als Einheitsvektoren
 * @param halfExtents halbe Kantenlängen entlang der drei Achsen
 */
public record OrientedBox3D(Vec3 center, Vec3[] axes, double[] halfExtents) {

    /**
     * Berechnet die OBB einer konvexen Hülle.
     *
     * @param hull konvexe Hülle
     * @return orientierte Box
     */
    public static OrientedBox3D fromHull(ConvexHull3D hull) {
        int faces = hull.faceCount();
        double totalArea = 0.0;
        Vec3 weighted = Vec3.ZERO;
        double[][] second = new double[3][3];
        for (int i = 0; i < faces; i++) {
            Vec3[] t = hull.triangle(i);
            double area = 0.5 * t[1].sub(t[0]).cross(t[2].sub(t[0])).length();
            Vec3 sum = t[0].add(t[1]).add(t[2]);
            totalArea += area;
            weighted = weighted.addScaled(sum, area / 3.0);
            accumulateSecondMoment(second, t, sum, area / 12.0);
        }
        Vec3 mean = weighted.scale(1.0 / totalArea);
        double[][] cov = new double[3][3];
        double[] m = {mean.x(), mean.y(), mean.z()};
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 3; c++) {
                cov[r][c] = second[r][c] / totalArea - m[r] * m[c];
            }
        }
        SymmetricEigen.Result eig = SymmetricEigen.decompose(cov);
        Vec3[] axes = {column(eig, 0), column(eig, 1), column(eig, 2)};
        double[] min = {Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY};
        double[] max = {Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY};
        for (int f = 0; f < faces; f++) {
            for (Vec3 corner : hull.triangle(f)) {
                for (int k = 0; k < 3; k++) {
                    double proj = corner.dot(axes[k]);
                    min[k] = Math.min(min[k], proj);
                    max[k] = Math.max(max[k], proj);
                }
            }
        }
        double[] half = new double[3];
        Vec3 center = Vec3.ZERO;
        for (int k = 0; k < 3; k++) {
            half[k] = 0.5 * (max[k] - min[k]);
            center = center.addScaled(axes[k], 0.5 * (max[k] + min[k]));
        }
        return new OrientedBox3D(center, axes, half);
    }

    /**
     * Volumen der Box.
     *
     * @return {@code 8 · hx · hy · hz}
     */
    public double volume() {
        return 8.0 * halfExtents[0] * halfExtents[1] * halfExtents[2];
    }

    /**
     * Addiert {@code (A/12)·(Σ vᵢvᵢᵀ + s·sᵀ)} für ein Dreieck mit Eckpunkten {@code vᵢ}, Summe {@code s} und Fläche
     * {@code A}; das ist das exakte Flächenintegral von {@code x·xᵀ} über das Dreieck.
     */
    private static void accumulateSecondMoment(double[][] acc, Vec3[] t, Vec3 sum, double factor) {
        double[] s = {sum.x(), sum.y(), sum.z()};
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 3; c++) {
                double corner = 0.0;
                for (Vec3 v : t) {
                    corner += component(v, r) * component(v, c);
                }
                acc[r][c] += factor * (corner + s[r] * s[c]);
            }
        }
    }

    private static double component(Vec3 v, int k) {
        return k == 0 ? v.x() : (k == 1 ? v.y() : v.z());
    }

    private static Vec3 column(SymmetricEigen.Result eig, int k) {
        double[][] m = eig.vectors();
        return new Vec3(m[0][k], m[1][k], m[2][k]);
    }
}
