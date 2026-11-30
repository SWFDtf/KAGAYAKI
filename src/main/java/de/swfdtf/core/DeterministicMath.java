package de.swfdtf.core;

/**
 * Plattformunabhängige Mathematik für deterministische Simulationen ({@code #2247}).
 *
 * <p>Alle transzendenten Funktionen delegieren an {@link StrictMath} (fdlibm-Ergebnisse, bitgleich auf jeder JVM
 * und CPU), niemals an {@link Math}, dessen Intrinsics je nach Plattform im letzten ULP abweichen dürfen.</p>
 */
@Deterministic
public final class DeterministicMath {

    private DeterministicMath() {
    }

    /**
     * Sinus (Bogenmaß).
     *
     * @param radians Winkel
     * @return {@code StrictMath.sin(radians)}
     */
    public static double sin(double radians) {
        return StrictMath.sin(radians);
    }

    /**
     * Kosinus (Bogenmaß).
     *
     * @param radians Winkel
     * @return {@code StrictMath.cos(radians)}
     */
    public static double cos(double radians) {
        return StrictMath.cos(radians);
    }

    /**
     * Arkustangens mit Quadrantenkorrektur.
     *
     * @param y Ordinate
     * @param x Abszisse
     * @return Winkel in {@code [-π, π]}
     */
    public static double atan2(double y, double x) {
        return StrictMath.atan2(y, x);
    }

    /**
     * Quadratwurzel.
     *
     * @param value Wert
     * @return {@code StrictMath.sqrt(value)}
     */
    public static double sqrt(double value) {
        return StrictMath.sqrt(value);
    }

    /**
     * Potenz.
     *
     * @param base     Basis
     * @param exponent Exponent
     * @return {@code StrictMath.pow(base, exponent)}
     */
    public static double pow(double base, double exponent) {
        return StrictMath.pow(base, exponent);
    }

    /**
     * Exponentialfunktion.
     *
     * @param value Exponent
     * @return {@code StrictMath.exp(value)}
     */
    public static double exp(double value) {
        return StrictMath.exp(value);
    }

    /**
     * Natürlicher Logarithmus.
     *
     * @param value Argument
     * @return {@code StrictMath.log(value)}
     */
    public static double log(double value) {
        return StrictMath.log(value);
    }

    /**
     * Euklidische Länge ohne Zwischenüberlauf.
     *
     * @param x erste Komponente
     * @param y zweite Komponente
     * @return {@code StrictMath.hypot(x, y)}
     */
    public static double hypot(double x, double y) {
        return StrictMath.hypot(x, y);
    }

    /**
     * Grad → Bogenmaß.
     *
     * @param degrees Winkel in Grad
     * @return Winkel im Bogenmaß
     */
    public static double toRadians(double degrees) {
        return StrictMath.toRadians(degrees);
    }

    /**
     * Bogenmaß → Grad.
     *
     * @param radians Winkel im Bogenmaß
     * @return Winkel in Grad
     */
    public static double toDegrees(double radians) {
        return StrictMath.toDegrees(radians);
    }

    /**
     * Normalisiert einen Winkel auf {@code (-180°, 180°]}.
     *
     * @param degrees Winkel in Grad
     * @return normalisierter Winkel
     */
    public static double wrapDegrees(double degrees) {
        double wrapped = degrees % 360.0;
        if (wrapped <= -180.0) {
            wrapped += 360.0;
        } else if (wrapped > 180.0) {
            wrapped -= 360.0;
        }
        return wrapped;
    }
}
