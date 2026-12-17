package de.swfdtf.ai;

import java.util.List;

/**
 * Kombinierter Bewegungsregler für einen Agenten ({@code #4449}). Pro Schritt:
 * <ol>
 * <li>Pfadfolge: Richtung zum nächsten Wegpunkt einer vom Aufrufer gelieferten Polylinie (z. B. NavMesh);</li>
 * <li>Ankunftsbremse: Geschwindigkeit fällt linear mit der Reststrecke im Bremsradius, mindestens
 * {@link #MIN_SPEED};</li>
 * <li>RVO2-Ausweichung über {@link OrcaSimulator}, nur wenn Nachbarn übergeben werden;</li>
 * <li>Wand-Gleitprojektion: Die Position wird auf den Abstand {@code agentRadius} zu jedem Wandsegment gesetzt, und
 * nur die Geschwindigkeit in Richtung der Wand wird entfernt.</li>
 * </ol>
 * Der Agent stoppt, sobald er höchstens {@code stopTolerance} vom Endpunkt entfernt ist. Wegpunkte gelten ab
 * {@code waypointRadius} als erreicht.
 */
public final class SteeringController {

    /** Mindestgeschwindigkeit der Ankunftsbremse in m/s, damit der Agent das Ziel erreicht. */
    public static final double MIN_SPEED = 0.1;

    private final double[][] path;
    private final List<WallSegment> walls;
    private final double maxSpeed;
    private final double agentRadius;
    private final double slowRadius;
    private final double waypointRadius;
    private final double stopTolerance;

    private double x;
    private double y;
    private double vx;
    private double vy;
    private int next = 1;
    private boolean arrived;

    /**
     * Legt Start, Pfad, Wände und Bewegungsparameter fest.
     *
     * @param startX Startposition x
     * @param startY Startposition y
     * @param waypoints Pfad als {@code {x, y}}-Liste, mindestens zwei Punkte
     * @param walls Wandsegmente
     * @param maxSpeed Höchstgeschwindigkeit in m/s
     * @param agentRadius Agentenradius in Metern
     * @param slowRadius Radius der Ankunftsbremse in Metern
     */
    public SteeringController(double startX, double startY, double[][] waypoints, List<WallSegment> walls,
                              double maxSpeed, double agentRadius, double slowRadius) {
        if (waypoints.length < 2) {
            throw new IllegalArgumentException("Pfad braucht mindestens zwei Punkte");
        }
        this.path = waypoints;
        this.walls = List.copyOf(walls);
        this.maxSpeed = maxSpeed;
        this.agentRadius = agentRadius;
        this.slowRadius = slowRadius;
        this.waypointRadius = 0.3;
        this.stopTolerance = 0.05;
        this.x = startX;
        this.y = startY;
    }

    /**
     * Gibt die aktuelle x-Position zurück.
     *
     * @return x
     */
    public double x() {
        return x;
    }

    /**
     * Gibt die aktuelle y-Position zurück.
     *
     * @return y
     */
    public double y() {
        return y;
    }

    /**
     * Gibt die aktuelle Geschwindigkeit in x zurück.
     *
     * @return vx
     */
    public double vx() {
        return vx;
    }

    /**
     * Gibt die aktuelle Geschwindigkeit in y zurück.
     *
     * @return vy
     */
    public double vy() {
        return vy;
    }

    /**
     * Gibt an, ob der Endpunkt erreicht ist.
     *
     * @return {@code true} nach Ankunft
     */
    public boolean arrived() {
        return arrived;
    }

    /**
     * Berechnet die Reststrecke entlang der Polylinie ab der aktuellen Position.
     *
     * @return Länge in Metern
     */
    public double remainingPathLength() {
        double total = Math.hypot(path[next][0] - x, path[next][1] - y);
        for (int k = next; k + 1 < path.length; k++) {
            total += Math.hypot(path[k + 1][0] - path[k][0], path[k + 1][1] - path[k][1]);
        }
        return total;
    }

    /**
     * Führt einen Steuerschritt aus.
     *
     * @param dt Schrittweite in Sekunden
     * @param neighbours Nachbarn als {@code {x, y, vx, vy, radius}}; leer ohne RVO2-Ausweichung
     */
    public void step(double dt, double[][] neighbours) {
        if (arrived) {
            vx = 0.0;
            vy = 0.0;
            return;
        }
        double[] goal = path[path.length - 1];
        if (Math.hypot(goal[0] - x, goal[1] - y) <= stopTolerance) {
            arrived = true;
            vx = 0.0;
            vy = 0.0;
            return;
        }
        advanceWaypoints();
        double[] wp = path[next];
        double dx = wp[0] - x;
        double dy = wp[1] - y;
        double dist = Math.hypot(dx, dy);
        boolean finalLeg = next == path.length - 1;
        double speed = finalLeg ? brakeSpeed(remainingPathLength()) : maxSpeed;
        double desiredX = dx / dist * speed;
        double desiredY = dy / dist * speed;
        if (neighbours.length > 0) {
            double[] avoided = avoid(dt, desiredX, desiredY, neighbours);
            desiredX = avoided[0];
            desiredY = avoided[1];
        }
        vx = desiredX;
        vy = desiredY;
        double nx = x + vx * dt;
        double ny = y + vy * dt;
        for (int pass = 0; pass < 2; pass++) {
            for (WallSegment wall : walls) {
                double[] pushed = pushOut(wall, nx, ny);
                if (pushed != null) {
                    nx = pushed[0];
                    ny = pushed[1];
                }
            }
        }
        x = nx;
        y = ny;
    }

    private void advanceWaypoints() {
        while (next < path.length - 1
                && Math.hypot(path[next][0] - x, path[next][1] - y) <= waypointRadius) {
            next++;
        }
    }

    private double brakeSpeed(double remaining) {
        return Math.max(MIN_SPEED, Math.min(maxSpeed, maxSpeed * remaining / slowRadius));
    }

    private double[] avoid(double dt, double desiredX, double desiredY, double[][] neighbours) {
        OrcaSimulator orca = new OrcaSimulator(dt, 5.0, neighbours.length, 2.0);
        orca.addAgent(x, y, agentRadius, maxSpeed);
        orca.setPreferredVelocity(0, desiredX, desiredY);
        for (double[] n : neighbours) {
            int idx = orca.addAgent(n[0], n[1], n[4], Math.hypot(n[2], n[3]));
            orca.setPreferredVelocity(idx, n[2], n[3]);
        }
        orca.step();
        return new double[] {orca.velocityX(0), orca.velocityY(0)};
    }

    /**
     * Setzt die Position auf den Mindestabstand zur Wand, falls nötig, und entfernt die Geschwindigkeit in Richtung
     * der Wand. Liefert {@code null}, wenn der Punkt bereits frei ist.
     */
    private double[] pushOut(WallSegment wall, double px, double py) {
        double ex = wall.bx() - wall.ax();
        double ey = wall.by() - wall.ay();
        double len2 = ex * ex + ey * ey;
        double t = len2 == 0.0 ? 0.0
                : Math.max(0.0, Math.min(1.0, ((px - wall.ax()) * ex + (py - wall.ay()) * ey) / len2));
        double cx = wall.ax() + t * ex;
        double cy = wall.ay() + t * ey;
        double dx = px - cx;
        double dy = py - cy;
        double dist = Math.hypot(dx, dy);
        if (dist >= agentRadius) {
            return null;
        }
        double nx;
        double ny;
        if (dist > 1e-9) {
            nx = dx / dist;
            ny = dy / dist;
        } else {
            double wl = Math.sqrt(len2);
            nx = -ey / wl;
            ny = ex / wl;
        }
        double into = vx * nx + vy * ny;
        if (into < 0.0) {
            vx -= into * nx;
            vy -= into * ny;
        }
        return new double[] {cx + nx * agentRadius, cy + ny * agentRadius};
    }
}
