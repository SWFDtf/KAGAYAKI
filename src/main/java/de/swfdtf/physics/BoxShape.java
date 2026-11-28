package de.swfdtf.physics;

import de.swfdtf.math.Mat3;
import de.swfdtf.math.Vec3;

/**
 * Quader mit halben Ausdehnungen um den Körperursprung ({@code #3624}, {@code #3626}).
 *
 * <p>Flächen-Index {@code f = 2 * achse + (negativ ? 1 : 0)}; Flächenecken werden gegen den Uhrzeigersinn (von außen
 * betrachtet) geliefert und tragen stabile Indizes {@code 0..3} für Feature-IDs des Contact-Manifolds.</p>
 *
 * @param halfExtents halbe Kantenlängen (alle positiv)
 */
public record BoxShape(Vec3 halfExtents) implements ConvexShape {

    /** Anzahl der Flächen. */
    public static final int FACE_COUNT = 6;

    /**
     * Validiert die Ausdehnungen.
     *
     * @param halfExtents halbe Kantenlängen (alle positiv)
     */
    public BoxShape {
        if (!(halfExtents.x() > 0 && halfExtents.y() > 0 && halfExtents.z() > 0)) {
            throw new IllegalArgumentException("half extents must be positive");
        }
    }

    @Override
    public Vec3 localSupport(Vec3 d) {
        return new Vec3(
                d.x() >= 0 ? halfExtents.x() : -halfExtents.x(),
                d.y() >= 0 ? halfExtents.y() : -halfExtents.y(),
                d.z() >= 0 ? halfExtents.z() : -halfExtents.z());
    }

    @Override
    public Mat3 localInertia(double mass) {
        double x2 = 4.0 * halfExtents.x() * halfExtents.x();
        double y2 = 4.0 * halfExtents.y() * halfExtents.y();
        double z2 = 4.0 * halfExtents.z() * halfExtents.z();
        double k = mass / 12.0;
        return Mat3.diagonal(k * (y2 + z2), k * (x2 + z2), k * (x2 + y2));
    }

    /**
     * Lokale Außennormale einer Fläche.
     *
     * @param face Flächen-Index {@code 0..5}
     * @return Einheitsnormale
     */
    public static Vec3 faceNormal(int face) {
        double s = (face & 1) == 0 ? 1.0 : -1.0;
        return switch (face >> 1) {
            case 0 -> new Vec3(s, 0, 0);
            case 1 -> new Vec3(0, s, 0);
            default -> new Vec3(0, 0, s);
        };
    }

    /**
     * Lokale Ecken einer Fläche, gegen den Uhrzeigersinn um die Außennormale.
     *
     * @param face Flächen-Index {@code 0..5}
     * @return vier Eckpunkte
     */
    public Vec3[] faceVertices(int face) {
        int axis = face >> 1;
        double s = (face & 1) == 0 ? 1.0 : -1.0;
        int u = (axis + 1) % 3;
        int v = (axis + 2) % 3;
        double[] h = {halfExtents.x(), halfExtents.y(), halfExtents.z()};
        double[][] uv = s > 0
                ? new double[][] {{1, 1}, {-1, 1}, {-1, -1}, {1, -1}}
                : new double[][] {{1, 1}, {1, -1}, {-1, -1}, {-1, 1}};
        Vec3[] out = new Vec3[4];
        for (int i = 0; i < 4; i++) {
            double[] c = new double[3];
            c[axis] = s * h[axis];
            c[u] = uv[i][0] * h[u];
            c[v] = uv[i][1] * h[v];
            out[i] = new Vec3(c[0], c[1], c[2]);
        }
        return out;
    }
}
