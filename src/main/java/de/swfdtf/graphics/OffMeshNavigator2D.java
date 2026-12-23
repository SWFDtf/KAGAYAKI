package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Routenplanung über ein {@link NavMesh2D} mit {@link OffMeshLink2D}-Kanten ({@code #1141}): Dijkstra über Start,
 * Linkenden und Ziel; die Teilstücke dazwischen liefert der Funnel-Pfad des Meshs. Der {@link Agent} folgt der
 * Route und schaltet am Linkanfang selbsttätig in dessen Bewegungs-State.
 */
public final class OffMeshNavigator2D {

    /**
     * Wegpunkt.
     *
     * @param x X
     * @param y Y
     * @param state State für die Bewegung <em>zu</em> diesem Punkt
     */
    public record Waypoint(double x, double y, OffMeshLink2D.State state) {
    }

    private final NavMesh2D mesh;
    private final List<OffMeshLink2D> links = new ArrayList<>();

    /**
     * Erzeugt den Navigator.
     *
     * @param mesh begehbare Fläche
     */
    public OffMeshNavigator2D(NavMesh2D mesh) {
        this.mesh = mesh;
    }

    /**
     * Fügt eine gerichtete Kante hinzu.
     *
     * @param link Kante, beide Enden auf dem Mesh
     * @throws IllegalArgumentException wenn ein Ende außerhalb liegt
     */
    public void addLink(OffMeshLink2D link) {
        if (mesh.findTriangle(link.startX(), link.startY()) < 0 || mesh.findTriangle(link.endX(), link.endY()) < 0) {
            throw new IllegalArgumentException("Linkende außerhalb des NavMeshs");
        }
        links.add(link);
    }

    /**
     * Plant die kürzeste Route.
     *
     * @param sx Start X
     * @param sy Start Y
     * @param gx Ziel X
     * @param gy Ziel Y
     * @return Wegpunkte ohne den Start, leer wenn unerreichbar
     */
    public List<Waypoint> plan(double sx, double sy, double gx, double gy) {
        int m = links.size();
        // Knoten 0 = Start, 1..m = gelandet nach Link i-1, m+1 = Ziel.
        double[] best = new double[m + 2];
        int[] from = new int[m + 2];
        boolean[] done = new boolean[m + 2];
        List<List<Waypoint>> legs = new ArrayList<>(Collections.nCopies(m + 2, null));
        Arrays.fill(best, Double.POSITIVE_INFINITY);
        best[0] = 0;
        while (true) {
            int cur = -1;
            for (int i = 0; i < m + 2; i++) {
                if (!done[i] && best[i] < Double.POSITIVE_INFINITY && (cur < 0 || best[i] < best[cur])) {
                    cur = i;
                }
            }
            if (cur < 0) {
                return List.of();
            }
            if (cur == m + 1) {
                break;
            }
            done[cur] = true;
            double x = cur == 0 ? sx : links.get(cur - 1).endX();
            double y = cur == 0 ? sy : links.get(cur - 1).endY();
            for (int next = 1; next < m + 2; next++) {
                if (done[next]) {
                    continue;
                }
                OffMeshLink2D link = next <= m ? links.get(next - 1) : null;
                NavMesh2D.PathResult walk = mesh.findPath(x, y,
                        link == null ? gx : link.startX(), link == null ? gy : link.startY());
                if (!walk.found()) {
                    continue;
                }
                List<Waypoint> leg = new ArrayList<>();
                double cost = best[cur];
                double[] p = walk.path();
                for (int i = 2; i < p.length; i += 2) {
                    cost += Math.hypot(p[i] - p[i - 2], p[i + 1] - p[i - 1]);
                    leg.add(new Waypoint(p[i], p[i + 1], OffMeshLink2D.State.WALK));
                }
                if (link != null) {
                    cost += link.cost();
                    leg.add(new Waypoint(link.endX(), link.endY(), link.state()));
                }
                if (cost < best[next]) {
                    best[next] = cost;
                    from[next] = cur;
                    legs.set(next, leg);
                }
            }
        }
        List<Waypoint> route = new ArrayList<>();
        for (int node = m + 1; node != 0; node = from[node]) {
            route.addAll(0, legs.get(node));
        }
        return route;
    }

    /** Wegfolger mit automatischem State-Wechsel. */
    public static final class Agent {
        private final List<Waypoint> route;
        private double x;
        private double y;
        private int next;
        private OffMeshLink2D.State state = OffMeshLink2D.State.WALK;

        /**
         * Erzeugt einen Folger.
         *
         * @param x Start X
         * @param y Start Y
         * @param route Route aus {@link OffMeshNavigator2D#plan}
         */
        public Agent(double x, double y, List<Waypoint> route) {
            this.x = x;
            this.y = y;
            this.route = List.copyOf(route);
        }

        /**
         * Bewegt den Agenten.
         *
         * @param distance zurücklegbare Strecke
         */
        public void advance(double distance) {
            double left = distance;
            while (next < route.size()) {
                Waypoint w = route.get(next);
                state = w.state();
                double d = Math.hypot(w.x() - x, w.y() - y);
                if (state != OffMeshLink2D.State.TELEPORT && d > left) {
                    x += (w.x() - x) / d * left;
                    y += (w.y() - y) / d * left;
                    return;
                }
                left -= state == OffMeshLink2D.State.TELEPORT ? 0 : d;
                x = w.x();
                y = w.y();
                next++;
                if (state != OffMeshLink2D.State.WALK) {
                    // Link-State mindestens bis zum nächsten Aufruf sichtbar lassen.
                    return;
                }
            }
            state = OffMeshLink2D.State.WALK;
        }

        /**
         * Aktueller Bewegungs-State.
         *
         * @return State
         */
        public OffMeshLink2D.State state() {
            return state;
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

        /**
         * Ziel erreicht?
         *
         * @return {@code true} am Routenende
         */
        public boolean arrived() {
            return next >= route.size();
        }
    }
}
