package de.swfdtf.math;

/**
 * Allokationsfreie 3D-Dual-Quaternion-Skinning-Mathematik ({@code #1642}).
 *
 * <p>Layout (8 {@code double} ab {@code offset}): Realteil {@code [qx, qy, qz, qw]}, Dualteil
 * {@code [dx, dy, dz, dw] = ½ · (t, 0) ⊗ q_r}. Die gewichtete Mischung (Dual Quaternion Linear Blending,
 * Kavan et al.) mit Antipoden-Korrektur und Normierung ergibt stets eine starre Bewegung: Anders als beim
 * Linear-Blend-Skinning entsteht bei starken Verdrillungen (z. B. 180°-Armdrehung) keine
 * „Candy-Wrapper“-Einschnürung und kein Volumenverlust.</p>
 *
 * <p>Alle Methoden sind statisch, allokationsfrei und threadsicher.</p>
 */
public final class DualQuatSkinning {

    /** Anzahl {@code double} je Dual-Quaternion. */
    public static final int STRIDE = 8;

    private DualQuatSkinning() {
    }

    /**
     * Schreibt die Dual-Quaternion einer starren Bewegung (erst Rotation, dann Translation).
     *
     * @param qx     Rotationsquaternion x (normiert)
     * @param qy     Rotationsquaternion y
     * @param qz     Rotationsquaternion z
     * @param qw     Rotationsquaternion w
     * @param tx     Translation x
     * @param ty     Translation y
     * @param tz     Translation z
     * @param out    Zielarray
     * @param offset Startindex in {@code out}
     * @return {@code out}
     */
    public static double[] fromRotationTranslation(double qx, double qy, double qz, double qw,
                                                   double tx, double ty, double tz, double[] out, int offset) {
        out[offset] = qx;
        out[offset + 1] = qy;
        out[offset + 2] = qz;
        out[offset + 3] = qw;
        // ½ · (t, 0) ⊗ q
        out[offset + 4] = 0.5 * (tx * qw + ty * qz - tz * qy);
        out[offset + 5] = 0.5 * (-tx * qz + ty * qw + tz * qx);
        out[offset + 6] = 0.5 * (tx * qy - ty * qx + tz * qw);
        out[offset + 7] = -0.5 * (tx * qx + ty * qy + tz * qz);
        return out;
    }

    /**
     * Schreibt die Dual-Quaternion einer Rotation um eine Achse durch einen Drehpunkt.
     *
     * @param ax     Achse x (wird normiert)
     * @param ay     Achse y
     * @param az     Achse z
     * @param angle  Drehwinkel in Radiant
     * @param px     Drehpunkt x
     * @param py     Drehpunkt y
     * @param pz     Drehpunkt z
     * @param out    Zielarray
     * @param offset Startindex in {@code out}
     * @return {@code out}
     */
    public static double[] fromAxisAngleAround(double ax, double ay, double az, double angle,
                                               double px, double py, double pz, double[] out, int offset) {
        double len = Math.sqrt(ax * ax + ay * ay + az * az);
        double s = Math.sin(0.5 * angle) / len;
        double qx = ax * s;
        double qy = ay * s;
        double qz = az * s;
        double qw = Math.cos(0.5 * angle);
        // t = p - R p
        double rx = rotateX(qx, qy, qz, qw, px, py, pz);
        double ry = rotateY(qx, qy, qz, qw, px, py, pz);
        double rz = rotateZ(qx, qy, qz, qw, px, py, pz);
        return fromRotationTranslation(qx, qy, qz, qw, px - rx, py - ry, pz - rz, out, offset);
    }

    /**
     * Mischt {@code count} Knochen-Dual-Quaternionen gewichtet (DLB), mit Antipoden-Korrektur gegen den ersten
     * Knochen, Normierung und Orthogonalisierung des Dualteils.
     *
     * @param dqs     Dual-Quaternionen, je {@link #STRIDE} Einträge
     * @param weights Gewichte
     * @param count   Anzahl der Knochen ({@code >= 1})
     * @param out     Zielarray (mindestens 8 Einträge ab {@code offset})
     * @param offset  Startindex in {@code out}
     * @return {@code out}
     * @throws IllegalArgumentException wenn die Mischung degeneriert (Realteil-Norm 0)
     */
    public static double[] blend(double[] dqs, double[] weights, int count, double[] out, int offset) {
        double r0 = 0.0;
        double r1 = 0.0;
        double r2 = 0.0;
        double r3 = 0.0;
        double d0 = 0.0;
        double d1 = 0.0;
        double d2 = 0.0;
        double d3 = 0.0;
        for (int i = 0; i < count; i++) {
            int o = i * STRIDE;
            double w = weights[i];
            if (dqs[o] * dqs[0] + dqs[o + 1] * dqs[1] + dqs[o + 2] * dqs[2] + dqs[o + 3] * dqs[3] < 0.0) {
                w = -w;
            }
            r0 += w * dqs[o];
            r1 += w * dqs[o + 1];
            r2 += w * dqs[o + 2];
            r3 += w * dqs[o + 3];
            d0 += w * dqs[o + 4];
            d1 += w * dqs[o + 5];
            d2 += w * dqs[o + 6];
            d3 += w * dqs[o + 7];
        }
        double norm = Math.sqrt(r0 * r0 + r1 * r1 + r2 * r2 + r3 * r3);
        if (!(norm > 1e-300)) {
            throw new IllegalArgumentException("Degenerierte Dual-Quaternion-Mischung");
        }
        double inv = 1.0 / norm;
        r0 *= inv;
        r1 *= inv;
        r2 *= inv;
        r3 *= inv;
        d0 *= inv;
        d1 *= inv;
        d2 *= inv;
        d3 *= inv;
        double dot = r0 * d0 + r1 * d1 + r2 * d2 + r3 * d3;
        out[offset] = r0;
        out[offset + 1] = r1;
        out[offset + 2] = r2;
        out[offset + 3] = r3;
        out[offset + 4] = d0 - dot * r0;
        out[offset + 5] = d1 - dot * r1;
        out[offset + 6] = d2 - dot * r2;
        out[offset + 7] = d3 - dot * r3;
        return out;
    }

    /**
     * Transformiert einen Punkt mit einer Einheits-Dual-Quaternion.
     *
     * @param dq     Dual-Quaternion
     * @param offset Startindex in {@code dq}
     * @param x      Punkt x
     * @param y      Punkt y
     * @param z      Punkt z
     * @param out    Zielarray mit mindestens drei Einträgen
     * @return {@code out}
     */
    public static double[] transformPoint(double[] dq, int offset, double x, double y, double z, double[] out) {
        double qx = dq[offset];
        double qy = dq[offset + 1];
        double qz = dq[offset + 2];
        double qw = dq[offset + 3];
        double dx = dq[offset + 4];
        double dy = dq[offset + 5];
        double dz = dq[offset + 6];
        double dw = dq[offset + 7];
        // t = 2 · (d ⊗ conj(r)).xyz
        double tx = 2.0 * (-dw * qx + dx * qw - dy * qz + dz * qy);
        double ty = 2.0 * (-dw * qy + dy * qw - dz * qx + dx * qz);
        double tz = 2.0 * (-dw * qz + dz * qw - dx * qy + dy * qx);
        out[0] = rotateX(qx, qy, qz, qw, x, y, z) + tx;
        out[1] = rotateY(qx, qy, qz, qw, x, y, z) + ty;
        out[2] = rotateZ(qx, qy, qz, qw, x, y, z) + tz;
        return out;
    }

    private static double rotateX(double qx, double qy, double qz, double qw, double x, double y, double z) {
        double cx = 2.0 * (qy * z - qz * y);
        double cy = 2.0 * (qz * x - qx * z);
        return x + qw * cx + (qy * (2.0 * (qx * y - qy * x)) - qz * cy);
    }

    private static double rotateY(double qx, double qy, double qz, double qw, double x, double y, double z) {
        double cx = 2.0 * (qy * z - qz * y);
        double cz = 2.0 * (qx * y - qy * x);
        double cy = 2.0 * (qz * x - qx * z);
        return y + qw * cy + (qz * cx - qx * cz);
    }

    private static double rotateZ(double qx, double qy, double qz, double qw, double x, double y, double z) {
        double cx = 2.0 * (qy * z - qz * y);
        double cy = 2.0 * (qz * x - qx * z);
        double cz = 2.0 * (qx * y - qy * x);
        return z + qw * cz + (qx * cy - qy * cx);
    }
}
