package de.swfdtf.math;

/**
 * Allokationsfreie 2D-Deformationsmathematik ({@code #1445}): Dual-Quaternion-Knochen-Interpolation
 * (planare Dual-Quaternionen / „dual complex numbers“) sowie Bernstein- und Catmull-Rom-Lattice-Evaluation
 * (Free-Form-Deformation).
 *
 * <p><b>Dual-Quaternion-Layout</b> (4 {@code double} ab {@code offset}): {@code [c, s, dx, dy]} mit dem
 * Realteil {@code (c, s) = (cos θ/2, sin θ/2)} (Rotation um die z-Achse) und dem Dualteil
 * {@code (dx, dy) = ½ · t ⊗ q_r}. Realteil und Dualteil sind in 2D automatisch orthogonal; nach der Normierung
 * des Realteils beschreibt jede gewichtete Mischung daher exakt eine starre Bewegung: Rotationsmatrix mit
 * Determinante {@code (c² + s²)² = 1}, also volumen- (flächen-)erhaltend und ohne Einschnürung.</p>
 *
 * <p><b>Lattices</b> sind Gitter aus {@code cols × rows} Kontrollpunkten, zeilenweise verschränkt
 * {@code x, y} gespeichert ({@code (row * cols + col) * 2}).</p>
 *
 * <p>Alle Methoden sind statisch, allokationsfrei und threadsicher.</p>
 */
public final class DeformMath2D {

    /** Anzahl {@code double} je Dual-Quaternion. */
    public static final int DQ_STRIDE = 4;

    private DeformMath2D() {
    }

    /**
     * Schreibt die Dual-Quaternion einer starren Bewegung (erst Rotation, dann Translation).
     *
     * @param angle  Drehwinkel in Radiant (gegen den Uhrzeigersinn)
     * @param tx     Translation x
     * @param ty     Translation y
     * @param out    Zielarray
     * @param offset Startindex in {@code out}
     * @return {@code out}
     */
    public static double[] fromRigid(double angle, double tx, double ty, double[] out, int offset) {
        double c = Math.cos(0.5 * angle);
        double s = Math.sin(0.5 * angle);
        out[offset] = c;
        out[offset + 1] = s;
        out[offset + 2] = 0.5 * (c * tx + s * ty);
        out[offset + 3] = 0.5 * (c * ty - s * tx);
        return out;
    }

    /**
     * Mischt {@code count} Knochen-Dual-Quaternionen gewichtet (DLB, mit Antipoden-Korrektur gegen den ersten
     * Knochen) und normiert das Ergebnis auf Einheitslänge.
     *
     * @param dqs     Dual-Quaternionen, je {@link #DQ_STRIDE} Einträge
     * @param weights Gewichte (beliebige Summe {@code != 0})
     * @param count   Anzahl der Knochen ({@code >= 1})
     * @param out     Zielarray (mindestens 4 Einträge ab {@code offset})
     * @param offset  Startindex in {@code out}
     * @return {@code out}
     * @throws IllegalArgumentException wenn die Mischung degeneriert (Realteil-Norm 0)
     */
    public static double[] blend(double[] dqs, double[] weights, int count, double[] out, int offset) {
        double c0 = dqs[0];
        double s0 = dqs[1];
        double c = 0.0;
        double s = 0.0;
        double dx = 0.0;
        double dy = 0.0;
        for (int i = 0; i < count; i++) {
            int o = i * DQ_STRIDE;
            double w = weights[i];
            if (dqs[o] * c0 + dqs[o + 1] * s0 < 0.0) {
                w = -w;
            }
            c += w * dqs[o];
            s += w * dqs[o + 1];
            dx += w * dqs[o + 2];
            dy += w * dqs[o + 3];
        }
        double norm = Math.sqrt(c * c + s * s);
        if (!(norm > 1e-300)) {
            throw new IllegalArgumentException("Degenerierte Dual-Quaternion-Mischung");
        }
        double inv = 1.0 / norm;
        out[offset] = c * inv;
        out[offset + 1] = s * inv;
        out[offset + 2] = dx * inv;
        out[offset + 3] = dy * inv;
        return out;
    }

    /**
     * Interpoliert zwei Knochen-Transformationen (gewichtete Mischung {@code 1 - t} / {@code t}).
     *
     * @param a      erste Dual-Quaternion (4 Einträge ab {@code aOff})
     * @param aOff   Startindex in {@code a}
     * @param b      zweite Dual-Quaternion (4 Einträge ab {@code bOff})
     * @param bOff   Startindex in {@code b}
     * @param t      Mischfaktor in {@code [0, 1]}
     * @param out    Zielarray
     * @param offset Startindex in {@code out}
     * @return {@code out}
     */
    public static double[] interpolate(double[] a, int aOff, double[] b, int bOff, double t,
                                       double[] out, int offset) {
        double wb = t;
        if (a[aOff] * b[bOff] + a[aOff + 1] * b[bOff + 1] < 0.0) {
            wb = -wb;
        }
        double wa = 1.0 - t;
        double c = wa * a[aOff] + wb * b[bOff];
        double s = wa * a[aOff + 1] + wb * b[bOff + 1];
        double dx = wa * a[aOff + 2] + wb * b[bOff + 2];
        double dy = wa * a[aOff + 3] + wb * b[bOff + 3];
        double inv = 1.0 / Math.sqrt(c * c + s * s);
        out[offset] = c * inv;
        out[offset + 1] = s * inv;
        out[offset + 2] = dx * inv;
        out[offset + 3] = dy * inv;
        return out;
    }

    /**
     * Liefert die Norm des Realteils (für Einheits-Dual-Quaternionen {@code 1}).
     *
     * @param dq     Dual-Quaternion
     * @param offset Startindex
     * @return {@code sqrt(c² + s²)}
     */
    public static double realNorm(double[] dq, int offset) {
        return Math.sqrt(dq[offset] * dq[offset] + dq[offset + 1] * dq[offset + 1]);
    }

    /**
     * Wandelt eine Dual-Quaternion in eine affine 2×3-Matrix {@code [m00, m01, m10, m11, tx, ty]}.
     *
     * @param dq     Dual-Quaternion
     * @param offset Startindex in {@code dq}
     * @param out    Zielarray mit mindestens 6 Einträgen
     * @return {@code out}
     */
    public static double[] toMatrix(double[] dq, int offset, double[] out) {
        double c = dq[offset];
        double s = dq[offset + 1];
        double dx = dq[offset + 2];
        double dy = dq[offset + 3];
        double cos = c * c - s * s;
        double sin = 2.0 * c * s;
        out[0] = cos;
        out[1] = -sin;
        out[2] = sin;
        out[3] = cos;
        out[4] = 2.0 * (c * dx - s * dy);
        out[5] = 2.0 * (c * dy + s * dx);
        return out;
    }

    /**
     * Liefert die Determinante des linearen Anteils ({@code (c² + s²)²}).
     *
     * @param dq     Dual-Quaternion
     * @param offset Startindex
     * @return Determinante (für Einheits-Dual-Quaternionen {@code 1})
     */
    public static double determinant(double[] dq, int offset) {
        double c = dq[offset];
        double s = dq[offset + 1];
        double cos = c * c - s * s;
        double sin = 2.0 * c * s;
        return cos * cos + sin * sin;
    }

    /**
     * Transformiert einen Punkt mit einer Einheits-Dual-Quaternion.
     *
     * @param dq     Dual-Quaternion
     * @param offset Startindex in {@code dq}
     * @param x      Punkt x
     * @param y      Punkt y
     * @param out    Zielarray mit mindestens zwei Einträgen
     * @return {@code out}
     */
    public static double[] transformPoint(double[] dq, int offset, double x, double y, double[] out) {
        double c = dq[offset];
        double s = dq[offset + 1];
        double dx = dq[offset + 2];
        double dy = dq[offset + 3];
        double cos = c * c - s * s;
        double sin = 2.0 * c * s;
        out[0] = cos * x - sin * y + 2.0 * (c * dx - s * dy);
        out[1] = sin * x + cos * y + 2.0 * (c * dy + s * dx);
        return out;
    }

    /**
     * Wertet ein Bernstein-(Bézier-)Lattice vom Grad {@code (cols - 1) × (rows - 1)} aus.
     *
     * @param grid Kontrollpunkte zeilenweise verschränkt
     * @param cols Spaltenanzahl ({@code >= 2})
     * @param rows Zeilenanzahl ({@code >= 2})
     * @param u    Parameter in Spaltenrichtung, {@code [0, 1]}
     * @param v    Parameter in Zeilenrichtung, {@code [0, 1]}
     * @param out  Zielarray mit mindestens zwei Einträgen
     * @return {@code out}
     */
    public static double[] bernsteinLattice(double[] grid, int cols, int rows, double u, double v, double[] out) {
        int m = cols - 1;
        int n = rows - 1;
        double x = 0.0;
        double y = 0.0;
        for (int j = 0; j <= n; j++) {
            double bv = bernstein(n, j, v);
            for (int i = 0; i <= m; i++) {
                double w = bv * bernstein(m, i, u);
                int o = (j * cols + i) * 2;
                x += w * grid[o];
                y += w * grid[o + 1];
            }
        }
        out[0] = x;
        out[1] = y;
        return out;
    }

    /**
     * Wertet ein bikubisches, uniformes Catmull-Rom-Lattice aus (Ränder durch Wiederholung geklemmt); das
     * Ergebnis interpoliert die Kontrollpunkte.
     *
     * @param grid Kontrollpunkte zeilenweise verschränkt
     * @param cols Spaltenanzahl ({@code >= 2})
     * @param rows Zeilenanzahl ({@code >= 2})
     * @param u    Parameter in Spaltenrichtung, {@code [0, 1]}
     * @param v    Parameter in Zeilenrichtung, {@code [0, 1]}
     * @param out  Zielarray mit mindestens zwei Einträgen
     * @return {@code out}
     */
    public static double[] catmullRomLattice(double[] grid, int cols, int rows, double u, double v, double[] out) {
        double fu = clamp01(u) * (cols - 1);
        double fv = clamp01(v) * (rows - 1);
        int cu = Math.min((int) fu, cols - 2);
        int cv = Math.min((int) fv, rows - 2);
        double tu = fu - cu;
        double tv = fv - cv;
        double x = 0.0;
        double y = 0.0;
        for (int b = 0; b < 4; b++) {
            double wv = catmullRomWeight(b, tv);
            int r = Math.min(Math.max(cv - 1 + b, 0), rows - 1);
            for (int a = 0; a < 4; a++) {
                double w = wv * catmullRomWeight(a, tu);
                int c = Math.min(Math.max(cu - 1 + a, 0), cols - 1);
                int o = (r * cols + c) * 2;
                x += w * grid[o];
                y += w * grid[o + 1];
            }
        }
        out[0] = x;
        out[1] = y;
        return out;
    }

    private static double clamp01(double t) {
        return t < 0.0 ? 0.0 : (t > 1.0 ? 1.0 : t);
    }

    /** Uniforme Catmull-Rom-Basisgewichte ({@code tau = 0.5}) für die Punkte {@code P(i-1) … P(i+2)}. */
    private static double catmullRomWeight(int k, double t) {
        double t2 = t * t;
        double t3 = t2 * t;
        return switch (k) {
            case 0 -> 0.5 * (-t3 + 2.0 * t2 - t);
            case 1 -> 0.5 * (3.0 * t3 - 5.0 * t2 + 2.0);
            case 2 -> 0.5 * (-3.0 * t3 + 4.0 * t2 + t);
            default -> 0.5 * (t3 - t2);
        };
    }

    /** Bernstein-Basispolynom {@code C(n, i) · t^i · (1 - t)^(n - i)} ohne Allokation. */
    static double bernstein(int n, int i, double t) {
        double binom = 1.0;
        for (int k = 1; k <= i; k++) {
            binom = binom * (n - i + k) / k;
        }
        double a = 1.0;
        for (int k = 0; k < i; k++) {
            a *= t;
        }
        double b = 1.0;
        double omt = 1.0 - t;
        for (int k = 0; k < n - i; k++) {
            b *= omt;
        }
        return binom * a * b;
    }
}
