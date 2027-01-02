package de.swfdtf.world;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Stanzt temporäre Box- und Zylinder-Hindernisse aus den Polygonen eines NavMeshes ({@code #4464}). Das Ursprungs-Mesh
 * bleibt unverändert; ohne Hindernisse liefert {@link #query()} genau dieses zurück.
 */
public final class NavMeshCarver {

    private static final int CYLINDER_SIDES = 12;
    private static final double WELD = 1e-4;
    private static final double MIN_AREA = 1e-6;

    private final NavMeshQuery base;
    private final Map<Integer, Obstacle> obstacles = new LinkedHashMap<>();
    private NavMeshQuery current;
    private int nextId;

    private record Obstacle(double[][] outline, double minY, double maxY) {
    }

    /**
     * Verwaltet Hindernisse auf einem Mesh.
     *
     * @param base Ursprungs-Mesh
     */
    public NavMeshCarver(NavMeshQuery base) {
        this.base = base;
        this.current = base;
    }

    /**
     * Fügt eine gedrehte Box hinzu.
     *
     * @param cx    Mitte x
     * @param y     Unterkante
     * @param cz    Mitte z
     * @param halfX halbe Breite
     * @param halfZ halbe Tiefe
     * @param yaw   Drehung um y in Radiant
     * @return Kennung
     */
    public int addBox(double cx, double y, double cz, double halfX, double halfZ, double yaw) {
        double cos = StrictMath.cos(yaw);
        double sin = StrictMath.sin(yaw);
        double[][] corners = {{-halfX, -halfZ}, {halfX, -halfZ}, {halfX, halfZ}, {-halfX, halfZ}};
        double[][] outline = new double[4][];
        for (int i = 0; i < 4; i++) {
            outline[i] = new double[] {cx + corners[i][0] * cos - corners[i][1] * sin,
                cz + corners[i][0] * sin + corners[i][1] * cos};
        }
        return add(new Obstacle(outline, y - 0.5, y + 2.0));
    }

    /**
     * Fügt einen Zylinder hinzu (als umschriebenes Zwölfeck).
     *
     * @param cx     Mitte x
     * @param y      Unterkante
     * @param cz     Mitte z
     * @param radius Radius
     * @return Kennung
     */
    public int addCylinder(double cx, double y, double cz, double radius) {
        double r = radius / StrictMath.cos(Math.PI / CYLINDER_SIDES);
        double[][] outline = new double[CYLINDER_SIDES][];
        for (int i = 0; i < CYLINDER_SIDES; i++) {
            double a = 2 * Math.PI * i / CYLINDER_SIDES;
            outline[i] = new double[] {cx + r * StrictMath.cos(a), cz + r * StrictMath.sin(a)};
        }
        return add(new Obstacle(outline, y - 0.5, y + 2.0));
    }

    private int add(Obstacle obstacle) {
        obstacles.put(nextId, obstacle);
        current = null;
        return nextId++;
    }

    /**
     * Entfernt ein Hindernis.
     *
     * @param id Kennung
     */
    public void remove(int id) {
        if (obstacles.remove(id) != null) {
            current = null;
        }
    }

    /**
     * Das Mesh mit allen aktuellen Hindernissen.
     *
     * @return Abfrage
     */
    public NavMeshQuery query() {
        if (current == null) {
            current = obstacles.isEmpty() ? base : carve();
        }
        return current;
    }

    private NavMeshQuery carve() {
        float[] verts = base.rawVerts();
        List<List<double[]>> pieces = new ArrayList<>();
        List<NavArea> areas = new ArrayList<>();
        List<double[]> added = new ArrayList<>();
        for (int p = 0; p < base.polygonCount(); p++) {
            List<double[]> polygon = new ArrayList<>();
            double height = 0;
            for (int v : base.rawPolys()[p]) {
                polygon.add(new double[] {verts[v * 3], verts[v * 3 + 1], verts[v * 3 + 2]});
                height += verts[v * 3 + 1] / base.rawPolys()[p].length;
            }
            List<List<double[]>> parts = new ArrayList<>(List.of(polygon));
            for (Obstacle obstacle : obstacles.values()) {
                if (height < obstacle.minY() || height > obstacle.maxY()) {
                    continue;
                }
                List<List<double[]>> next = new ArrayList<>();
                for (List<double[]> part : parts) {
                    subtract(part, obstacle.outline(), next);
                }
                parts = next;
            }
            if (parts.size() != 1 || parts.get(0) != polygon) {
                parts.forEach(added::addAll);
            }
            for (List<double[]> part : parts) {
                pieces.add(part);
                areas.add(base.area(p));
            }
        }
        return weld(pieces, areas, added);
    }

    /** Konvexes Polygon minus konvexes Hindernis: je Hinderniskante der Teil außerhalb, der Rest wandert weiter. */
    private static void subtract(List<double[]> polygon, double[][] outline, List<List<double[]>> out) {
        List<double[]> rest = polygon;
        List<List<double[]>> parts = new ArrayList<>();
        for (int i = 0; i < outline.length && rest.size() >= 3; i++) {
            double[] a = outline[i];
            double[] b = outline[(i + 1) % outline.length];
            List<double[]> outside = clip(rest, a, b, -1);
            if (area(outside) > MIN_AREA) {
                parts.add(outside);
            }
            rest = clip(rest, a, b, 1);
        }
        if (area(rest) <= MIN_AREA) {
            out.add(polygon); // keine Überschneidung
        } else {
            out.addAll(parts);
        }
    }

    private static List<double[]> clip(List<double[]> polygon, double[] a, double[] b, int side) {
        List<double[]> result = new ArrayList<>();
        for (int i = 0; i < polygon.size(); i++) {
            double[] p = polygon.get(i);
            double[] q = polygon.get((i + 1) % polygon.size());
            double dp = side * ((b[0] - a[0]) * (p[2] - a[1]) - (b[1] - a[1]) * (p[0] - a[0]));
            double dq = side * ((b[0] - a[0]) * (q[2] - a[1]) - (b[1] - a[1]) * (q[0] - a[0]));
            if (dp >= 0) {
                result.add(p);
            }
            if (dp > 0 && dq < 0 || dp < 0 && dq > 0) {
                double t = dp / (dp - dq);
                result.add(new double[] {p[0] + t * (q[0] - p[0]), p[1] + t * (q[1] - p[1]),
                    p[2] + t * (q[2] - p[2])});
            }
        }
        return result;
    }

    private static double area(List<double[]> polygon) {
        double sum = 0;
        for (int i = 0; i < polygon.size(); i++) {
            double[] p = polygon.get(i);
            double[] q = polygon.get((i + 1) % polygon.size());
            sum += p[0] * q[2] - q[0] * p[2];
        }
        return Math.abs(sum) / 2;
    }

    /** Verschweißt Vertices und teilt Kanten an neuen Vertices, damit Nachbarn gemeinsame Kanten haben. */
    private static NavMeshQuery weld(List<List<double[]>> pieces, List<NavArea> areas, List<double[]> added) {
        Map<String, Integer> ids = new HashMap<>();
        List<double[]> points = new ArrayList<>();
        List<int[]> polys = new ArrayList<>();
        List<NavArea> kept = new ArrayList<>();
        for (int i = 0; i < pieces.size(); i++) {
            List<double[]> piece = pieces.get(i);
            List<Integer> ring = new ArrayList<>();
            for (int k = 0; k < piece.size(); k++) {
                double[] a = piece.get(k);
                double[] b = piece.get((k + 1) % piece.size());
                append(ring, id(ids, points, a));
                for (double[] split : onSegment(a, b, added)) {
                    append(ring, id(ids, points, split));
                }
            }
            if (ring.size() > 1 && ring.get(0).equals(ring.get(ring.size() - 1))) {
                ring.remove(ring.size() - 1);
            }
            if (ring.size() >= 3) {
                polys.add(ring.stream().mapToInt(Integer::intValue).toArray());
                kept.add(areas.get(i));
            }
        }
        float[] verts = new float[points.size() * 3];
        for (int i = 0; i < points.size(); i++) {
            for (int c = 0; c < 3; c++) {
                verts[i * 3 + c] = (float) points.get(i)[c];
            }
        }
        NavMeshQuery result = NavMeshQuery.fromPolygons(verts, polys.toArray(new int[0][]));
        for (int i = 0; i < kept.size(); i++) {
            result.setArea(i, kept.get(i));
        }
        return result;
    }

    private static void append(List<Integer> ring, int id) {
        if (ring.isEmpty() || ring.get(ring.size() - 1) != id) {
            ring.add(id);
        }
    }

    private static int id(Map<String, Integer> ids, List<double[]> points, double[] p) {
        String key = Math.round(p[0] / WELD) + "/" + Math.round(p[1] / WELD) + "/" + Math.round(p[2] / WELD);
        return ids.computeIfAbsent(key, k -> {
            points.add(p);
            return points.size() - 1;
        });
    }

    private static List<double[]> onSegment(double[] a, double[] b, List<double[]> candidates) {
        double ex = b[0] - a[0];
        double ez = b[2] - a[2];
        double len = ex * ex + ez * ez;
        List<double[]> found = new ArrayList<>();
        if (len < WELD * WELD) {
            return found;
        }
        for (double[] c : candidates) {
            double t = ((c[0] - a[0]) * ex + (c[2] - a[2]) * ez) / len;
            double off = Math.abs((c[0] - a[0]) * ez - (c[2] - a[2]) * ex) / Math.sqrt(len);
            double margin = WELD / Math.sqrt(len);
            if (t > margin && t < 1 - margin && off < WELD) {
                found.add(c);
            }
        }
        found.sort((p, q) -> Double.compare((p[0] - a[0]) * ex + (p[2] - a[2]) * ez,
                (q[0] - a[0]) * ex + (q[2] - a[2]) * ez));
        return found;
    }
}
