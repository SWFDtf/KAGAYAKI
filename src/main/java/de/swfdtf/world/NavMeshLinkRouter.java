package de.swfdtf.world;

import de.swfdtf.math.Vec3;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.PriorityQueue;

/**
 * Pfadsuche (A*) über die Polygone eines {@link PolyMesh} samt {@link OffMeshLink}s ({@code #4436}).
 *
 * <p>Knoten sind die Polygonschwerpunkte; Kanten sind die Polygonnachbarschaften (Kosten = Schwerpunktabstand) und
 * die Off-Mesh-Links (Kosten = Weg zum Linkstart + Linklänge + {@link OffMeshLink#extraCost()} + Weg vom Linkende).
 * Ein Link wird nur genutzt, wenn der Agent alle erforderlichen Fähigkeits-Bits besitzt. Unveränderlich nach dem
 * Konstruktor und thread-sicher. Die Wegglättung (Funnel) übernimmt {@link NavMeshQuery}.</p>
 */
public final class NavMeshLinkRouter {

    /** Höhentoleranz beim Auflösen von Punkten auf Polygone. */
    private static final double Y_TOLERANCE = 3.0;

    /**
     * Gefundener Pfad.
     *
     * @param polygons Polygonindizes von Start- bis Zielpolygon
     * @param links    in dieser Reihenfolge durchquerte Off-Mesh-Links
     * @param cost     Gesamtkosten
     */
    public record Path(int[] polygons, List<OffMeshLink> links, double cost) {
    }

    private record Edge(int to, double cost, OffMeshLink link) {
    }

    private final PolyMesh mesh;
    private final double[][] centroids;
    private final List<List<Edge>> graph = new ArrayList<>();
    private final List<List<Edge>> linkGraph = new ArrayList<>();

    /**
     * Erzeugt den Router.
     *
     * @param mesh  NavMesh
     * @param links Off-Mesh-Links (Endpunkte müssen auf einem Polygon liegen)
     * @throws IllegalArgumentException wenn ein Linkende keinem Polygon zugeordnet werden kann
     */
    public NavMeshLinkRouter(PolyMesh mesh, List<OffMeshLink> links) {
        this.mesh = mesh;
        int n = mesh.polygonCount();
        centroids = new double[n][];
        for (int p = 0; p < n; p++) {
            int[] poly = mesh.polygon(p);
            double[] c = new double[3];
            for (int v : poly) {
                float[] w = mesh.vertexWorld(v);
                c[0] += w[0];
                c[1] += w[1];
                c[2] += w[2];
            }
            for (int k = 0; k < 3; k++) {
                c[k] /= poly.length;
            }
            centroids[p] = c;
            graph.add(new ArrayList<>());
            linkGraph.add(new ArrayList<>());
        }
        for (int p = 0; p < n; p++) {
            for (int nb : mesh.neighbors(p)) {
                if (nb != PolyMesh.NULL_INDEX) {
                    graph.get(p).add(new Edge(nb, dist(centroids[p], centroids[nb]), null));
                }
            }
        }
        for (OffMeshLink link : links) {
            int a = nearestPolygon(link.start());
            int b = nearestPolygon(link.end());
            if (a < 0 || b < 0) {
                throw new IllegalArgumentException("off-mesh link endpoint not on mesh: " + link);
            }
            double len = dist(toArray(link.start()), toArray(link.end())) + link.extraCost();
            linkGraph.get(a).add(new Edge(b, dist(centroids[a], toArray(link.start())) + len
                    + dist(toArray(link.end()), centroids[b]), link));
            if (link.bidirectional()) {
                linkGraph.get(b).add(new Edge(a, dist(centroids[b], toArray(link.end())) + len
                        + dist(toArray(link.start()), centroids[a]), link));
            }
        }
    }

    /**
     * Polygon unter einem Punkt (Polygon enthält den Punkt in der XZ-Ebene, geringste Höhendifferenz) oder, falls
     * keines, das Polygon mit dem nächsten Schwerpunkt.
     *
     * @param p Punkt
     * @return Polygonindex oder {@code -1}
     */
    public int nearestPolygon(Vec3 p) {
        int best = -1;
        double bestDy = Double.MAX_VALUE;
        for (int i = 0; i < centroids.length; i++) {
            double dy = Math.abs(centroids[i][1] - p.y());
            if (dy <= Y_TOLERANCE && dy < bestDy && contains(i, p.x(), p.z())) {
                best = i;
                bestDy = dy;
            }
        }
        if (best >= 0) {
            return best;
        }
        double bestD = Double.MAX_VALUE;
        for (int i = 0; i < centroids.length; i++) {
            double d = dist(centroids[i], toArray(p));
            if (d < bestD) {
                bestD = d;
                best = i;
            }
        }
        return best;
    }

    /**
     * Sucht den kostengünstigsten Pfad.
     *
     * @param start      Startpunkt
     * @param goal       Zielpunkt
     * @param agentFlags Fähigkeits-Bitmaske des Agenten
     * @return Pfad oder {@code null}, wenn das Ziel nicht erreichbar ist
     */
    public Path findPath(Vec3 start, Vec3 goal, int agentFlags) {
        int s = nearestPolygon(start);
        int g = nearestPolygon(goal);
        if (s < 0 || g < 0) {
            return null;
        }
        double[] goalPos = toArray(goal);
        int n = centroids.length;
        double[] cost = new double[n];
        Arrays.fill(cost, Double.MAX_VALUE);
        int[] parent = new int[n];
        Arrays.fill(parent, -1);
        OffMeshLink[] viaLink = new OffMeshLink[n];
        boolean[] closed = new boolean[n];
        PriorityQueue<double[]> open = new PriorityQueue<>((x, y) -> Double.compare(x[0], y[0]));
        cost[s] = dist(toArray(start), centroids[s]);
        open.add(new double[] {cost[s] + dist(centroids[s], goalPos), s});
        while (!open.isEmpty()) {
            int cur = (int) open.poll()[1];
            if (closed[cur]) {
                continue;
            }
            closed[cur] = true;
            if (cur == g) {
                break;
            }
            for (List<Edge> edges : List.of(graph.get(cur), linkGraph.get(cur))) {
                for (Edge e : edges) {
                    if ((e.link() != null && !e.link().usableBy(agentFlags)) || closed[e.to()]) {
                        continue;
                    }
                    double c = cost[cur] + e.cost();
                    if (c < cost[e.to()]) {
                        cost[e.to()] = c;
                        parent[e.to()] = cur;
                        viaLink[e.to()] = e.link();
                        open.add(new double[] {c + dist(centroids[e.to()], goalPos), e.to()});
                    }
                }
            }
        }
        if (cost[g] == Double.MAX_VALUE) {
            return null;
        }
        List<Integer> polys = new ArrayList<>();
        List<OffMeshLink> used = new ArrayList<>();
        for (int cur = g; cur != -1; cur = parent[cur]) {
            polys.add(0, cur);
            if (viaLink[cur] != null) {
                used.add(0, viaLink[cur]);
            }
        }
        return new Path(polys.stream().mapToInt(Integer::intValue).toArray(), used,
                cost[g] + dist(centroids[g], goalPos));
    }

    private boolean contains(int poly, double x, double z) {
        int[] ring = mesh.polygon(poly);
        boolean inside = false;
        for (int i = 0, j = ring.length - 1; i < ring.length; j = i++) {
            float[] a = mesh.vertexWorld(ring[i]);
            float[] b = mesh.vertexWorld(ring[j]);
            if ((a[2] > z) != (b[2] > z) && x < (b[0] - a[0]) * (z - a[2]) / (b[2] - a[2]) + a[0]) {
                inside = !inside;
            }
        }
        return inside;
    }

    private static double[] toArray(Vec3 v) {
        return new double[] {v.x(), v.y(), v.z()};
    }

    private static double dist(double[] a, double[] b) {
        double dx = a[0] - b[0];
        double dy = a[1] - b[1];
        double dz = a[2] - b[2];
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }
}
