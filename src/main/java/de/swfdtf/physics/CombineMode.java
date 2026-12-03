package de.swfdtf.physics;

/**
 * Regel, nach der zwei Material-Werte (Reibung bzw. Restitution) zu einem Kontaktwert verschmolzen werden
 * ({@code #3651}).
 *
 * <p>Haben beide Materialien unterschiedliche Modi, gewinnt der Modus mit der höheren {@link #priority()}
 * ({@link #AVERAGE} &lt; {@link #MIN} &lt; {@link #MULTIPLY} &lt; {@link #MAX}), wie bei gängigen Physik-Engines.</p>
 */
public enum CombineMode {

    /** Arithmetisches Mittel {@code (a + b) / 2}. */
    AVERAGE(0),
    /** Kleinerer Wert. */
    MIN(1),
    /** Produkt {@code a · b}. */
    MULTIPLY(2),
    /** Größerer Wert. */
    MAX(3);

    private final int priority;

    CombineMode(int priority) {
        this.priority = priority;
    }

    /**
     * Rang bei unterschiedlichen Modi beider Kontaktpartner (höher gewinnt).
     *
     * @return Priorität
     */
    public int priority() {
        return priority;
    }

    /**
     * Verschmilzt zwei Werte.
     *
     * @param a Wert des ersten Materials
     * @param b Wert des zweiten Materials
     * @return kombinierter Wert
     */
    public double combine(double a, double b) {
        return switch (this) {
            case AVERAGE -> 0.5 * (a + b);
            case MIN -> Math.min(a, b);
            case MULTIPLY -> a * b;
            case MAX -> Math.max(a, b);
        };
    }

    /**
     * Wählt den gültigen Modus eines Kontaktpaars.
     *
     * @param a Modus des ersten Materials
     * @param b Modus des zweiten Materials
     * @return Modus mit der höheren Priorität (bei Gleichstand {@code a})
     */
    public static CombineMode resolve(CombineMode a, CombineMode b) {
        return b.priority > a.priority ? b : a;
    }
}
