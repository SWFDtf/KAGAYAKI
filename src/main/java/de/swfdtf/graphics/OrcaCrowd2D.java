package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.List;

/**
 * Reziproke Hindernisvermeidung nach ORCA ({@code #1138}): Jeder Nachbar erzeugt eine Halbebene im
 * Geschwindigkeitsraum, ein inkrementelles lineares Programm wählt die Geschwindigkeit nahe der Wunschrichtung,
 * bei Unerfüllbarkeit mit minimaler Verletzung. Alle neuen Geschwindigkeiten entstehen aus demselben Stand,
 * danach bewegen sich alle Agenten. Eine Seitenvorliebe und eine
 * deterministische Mikrostörung brechen Symmetrie-Blockaden.
 */
public final class OrcaCrowd2D {

    private static final double EPS = 1e-9;
    private static final double KEEP_SIDE = 0.5;

    /** Agent mit Kreisform. */
    public static final class Agent {
        private double x;
        private double y;
        private double vx;
        private double vy;
        private final double goalX;
        private final double goalY;
        private double nextX;
        private double nextY;

        private Agent(double x, double y, double goalX, double goalY) {
            this.x = x;
            this.y = y;
            this.goalX = goalX;
            this.goalY = goalY;
        }

        /**
         * Position X.
         *
         * @return X
         */
        public double x() {
            return x;
        }

        /**
         * Position Y.
         *
         * @return Y
         */
        public double y() {
            return y;
        }
    }

    /** Gerichtete Gerade; erlaubt ist die linke Seite. */
    private record Line(double px, double py, double dx, double dy) {
    }

    private final double radius;
    private final double maxSpeed;
    private final double timeHorizon;
    private final List<Agent> agents = new ArrayList<>();
    private long tick;
    private double[] result = new double[2];

    /**
     * Erzeugt eine leere Menge.
     *
     * @param radius Agentenradius (für die Planung intern um 5 % vergrößert)
     * @param maxSpeed Höchstgeschwindigkeit
     * @param timeHorizon Vorausschau in Sekunden
     */
    public OrcaCrowd2D(double radius, double maxSpeed, double timeHorizon) {
        this.radius = radius * 1.05;
        this.maxSpeed = maxSpeed;
        this.timeHorizon = timeHorizon;
    }

    /**
     * Fügt einen ruhenden Agenten hinzu.
     *
     * @param x Start X
     * @param y Start Y
     * @param goalX Ziel X
     * @param goalY Ziel Y
     * @return Agent
     */
    public Agent add(double x, double y, double goalX, double goalY) {
        Agent a = new Agent(x, y, goalX, goalY);
        agents.add(a);
        return a;
    }

    /**
     * Simuliert einen Zeitschritt.
     *
     * @param dt Schrittweite in Sekunden
     */
    public void step(double dt) {
        for (int i = 0; i < agents.size(); i++) {
            plan(i, dt);
        }
        for (Agent a : agents) {
            a.vx = a.nextX;
            a.vy = a.nextY;
            a.x += a.vx * dt;
            a.y += a.vy * dt;
        }
        tick++;
    }

    private void plan(int index, double dt) {
        Agent a = agents.get(index);
        List<Line> lines = new ArrayList<>();
        for (Agent b : agents) {
            if (b != a) {
                lines.add(line(a, b, dt));
            }
        }
        double gx = a.goalX - a.x;
        double gy = a.goalY - a.y;
        double dist = Math.hypot(gx, gy);
        double speed = Math.min(maxSpeed, dist / Math.max(dt, 0.25));
        double px = dist > EPS ? gx / dist * speed : 0;
        double py = dist > EPS ? gy / dist * speed : 0;
        // Rechtsvorbei-Regel: die Wunschrichtung leicht gedreht, das löst symmetrische Ringblockaden auf.
        double turn = Math.min(1.0, dist / (8 * radius)) * KEEP_SIDE;
        double rotated = px * Math.cos(turn) - py * Math.sin(turn);
        py = px * Math.sin(turn) + py * Math.cos(turn);
        px = rotated;
        double angle = (index * 2654435761L + tick * 40503L) % 6283 / 1000.0;
        double noise = Math.min(1.0, dist) * 0.01 * maxSpeed;
        px += Math.cos(angle) * noise;
        py += Math.sin(angle) * noise;
        result = new double[2];
        int failed = program2(lines, maxSpeed, px, py, false);
        if (failed < lines.size()) {
            program3(lines, failed);
        }
        a.nextX = result[0];
        a.nextY = result[1];
    }

    private Line line(Agent a, Agent b, double dt) {
        double rx = b.x - a.x;
        double ry = b.y - a.y;
        double rvx = a.vx - b.vx;
        double rvy = a.vy - b.vy;
        double distSq = rx * rx + ry * ry;
        double r = 2 * radius;
        double rSq = r * r;
        double dx;
        double dy;
        double ux;
        double uy;
        if (distSq > rSq) {
            double inv = 1.0 / timeHorizon;
            double wx = rvx - inv * rx;
            double wy = rvy - inv * ry;
            double wSq = wx * wx + wy * wy;
            double dot = wx * rx + wy * ry;
            if (dot < 0 && dot * dot > rSq * wSq) {
                double len = Math.sqrt(wSq);
                double nx = wx / len;
                double ny = wy / len;
                dx = ny;
                dy = -nx;
                ux = (r * inv - len) * nx;
                uy = (r * inv - len) * ny;
            } else {
                double leg = Math.sqrt(distSq - rSq);
                if (rx * wy - ry * wx > 0) {
                    dx = (rx * leg - ry * r) / distSq;
                    dy = (rx * r + ry * leg) / distSq;
                } else {
                    dx = -(rx * leg + ry * r) / distSq;
                    dy = -(-rx * r + ry * leg) / distSq;
                }
                double along = rvx * dx + rvy * dy;
                ux = along * dx - rvx;
                uy = along * dy - rvy;
            }
        } else {
            double inv = 1.0 / dt;
            double wx = rvx - inv * rx;
            double wy = rvy - inv * ry;
            double len = Math.max(EPS, Math.hypot(wx, wy));
            double nx = wx / len;
            double ny = wy / len;
            dx = ny;
            dy = -nx;
            ux = (r * inv - len) * nx;
            uy = (r * inv - len) * ny;
        }
        return new Line(a.vx + 0.5 * ux, a.vy + 0.5 * uy, dx, dy);
    }

    private static double det(double ax, double ay, double bx, double by) {
        return ax * by - ay * bx;
    }

    private boolean program1(List<Line> lines, int no, double max, double ox, double oy, boolean direction) {
        Line l = lines.get(no);
        double dot = l.px() * l.dx() + l.py() * l.dy();
        double disc = dot * dot + max * max - (l.px() * l.px() + l.py() * l.py());
        if (disc < 0) {
            return false;
        }
        double left = -dot - Math.sqrt(disc);
        double right = -dot + Math.sqrt(disc);
        for (int i = 0; i < no; i++) {
            Line o = lines.get(i);
            double denom = det(l.dx(), l.dy(), o.dx(), o.dy());
            double num = det(o.dx(), o.dy(), l.px() - o.px(), l.py() - o.py());
            if (Math.abs(denom) <= EPS) {
                if (num < 0) {
                    return false;
                }
                continue;
            }
            double t = num / denom;
            if (denom >= 0) {
                right = Math.min(right, t);
            } else {
                left = Math.max(left, t);
            }
            if (left > right) {
                return false;
            }
        }
        double t;
        if (direction) {
            t = ox * l.dx() + oy * l.dy() > 0 ? right : left;
        } else {
            t = Math.max(left, Math.min(right, l.dx() * (ox - l.px()) + l.dy() * (oy - l.py())));
        }
        result[0] = l.px() + t * l.dx();
        result[1] = l.py() + t * l.dy();
        return true;
    }

    private int program2(List<Line> lines, double max, double ox, double oy, boolean direction) {
        double len = Math.hypot(ox, oy);
        if (direction) {
            result[0] = ox * max;
            result[1] = oy * max;
        } else if (len > max) {
            result[0] = ox / len * max;
            result[1] = oy / len * max;
        } else {
            result[0] = ox;
            result[1] = oy;
        }
        for (int i = 0; i < lines.size(); i++) {
            Line l = lines.get(i);
            if (det(l.dx(), l.dy(), l.px() - result[0], l.py() - result[1]) > 0) {
                double keepX = result[0];
                double keepY = result[1];
                if (!program1(lines, i, max, ox, oy, direction)) {
                    result[0] = keepX;
                    result[1] = keepY;
                    return i;
                }
            }
        }
        return lines.size();
    }

    private void program3(List<Line> lines, int begin) {
        double distance = 0;
        for (int i = begin; i < lines.size(); i++) {
            Line l = lines.get(i);
            if (det(l.dx(), l.dy(), l.px() - result[0], l.py() - result[1]) <= distance) {
                continue;
            }
            List<Line> projected = new ArrayList<>();
            for (int j = 0; j < i; j++) {
                Line o = lines.get(j);
                double d = det(l.dx(), l.dy(), o.dx(), o.dy());
                double px;
                double py;
                if (Math.abs(d) <= EPS) {
                    if (l.dx() * o.dx() + l.dy() * o.dy() > 0) {
                        continue;
                    }
                    px = 0.5 * (l.px() + o.px());
                    py = 0.5 * (l.py() + o.py());
                } else {
                    double t = det(o.dx(), o.dy(), l.px() - o.px(), l.py() - o.py()) / d;
                    px = l.px() + t * l.dx();
                    py = l.py() + t * l.dy();
                }
                double ex = o.dx() - l.dx();
                double ey = o.dy() - l.dy();
                double len = Math.hypot(ex, ey);
                projected.add(new Line(px, py, ex / len, ey / len));
            }
            double keepX = result[0];
            double keepY = result[1];
            if (program2(projected, maxSpeed, -l.dy(), l.dx(), true) < projected.size()) {
                result[0] = keepX;
                result[1] = keepY;
            }
            distance = det(l.dx(), l.dy(), l.px() - result[0], l.py() - result[1]);
        }
    }
}
