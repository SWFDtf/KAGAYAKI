package de.swfdtf.math;

/**
 * Unveränderlicher, deterministischer 3D-Vektor mit doppelter Genauigkeit ({@code #3627}).
 *
 * <p>Alle Operationen sind IEEE-754-konform und FMA-frei formuliert: Es werden ausschließlich einzelne
 * Multiplikationen und Additionen in fester Auswertungsreihenfolge verwendet (kein {@code Math.fma}). Da Java seit
 * Version 17 durchgängig {@code strictfp}-Semantik besitzt, liefern identische Eingaben auf jeder JVM und Plattform
 * bitidentische Ergebnisse.</p>
 *
 * @param x x-Komponente
 * @param y y-Komponente
 * @param z z-Komponente
 */
public record Vec3(double x, double y, double z) {

    /** Nullvektor. */
    public static final Vec3 ZERO = new Vec3(0.0, 0.0, 0.0);

    /** Einheitsvektor entlang x. */
    public static final Vec3 UNIT_X = new Vec3(1.0, 0.0, 0.0);

    /** Einheitsvektor entlang y. */
    public static final Vec3 UNIT_Y = new Vec3(0.0, 1.0, 0.0);

    /** Einheitsvektor entlang z. */
    public static final Vec3 UNIT_Z = new Vec3(0.0, 0.0, 1.0);

    /**
     * Komponentenweise Summe.
     *
     * @param o zweiter Summand
     * @return {@code this + o}
     */
    public Vec3 add(Vec3 o) {
        return new Vec3(x + o.x, y + o.y, z + o.z);
    }

    /**
     * Komponentenweise Differenz.
     *
     * @param o Subtrahend
     * @return {@code this - o}
     */
    public Vec3 sub(Vec3 o) {
        return new Vec3(x - o.x, y - o.y, z - o.z);
    }

    /**
     * Skalierung mit einem Skalar.
     *
     * @param s Faktor
     * @return {@code this * s}
     */
    public Vec3 scale(double s) {
        return new Vec3(x * s, y * s, z * s);
    }

    /**
     * Addiert einen skalierten Vektor ({@code this + o * s}), ohne FMA.
     *
     * @param o Vektor
     * @param s Faktor
     * @return Ergebnisvektor
     */
    public Vec3 addScaled(Vec3 o, double s) {
        return new Vec3(x + o.x * s, y + o.y * s, z + o.z * s);
    }

    /**
     * Negation.
     *
     * @return {@code -this}
     */
    public Vec3 negate() {
        return new Vec3(-x, -y, -z);
    }

    /**
     * Skalarprodukt.
     *
     * @param o zweiter Vektor
     * @return {@code this · o}
     */
    public double dot(Vec3 o) {
        return x * o.x + y * o.y + z * o.z;
    }

    /**
     * Kreuzprodukt.
     *
     * @param o zweiter Vektor
     * @return {@code this × o}
     */
    public Vec3 cross(Vec3 o) {
        return new Vec3(y * o.z - z * o.y, z * o.x - x * o.z, x * o.y - y * o.x);
    }

    /**
     * Quadrierte Länge.
     *
     * @return {@code |this|²}
     */
    public double lengthSquared() {
        return x * x + y * y + z * z;
    }

    /**
     * Euklidische Länge.
     *
     * @return {@code |this|}
     */
    public double length() {
        return Math.sqrt(lengthSquared());
    }

    /**
     * Normiert den Vektor; der Nullvektor bleibt unverändert.
     *
     * @return Einheitsvektor oder {@link #ZERO}
     */
    public Vec3 normalize() {
        double len = length();
        if (len == 0.0) {
            return ZERO;
        }
        double inv = 1.0 / len;
        return new Vec3(x * inv, y * inv, z * inv);
    }

    /**
     * Lineare Interpolation zwischen {@code this} ({@code t = 0}) und {@code target} ({@code t = 1}).
     *
     * @param target Zielvektor
     * @param t      Interpolationsfaktor
     * @return interpolierter Vektor
     */
    public Vec3 lerp(Vec3 target, double t) {
        return new Vec3(x + (target.x - x) * t, y + (target.y - y) * t, z + (target.z - z) * t);
    }

    /**
     * Liefert eine Komponente per Index.
     *
     * @param axis 0 = x, 1 = y, 2 = z
     * @return Komponentenwert
     * @throws IndexOutOfBoundsException bei ungültigem Index
     */
    public double component(int axis) {
        return switch (axis) {
            case 0 -> x;
            case 1 -> y;
            case 2 -> z;
            default -> throw new IndexOutOfBoundsException("axis " + axis);
        };
    }

    /**
     * Liefert einen deterministisch gewählten, normierten Vektor senkrecht zu {@code this}.
     *
     * @return Einheitsvektor orthogonal zu {@code this} (für den Nullvektor {@link #UNIT_X})
     */
    public Vec3 anyPerpendicular() {
        Vec3 candidate = Math.abs(x) < 0.57735 ? UNIT_X : UNIT_Y;
        Vec3 perp = cross(candidate).normalize();
        return perp.equals(ZERO) ? UNIT_X : perp;
    }

    /**
     * Prüft, ob alle Komponenten endlich sind (kein NaN, keine Unendlichkeit).
     *
     * @return {@code true}, wenn alle Komponenten endlich sind
     */
    public boolean isFinite() {
        return Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z);
    }
}
