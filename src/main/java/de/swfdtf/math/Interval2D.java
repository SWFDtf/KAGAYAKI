package de.swfdtf.math;

/**
 * Intervall-Arithmetik für garantiert konservative 2D-Hüllen ({@code #1218}).
 *
 * <p>Ein Kubik-Bézier-Segment wird über einem Parameterintervall {@code [t0, t1]} in Bernstein-Form mit
 * Intervall-Arithmetik ausgewertet; das Ergebnis enthält alle Kurvenpunkte des Teilintervalls. Liegt die so
 * berechnete Hülle außerhalb eines Zielrechtecks, gibt es für dieses Teilintervall garantiert keinen Schnittpunkt.</p>
 */
public final class Interval2D {

    /**
     * Abgeschlossenes Intervall {@code [lo, hi]}.
     *
     * @param lo untere Grenze
     * @param hi obere Grenze
     */
    public record Interval(double lo, double hi) {

        /**
         * Erzeugt ein Intervall; die Grenzen werden sortiert.
         *
         * @param a erste Grenze
         * @param b zweite Grenze
         * @return Intervall
         */
        public static Interval of(double a, double b) {
            return new Interval(Math.min(a, b), Math.max(a, b));
        }

        /**
         * Summe.
         *
         * @param o Summand
         * @return Intervall-Summe
         */
        public Interval add(Interval o) {
            return new Interval(lo + o.lo, hi + o.hi);
        }

        /**
         * Produkt.
         *
         * @param o Faktor
         * @return Intervall-Produkt (alle vier Eckprodukte)
         */
        public Interval mul(Interval o) {
            double p1 = lo * o.lo;
            double p2 = lo * o.hi;
            double p3 = hi * o.lo;
            double p4 = hi * o.hi;
            return new Interval(Math.min(Math.min(p1, p2), Math.min(p3, p4)),
                    Math.max(Math.max(p1, p2), Math.max(p3, p4)));
        }

        /**
         * Skalierung mit einer Konstanten.
         *
         * @param k Faktor
         * @return skaliertes Intervall
         */
        public Interval scale(double k) {
            return Interval.of(lo * k, hi * k);
        }

        /**
         * Prüft, ob sich zwei Intervalle schneiden.
         *
         * @param o anderes Intervall
         * @return {@code true}, wenn der Schnitt nicht leer ist
         */
        public boolean overlaps(Interval o) {
            return lo <= o.hi && o.lo <= hi;
        }
    }

    /**
     * Achsenparalleles Rechteck aus zwei Intervallen.
     *
     * @param x x-Intervall
     * @param y y-Intervall
     */
    public record Box(Interval x, Interval y) {

        /**
         * Prüft Überlappung zweier Rechtecke.
         *
         * @param o anderes Rechteck
         * @return {@code true}, wenn sie sich schneiden
         */
        public boolean overlaps(Box o) {
            return x.overlaps(o.x) && y.overlaps(o.y);
        }
    }

    private Interval2D() {
    }

    /**
     * Konservative Hülle eines kubischen Bézier-Segments über dem Parameterintervall {@code [t0, t1]}.
     *
     * @param controlXY Kontrollpunkte {@code x0, y0, …, x3, y3}
     * @param t0        unterer Parameter in {@code [0, 1]}
     * @param t1        oberer Parameter in {@code [0, 1]}
     * @return umschließendes Rechteck
     * @throws IllegalArgumentException bei falscher Länge oder ungültigem Parameterintervall
     */
    public static Box cubicHull(double[] controlXY, double t0, double t1) {
        if (controlXY == null || controlXY.length != 8) {
            throw new IllegalArgumentException("cubic segment needs 8 coordinates");
        }
        if (!(t0 >= 0.0 && t1 <= 1.0 && t0 <= t1)) {
            throw new IllegalArgumentException("parameter interval must lie in [0, 1]");
        }
        Interval t = new Interval(t0, t1);
        Interval u = new Interval(1.0 - t1, 1.0 - t0);
        Interval b0 = u.mul(u).mul(u);
        Interval b1 = u.mul(u).mul(t).scale(3.0);
        Interval b2 = u.mul(t).mul(t).scale(3.0);
        Interval b3 = t.mul(t).mul(t);
        Interval[] basis = {b0, b1, b2, b3};
        Interval x = new Interval(0.0, 0.0);
        Interval y = new Interval(0.0, 0.0);
        for (int i = 0; i < 4; i++) {
            x = x.add(basis[i].scale(controlXY[2 * i]));
            y = y.add(basis[i].scale(controlXY[2 * i + 1]));
        }
        return new Box(x, y);
    }
}
