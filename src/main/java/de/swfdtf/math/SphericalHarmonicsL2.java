package de.swfdtf.math;

import java.util.function.ToDoubleFunction;

/**
 * Sphärische Harmonische bis Band 2 (9 Koeffizienten) für diffuse Umgebungsbeleuchtung ({@code #1698}).
 *
 * <p>Die Projektion läuft über Gauß-Legendre-Quadratur in {@code cos θ} und gleichmäßige Abtastung in {@code φ}. Die
 * Rotation wird als Matrix {@code D_mn = ∫ Y_m(R e) Y_n(e) dΩ} aufgebaut; das Produkt ist ein Polynom vom Grad vier in
 * den Richtungskomponenten, daher ist diese Quadratur exakt. Ein Probe-Rig braucht so pro RGB-Kanal 9 Floats,
 * insgesamt 27.</p>
 *
 * <p>Index-Reihenfolge der Basis: {@code Y00, Y1-1, Y10, Y11, Y2-2, Y2-1, Y20, Y21, Y22}.</p>
 */
public final class SphericalHarmonicsL2 {

    /** Anzahl Koeffizienten bis Band 2. */
    public static final int COEFFICIENTS = 9;

    /* Exakte Normierungskonstanten der reellen, orthonormalen Basis (keine Rundung, damit D exakt orthogonal ist). */
    private static final double C0 = 0.28209479177387814;
    private static final double C1 = 0.4886025119029199;
    private static final double C2A = 1.0925484305920792;
    private static final double C20 = 0.31539156525252005;
    private static final double C22 = 0.5462742152960396;

    private static final int PROJECT_THETA = 64;
    private static final int PROJECT_PHI = 128;
    private static final int ROTATE_THETA = 6;
    private static final int ROTATE_PHI = 12;

    private SphericalHarmonicsL2() {
    }

    /**
     * Werte der neun Basisfunktionen an einer Richtung.
     *
     * @param d    Einheitsrichtung
     * @param out  Ziel mit mindestens 9 Werten
     */
    public static void basis(Vec3 d, double[] out) {
        double x = d.x();
        double y = d.y();
        double z = d.z();
        out[0] = C0;
        out[1] = C1 * y;
        out[2] = C1 * z;
        out[3] = C1 * x;
        out[4] = C2A * x * y;
        out[5] = C2A * y * z;
        out[6] = C20 * (3.0 * z * z - 1.0);
        out[7] = C2A * x * z;
        out[8] = C22 * (x * x - y * y);
    }

    /**
     * Projiziert eine skalare Umgebungsfunktion auf die Basis.
     *
     * @param env Funktion der Richtung (für RGB dreimal aufrufen)
     * @return neun Koeffizienten
     */
    public static double[] project(ToDoubleFunction<Vec3> env) {
        double[][] nodes = gaussLegendre(PROJECT_THETA);
        double[] c = new double[COEFFICIENTS];
        double[] y = new double[COEFFICIENTS];
        double dPhi = 2.0 * Math.PI / PROJECT_PHI;
        for (int i = 0; i < PROJECT_THETA; i++) {
            double cosT = nodes[0][i];
            double sinT = Math.sqrt(Math.max(0.0, 1.0 - cosT * cosT));
            double wT = nodes[1][i];
            for (int j = 0; j < PROJECT_PHI; j++) {
                double phi = j * dPhi;
                Vec3 d = new Vec3(sinT * StrictMath.cos(phi), sinT * StrictMath.sin(phi), cosT);
                double w = wT * dPhi;
                double value = env.applyAsDouble(d) * w;
                basis(d, y);
                for (int k = 0; k < COEFFICIENTS; k++) {
                    c[k] += value * y[k];
                }
            }
        }
        return c;
    }

    /**
     * Dreht eine Projektion: liefert die Koeffizienten der um {@code q} gedrehten Umgebung
     * {@code env'(d) = env(q⁻¹ d)}.
     *
     * @param c Koeffizienten der ursprünglichen Umgebung
     * @param q Drehung als Einheitsquaternion
     * @return gedrehte Koeffizienten
     */
    public static double[] rotate(double[] c, Quat q) {
        double[][] d = rotationMatrix(q);
        double[] out = new double[COEFFICIENTS];
        for (int m = 0; m < COEFFICIENTS; m++) {
            for (int n = 0; n < COEFFICIENTS; n++) {
                out[m] += d[m][n] * c[n];
            }
        }
        return out;
    }

    /**
     * Rotationsmatrix der Basis: {@code D_mn = ∫ Y_m(R e) Y_n(e) dΩ}.
     *
     * @param q Drehung
     * @return 9×9-Matrix
     */
    static double[][] rotationMatrix(Quat q) {
        double[][] nodes = gaussLegendre(ROTATE_THETA);
        double[][] d = new double[COEFFICIENTS][COEFFICIENTS];
        double[] yE = new double[COEFFICIENTS];
        double[] yR = new double[COEFFICIENTS];
        double dPhi = 2.0 * Math.PI / ROTATE_PHI;
        for (int i = 0; i < ROTATE_THETA; i++) {
            double cosT = nodes[0][i];
            double sinT = Math.sqrt(Math.max(0.0, 1.0 - cosT * cosT));
            double wT = nodes[1][i];
            for (int j = 0; j < ROTATE_PHI; j++) {
                double phi = j * dPhi;
                Vec3 e = new Vec3(sinT * StrictMath.cos(phi), sinT * StrictMath.sin(phi), cosT);
                double w = wT * dPhi;
                basis(e, yE);
                basis(q.rotate(e), yR);
                for (int m = 0; m < COEFFICIENTS; m++) {
                    for (int n = 0; n < COEFFICIENTS; n++) {
                        d[m][n] += w * yR[m] * yE[n];
                    }
                }
            }
        }
        return d;
    }

    /**
     * Gauß-Legendre-Stützstellen und Gewichte auf {@code [-1, 1]}.
     *
     * @param n Anzahl Stützstellen, positiv
     * @return {@code {nodes, weights}}
     */
    static double[][] gaussLegendre(int n) {
        double[] x = new double[n];
        double[] w = new double[n];
        for (int i = 0; i < n; i++) {
            double z = Math.cos(Math.PI * (i + 0.75) / (n + 0.5));
            double pp = 0.0;
            for (int iter = 0; iter < 100; iter++) {
                double p1 = 1.0;
                double p2 = 0.0;
                for (int j = 0; j < n; j++) {
                    double p3 = p2;
                    p2 = p1;
                    p1 = ((2.0 * j + 1.0) * z * p2 - j * p3) / (j + 1.0);
                }
                pp = n * (z * p1 - p2) / (z * z - 1.0);
                double z1 = z;
                z = z1 - p1 / pp;
                if (Math.abs(z - z1) < 1e-15) {
                    break;
                }
            }
            x[i] = z;
            w[i] = 2.0 / ((1.0 - z * z) * pp * pp);
        }
        return new double[][] {x, w};
    }
}
