package de.swfdtf.math;

/**
 * Unveränderliche, deterministische 3×3-Matrix (Zeilen-Notation {@code mRC}) für Trägheitstensoren und Rotationen
 * ({@code #3627}).
 *
 * <p>Alle Produkte werden FMA-frei mit fester Summationsreihenfolge (Spalte 0, 1, 2) berechnet und sind damit
 * bitidentisch reproduzierbar.</p>
 *
 * @param m00 Zeile 0, Spalte 0
 * @param m01 Zeile 0, Spalte 1
 * @param m02 Zeile 0, Spalte 2
 * @param m10 Zeile 1, Spalte 0
 * @param m11 Zeile 1, Spalte 1
 * @param m12 Zeile 1, Spalte 2
 * @param m20 Zeile 2, Spalte 0
 * @param m21 Zeile 2, Spalte 1
 * @param m22 Zeile 2, Spalte 2
 */
public record Mat3(double m00, double m01, double m02,
                   double m10, double m11, double m12,
                   double m20, double m21, double m22) {

    /** Einheitsmatrix. */
    public static final Mat3 IDENTITY = new Mat3(1, 0, 0, 0, 1, 0, 0, 0, 1);

    /** Nullmatrix. */
    public static final Mat3 ZERO = new Mat3(0, 0, 0, 0, 0, 0, 0, 0, 0);

    /**
     * Diagonalmatrix.
     *
     * @param a Element (0,0)
     * @param b Element (1,1)
     * @param c Element (2,2)
     * @return {@code diag(a, b, c)}
     */
    public static Mat3 diagonal(double a, double b, double c) {
        return new Mat3(a, 0, 0, 0, b, 0, 0, 0, c);
    }

    /**
     * Schiefsymmetrische Kreuzprodukt-Matrix {@code [v]×}, sodass {@code skew(v) * u == v × u}.
     *
     * @param v Vektor
     * @return schiefsymmetrische Matrix
     */
    public static Mat3 skew(Vec3 v) {
        return new Mat3(
                0.0, -v.z(), v.y(),
                v.z(), 0.0, -v.x(),
                -v.y(), v.x(), 0.0);
    }

    /**
     * Welt-Trägheitstensor (bzw. dessen Inverse) {@code R * I_local * Rᵀ} für die Orientierung {@code q}.
     *
     * @param orientation   Orientierung des Körpers
     * @param localTensor   Tensor im Körperraum (typisch {@code I_local⁻¹})
     * @return Tensor im Weltraum
     */
    public static Mat3 worldTensor(Quat orientation, Mat3 localTensor) {
        Mat3 r = orientation.toMat3();
        return r.mul(localTensor).mul(r.transpose());
    }

    /**
     * Matrixprodukt {@code this * o}.
     *
     * @param o rechter Faktor
     * @return Produkt
     */
    public Mat3 mul(Mat3 o) {
        return new Mat3(
                m00 * o.m00 + m01 * o.m10 + m02 * o.m20,
                m00 * o.m01 + m01 * o.m11 + m02 * o.m21,
                m00 * o.m02 + m01 * o.m12 + m02 * o.m22,
                m10 * o.m00 + m11 * o.m10 + m12 * o.m20,
                m10 * o.m01 + m11 * o.m11 + m12 * o.m21,
                m10 * o.m02 + m11 * o.m12 + m12 * o.m22,
                m20 * o.m00 + m21 * o.m10 + m22 * o.m20,
                m20 * o.m01 + m21 * o.m11 + m22 * o.m21,
                m20 * o.m02 + m21 * o.m12 + m22 * o.m22);
    }

    /**
     * Matrix-Vektor-Produkt {@code this * v}.
     *
     * @param v Vektor
     * @return transformierter Vektor
     */
    public Vec3 transform(Vec3 v) {
        return new Vec3(
                m00 * v.x() + m01 * v.y() + m02 * v.z(),
                m10 * v.x() + m11 * v.y() + m12 * v.z(),
                m20 * v.x() + m21 * v.y() + m22 * v.z());
    }

    /**
     * Transponierte.
     *
     * @return {@code thisᵀ}
     */
    public Mat3 transpose() {
        return new Mat3(m00, m10, m20, m01, m11, m21, m02, m12, m22);
    }

    /**
     * Komponentenweise Summe.
     *
     * @param o zweiter Summand
     * @return {@code this + o}
     */
    public Mat3 add(Mat3 o) {
        return new Mat3(
                m00 + o.m00, m01 + o.m01, m02 + o.m02,
                m10 + o.m10, m11 + o.m11, m12 + o.m12,
                m20 + o.m20, m21 + o.m21, m22 + o.m22);
    }

    /**
     * Skalierung aller Elemente.
     *
     * @param s Faktor
     * @return {@code this * s}
     */
    public Mat3 scale(double s) {
        return new Mat3(m00 * s, m01 * s, m02 * s, m10 * s, m11 * s, m12 * s, m20 * s, m21 * s, m22 * s);
    }

    /**
     * Determinante.
     *
     * @return {@code det(this)}
     */
    public double determinant() {
        return m00 * (m11 * m22 - m12 * m21)
                - m01 * (m10 * m22 - m12 * m20)
                + m02 * (m10 * m21 - m11 * m20);
    }

    /**
     * Inverse über die Adjunkte; singuläre Matrizen liefern {@link #ZERO}.
     *
     * @return {@code this⁻¹} oder {@link #ZERO}
     */
    public Mat3 inverse() {
        double det = determinant();
        if (det == 0.0) {
            return ZERO;
        }
        double inv = 1.0 / det;
        return new Mat3(
                (m11 * m22 - m12 * m21) * inv,
                (m02 * m21 - m01 * m22) * inv,
                (m01 * m12 - m02 * m11) * inv,
                (m12 * m20 - m10 * m22) * inv,
                (m00 * m22 - m02 * m20) * inv,
                (m02 * m10 - m00 * m12) * inv,
                (m10 * m21 - m11 * m20) * inv,
                (m01 * m20 - m00 * m21) * inv,
                (m00 * m11 - m01 * m10) * inv);
    }

    /**
     * Spur der Matrix.
     *
     * @return {@code m00 + m11 + m22}
     */
    public double trace() {
        return m00 + m11 + m22;
    }

    /**
     * Prüft, ob alle Elemente endlich sind.
     *
     * @return {@code true}, wenn weder NaN noch Unendlichkeit vorkommt
     */
    public boolean isFinite() {
        return Double.isFinite(m00) && Double.isFinite(m01) && Double.isFinite(m02)
                && Double.isFinite(m10) && Double.isFinite(m11) && Double.isFinite(m12)
                && Double.isFinite(m20) && Double.isFinite(m21) && Double.isFinite(m22);
    }
}
