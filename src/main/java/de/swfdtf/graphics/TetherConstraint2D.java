package de.swfdtf.graphics;

/**
 * Begrenzt den Maximalabstand zweier bewegter Figuren, hart oder elastisch, mit Impulsverteilung nach Masse
 * ({@code #1186}).
 *
 * <p>Ist der Abstand größer als {@code maxLength}, wird die Überdehnung proportional zu den inversen Massen auf beide
 * Partner verteilt: die leichtere Figur bewegt sich mehr. Die Steifigkeit bestimmt, welcher Anteil der Überdehnung je
 * Durchlauf korrigiert wird; {@code 1} ist hart und löst die Bedingung in einem Durchlauf exakt. Zusätzlich wird die
 * auseinanderlaufende Relativgeschwindigkeit entlang der Verbindung entfernt.
 */
public final class TetherConstraint2D {

    private final double maxLength;
    private final double stiffness;

    /**
     * Ein Akteur mit Position, Geschwindigkeit und inverser Masse.
     */
    public static final class Particle {

        private double px;
        private double py;
        private double vx;
        private double vy;
        private final double invMass;

        /**
         * Erzeugt einen Akteur.
         *
         * @param x Position X
         * @param y Position Y
         * @param mass Masse, positiv; {@link Double#POSITIVE_INFINITY} ergibt eine inverse Masse von {@code 0}, der
         *             Akteur bewegt sich dann nicht
         * @throws IllegalArgumentException wenn die Masse nicht positiv ist
         */
        public Particle(double x, double y, double mass) {
            if (mass <= 0.0) {
                throw new IllegalArgumentException("Masse muss positiv sein");
            }
            this.px = x;
            this.py = y;
            this.invMass = 1.0 / mass;
        }

        /**
         * Liefert die X-Position.
         *
         * @return X-Koordinate
         */
        public double x() {
            return px;
        }

        /**
         * Liefert die Y-Position.
         *
         * @return Y-Koordinate
         */
        public double y() {
            return py;
        }

        /**
         * Setzt die Geschwindigkeit.
         *
         * @param vx Geschwindigkeit X
         * @param vy Geschwindigkeit Y
         */
        public void setVelocity(double vx, double vy) {
            this.vx = vx;
            this.vy = vy;
        }

        /**
         * Liefert die Geschwindigkeit X.
         *
         * @return Geschwindigkeit X
         */
        public double vx() {
            return vx;
        }

        /**
         * Liefert die Geschwindigkeit Y.
         *
         * @return Geschwindigkeit Y
         */
        public double vy() {
            return vy;
        }
    }

    /**
     * Erzeugt eine Verbindung mit maximalem Abstand.
     *
     * @param maxLength maximaler Abstand, nicht negativ
     * @param stiffness Steifigkeit in {@code (0, 1]}; {@code 1} ist hart
     * @throws IllegalArgumentException bei ungültigen Parametern
     */
    public TetherConstraint2D(double maxLength, double stiffness) {
        if (maxLength < 0.0 || stiffness <= 0.0 || stiffness > 1.0) {
            throw new IllegalArgumentException("maxLength nicht negativ, stiffness in (0, 1]");
        }
        this.maxLength = maxLength;
        this.stiffness = stiffness;
    }

    /**
     * Führt einen Constraint-Durchlauf zwischen zwei Akteuren aus.
     *
     * @param a erster Akteur
     * @param b zweiter Akteur
     */
    public void solve(Particle a, Particle b) {
        double dx = b.px - a.px;
        double dy = b.py - a.py;
        double dist = Math.hypot(dx, dy);
        if (dist <= maxLength || dist == 0.0) {
            return;
        }
        double nx = dx / dist;
        double ny = dy / dist;
        double weightSum = a.invMass + b.invMass;
        if (weightSum == 0.0) {
            return;
        }
        double excess = (dist - maxLength) * stiffness;
        double wa = a.invMass / weightSum;
        double wb = b.invMass / weightSum;
        a.px += nx * excess * wa;
        a.py += ny * excess * wa;
        b.px -= nx * excess * wb;
        b.py -= ny * excess * wb;
        double relN = (b.vx - a.vx) * nx + (b.vy - a.vy) * ny;
        if (relN > 0.0) {
            a.vx += nx * relN * wa;
            a.vy += ny * relN * wa;
            b.vx -= nx * relN * wb;
            b.vy -= ny * relN * wb;
        }
    }

    /**
     * Liefert den maximalen Abstand.
     *
     * @return maximaler Abstand
     */
    public double maxLength() {
        return maxLength;
    }
}
