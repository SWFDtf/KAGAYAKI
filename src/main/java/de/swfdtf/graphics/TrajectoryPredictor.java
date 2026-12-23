package de.swfdtf.graphics;

import java.util.Optional;

/**
 * Vorhersage von Wurf- und Dash-Bahnen mit Abprallern auf Boden und Wänden ({@code #1151}).
 *
 * <p>Vorhersage und echtes Projektil verwenden denselben Integrator ({@link Projectile#step(double)}) mit fester
 * Schrittweite. Dadurch stimmt der vorhergesagte Auftreffpunkt exakt mit dem Treffer des echten Projektils überein,
 * wenn beide dieselben Anfangsbedingungen und dieselbe Schrittweite verwenden.
 */
public final class TrajectoryPredictor {

    private final double gravityX;
    private final double gravityY;
    private final double floorY;
    private final double minX;
    private final double maxX;
    private final double restitution;

    /**
     * Ergebnis eines vorhergesagten Bodentreffers.
     *
     * @param x X-Koordinate des Treffers
     * @param y Y-Koordinate des Treffers (entspricht der Bodenhöhe)
     * @param step Schrittindex des Treffers, beginnend bei 1
     * @param bounces Anzahl der Abpraller bis zum Treffer
     */
    public record Impact(double x, double y, int step, int bounces) {
    }

    /**
     * Erzeugt eine Welt mit Gravitation, Boden und seitlichen Wänden.
     *
     * @param gravityX Gravitation X in Einheiten pro Sekunde²
     * @param gravityY Gravitation Y in Einheiten pro Sekunde²
     * @param floorY Bodenhöhe, Projektile prallen unterhalb davon ab
     * @param minX linke Wand
     * @param maxX rechte Wand
     * @param restitution Rückprallfaktor in {@code [0, 1]} für Geschwindigkeitskomponenten
     * @throws IllegalArgumentException bei ungültigem Rückprallfaktor oder {@code minX >= maxX}
     */
    public TrajectoryPredictor(double gravityX, double gravityY, double floorY, double minX, double maxX,
                               double restitution) {
        if (restitution < 0.0 || restitution > 1.0) {
            throw new IllegalArgumentException("restitution muss in [0, 1] liegen");
        }
        if (minX >= maxX) {
            throw new IllegalArgumentException("minX muss kleiner als maxX sein");
        }
        this.gravityX = gravityX;
        this.gravityY = gravityY;
        this.floorY = floorY;
        this.minX = minX;
        this.maxX = maxX;
        this.restitution = restitution;
    }

    /**
     * Startet ein Projektil in dieser Welt.
     *
     * @param x Start-X
     * @param y Start-Y
     * @param vx Start-Geschwindigkeit X
     * @param vy Start-Geschwindigkeit Y
     * @return neues Projektil
     */
    public Projectile launch(double x, double y, double vx, double vy) {
        return new Projectile(x, y, vx, vy);
    }

    /**
     * Simuliert {@code steps} Fixed-Timestep-Schritte voraus und liefert den ersten Bodentreffer.
     *
     * @param x Start-X
     * @param y Start-Y
     * @param vx Start-Geschwindigkeit X
     * @param vy Start-Geschwindigkeit Y
     * @param dt feste Schrittweite, positiv
     * @param steps maximale Schrittanzahl, positiv
     * @return erster Bodentreffer oder leer, wenn innerhalb der Schritte keiner stattfindet
     * @throws IllegalArgumentException bei ungültiger Schrittweite oder Schrittanzahl
     */
    public Optional<Impact> predictFirstFloorImpact(double x, double y, double vx, double vy, double dt, int steps) {
        if (dt <= 0.0 || steps <= 0) {
            throw new IllegalArgumentException("dt und steps müssen positiv sein");
        }
        Projectile p = launch(x, y, vx, vy);
        for (int i = 1; i <= steps; i++) {
            p.step(dt);
            if (p.lastStepHitFloor()) {
                return Optional.of(new Impact(p.x(), p.y(), i, p.bounces()));
            }
        }
        return Optional.empty();
    }

    /**
     * Ein Projektil in der Welt dieses Prädiktors.
     */
    public final class Projectile {

        private double px;
        private double py;
        private double pvx;
        private double pvy;
        private int bounceCount;
        private boolean floorHit;

        private Projectile(double x, double y, double vx, double vy) {
            this.px = x;
            this.py = y;
            this.pvx = vx;
            this.pvy = vy;
        }

        /**
         * Integriert einen Schritt mit semi-impliziter Euler-Integration und prüft Boden und Wände.
         *
         * @param dt feste Schrittweite, positiv
         */
        public void step(double dt) {
            pvx += gravityX * dt;
            pvy += gravityY * dt;
            px += pvx * dt;
            py += pvy * dt;
            floorHit = false;
            if (py < floorY) {
                py = floorY + (floorY - py);
                pvy = -restitution * pvy;
                bounceCount++;
                floorHit = true;
            }
            if (px < minX) {
                px = minX + (minX - px);
                pvx = -restitution * pvx;
                bounceCount++;
            } else if (px > maxX) {
                px = maxX - (px - maxX);
                pvx = -restitution * pvx;
                bounceCount++;
            }
        }

        /**
         * Prüft, ob der letzte Schritt einen Bodenkontakt hatte.
         *
         * @return {@code true} nach einem Bodenkontakt im letzten Schritt
         */
        public boolean lastStepHitFloor() {
            return floorHit;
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
         * Liefert die Geschwindigkeit X.
         *
         * @return Geschwindigkeit X
         */
        public double vx() {
            return pvx;
        }

        /**
         * Liefert die Geschwindigkeit Y.
         *
         * @return Geschwindigkeit Y
         */
        public double vy() {
            return pvy;
        }

        /**
         * Liefert die Anzahl der bisherigen Abpraller an Boden und Wänden.
         *
         * @return Abpraller-Anzahl
         */
        public int bounces() {
            return bounceCount;
        }
    }
}
