package de.swfdtf.graphics;

/**
 * Wasserzone mit archimedischem Auftrieb und quadratischem Strömungswiderstand ({@code #1090}).
 *
 * <p>Bildschirmkoordinaten (Y nach unten). Die Dichte eines Körpers ist relativ zum Wasser ({@code 1.0}). Der
 * Auftrieb ist proportional zur eingetauchten Fläche der Hitbox. Zusätzlich zum quadratischen Widerstand wirkt eine
 * kleine lineare Zähigkeit, damit Körper in endlicher Zeit zur Ruhe kommen (quadratischer Widerstand allein klingt
 * nur wie {@code 1/t} ab).</p>
 */
public final class BuoyancyZone2D {

    private static final double MAX_SUBSTEP = 1.0 / 240.0;

    private final double minX;
    private final double surfaceY;
    private final double maxX;
    private final double bottomY;
    private final double gravity;
    private final double quadraticDrag;
    private final double linearDrag;
    private double flowX;
    private double flowY;

    /**
     * Schwimmender Körper (Mittelpunkt, Maße, Dichte, Geschwindigkeit).
     */
    public static final class Body {

        private final double width;
        private final double height;
        private final double density;
        private double x;
        private double y;
        private double vx;
        private double vy;

        /**
         * Erzeugt einen ruhenden Körper.
         *
         * @param x       Mittelpunkt X
         * @param y       Mittelpunkt Y
         * @param width   Breite
         * @param height  Höhe
         * @param density Dichte relativ zum Wasser (positiv)
         */
        public Body(double x, double y, double width, double height, double density) {
            if (!(width > 0.0 && height > 0.0 && density > 0.0)) {
                throw new IllegalArgumentException("Maße und Dichte müssen positiv sein");
            }
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
            this.density = density;
        }

        /**
         * Mittelpunkt X.
         *
         * @return X
         */
        public double x() {
            return x;
        }

        /**
         * Mittelpunkt Y.
         *
         * @return Y
         */
        public double y() {
            return y;
        }

        /**
         * Geschwindigkeit X.
         *
         * @return X-Anteil
         */
        public double vx() {
            return vx;
        }

        /**
         * Geschwindigkeit Y.
         *
         * @return Y-Anteil
         */
        public double vy() {
            return vy;
        }

        /**
         * Addiert eine Geschwindigkeitsänderung (Schwimmzug).
         *
         * @param dvx Änderung X
         * @param dvy Änderung Y
         */
        public void impulse(double dvx, double dvy) {
            vx += dvx;
            vy += dvy;
        }
    }

    /**
     * Erzeugt eine Zone.
     *
     * @param minX          linke Kante
     * @param surfaceY      Wasseroberfläche
     * @param maxX          rechte Kante
     * @param bottomY       Grund
     * @param gravity       Schwerkraft (positiv)
     * @param quadraticDrag Widerstandsbeiwert je Längeneinheit
     * @param linearDrag    lineare Zähigkeit je Sekunde
     */
    public BuoyancyZone2D(double minX, double surfaceY, double maxX, double bottomY, double gravity,
                          double quadraticDrag, double linearDrag) {
        this.minX = minX;
        this.surfaceY = surfaceY;
        this.maxX = maxX;
        this.bottomY = bottomY;
        this.gravity = gravity;
        this.quadraticDrag = quadraticDrag;
        this.linearDrag = linearDrag;
    }

    /**
     * Setzt die Strömung.
     *
     * @param x Geschwindigkeit X
     * @param y Geschwindigkeit Y
     */
    public void setFlow(double x, double y) {
        flowX = x;
        flowY = y;
    }

    /**
     * Eingetauchter Flächenanteil der Hitbox.
     *
     * @param body Körper
     * @return Wert in {@code [0, 1]}
     */
    public double submergedFraction(Body body) {
        double w = Math.min(maxX, body.x + body.width / 2) - Math.max(minX, body.x - body.width / 2);
        double h = Math.min(bottomY, body.y + body.height / 2) - Math.max(surfaceY, body.y - body.height / 2);
        return Math.max(0.0, w) * Math.max(0.0, h) / (body.width * body.height);
    }

    /**
     * Simuliert Schwerkraft, Auftrieb und Widerstand.
     *
     * @param body Körper
     * @param dt   Schrittweite in s
     */
    public void step(Body body, double dt) {
        int n = Math.max(1, (int) Math.ceil(dt / MAX_SUBSTEP));
        double h = dt / n;
        for (int i = 0; i < n; i++) {
            double wet = submergedFraction(body);
            body.vy += gravity * (1.0 - wet / body.density) * h;
            double relX = body.vx - flowX;
            double relY = body.vy - flowY;
            double k = wet * (quadraticDrag * Math.hypot(relX, relY) + linearDrag);
            // Widerstand implizit, damit er bei großen Schritten nie das Vorzeichen dreht.
            double scale = 1.0 / (1.0 + k * h);
            if (wet > 0.0) {
                body.vx = flowX + relX * scale;
                body.vy = flowY + relY * scale;
            }
            body.x += body.vx * h;
            body.y += body.vy * h;
        }
    }
}
