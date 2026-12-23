package de.swfdtf.math;

/**
 * Optimale starre Transformation (Rotation und Translation) zwischen zwei gepaarten 3D-Punktmengen ({@code #1746}).
 *
 * <p>Verwendet Horns Quaternion-Methode: Die Kreuzkovarianz der zentrierten Punkte wird zu einer symmetrischen
 * 4×4-Matrix umgeformt, deren größter Eigenvektor die optimale Rotation als Einheitsquaternion liefert. Reflexionen
 * sind damit ausgeschlossen. Die Translation folgt aus den Schwerpunkten.</p>
 */
public final class RigidFit3D {

    private RigidFit3D() {
    }

    /**
     * Ergebnis der Anpassung: die Transformation {@code x ↦ rotation · x + translation}.
     *
     * @param rotation    optimale Rotation als Einheitsquaternion
     * @param translation optimale Translation
     */
    public record Result(Quat rotation, Vec3 translation) {
    }

    /**
     * Berechnet die Transformation, die die Quellpunkte im Sinne der kleinsten Quadrate auf die Zielpunkte abbildet.
     *
     * @param source Quellpunkte
     * @param target zugeordnete Zielpunkte, gleiche Anzahl wie {@code source}
     * @return Rotation und Translation
     * @throws IllegalArgumentException bei ungleicher Länge oder weniger als einem Punkt
     */
    public static Result fit(Vec3[] source, Vec3[] target) {
        if (source.length != target.length || source.length == 0) {
            throw new IllegalArgumentException("Punktmengen müssen gleich lang und nicht leer sein");
        }
        Vec3 cs = centroid(source);
        Vec3 ct = centroid(target);
        double[][] s = new double[3][3];
        for (int i = 0; i < source.length; i++) {
            double[] a = components(source[i].sub(cs));
            double[] b = components(target[i].sub(ct));
            for (int r = 0; r < 3; r++) {
                for (int c = 0; c < 3; c++) {
                    s[r][c] += a[r] * b[c];
                }
            }
        }
        Quat rotation = bestRotation(s);
        Vec3 translation = ct.sub(rotation.rotate(cs));
        return new Result(rotation, translation);
    }

    private static Quat bestRotation(double[][] s) {
        double sxx = s[0][0];
        double sxy = s[0][1];
        double sxz = s[0][2];
        double syx = s[1][0];
        double syy = s[1][1];
        double syz = s[1][2];
        double szx = s[2][0];
        double szy = s[2][1];
        double szz = s[2][2];
        double[][] n = {
            {sxx + syy + szz, syz - szy, szx - sxz, sxy - syx},
            {syz - szy, sxx - syy - szz, sxy + syx, szx + sxz},
            {szx - sxz, sxy + syx, -sxx + syy - szz, syz + szy},
            {sxy - syx, szx + sxz, syz + szy, -sxx - syy + szz},
        };
        double[] q = column(SymmetricEigen.decompose(n).vectors(), 0);
        return new Quat(q[1], q[2], q[3], q[0]).normalize();
    }

    private static double[] column(double[][] m, int k) {
        double[] out = new double[m.length];
        for (int i = 0; i < m.length; i++) {
            out[i] = m[i][k];
        }
        return out;
    }

    private static double[] components(Vec3 v) {
        return new double[] {v.x(), v.y(), v.z()};
    }

    private static Vec3 centroid(Vec3[] points) {
        Vec3 sum = Vec3.ZERO;
        for (Vec3 p : points) {
            sum = sum.add(p);
        }
        return sum.scale(1.0 / points.length);
    }
}
