package de.swfdtf.physics;

import de.swfdtf.math.Mat3;
import de.swfdtf.math.Vec3;

import java.util.List;

/**
 * Konvexe Hülle einer Punktwolke, ausschließlich über die Stützfunktion beschrieben ({@code #3624}).
 *
 * <p>Die Hülle wird nicht explizit berechnet: Die Stützfunktion maximiert das Skalarprodukt über alle Punkte
 * (bei Gleichstand gewinnt der kleinste Index, deterministisch). Der Trägheitstensor wird über die lokale AABB der
 * Punktwolke angenähert.</p>
 */
public final class ConvexHullShape implements ConvexShape {

    private final Vec3[] points;

    /**
     * Erzeugt die Form.
     *
     * @param points mindestens ein Punkt im Körperraum
     */
    public ConvexHullShape(List<Vec3> points) {
        if (points.isEmpty()) {
            throw new IllegalArgumentException("points must not be empty");
        }
        this.points = points.toArray(new Vec3[0]);
    }

    /**
     * Erzeugt die Form aus der minimalen konvexen Hülle einer Punktwolke ({@link QuickHull}, {@code #3647}).
     *
     * @param cloud mindestens vier nicht komplanare Punkte
     * @return Form über den Hüllpunkten
     */
    public static ConvexHullShape quickHull(List<Vec3> cloud) {
        return new ConvexHullShape(QuickHull.build(cloud).vertices());
    }

    /**
     * Punkte der Wolke.
     *
     * @return unveränderliche Kopie
     */
    public List<Vec3> points() {
        return List.of(points);
    }

    /** Anzahl der Punkte (paketintern, allokationsfreier Zugriff für {@link SceneQuery}). */
    int pointCount() {
        return points.length;
    }

    /** Punkt {@code i} (paketintern, ohne Kopie). */
    Vec3 point(int i) {
        return points[i];
    }

    @Override
    public Vec3 localSupport(Vec3 d) {
        Vec3 best = points[0];
        double bestDot = best.dot(d);
        for (int i = 1; i < points.length; i++) {
            double dot = points[i].dot(d);
            if (dot > bestDot) {
                bestDot = dot;
                best = points[i];
            }
        }
        return best;
    }

    @Override
    public Mat3 localInertia(double mass) {
        double minX = Double.MAX_VALUE;
        double minY = Double.MAX_VALUE;
        double minZ = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE;
        double maxY = -Double.MAX_VALUE;
        double maxZ = -Double.MAX_VALUE;
        for (Vec3 p : points) {
            minX = Math.min(minX, p.x());
            minY = Math.min(minY, p.y());
            minZ = Math.min(minZ, p.z());
            maxX = Math.max(maxX, p.x());
            maxY = Math.max(maxY, p.y());
            maxZ = Math.max(maxZ, p.z());
        }
        double ex = Math.max(maxX - minX, 1e-6);
        double ey = Math.max(maxY - minY, 1e-6);
        double ez = Math.max(maxZ - minZ, 1e-6);
        double k = mass / 12.0;
        return Mat3.diagonal(k * (ey * ey + ez * ez), k * (ex * ex + ez * ez), k * (ex * ex + ey * ey));
    }
}
