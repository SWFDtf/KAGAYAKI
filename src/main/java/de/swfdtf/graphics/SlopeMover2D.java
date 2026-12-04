package de.swfdtf.graphics;

import java.util.Objects;

/**
 * Kinematische Slope-Normal-Projektion und Step-Up-Treppenlogik für 2D-Läufer ({@code #1048}).
 *
 * <p>Die gewünschte Horizontalgeschwindigkeit wird entlang der Boden-Tangente projiziert, sodass die
 * <em>Horizontalkomponente konstant</em> bleibt (die Vertikalkomponente ist {@code vx * tan(Neigung)}). Der Läufer
 * wird bei Bergauf- <em>und</em> Bergabbewegung auf die Bodenhöhe gebunden (Ground-Snapping) und hebt daher auf
 * Schrägen bis {@code maxSlopeDeg} nicht ab. Höhensprünge bis {@code stepHeight} (Stufen) werden ohne Sprung
 * überwunden; höhere Kanten und steilere Schrägen blockieren, ein Abbruch nach unten, der die Stufenhöhe
 * übersteigt, geht in einen freien Fall über.</p>
 */
public final class SlopeMover2D {

    private static final double EPS = 1.0e-9;

    /** Bodenmodell: Höhe und Tangentensteigung ({@code dy/dx}) an einer x-Position. */
    public interface Ground2D {

        /**
         * Liefert die Bodenhöhe.
         *
         * @param x Weltkoordinate
         * @return Höhe der Oberfläche bei {@code x}
         */
        double heightAt(double x);

        /**
         * Liefert die Tangentensteigung {@code dy/dx} der Oberfläche.
         *
         * @param x Weltkoordinate
         * @return Steigung (positiv = ansteigend in +x)
         */
        double slopeAt(double x);
    }

    /** Stückweise lineares Gelände aus aufsteigend sortierten Stützpunkten; Stufen sind Sprünge zwischen Segmenten. */
    public static final class PolylineGround2D implements Ground2D {

        private final double[] xs;
        private final double[] ys;

        /**
         * Erzeugt ein Polylinien-Gelände. Aufeinanderfolgende Punkte mit gleichem x bilden eine senkrechte Stufe.
         *
         * @param points verschränkte Punkte {@code x0, y0, x1, y1, …} mit nicht fallendem x (mindestens zwei)
         * @throws IllegalArgumentException bei ungültigen Punkten
         */
        public PolylineGround2D(double... points) {
            Objects.requireNonNull(points, "points");
            if (points.length < 4 || points.length % 2 != 0) {
                throw new IllegalArgumentException("Mindestens zwei Punkte (x, y) erforderlich");
            }
            int n = points.length / 2;
            xs = new double[n];
            ys = new double[n];
            for (int i = 0; i < n; i++) {
                xs[i] = points[2 * i];
                ys[i] = points[2 * i + 1];
                if (i > 0 && xs[i] < xs[i - 1]) {
                    throw new IllegalArgumentException("x muss nicht fallend sein");
                }
            }
        }

        private int segmentOf(double x) {
            int last = xs.length - 2;
            for (int i = 0; i <= last; i++) {
                if (xs[i + 1] > xs[i] && x < xs[i + 1]) {
                    return i;
                }
            }
            for (int i = last; i >= 0; i--) {
                if (xs[i + 1] > xs[i]) {
                    return i;
                }
            }
            return 0;
        }

        @Override
        public double heightAt(double x) {
            return heightOnSegment(segmentOf(x), x);
        }

        private double heightOnSegment(int seg, double x) {
            double dx = xs[seg + 1] - xs[seg];
            if (dx <= 0.0) {
                return ys[seg + 1];
            }
            return ys[seg] + (ys[seg + 1] - ys[seg]) * (x - xs[seg]) / dx;
        }

        @Override
        public double slopeAt(double x) {
            int seg = segmentOf(x);
            double dx = xs[seg + 1] - xs[seg];
            return dx <= 0.0 ? 0.0 : (ys[seg + 1] - ys[seg]) / dx;
        }
    }

    /**
     * Ergebnis eines Bewegungsschritts.
     *
     * @param x neue Horizontalposition
     * @param y neue Höhe (Füße)
     * @param velocityX tatsächliche Horizontalgeschwindigkeit dieses Schritts
     * @param velocityY tatsächliche Vertikalgeschwindigkeit (Hangprojektion {@code vx * slope}, 0 bei Stufen)
     * @param grounded {@code true}, wenn der Läufer auf dem Boden steht
     * @param blocked {@code true}, wenn die Bewegung durch Wand/zu steile Schräge verhindert wurde
     * @param stepped {@code true}, wenn in diesem Schritt eine Stufe überwunden wurde
     * @param slopeDeg Neigung des Bodens unter dem Läufer in Grad (vorzeichenbehaftet)
     */
    public record Step(double x, double y, double velocityX, double velocityY, boolean grounded, boolean blocked,
                       boolean stepped, double slopeDeg) {
    }

    private final Ground2D ground;
    private final double maxSlopeTan;
    private final double stepHeight;
    private final double gravity;
    private double x;
    private double y;
    private double fallSpeed;
    private boolean grounded;

    /**
     * Erzeugt einen Läufer.
     *
     * @param ground Gelände
     * @param maxSlopeDeg größte begehbare Neigung in Grad ({@code 0..89})
     * @param stepHeight größte überwindbare Stufenhöhe (nicht negativ)
     * @param gravity Fallbeschleunigung (positiv, nach unten) für Abbrüche
     * @param startX Startposition x (der Läufer wird auf den Boden gesetzt)
     * @throws IllegalArgumentException bei ungültigen Parametern
     */
    public SlopeMover2D(Ground2D ground, double maxSlopeDeg, double stepHeight, double gravity, double startX) {
        this.ground = Objects.requireNonNull(ground, "ground");
        if (maxSlopeDeg < 0.0 || maxSlopeDeg >= 90.0 || stepHeight < 0.0 || gravity < 0.0) {
            throw new IllegalArgumentException("Ungültige Parameter");
        }
        this.maxSlopeTan = Math.tan(Math.toRadians(maxSlopeDeg));
        this.stepHeight = stepHeight;
        this.gravity = gravity;
        this.x = startX;
        this.y = ground.heightAt(startX);
        this.grounded = true;
    }

    /**
     * Liefert die aktuelle Horizontalposition.
     *
     * @return x
     */
    public double x() {
        return x;
    }

    /**
     * Liefert die aktuelle Höhe.
     *
     * @return y
     */
    public double y() {
        return y;
    }

    /**
     * Liefert, ob der Läufer auf dem Boden steht.
     *
     * @return {@code true} bei Bodenkontakt
     */
    public boolean isGrounded() {
        return grounded;
    }

    /**
     * Führt einen Bewegungsschritt aus.
     *
     * @param desiredVx gewünschte Horizontalgeschwindigkeit (vorzeichenbehaftet)
     * @param dt Zeitschritt in Sekunden (positiv)
     * @return Ergebnis des Schritts
     */
    public Step step(double desiredVx, double dt) {
        if (!grounded) {
            return fall(desiredVx, dt);
        }
        double newX = x + desiredVx * dt;
        double dx = newX - x;
        double slope = ground.slopeAt(newX);
        boolean blocked = false;
        boolean stepped = false;
        if (Math.abs(dx) > EPS) {
            double rise = ground.heightAt(newX) - y;
            double stepPart = rise - slope * dx;
            if (Math.abs(slope) > maxSlopeTan + EPS) {
                if (slope * dx > 0.0 || rise > stepHeight + EPS) {
                    blocked = true;
                } else {
                    return startFall(newX, desiredVx, slope);
                }
            } else if (stepPart > stepHeight + EPS) {
                blocked = true;
            } else if (stepPart < -stepHeight - EPS) {
                return startFall(newX, desiredVx, slope);
            } else {
                stepped = Math.abs(stepPart) > 1.0e-6 && stepPart > 0.0;
            }
        }
        if (blocked) {
            return new Step(x, y, 0.0, 0.0, true, true, false, Math.toDegrees(Math.atan(ground.slopeAt(x))));
        }
        x = newX;
        y = ground.heightAt(x);
        return new Step(x, y, desiredVx, stepped ? 0.0 : desiredVx * slope, true, false, stepped,
                Math.toDegrees(Math.atan(slope)));
    }

    private Step startFall(double newX, double vx, double slope) {
        grounded = false;
        fallSpeed = 0.0;
        x = newX;
        return new Step(x, y, vx, 0.0, false, false, false, Math.toDegrees(Math.atan(slope)));
    }

    private Step fall(double vx, double dt) {
        x += vx * dt;
        fallSpeed += gravity * dt;
        y -= fallSpeed * dt;
        double floor = ground.heightAt(x);
        if (y <= floor) {
            y = floor;
            grounded = true;
            fallSpeed = 0.0;
        }
        return new Step(x, y, vx, -fallSpeed, grounded, false, false,
                Math.toDegrees(Math.atan(ground.slopeAt(x))));
    }
}
