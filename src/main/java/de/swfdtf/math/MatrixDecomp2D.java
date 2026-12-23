package de.swfdtf.math;

/**
 * Singulärwertzerlegung und Polarzerlegung von 2×2-Matrizen ({@code #1153}).
 *
 * <p>Zerlegung {@code M = U · Σ · Vᵀ} mit Rotationen {@code U} (Determinante {@code ±1}), {@code V} (Rotation) und
 * {@code Σ = diag(σ1, σ2)} mit {@code σ1 ≥ σ2 ≥ 0}. Die Polarzerlegung {@code M = R · S} liefert die Rotation
 * {@code R} und den symmetrisch positiven Streckungsanteil {@code S}. Sie entsteht aus der
 * SVD als {@code R = U·Vᵀ}, {@code S = V·Σ·Vᵀ}. Ein 3×3-SVD ist hier nicht enthalten.</p>
 */
public final class MatrixDecomp2D {

    /**
     * Ergebnis der Singulärwertzerlegung in Zeilenmajor-Form.
     *
     * @param u  Matrix {@code U} als {@code {u00, u01, u10, u11}}
     * @param s1 größerer Singulärwert
     * @param s2 kleinerer Singulärwert
     * @param v  Matrix {@code V} als {@code {v00, v01, v10, v11}}
     */
    public record Svd(double[] u, double s1, double s2, double[] v) {
    }

    /**
     * Ergebnis der Polarzerlegung in Zeilenmajor-Form.
     *
     * @param r Rotation {@code R} als {@code {r00, r01, r10, r11}}
     * @param s Symmetrischer Streckungsanteil {@code S} als {@code {s00, s01, s10, s11}}
     */
    public record Polar(double[] r, double[] s) {
    }

    private MatrixDecomp2D() {
    }

    /**
     * Singulärwertzerlegung einer 2×2-Matrix {@code [[a, b], [c, d]]}.
     *
     * @param a Eintrag (0,0)
     * @param b Eintrag (0,1)
     * @param c Eintrag (1,0)
     * @param d Eintrag (1,1)
     * @return Zerlegung mit sortierten Singulärwerten
     */
    public static Svd svd(double a, double b, double c, double d) {
        double[] k = decompose(a, b, c, d);
        double[] r = {k[0], k[1], k[2], k[3]};
        double sp = k[4];
        double sq = k[5];
        double sr = k[6];
        double mean = 0.5 * (sp + sr);
        double rad = Math.hypot(0.5 * (sp - sr), sq);
        double l1 = mean + rad;
        double l2 = mean - rad;
        double psi = 0.5 * Math.atan2(2.0 * sq, sp - sr);
        double[] rp = rot(psi);
        double sign1 = l1 < 0.0 ? -1.0 : 1.0;
        double sign2 = l2 < 0.0 ? -1.0 : 1.0;
        double[] rr = mul2(r, rp);
        double[] u = {rr[0] * sign1, rr[1] * sign2, rr[2] * sign1, rr[3] * sign2};
        double[] v = rp;
        double a1 = Math.abs(l1);
        double a2 = Math.abs(l2);
        if (a1 < a2) {
            u = new double[] {u[1], u[0], u[3], u[2]};
            v = new double[] {v[1], v[0], v[3], v[2]};
            double tmp = a1;
            a1 = a2;
            a2 = tmp;
        }
        return new Svd(u, a1, a2, v);
    }

    /**
     * Polarzerlegung {@code M = R · S} mit {@code R} orthogonal und {@code S} symmetrisch positiv semidefinit.
     *
     * @param a Eintrag (0,0)
     * @param b Eintrag (0,1)
     * @param c Eintrag (1,0)
     * @param d Eintrag (1,1)
     * @return Polarzerlegung
     */
    public static Polar polar(double a, double b, double c, double d) {
        Svd sv = svd(a, b, c, d);
        double[] u = sv.u();
        double[] v = sv.v();
        double[] vt = {v[0], v[2], v[1], v[3]};
        double[] vs = {v[0] * sv.s1(), v[1] * sv.s2(), v[2] * sv.s1(), v[3] * sv.s2()};
        return new Polar(mul2(u, vt), mul2(vs, vt));
    }

    /**
     * Gemeinsamer Kern: Polarwinkel, Rotation {@code R} und symmetrischer Rest {@code Rᵀ·M}.
     *
     * @return {@code {r00, r01, r10, r11, s00, s01, s11}}
     */
    private static double[] decompose(double a, double b, double c, double d) {
        double angle = Math.atan2(c - b, a + d);
        double[] r = rot(angle);
        double[] rt = {r[0], r[2], r[1], r[3]};
        double[] q = mul2(rt, new double[] {a, b, c, d});
        double sym01 = 0.5 * (q[1] + q[2]);
        return new double[] {r[0], r[1], r[2], r[3], q[0], sym01, q[3]};
    }

    private static double[] rot(double angle) {
        double c = Math.cos(angle);
        double s = Math.sin(angle);
        return new double[] {c, -s, s, c};
    }

    private static double[] mul2(double[] x, double[] y) {
        return new double[] {
            x[0] * y[0] + x[1] * y[2], x[0] * y[1] + x[1] * y[3],
            x[2] * y[0] + x[3] * y[2], x[2] * y[1] + x[3] * y[3]
        };
    }
}
