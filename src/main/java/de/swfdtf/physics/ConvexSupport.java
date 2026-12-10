package de.swfdtf.physics;

import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;

/**
 * Allokationsfreie Stützfunktion einer konvexen Menge in Weltkoordinaten ({@code #3636}, {@code #3637}).
 *
 * <p>Die Instanzen sind veränderlich und werden von {@link SceneQuery} wiederverwendet; sie rechnen ausschließlich mit
 * {@code double}-Primitiven und schreiben das Ergebnis in ein übergebenes Array. Nur {@link Generic} fällt für
 * unbekannte {@link ConvexShape}-Typen auf die allokierende {@link ConvexShape#localSupport(Vec3)} zurück.</p>
 */
abstract class ConvexSupport {

    /** Rotationsmatrix (zeilenweise), bei Formen ohne Orientierung die Einheitsmatrix. */
    final double[] rot = {1, 0, 0, 0, 1, 0, 0, 0, 1};

    /** Weltposition des Formursprungs. */
    double px;
    double py;
    double pz;

    /**
     * Berechnet den extremalen Punkt in Richtung {@code (x, y, z)}.
     *
     * @param x   Richtung x (muss nicht normiert sein)
     * @param y   Richtung y
     * @param z   Richtung z
     * @param out Ausgabe {@code [x, y, z]}
     */
    abstract void support(double x, double y, double z, double[] out);

    /**
     * Rundungsradius: Die Form ist die Minkowski-Summe aus {@link #support Kern} und Kugel dieses Radius
     * (Kugel, Kapsel); für alle übrigen Formen 0. Der Kern wird in der GJK-Iteration behandelt, der Radius als
     * Abstandsschwelle (exakt und schnell konvergent auch für glatte Formen).
     *
     * @return Radius in Metern
     */
    double margin() {
        return 0.0;
    }

    /**
     * Setzt Position und Orientierung.
     *
     * @param position    Weltposition
     * @param orientation Weltorientierung
     */
    final void setPose(Vec3 position, Quat orientation) {
        px = position.x();
        py = position.y();
        pz = position.z();
        setRotation(orientation.x(), orientation.y(), orientation.z(), orientation.w());
    }

    /**
     * Setzt die Rotationsmatrix aus einem Einheitsquaternion.
     *
     * @param qx x
     * @param qy y
     * @param qz z
     * @param qw w
     */
    final void setRotation(double qx, double qy, double qz, double qw) {
        double xx = qx * qx;
        double yy = qy * qy;
        double zz = qz * qz;
        double xy = qx * qy;
        double xz = qx * qz;
        double yz = qy * qz;
        double wx = qw * qx;
        double wy = qw * qy;
        double wz = qw * qz;
        rot[0] = 1.0 - 2.0 * (yy + zz);
        rot[1] = 2.0 * (xy - wz);
        rot[2] = 2.0 * (xz + wy);
        rot[3] = 2.0 * (xy + wz);
        rot[4] = 1.0 - 2.0 * (xx + zz);
        rot[5] = 2.0 * (yz - wx);
        rot[6] = 2.0 * (xz - wy);
        rot[7] = 2.0 * (yz + wx);
        rot[8] = 1.0 - 2.0 * (xx + yy);
    }

    /** Quader (lokale Halbausdehnungen, beliebige Orientierung). */
    static final class Box extends ConvexSupport {
        double hx;
        double hy;
        double hz;

        /**
         * Setzt die Halbausdehnungen.
         *
         * @param x halbe Kante x
         * @param y halbe Kante y
         * @param z halbe Kante z
         */
        void setHalf(double x, double y, double z) {
            hx = x;
            hy = y;
            hz = z;
        }

        @Override
        void support(double x, double y, double z, double[] out) {
            // Richtung in den Körperraum (Rᵀ·d), Ecke wählen, zurück in den Weltraum.
            double lx = rot[0] * x + rot[3] * y + rot[6] * z;
            double ly = rot[1] * x + rot[4] * y + rot[7] * z;
            double lz = rot[2] * x + rot[5] * y + rot[8] * z;
            double sx = lx >= 0 ? hx : -hx;
            double sy = ly >= 0 ? hy : -hy;
            double sz = lz >= 0 ? hz : -hz;
            out[0] = px + rot[0] * sx + rot[1] * sy + rot[2] * sz;
            out[1] = py + rot[3] * sx + rot[4] * sy + rot[5] * sz;
            out[2] = pz + rot[6] * sx + rot[7] * sy + rot[8] * sz;
        }
    }

    /** Kugel (Kern = Mittelpunkt, Rundungsradius = Radius). */
    static final class Sphere extends ConvexSupport {
        double radius;

        @Override
        void support(double x, double y, double z, double[] out) {
            out[0] = px;
            out[1] = py;
            out[2] = pz;
        }

        @Override
        double margin() {
            return radius;
        }
    }

    /** Kapsel (Kern = Segment {@code p0..p1} in Weltkoordinaten, Rundungsradius = Radius). */
    static final class Capsule extends ConvexSupport {
        double x0;
        double y0;
        double z0;
        double x1;
        double y1;
        double z1;
        double radius;

        @Override
        void support(double x, double y, double z, double[] out) {
            boolean upper = (x1 - x0) * x + (y1 - y0) * y + (z1 - z0) * z >= 0.0;
            out[0] = upper ? x1 : x0;
            out[1] = upper ? y1 : y0;
            out[2] = upper ? z1 : z0;
        }

        @Override
        double margin() {
            return radius;
        }
    }

    /** Konvexe Hülle einer Punktwolke (Brute-Force-Stützsuche, lesend ohne Allokation). */
    static final class Hull extends ConvexSupport {
        ConvexHullShape shape;

        @Override
        void support(double x, double y, double z, double[] out) {
            double lx = rot[0] * x + rot[3] * y + rot[6] * z;
            double ly = rot[1] * x + rot[4] * y + rot[7] * z;
            double lz = rot[2] * x + rot[5] * y + rot[8] * z;
            int count = shape.pointCount();
            Vec3 best = shape.point(0);
            double bestDot = best.x() * lx + best.y() * ly + best.z() * lz;
            for (int i = 1; i < count; i++) {
                Vec3 p = shape.point(i);
                double dot = p.x() * lx + p.y() * ly + p.z() * lz;
                if (dot > bestDot) {
                    bestDot = dot;
                    best = p;
                }
            }
            out[0] = px + rot[0] * best.x() + rot[1] * best.y() + rot[2] * best.z();
            out[1] = py + rot[3] * best.x() + rot[4] * best.y() + rot[5] * best.z();
            out[2] = pz + rot[6] * best.x() + rot[7] * best.y() + rot[8] * best.z();
        }
    }

    /** Rückfall für beliebige {@link ConvexShape}s (allokiert pro Aufruf). */
    static final class Generic extends ConvexSupport {
        ConvexShape shape;

        @Override
        void support(double x, double y, double z, double[] out) {
            double lx = rot[0] * x + rot[3] * y + rot[6] * z;
            double ly = rot[1] * x + rot[4] * y + rot[7] * z;
            double lz = rot[2] * x + rot[5] * y + rot[8] * z;
            Vec3 s = shape.localSupport(new Vec3(lx, ly, lz));
            out[0] = px + rot[0] * s.x() + rot[1] * s.y() + rot[2] * s.z();
            out[1] = py + rot[3] * s.x() + rot[4] * s.y() + rot[5] * s.z();
            out[2] = pz + rot[6] * s.x() + rot[7] * s.y() + rot[8] * s.z();
        }
    }

    /** Dreieck in Weltkoordinaten (für Casts gegen Terrain, {@code #3839}); Pose und Rotation werden ignoriert. */
    static final class Triangle extends ConvexSupport {
        /** Eckpunkte {@code x0, y0, z0, x1, y1, z1, x2, y2, z2}. */
        final double[] v = new double[9];

        @Override
        void support(double x, double y, double z, double[] out) {
            int best = 0;
            double bestDot = v[0] * x + v[1] * y + v[2] * z;
            for (int i = 1; i < 3; i++) {
                double dot = v[3 * i] * x + v[3 * i + 1] * y + v[3 * i + 2] * z;
                if (dot > bestDot) {
                    bestDot = dot;
                    best = i;
                }
            }
            out[0] = v[3 * best];
            out[1] = v[3 * best + 1];
            out[2] = v[3 * best + 2];
        }
    }
}
