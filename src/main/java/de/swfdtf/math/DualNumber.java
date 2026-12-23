package de.swfdtf.math;

/**
 * Vorwärtsmodus-Automatische-Differenzierung mit dualen Zahlen {@code a + b·ε} ({@code ε² = 0}, {@code #1152}).
 *
 * <p>Jede Operation trägt Funktionswert und Ableitung gleichzeitig mit; damit entfallen endliche Differenzen in
 * Newton-Lösern und inverser Kinematik.</p>
 *
 * @param value Funktionswert
 * @param deriv Ableitung nach der Eingangsvariablen
 */
public record DualNumber(double value, double deriv) {

    /**
     * Konstante ohne Ableitung.
     *
     * @param c Wert
     * @return duale Zahl {@code (c, 0)}
     */
    public static DualNumber constant(double c) {
        return new DualNumber(c, 0.0);
    }

    /**
     * Eingangsvariable mit Ableitung 1.
     *
     * @param x Wert
     * @return duale Zahl {@code (x, 1)}
     */
    public static DualNumber variable(double x) {
        return new DualNumber(x, 1.0);
    }

    /**
     * Summe.
     *
     * @param o Summand
     * @return {@code this + o}
     */
    public DualNumber add(DualNumber o) {
        return new DualNumber(value + o.value, deriv + o.deriv);
    }

    /**
     * Differenz.
     *
     * @param o Subtrahend
     * @return {@code this − o}
     */
    public DualNumber sub(DualNumber o) {
        return new DualNumber(value - o.value, deriv - o.deriv);
    }

    /**
     * Produkt mit Produktregel.
     *
     * @param o Faktor
     * @return {@code this · o}
     */
    public DualNumber mul(DualNumber o) {
        return new DualNumber(value * o.value, deriv * o.value + value * o.deriv);
    }

    /**
     * Quotient mit Quotientenregel.
     *
     * @param o Nenner
     * @return {@code this / o}
     */
    public DualNumber div(DualNumber o) {
        double inv = 1.0 / o.value;
        return new DualNumber(value * inv, (deriv * o.value - value * o.deriv) * inv * inv);
    }

    /**
     * Sinus mit Kettenregel.
     *
     * @return {@code sin(this)}
     */
    public DualNumber sin() {
        return new DualNumber(Math.sin(value), Math.cos(value) * deriv);
    }

    /**
     * Kosinus mit Kettenregel.
     *
     * @return {@code cos(this)}
     */
    public DualNumber cos() {
        return new DualNumber(Math.cos(value), -Math.sin(value) * deriv);
    }

    /**
     * Exponentialfunktion.
     *
     * @return {@code exp(this)}
     */
    public DualNumber exp() {
        double e = Math.exp(value);
        return new DualNumber(e, e * deriv);
    }

    /**
     * Natürlicher Logarithmus.
     *
     * @return {@code ln(this)}
     */
    public DualNumber log() {
        return new DualNumber(Math.log(value), deriv / value);
    }

    /**
     * Quadratwurzel.
     *
     * @return {@code sqrt(this)}
     */
    public DualNumber sqrt() {
        double s = Math.sqrt(value);
        return new DualNumber(s, deriv / (2.0 * s));
    }

    /**
     * Potenz mit konstantem Exponenten.
     *
     * @param n Exponent
     * @return {@code this^n}
     */
    public DualNumber pow(double n) {
        double p = Math.pow(value, n - 1.0);
        return new DualNumber(p * value, n * p * deriv);
    }
}
