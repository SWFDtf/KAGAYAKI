package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Boids-Gruppensteuerung ({@code #1083}) mit Separation, Alignment und Cohesion, Sichtkegel und Nachbarschaftsradius.
 *
 * <p>Separation wirkt rundum, Alignment und Cohesion nur auf Nachbarn im Sichtkegel. Die weichen Steuerkräfte allein
 * garantieren keinen Mindestabstand; deshalb schiebt nach der Integration eine Relaxation zu nahe Paare auseinander,
 * bis {@code separationRadius} eingehalten ist.</p>
 */
public final class Flocking2D {

    private static final int MAX_RELAXATIONS = 500;
    private static final double MARGIN = 1.01;

    /**
     * Parameter des Schwarms.
     *
     * @param separationRadius Mindestabstand
     * @param neighborRadius   Nachbarschaftsradius
     * @param viewAngleDeg     Öffnungswinkel des Sichtkegels in Grad
     * @param separationWeight Gewicht der Separation
     * @param alignmentWeight  Gewicht des Alignments
     * @param cohesionWeight   Gewicht der Cohesion
     * @param maxSpeed         Höchstgeschwindigkeit
     * @param maxForce         größte Beschleunigung
     */
    public record Config(double separationRadius, double neighborRadius, double viewAngleDeg, double separationWeight,
                         double alignmentWeight, double cohesionWeight, double maxSpeed, double maxForce) {
    }

    private static final class Boid {
        private double x;
        private double y;
        private double vx;
        private double vy;
    }

    private final Config config;
    private final List<Boid> boids = new ArrayList<>();

    /**
     * Erzeugt einen leeren Schwarm.
     *
     * @param config Parameter
     */
    public Flocking2D(Config config) {
        this.config = Objects.requireNonNull(config, "config");
    }

    /**
     * Fügt einen Agenten hinzu.
     *
     * @param x  Position X
     * @param y  Position Y
     * @param vx Geschwindigkeit X
     * @param vy Geschwindigkeit Y
     */
    public void add(double x, double y, double vx, double vy) {
        Boid b = new Boid();
        b.x = x;
        b.y = y;
        b.vx = vx;
        b.vy = vy;
        boids.add(b);
    }

    /**
     * Anzahl der Agenten.
     *
     * @return Anzahl
     */
    public int size() {
        return boids.size();
    }

    /**
     * Position X.
     *
     * @param i Agentenindex
     * @return X
     */
    public double x(int i) {
        return boids.get(i).x;
    }

    /**
     * Position Y.
     *
     * @param i Agentenindex
     * @return Y
     */
    public double y(int i) {
        return boids.get(i).y;
    }

    /**
     * Kleinster Abstand zweier Agenten.
     *
     * @return Abstand oder unendlich bei weniger als zwei Agenten
     */
    public double minDistance() {
        double min = Double.POSITIVE_INFINITY;
        for (int i = 0; i < boids.size(); i++) {
            for (int j = i + 1; j < boids.size(); j++) {
                min = Math.min(min, Math.hypot(boids.get(j).x - boids.get(i).x, boids.get(j).y - boids.get(i).y));
            }
        }
        return min;
    }

    /**
     * Simuliert einen Zeitschritt.
     *
     * @param dt Schrittweite in Sekunden
     */
    public void step(double dt) {
        double[][] force = new double[boids.size()][];
        for (int i = 0; i < force.length; i++) {
            force[i] = steer(boids.get(i));
        }
        for (int i = 0; i < force.length; i++) {
            Boid b = boids.get(i);
            b.vx += force[i][0] * dt;
            b.vy += force[i][1] * dt;
            double speed = Math.hypot(b.vx, b.vy);
            if (speed > config.maxSpeed()) {
                b.vx *= config.maxSpeed() / speed;
                b.vy *= config.maxSpeed() / speed;
            }
            b.x += b.vx * dt;
            b.y += b.vy * dt;
        }
        for (int i = 0; i < MAX_RELAXATIONS && relax(); i++) {
            // wiederholen, bis kein Paar mehr zu nah ist
        }
    }

    private double[] steer(Boid self) {
        double sx = 0.0;
        double sy = 0.0;
        double vx = 0.0;
        double vy = 0.0;
        double cx = 0.0;
        double cy = 0.0;
        int visible = 0;
        double speed = Math.hypot(self.vx, self.vy);
        double cosHalf = Math.cos(Math.toRadians(config.viewAngleDeg()) / 2.0);
        double avoid = 2.0 * config.separationRadius();
        for (Boid other : boids) {
            double dx = other.x - self.x;
            double dy = other.y - self.y;
            double d = Math.hypot(dx, dy);
            if (other == self || d < 1.0e-9) {
                continue;
            }
            if (d < avoid) {
                sx -= dx / d * (avoid - d) / avoid;
                sy -= dy / d * (avoid - d) / avoid;
            }
            if (d < config.neighborRadius()
                    && (speed < 1.0e-9 || (dx * self.vx + dy * self.vy) / (d * speed) >= cosHalf)) {
                vx += other.vx;
                vy += other.vy;
                cx += dx;
                cy += dy;
                visible++;
            }
        }
        double fx = config.separationWeight() * sx * config.maxForce();
        double fy = config.separationWeight() * sy * config.maxForce();
        if (visible > 0) {
            fx += config.alignmentWeight() * (vx / visible - self.vx) + config.cohesionWeight() * cx / visible;
            fy += config.alignmentWeight() * (vy / visible - self.vy) + config.cohesionWeight() * cy / visible;
        }
        double f = Math.hypot(fx, fy);
        if (f > config.maxForce()) {
            fx *= config.maxForce() / f;
            fy *= config.maxForce() / f;
        }
        return new double[] {fx, fy};
    }

    private boolean relax() {
        boolean violated = false;
        double min = config.separationRadius();
        for (int i = 0; i < boids.size(); i++) {
            for (int j = i + 1; j < boids.size(); j++) {
                Boid a = boids.get(i);
                Boid b = boids.get(j);
                double dx = b.x - a.x;
                double dy = b.y - a.y;
                double d = Math.hypot(dx, dy);
                if (d >= min) {
                    continue;
                }
                violated = true;
                if (d < 1.0e-9) {
                    dx = Math.cos(i + j);
                    dy = Math.sin(i + j);
                    d = 0.0;
                } else {
                    dx /= d;
                    dy /= d;
                }
                double push = (min * MARGIN - d) / 2.0;
                a.x -= dx * push;
                a.y -= dy * push;
                b.x += dx * push;
                b.y += dy * push;
            }
        }
        return violated;
    }
}
