package de.swfdtf.math;

/**
 * Unveränderliches, deterministisches Einheitsquaternion für Starrkörper-Orientierungen ({@code #3627}).
 *
 * <p>Konvention: {@code q = (x, y, z, w)} mit Vektorteil {@code (x, y, z)} und Skalarteil {@code w}; die
 * Multiplikation {@code a.mul(b)} entspricht der Rotation „erst {@code b}, dann {@code a}“. Trigonometrie nutzt
 * {@link StrictMath}; alle Formeln sind FMA-frei mit fester Auswertungsreihenfolge geschrieben und damit bitidentisch
 * reproduzierbar.</p>
 *
 * @param x x-Komponente des Vektorteils
 * @param y y-Komponente des Vektorteils
 * @param z z-Komponente des Vektorteils
 * @param w Skalarteil
 */
public record Quat(double x, double y, double z, double w) {

    /** Identitätsrotation. */
    public static final Quat IDENTITY = new Quat(0.0, 0.0, 0.0, 1.0);

    /** Schwelle, unterhalb derer die Exponentialabbildung per Taylor-Reihe ausgewertet wird. */
    private static final double SMALL_ANGLE = 1.0e-6;

    /**
     * Erzeugt eine Rotation um eine Achse.
     *
     * @param axis    Rotationsachse (wird normiert)
     * @param radians Winkel im Bogenmaß
     * @return Einheitsquaternion
     */
    public static Quat fromAxisAngle(Vec3 axis, double radians) {
        Vec3 n = axis.normalize();
        double half = radians * 0.5;
        double s = StrictMath.sin(half);
        return new Quat(n.x() * s, n.y() * s, n.z() * s, StrictMath.cos(half));
    }

    /**
     * Normierte Exponentialabbildung eines Rotationsvektors {@code v = axis * angle} auf ein Einheitsquaternion.
     *
     * <p>Für sehr kleine Winkel wird die Taylor-Entwicklung {@code sin(θ/2)/θ ≈ 1/2 - θ²/48} verwendet, damit keine
     * Division durch null oder Auslöschung entsteht.</p>
     *
     * @param rotation Rotationsvektor (Achse × Winkel im Bogenmaß)
     * @return normiertes Quaternion
     */
    public static Quat exp(Vec3 rotation) {
        double angleSq = rotation.lengthSquared();
        double angle = Math.sqrt(angleSq);
        double k;
        double c;
        if (angle < SMALL_ANGLE) {
            k = 0.5 - angleSq / 48.0;
            c = 1.0 - angleSq / 8.0;
        } else {
            double half = angle * 0.5;
            k = StrictMath.sin(half) / angle;
            c = StrictMath.cos(half);
        }
        return new Quat(rotation.x() * k, rotation.y() * k, rotation.z() * k, c).normalize();
    }

    /**
     * Hamilton-Produkt {@code this * o}.
     *
     * @param o rechter Faktor
     * @return Produkt
     */
    public Quat mul(Quat o) {
        return new Quat(
                w * o.x + x * o.w + y * o.z - z * o.y,
                w * o.y - x * o.z + y * o.w + z * o.x,
                w * o.z + x * o.y - y * o.x + z * o.w,
                w * o.w - x * o.x - y * o.y - z * o.z);
    }

    /**
     * Konjugiertes Quaternion (Inverse für Einheitsquaternionen).
     *
     * @return {@code (-x, -y, -z, w)}
     */
    public Quat conjugate() {
        return new Quat(-x, -y, -z, w);
    }

    /**
     * Skalarprodukt zweier Quaternionen.
     *
     * @param o zweites Quaternion
     * @return Skalarprodukt
     */
    public double dot(Quat o) {
        return x * o.x + y * o.y + z * o.z + w * o.w;
    }

    /**
     * Quadrierte Norm.
     *
     * @return {@code |q|²}
     */
    public double lengthSquared() {
        return x * x + y * y + z * z + w * w;
    }

    /**
     * Normiert das Quaternion; das Nullquaternion wird zur Identität.
     *
     * @return Einheitsquaternion
     */
    public Quat normalize() {
        double len = Math.sqrt(lengthSquared());
        if (len == 0.0) {
            return IDENTITY;
        }
        double inv = 1.0 / len;
        return new Quat(x * inv, y * inv, z * inv, w * inv);
    }

    /**
     * Rotiert einen Vektor ({@code q v q*}) über die Rodrigues-Form {@code v + 2w(u×v) + 2u×(u×v)}.
     *
     * @param v zu rotierender Vektor
     * @return rotierter Vektor
     */
    public Vec3 rotate(Vec3 v) {
        double tx = 2.0 * (y * v.z() - z * v.y());
        double ty = 2.0 * (z * v.x() - x * v.z());
        double tz = 2.0 * (x * v.y() - y * v.x());
        return new Vec3(
                v.x() + w * tx + (y * tz - z * ty),
                v.y() + w * ty + (z * tx - x * tz),
                v.z() + w * tz + (x * ty - y * tx));
    }

    /**
     * Rotiert einen Vektor mit der inversen Rotation.
     *
     * @param v zu rotierender Vektor
     * @return {@code q* v q}
     */
    public Vec3 inverseRotate(Vec3 v) {
        return conjugate().rotate(v);
    }

    /**
     * Integriert eine Winkelgeschwindigkeit über einen Zeitschritt: {@code exp(ω·dt) * q}, anschließend normiert.
     *
     * @param angularVelocity Winkelgeschwindigkeit im Weltraum (rad/s)
     * @param dt              Zeitschritt in Sekunden
     * @return neue, normierte Orientierung
     */
    public Quat integrate(Vec3 angularVelocity, double dt) {
        return exp(angularVelocity.scale(dt)).mul(this).normalize();
    }

    /**
     * Normierte lineare Interpolation auf dem kürzesten Weg.
     *
     * @param target Ziel ({@code t = 1})
     * @param t      Interpolationsfaktor
     * @return normiertes Zwischenquaternion
     */
    public Quat nlerp(Quat target, double t) {
        double sign = dot(target) < 0.0 ? -1.0 : 1.0;
        return new Quat(
                x + (target.x * sign - x) * t,
                y + (target.y * sign - y) * t,
                z + (target.z * sign - z) * t,
                w + (target.w * sign - w) * t).normalize();
    }

    /**
     * Rotationsmatrix dieses (als normiert angenommenen) Quaternions.
     *
     * @return orthonormale 3×3-Rotationsmatrix
     */
    public Mat3 toMat3() {
        double xx = x * x;
        double yy = y * y;
        double zz = z * z;
        double xy = x * y;
        double xz = x * z;
        double yz = y * z;
        double wx = w * x;
        double wy = w * y;
        double wz = w * z;
        return new Mat3(
                1.0 - 2.0 * (yy + zz), 2.0 * (xy - wz), 2.0 * (xz + wy),
                2.0 * (xy + wz), 1.0 - 2.0 * (xx + zz), 2.0 * (yz - wx),
                2.0 * (xz - wy), 2.0 * (yz + wx), 1.0 - 2.0 * (xx + yy));
    }

    /**
     * Prüft, ob alle Komponenten endlich sind.
     *
     * @return {@code true}, wenn weder NaN noch Unendlichkeit vorkommt
     */
    public boolean isFinite() {
        return Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z) && Double.isFinite(w);
    }
}
