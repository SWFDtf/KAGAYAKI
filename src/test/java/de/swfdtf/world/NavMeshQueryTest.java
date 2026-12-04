package de.swfdtf.world;

import de.swfdtf.math.Vec3;
import de.swfdtf.world.NavMeshQuery.PathResult;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * NavMesh-A* und Funnel-String-Pulling ({@code #4434}) auf einem Korridor aus 30 Polygonen.
 */
class NavMeshQueryTest {

    private static final double CELL = 4.0;
    /** 7+5+5+4+6+2 = 29 Schritte, also 30 Zellen. */
    private static final String MOVES = "RRRRRRRUUUUURRRRRUUUULLLLLLUU";

    private final List<int[]> cells = new ArrayList<>();
    private NavMeshQuery query;
    private float[] verts;

    private void buildCorridor() {
        int x = 0;
        int z = 0;
        cells.add(new int[] {x, z});
        for (char c : MOVES.toCharArray()) {
            switch (c) {
                case 'R' -> x++;
                case 'L' -> x--;
                default -> z++;
            }
            cells.add(new int[] {x, z});
        }
        Map<Long, Integer> vertexIds = new HashMap<>();
        List<Float> vs = new ArrayList<>();
        int[][] polys = new int[cells.size()][];
        int[][] nbrs = new int[cells.size()][];
        Map<Long, Integer> cellIds = new HashMap<>();
        for (int i = 0; i < cells.size(); i++) {
            cellIds.put(key(cells.get(i)[0], cells.get(i)[1]), i);
        }
        int[][] corner = {{0, 0}, {1, 0}, {1, 1}, {0, 1}};
        int[][] side = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};
        for (int i = 0; i < cells.size(); i++) {
            int cx = cells.get(i)[0];
            int cz = cells.get(i)[1];
            polys[i] = new int[4];
            nbrs[i] = new int[4];
            for (int k = 0; k < 4; k++) {
                long vk = key(cx + corner[k][0], cz + corner[k][1]);
                Integer id = vertexIds.get(vk);
                if (id == null) {
                    id = vs.size() / 3;
                    vertexIds.put(vk, id);
                    vs.add((float) ((cx + corner[k][0]) * CELL));
                    vs.add(0.0f);
                    vs.add((float) ((cz + corner[k][1]) * CELL));
                }
                polys[i][k] = id;
                Integer nb = cellIds.get(key(cx + side[k][0], cz + side[k][1]));
                nbrs[i][k] = nb == null ? -1 : nb;
            }
        }
        verts = new float[vs.size()];
        for (int i = 0; i < verts.length; i++) {
            verts[i] = vs.get(i);
        }
        query = new NavMeshQuery(verts, polys, nbrs);
    }

    private static long key(int x, int z) {
        return ((long) x << 32) ^ (z & 0xFFFFFFFFL);
    }

    private boolean walkable(double x, double z) {
        int cx = (int) Math.floor(x / CELL);
        int cz = (int) Math.floor(z / CELL);
        for (int[] c : cells) {
            if (c[0] == cx && c[1] == cz) {
                return true;
            }
        }
        return false;
    }

    private boolean segmentWalkable(Vec3 a, Vec3 b) {
        int samples = 600;
        for (int i = 0; i <= samples; i++) {
            double t = (double) i / samples;
            if (!walkable(a.x() + (b.x() - a.x()) * t, a.z() + (b.z() - a.z()) * t)) {
                return false;
            }
        }
        return true;
    }

    private double length(List<Vec3> path) {
        double sum = 0;
        for (int i = 1; i < path.size(); i++) {
            sum += Math.hypot(path.get(i).x() - path.get(i - 1).x(), path.get(i).z() - path.get(i - 1).z());
        }
        return sum;
    }

    /** Unabhängige Referenz: Dijkstra über das Sichtbarkeitsgraph aus Start, Ziel und allen Mesh-Ecken. */
    private double shortestPathLength(Vec3 start, Vec3 end) {
        List<Vec3> nodes = new ArrayList<>();
        nodes.add(start);
        nodes.add(end);
        for (int i = 0; i < verts.length; i += 3) {
            nodes.add(new Vec3(verts[i], 0, verts[i + 2]));
        }
        double[] dist = new double[nodes.size()];
        Arrays.fill(dist, Double.MAX_VALUE);
        boolean[] done = new boolean[nodes.size()];
        dist[0] = 0;
        for (int iter = 0; iter < nodes.size(); iter++) {
            int u = -1;
            for (int i = 0; i < nodes.size(); i++) {
                if (!done[i] && (u < 0 || dist[i] < dist[u])) {
                    u = i;
                }
            }
            if (u < 0 || dist[u] == Double.MAX_VALUE) {
                break;
            }
            done[u] = true;
            for (int v = 0; v < nodes.size(); v++) {
                if (!done[v] && segmentWalkableInner(nodes.get(u), nodes.get(v))) {
                    double d = dist[u] + Math.hypot(nodes.get(u).x() - nodes.get(v).x(),
                            nodes.get(u).z() - nodes.get(v).z());
                    dist[v] = Math.min(dist[v], d);
                }
            }
        }
        return dist[1];
    }

    /** Wie {@link #segmentWalkable}, aber Randpunkte werden zur Zellmitte hin toleriert (Ecken liegen auf Kanten). */
    private boolean segmentWalkableInner(Vec3 a, Vec3 b) {
        int samples = 400;
        double eps = 1e-6;
        for (int i = 0; i <= samples; i++) {
            double t = (double) i / samples;
            double x = a.x() + (b.x() - a.x()) * t;
            double z = a.z() + (b.z() - a.z()) * t;
            boolean ok = false;
            for (double dx : new double[] {-eps, eps}) {
                for (double dz : new double[] {-eps, eps}) {
                    ok |= walkable(x + dx, z + dz);
                }
            }
            if (!ok) {
                return false;
            }
        }
        return true;
    }

    private double distanceToWalls(double px, double pz) {
        double best = Double.MAX_VALUE;
        Set<Long> occupied = new java.util.HashSet<>();
        for (int[] c : cells) {
            occupied.add(key(c[0], c[1]));
        }
        int[][] side = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};
        for (int[] c : cells) {
            for (int k = 0; k < 4; k++) {
                if (occupied.contains(key(c[0] + side[k][0], c[1] + side[k][1]))) {
                    continue;
                }
                double x0 = c[0] * CELL;
                double z0 = c[1] * CELL;
                double ax = k == 3 ? x0 : (k == 1 ? x0 + CELL : x0);
                double bx = k == 3 ? x0 : (k == 1 ? x0 + CELL : x0 + CELL);
                double az = k == 0 ? z0 : (k == 2 ? z0 + CELL : z0);
                double bz = k == 0 ? z0 : (k == 2 ? z0 + CELL : z0 + CELL);
                double dx = bx - ax;
                double dz = bz - az;
                double t = Math.max(0, Math.min(1, ((px - ax) * dx + (pz - az) * dz) / (dx * dx + dz * dz)));
                best = Math.min(best, Math.hypot(px - (ax + t * dx), pz - (az + t * dz)));
            }
        }
        return best;
    }

    @Test
    void corridorOf30PolygonsYieldsTheShortestPathWithoutZigzagWaypoints() {
        buildCorridor();
        assertEquals(30, cells.size());
        Vec3 start = new Vec3(2.0, 0.0, 2.0);
        int[] last = cells.get(29);
        Vec3 end = new Vec3((last[0] + 0.5) * CELL, 0.0, (last[1] + 0.5) * CELL);
        PathResult r = query.findPath(start, end, 0.0);
        assertTrue(r.found());
        assertEquals(30, r.polygons().length);
        List<Vec3> path = r.waypoints();
        assertEquals(start, path.get(0));
        assertEquals(end, path.get(path.size() - 1));
        // jeder innere Wegpunkt ist eine Ecke des Korridors
        for (int i = 1; i < path.size() - 1; i++) {
            Vec3 w = path.get(i);
            boolean isCorner = false;
            for (int v = 0; v < verts.length; v += 3) {
                isCorner |= Math.abs(verts[v] - w.x()) < 1e-6 && Math.abs(verts[v + 2] - w.z()) < 1e-6;
            }
            assertTrue(isCorner, "Wegpunkt " + i + " ist keine Korridorecke: " + w);
        }
        // kein Wegpunkt ist verzichtbar (sonst Zickzack): Abkürzung verlässt immer den Korridor
        for (int i = 1; i < path.size() - 1; i++) {
            assertFalse(segmentWalkable(path.get(i - 1), path.get(i + 1)), "unnötiger Wegpunkt " + i);
        }
        // kein Segment verlässt den begehbaren Bereich
        for (int i = 1; i < path.size(); i++) {
            assertTrue(segmentWalkableInner(path.get(i - 1), path.get(i)), "Segment " + i + " außerhalb");
        }
        double expected = shortestPathLength(start, end);
        assertEquals(expected, length(path), 1e-6, "Pfadlänge = kürzester Weg");
        System.out.println("[#4434] Wegpunkte: " + path.size() + ", Länge " + length(path));
    }

    @Test
    void agentRadiusKeepsTheDistanceToAllWalls() {
        buildCorridor();
        Vec3 start = new Vec3(2.0, 0.0, 2.0);
        int[] last = cells.get(29);
        Vec3 end = new Vec3((last[0] + 0.5) * CELL, 0.0, (last[1] + 0.5) * CELL);
        double radius = 0.5;
        PathResult r = query.findPath(start, end, radius);
        assertTrue(r.found());
        PathResult plain = query.findPath(start, end, 0.0);
        assertTrue(length(r.waypoints()) >= length(plain.waypoints()) - 1e-9);
        double minDistance = Double.MAX_VALUE;
        List<Vec3> path = r.waypoints();
        for (int i = 1; i < path.size(); i++) {
            Vec3 a = path.get(i - 1);
            Vec3 b = path.get(i);
            for (int s = 0; s <= 400; s++) {
                double t = s / 400.0;
                double px = a.x() + (b.x() - a.x()) * t;
                double pz = a.z() + (b.z() - a.z()) * t;
                if (i == 1 && s == 0 || i == path.size() - 1 && s == 400) {
                    continue; // Start/Ziel liegen vorgegeben in der Zellmitte
                }
                minDistance = Math.min(minDistance, distanceToWalls(px, pz));
            }
        }
        System.out.println("[#4434] kleinster Wandabstand mit Radius 0,5: " + minDistance);
        assertTrue(minDistance >= radius - 1e-6, "Wandabstand " + minDistance);
    }

    @Test
    void unreachableOrOutsidePointsFindNoPath() {
        buildCorridor();
        assertFalse(query.findPath(new Vec3(2, 0, 2), new Vec3(-50, 0, -50), 0.0).found());
        PathResult same = query.findPath(new Vec3(1, 0, 1), new Vec3(3, 0, 3), 0.5);
        assertTrue(same.found());
        assertEquals(2, same.waypoints().size());
    }
}
