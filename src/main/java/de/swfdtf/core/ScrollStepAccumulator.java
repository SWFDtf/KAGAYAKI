package de.swfdtf.core;

/**
 * Sammelt feine Rad-Deltas hochauflösender Mäuse und gibt ganze Menüschritte aus ({@code #2595}).
 */
public final class ScrollStepAccumulator {

    private static final double EPSILON = 1e-6;

    private double remainder;

    /** Erzeugt einen leeren Sammler. */
    public ScrollStepAccumulator() {
    }

    /**
     * Nimmt ein Delta auf.
     *
     * @param delta Rasten, auch Bruchteile
     * @return Anzahl voller Schritte mit Vorzeichen; der Rest bleibt erhalten
     */
    public int add(double delta) {
        if (!Double.isFinite(delta)) {
            return 0;
        }
        remainder += delta;
        int steps = (int) (remainder + Math.copySign(EPSILON, remainder));
        remainder -= steps;
        return steps;
    }

    /** Verwirft den Rest, etwa beim Wechsel der Liste. */
    public void reset() {
        remainder = 0.0;
    }

    /**
     * Liefert: noch nicht verbrauchter Anteil.
     *
     * @return noch nicht verbrauchter Anteil
     */
    public double remainder() {
        return remainder;
    }
}
