package de.swfdtf.tools;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Automatischer Lightmap-UV-Unwrapper ({@code #4644}): erzeugt ein zweites, überlappungsfreies UV-Set für ein
 * Dreiecksnetz.
 *
 * <p>Ablauf: (1) Dreiecke werden per Region-Growing über Kantenadjazenz zu Charts zusammengefasst, solange die
 * Normale eines Dreiecks höchstens {@link Config#maxNormalAngleDegrees()} von der Normale des Start-Dreiecks und
 * der mittleren Chart-Normale abweicht. (2) Jedes Chart wird planar entlang seiner mittleren Normale projiziert
 * und flächentreu skaliert (Weltfläche = UV-Fläche), sodass alle Charts dieselbe mittlere Texeldichte erhalten
 * (Texel-Dichte-Ausgleich). Faltet sich ein projiziertes Chart selbst über, wird es mit halbem Winkelkriterium
 * neu zerlegt. (3) Jedes Chart wird auf sein flächenminimales umschließendes Rechteck gedreht. (4) Die Rechtecke
 * werden mit MaxRects (90°-Drehung erlaubt) und einem festen Gutter von {@link Config#paddingTexels()} Texeln
 * zwischen Charts und zum Atlasrand gepackt; die größte Texeldichte, bei der alles in den Atlas
 * {@link Config#maxAtlasSize()}² passt, wird per Bisektion gesucht. (5) Der Atlas wird auf ein rechteckiges
 * Minimum zugeschnitten (Breite und Höhe Vielfache von 4 wegen BC7-Blöcken).</p>
 *
 * <p>Der Algorithmus arbeitet rein in Java auf der CPU. Nicht in der Studio-Oberfläche verdrahtet; die
 * Auslastung ist die Summe der tatsächlichen UV-Dreiecksflächen geteilt durch die Atlasfläche (nicht die der
 * Chart-Rechtecke).</p>
 */
public final class LightmapUvGenerator {

    private static final double EPS_AREA = 1e-12;
    private static final int MAX_SPLIT_DEPTH = 8;
    private static final int BISECTION_STEPS = 20;
    private static final double[] BITMAP_WIDTH_FACTORS = {0.6, 0.75, 0.85, 0.95, 1.05, 1.15, 1.3, 1.5, 1.8, 2.2, 2.8};
    private static final int BITMAP_STRIDE = 4;
    private static final int ROTATIONS = 4;
    private static final int RANDOM_SEARCH_MAX_CHARTS = 100;
    private static final int RANDOM_SEARCH_ATTEMPTS = 30;
    private static final int RANDOM_SEARCH_ATTEMPTS_MANY = 3;
    private static final int SQUEEZE_ROUNDS = 40;

    private LightmapUvGenerator() {
    }

    /**
     * Parameter des Unwrappers.
     *
     * @param maxNormalAngleDegrees größte erlaubte Normalenabweichung innerhalb eines Charts in Grad ({@code 1..89})
     * @param maxAtlasSize größte Atlas-Kantenlänge in Texeln (Vielfaches von 4)
     * @param paddingTexels Gutter in Texeln zwischen Charts und zum Atlasrand
     */
    public record Config(double maxNormalAngleDegrees, int maxAtlasSize, int paddingTexels) {

        /** Prüft die Parameter. */
        public Config {
            if (maxNormalAngleDegrees < 1.0 || maxNormalAngleDegrees > 89.0) {
                throw new IllegalArgumentException("Normalenwinkel muss in 1..89 Grad liegen");
            }
            if (maxAtlasSize < 16 || maxAtlasSize % 4 != 0) {
                throw new IllegalArgumentException("Atlasgröße muss ein Vielfaches von 4 und >= 16 sein");
            }
            if (paddingTexels < 0 || paddingTexels * 4 >= maxAtlasSize) {
                throw new IllegalArgumentException("Ungültiges Padding");
            }
        }

        /**
         * Standardwerte: 45° Normalenwinkel, Atlas bis 1024 Texel, 2 Texel Gutter.
         *
         * @return Standard-Konfiguration
         */
        public static Config defaults() {
            return new Config(45.0, 1024, 2);
        }
    }

    /**
     * Dreiecksnetz als Eingabe.
     *
     * @param positions Positionen {@code x,y,z} je Vertex
     * @param indices Dreiecksindizes (Vielfaches von 3, gegen den Uhrzeigersinn von außen gesehen)
     */
    public record Mesh(float[] positions, int[] indices) {

        /** Prüft Längen und Indexbereich. */
        public Mesh {
            Objects.requireNonNull(positions, "positions");
            Objects.requireNonNull(indices, "indices");
            if (positions.length % 3 != 0 || indices.length % 3 != 0) {
                throw new IllegalArgumentException("Positions- bzw. Indexlänge ist kein Vielfaches von 3");
            }
            int vertexCount = positions.length / 3;
            for (int index : indices) {
                if (index < 0 || index >= vertexCount) {
                    throw new IllegalArgumentException("Index außerhalb des Vertexbereichs: " + index);
                }
            }
            positions = positions.clone();
            indices = indices.clone();
        }

        /**
         * Liefert die Dreieckszahl.
         *
         * @return Dreiecke
         */
        public int triangleCount() {
            return indices.length / 3;
        }
    }

    /**
     * Ein Chart im Atlas.
     *
     * @param id Chart-Nummer
     * @param triangles Dreiecke des Eingabenetzes
     * @param x linke Kante des Chart-Rechtecks in Texeln (ohne Gutter)
     * @param y obere Kante in Texeln
     * @param width Breite in Texeln
     * @param height Höhe in Texeln
     * @param rotation Drehung des Charts im Atlas in 90°-Schritten ({@code 0..3})
     * @param worldArea Fläche im Weltraum
     * @param uvAreaTexels Fläche im Atlas in Texeln²
     */
    public record Chart(int id, int[] triangles, double x, double y, double width, double height, int rotation,
                        double worldArea, double uvAreaTexels) {
    }

    /**
     * Ergebnis des Unwraps. Die Vertexliste ist je Chart aufgetrennt; {@link #sourceVertex()} verweist auf den
     * Ursprungsvertex, damit weitere Attribute kopiert werden können.
     *
     * @param positions Positionen der neuen Vertexliste
     * @param indices Dreiecksindizes in dieselbe Reihenfolge wie das Eingabenetz
     * @param lightmapUv UV-Set {@code u,v} in {@code [0,1]} je neuem Vertex
     * @param sourceVertex Ursprungsindex je neuem Vertex
     * @param charts alle Charts
     * @param atlasWidth Atlasbreite in Texeln
     * @param atlasHeight Atlashöhe in Texeln
     * @param paddingTexels verwendeter Gutter
     * @param utilization Summe der UV-Dreiecksflächen geteilt durch die Atlasfläche
     * @param texelsPerUnit gemeinsame Texeldichte (Texel je Welteinheit, flächengemittelt je Chart)
     * @param minTriangleDensity kleinste Dichte eines Dreiecks (Texel je Welteinheit) nach der Projektion
     * @param maxTriangleDensity größte Dichte eines Dreiecks
     */
    public record Result(float[] positions, int[] indices, float[] lightmapUv, int[] sourceVertex,
                         List<Chart> charts, int atlasWidth, int atlasHeight, int paddingTexels, double utilization,
                         double texelsPerUnit, double minTriangleDensity, double maxTriangleDensity) {
    }

    /** Chart während der Berechnung. */
    private static final class Work {
        int[] tris;
        double[] normal = new double[3];
        double[] axisU = new double[3];
        double[] axisV = new double[3];
        /** UV je Dreieckseckpunkt ({@code tri*3+corner}) in Welteinheiten, nach Drehung auf Ursprung verschoben. */
        double[] uv;
        double width;
        double height;
        double worldArea;
        double uvArea;
        double minDensity;
        double maxDensity;
        int cellW;
        int cellH;
        int placedX;
        int placedY;
        boolean rotated;
        /** Drehung im Atlas in 90°-Schritten ({@code 0..3}). */
        int rotation;
        /** Ursprung des Chart-Rechtecks im Atlas in Texeln. */
        int originX;
        int originY;
        Raster[] rasters;
        double[][] frames;
    }

    /** Konservative, um den Gutter erweiterte Texel-Maske eines Charts in einer Drehung. */
    private static final class Raster {
        long[] bits;
        int width;
        int height;
        int rowWords;
        long cells;
    }

    /**
     * Berechnet das Lightmap-UV-Set. Der Unwrap wird für mehrere Normalenwinkel ({@code max}, {@code 0,75·max},
     * {@code 0,55·max}, {@code 0,4·max}) parallel berechnet; zurückgegeben wird das Ergebnis mit der größten
     * Auslastung (bei Gleichstand der größere Winkel). Jedes Ergebnis hält den Winkel {@code max} ein.
     *
     * @param mesh Eingabenetz (keine entarteten Dreiecke)
     * @param config Parameter
     * @return Ergebnis mit neuem Vertexpuffer, Indizes, UV-Set und Kennzahlen
     * @throws IllegalArgumentException bei entarteten Dreiecken, leerem Netz oder zu kleinem Atlas
     */
    public static Result unwrap(Mesh mesh, Config config) {
        Objects.requireNonNull(mesh, "mesh");
        Objects.requireNonNull(config, "config");
        if (mesh.triangleCount() == 0) {
            throw new IllegalArgumentException("Netz ohne Dreiecke");
        }
        double[] factors = {1.0, 0.75, 0.55, 0.4};
        Result[] results = new Result[factors.length];
        java.util.stream.IntStream.range(0, factors.length).parallel().forEach(i -> {
            double angle = Math.max(1.0, config.maxNormalAngleDegrees() * factors[i]);
            results[i] = unwrapWithAngle(mesh, config, angle);
        });
        Result best = results[0];
        for (Result r : results) {
            if (r.utilization() > best.utilization() + 1e-9) {
                best = r;
            }
        }
        return best;
    }

    private static Result unwrapWithAngle(Mesh mesh, Config config, double angle) {
        int triCount = mesh.triangleCount();
        double[][] normals = new double[triCount][];
        double[] areas = new double[triCount];
        for (int t = 0; t < triCount; t++) {
            double[] n = faceNormal(mesh, t);
            double len = Math.sqrt(n[0] * n[0] + n[1] * n[1] + n[2] * n[2]);
            if (len < 2 * EPS_AREA) {
                throw new IllegalArgumentException("Entartetes Dreieck " + t);
            }
            areas[t] = len / 2.0;
            normals[t] = new double[] {n[0] / len, n[1] / len, n[2] / len};
        }
        List<int[]>[] adjacency = adjacency(mesh);
        List<Work> charts = segment(mesh, normals, areas, adjacency, angle);
        List<Work> valid = new ArrayList<>();
        for (Work chart : charts) {
            projectAndSplit(mesh, normals, areas, adjacency, chart, angle, 0, valid);
        }
        double uvTotal = 0;
        for (Work chart : valid) {
            fitRectangle(chart);
            uvTotal += chart.uvArea;
        }
        return pack(mesh, valid, config, uvTotal);
    }

    private static double[] faceNormal(Mesh mesh, int tri) {
        double[] p0 = point(mesh, mesh.indices()[tri * 3]);
        double[] p1 = point(mesh, mesh.indices()[tri * 3 + 1]);
        double[] p2 = point(mesh, mesh.indices()[tri * 3 + 2]);
        return cross(sub(p1, p0), sub(p2, p0));
    }

    private static double[] point(Mesh mesh, int vertex) {
        float[] p = mesh.positions();
        return new double[] {p[vertex * 3], p[vertex * 3 + 1], p[vertex * 3 + 2]};
    }

    private static double[] sub(double[] a, double[] b) {
        return new double[] {a[0] - b[0], a[1] - b[1], a[2] - b[2]};
    }

    private static double[] cross(double[] a, double[] b) {
        return new double[] {a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
    }

    private static double dot(double[] a, double[] b) {
        return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    }

    private static double[] normalized(double[] v) {
        double len = Math.sqrt(dot(v, v));
        return len == 0 ? new double[] {0, 0, 1} : new double[] {v[0] / len, v[1] / len, v[2] / len};
    }

    /** Dreiecksnachbarn über geschweißte Positionen; je Dreieck eine Liste von {@code {nachbar}}-Feldern. */
    @SuppressWarnings("unchecked")
    private static List<int[]>[] adjacency(Mesh mesh) {
        int triCount = mesh.triangleCount();
        Map<String, Integer> weld = new HashMap<>();
        int[] canonical = new int[mesh.positions().length / 3];
        for (int v = 0; v < canonical.length; v++) {
            String key = Float.floatToIntBits(mesh.positions()[v * 3]) + "," + Float.floatToIntBits(
                    mesh.positions()[v * 3 + 1]) + "," + Float.floatToIntBits(mesh.positions()[v * 3 + 2]);
            canonical[v] = weld.computeIfAbsent(key, k -> weld.size());
        }
        Map<Long, List<Integer>> edges = new HashMap<>();
        for (int t = 0; t < triCount; t++) {
            for (int e = 0; e < 3; e++) {
                int a = canonical[mesh.indices()[t * 3 + e]];
                int b = canonical[mesh.indices()[t * 3 + (e + 1) % 3]];
                long key = ((long) Math.min(a, b) << 32) | Math.max(a, b);
                edges.computeIfAbsent(key, k -> new ArrayList<>(2)).add(t);
            }
        }
        List<int[]>[] result = new List[triCount];
        for (int t = 0; t < triCount; t++) {
            result[t] = new ArrayList<>(3);
        }
        for (List<Integer> sharing : edges.values()) {
            for (int a : sharing) {
                for (int b : sharing) {
                    if (a != b) {
                        result[a].add(new int[] {b});
                    }
                }
            }
        }
        return result;
    }

    private static List<Work> segment(Mesh mesh, double[][] normals, double[] areas, List<int[]>[] adjacency,
                                      double maxAngleDegrees) {
        int triCount = mesh.triangleCount();
        Integer[] order = new Integer[triCount];
        for (int i = 0; i < triCount; i++) {
            order[i] = i;
        }
        Arrays.sort(order, Comparator.comparingDouble((Integer i) -> -areas[i]).thenComparingInt(i -> i));
        boolean[] done = new boolean[triCount];
        List<int[]> groups = growGroups(mesh, Arrays.asList(order), normals, areas, adjacency, done, maxAngleDegrees);
        List<Work> charts = new ArrayList<>();
        for (int[] group : groups) {
            Work w = new Work();
            w.tris = group;
            charts.add(w);
        }
        return charts;
    }

    /**
     * Region-Growing über die angegebenen Dreiecke; {@code done} markiert bereits vergebene (und gesperrte). Die
     * Randdreiecke werden nach dem Abstand ihres Schwerpunkts vom Schwerpunkt des Start-Dreiecks abgearbeitet, so
     * entstehen runde, kompakte Charts, die sich besser packen lassen als Kreuz- oder Rautenformen.
     */
    private static List<int[]> growGroups(Mesh mesh, List<Integer> candidates, double[][] normals, double[] areas,
                                          List<int[]>[] adjacency, boolean[] done, double maxAngleDegrees) {
        double cos = Math.cos(Math.toRadians(maxAngleDegrees));
        int[] queuedRun = new int[mesh.triangleCount()];
        Arrays.fill(queuedRun, -1);
        double[][] centroids = new double[mesh.triangleCount()][];
        List<int[]> groups = new ArrayList<>();
        int run = 0;
        for (int seed : candidates) {
            if (done[seed]) {
                continue;
            }
            double[] origin = centroid(mesh, centroids, seed);
            List<Integer> members = new ArrayList<>();
            double[] acc = new double[3];
            java.util.PriorityQueue<double[]> queue = new java.util.PriorityQueue<>(
                    Comparator.<double[]>comparingDouble(e -> e[0]).thenComparingDouble(e -> e[1]));
            queue.add(new double[] {0.0, seed});
            queuedRun[seed] = run;
            while (!queue.isEmpty()) {
                int t = (int) queue.poll()[1];
                double[] avg = normalized(acc);
                if (!members.isEmpty() && (dot(normals[t], normals[seed]) < cos || dot(normals[t], avg) < cos)) {
                    continue;
                }
                done[t] = true;
                members.add(t);
                for (int k = 0; k < 3; k++) {
                    acc[k] += normals[t][k] * areas[t];
                }
                for (int[] nb : adjacency[t]) {
                    int n = nb[0];
                    if (!done[n] && queuedRun[n] != run) {
                        queuedRun[n] = run;
                        double[] c = centroid(mesh, centroids, n);
                        double dist = Math.sqrt((c[0] - origin[0]) * (c[0] - origin[0])
                                + (c[1] - origin[1]) * (c[1] - origin[1]) + (c[2] - origin[2]) * (c[2] - origin[2]));
                        queue.add(new double[] {dist, n});
                    }
                }
            }
            run++;
            groups.add(members.stream().mapToInt(Integer::intValue).toArray());
        }
        return groups;
    }

    private static double[] centroid(Mesh mesh, double[][] cache, int tri) {
        if (cache[tri] == null) {
            double[] c = new double[3];
            for (int corner = 0; corner < 3; corner++) {
                double[] p = point(mesh, mesh.indices()[tri * 3 + corner]);
                for (int k = 0; k < 3; k++) {
                    c[k] += p[k] / 3.0;
                }
            }
            cache[tri] = c;
        }
        return cache[tri];
    }

    /** Projiziert ein Chart; bei Selbstüberlappung oder Fehlorientierung wird es mit halbem Winkel zerlegt. */
    private static void projectAndSplit(Mesh mesh, double[][] normals, double[] areas, List<int[]>[] adjacency,
                                        Work chart, double angle, int depth, List<Work> out) {
        project(mesh, normals, areas, chart);
        if (isFoldFree(chart, normals)) {
            out.add(chart);
            return;
        }
        if (chart.tris.length == 1) {
            throw new IllegalStateException("Einzeldreieck nicht projizierbar");
        }
        boolean[] done = new boolean[mesh.triangleCount()];
        Arrays.fill(done, true);
        List<Integer> members = new ArrayList<>();
        for (int t : chart.tris) {
            done[t] = false;
            members.add(t);
        }
        double nextAngle = depth >= MAX_SPLIT_DEPTH ? 0.0 : angle / 2.0;
        List<int[]> groups;
        if (nextAngle < 1.0) {
            groups = new ArrayList<>();
            for (int t : chart.tris) {
                groups.add(new int[] {t});
            }
        } else {
            members.sort(Comparator.comparingDouble((Integer i) -> -areas[i]).thenComparingInt(i -> i));
            groups = growGroups(mesh, members, normals, areas, adjacency, done, nextAngle);
        }
        for (int[] group : groups) {
            Work sub = new Work();
            sub.tris = group;
            projectAndSplit(mesh, normals, areas, adjacency, sub, nextAngle, depth + 1, out);
        }
    }

    private static void project(Mesh mesh, double[][] normals, double[] areas, Work chart) {
        double[] acc = new double[3];
        double area = 0;
        for (int t : chart.tris) {
            for (int k = 0; k < 3; k++) {
                acc[k] += normals[t][k] * areas[t];
            }
            area += areas[t];
        }
        chart.normal = normalized(acc);
        double[] n = chart.normal;
        double[] helper = Math.abs(n[0]) < 0.6 ? new double[] {1, 0, 0} : new double[] {0, 1, 0};
        chart.axisU = normalized(cross(helper, n));
        chart.axisV = cross(n, chart.axisU);
        chart.worldArea = area;
        chart.uv = new double[chart.tris.length * 6];
        double uvArea = 0;
        for (int i = 0; i < chart.tris.length; i++) {
            for (int c = 0; c < 3; c++) {
                double[] p = point(mesh, mesh.indices()[chart.tris[i] * 3 + c]);
                chart.uv[(i * 3 + c) * 2] = dot(p, chart.axisU);
                chart.uv[(i * 3 + c) * 2 + 1] = dot(p, chart.axisV);
            }
            uvArea += triArea(chart.uv, i);
        }
        // flächentreue Skalierung: Weltfläche = UV-Fläche, dadurch gleiche mittlere Texeldichte aller Charts
        double scale = uvArea > EPS_AREA ? Math.sqrt(area / uvArea) : 1.0;
        for (int i = 0; i < chart.uv.length; i++) {
            chart.uv[i] *= scale;
        }
        chart.uvArea = 0;
        chart.minDensity = Double.POSITIVE_INFINITY;
        chart.maxDensity = 0;
        for (int i = 0; i < chart.tris.length; i++) {
            double a = triArea(chart.uv, i);
            chart.uvArea += a;
            double d = a <= 0 ? 0 : Math.sqrt(a / areas[chart.tris[i]]);
            chart.minDensity = Math.min(chart.minDensity, d);
            chart.maxDensity = Math.max(chart.maxDensity, d);
        }
    }

    /** Vorzeichenbehaftete Fläche des Dreiecks {@code i} im Chart-UV (positiv = gegen den Uhrzeigersinn). */
    private static double signedArea(double[] uv, int i) {
        int o = i * 6;
        return 0.5 * ((uv[o + 2] - uv[o]) * (uv[o + 5] - uv[o + 1]) - (uv[o + 4] - uv[o]) * (uv[o + 3] - uv[o + 1]));
    }

    private static double triArea(double[] uv, int i) {
        return Math.abs(signedArea(uv, i));
    }

    private static boolean isFoldFree(Work chart, double[][] normals) {
        for (int i = 0; i < chart.tris.length; i++) {
            if (signedArea(chart.uv, i) <= EPS_AREA || dot(normals[chart.tris[i]], chart.normal) < 0.17) {
                return false;
            }
        }
        return !hasSelfOverlap(chart.uv, chart.tris.length);
    }

    /** Prüft per Separating-Axis-Test auf echte Überlappung (Eindringtiefe &gt; Toleranz) zwischen Dreiecken. */
    private static boolean hasSelfOverlap(double[] uv, int count) {
        Integer[] order = new Integer[count];
        double[] minX = new double[count];
        double[] maxX = new double[count];
        for (int i = 0; i < count; i++) {
            order[i] = i;
            minX[i] = Math.min(uv[i * 6], Math.min(uv[i * 6 + 2], uv[i * 6 + 4]));
            maxX[i] = Math.max(uv[i * 6], Math.max(uv[i * 6 + 2], uv[i * 6 + 4]));
        }
        Arrays.sort(order, Comparator.comparingDouble(i -> minX[i]));
        for (int a = 0; a < count; a++) {
            int i = order[a];
            for (int b = a + 1; b < count; b++) {
                int j = order[b];
                if (minX[j] > maxX[i]) {
                    break;
                }
                if (trianglesPenetrate(uv, i, uv, j, 1e-7)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Prüft, ob sich zwei Dreiecke um mehr als {@code tolerance} durchdringen.
     *
     * @param ua UV-Feld des ersten Dreiecks
     * @param ia Dreiecksnummer im ersten Feld
     * @param ub UV-Feld des zweiten Dreiecks
     * @param ib Dreiecksnummer im zweiten Feld
     * @param tolerance zulässige Durchdringung
     * @return {@code true}, wenn die Dreiecke überlappen
     */
    static boolean trianglesPenetrate(double[] ua, int ia, double[] ub, int ib, double tolerance) {
        for (int pass = 0; pass < 2; pass++) {
            double[] u = pass == 0 ? ua : ub;
            int t = pass == 0 ? ia : ib;
            for (int e = 0; e < 3; e++) {
                double x0 = u[t * 6 + e * 2];
                double y0 = u[t * 6 + e * 2 + 1];
                double x1 = u[t * 6 + ((e + 1) % 3) * 2];
                double y1 = u[t * 6 + ((e + 1) % 3) * 2 + 1];
                double ax = -(y1 - y0);
                double ay = x1 - x0;
                double len = Math.hypot(ax, ay);
                if (len == 0) {
                    continue;
                }
                ax /= len;
                ay /= len;
                double aMin = Double.POSITIVE_INFINITY;
                double aMax = Double.NEGATIVE_INFINITY;
                double bMin = Double.POSITIVE_INFINITY;
                double bMax = Double.NEGATIVE_INFINITY;
                for (int c = 0; c < 3; c++) {
                    double pa = ua[ia * 6 + c * 2] * ax + ua[ia * 6 + c * 2 + 1] * ay;
                    double pb = ub[ib * 6 + c * 2] * ax + ub[ib * 6 + c * 2 + 1] * ay;
                    aMin = Math.min(aMin, pa);
                    aMax = Math.max(aMax, pa);
                    bMin = Math.min(bMin, pb);
                    bMax = Math.max(bMax, pb);
                }
                if (Math.min(aMax, bMax) - Math.max(aMin, bMin) <= tolerance) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Dreht das Chart auf das flächenminimale Rechteck und verschiebt es auf den Ursprung. */
    private static void fitRectangle(Work chart) {
        List<double[]> points = new ArrayList<>();
        for (int i = 0; i < chart.uv.length / 2; i++) {
            points.add(new double[] {chart.uv[i * 2], chart.uv[i * 2 + 1]});
        }
        List<double[]> hull = convexHull(points);
        double bestArea = Double.POSITIVE_INFINITY;
        double bestAngle = 0;
        for (int i = 0; i < hull.size(); i++) {
            double[] a = hull.get(i);
            double[] b = hull.get((i + 1) % hull.size());
            double angle = Math.atan2(b[1] - a[1], b[0] - a[0]);
            double[] extent = extent(chart.uv, -angle);
            double area = (extent[2] - extent[0]) * (extent[3] - extent[1]);
            if (area < bestArea - 1e-12) {
                bestArea = area;
                bestAngle = -angle;
            }
        }
        double cos = Math.cos(bestAngle);
        double sin = Math.sin(bestAngle);
        double[] ext = extent(chart.uv, bestAngle);
        for (int i = 0; i < chart.uv.length / 2; i++) {
            double x = chart.uv[i * 2];
            double y = chart.uv[i * 2 + 1];
            chart.uv[i * 2] = x * cos - y * sin - ext[0];
            chart.uv[i * 2 + 1] = x * sin + y * cos - ext[1];
        }
        chart.width = ext[2] - ext[0];
        chart.height = ext[3] - ext[1];
    }

    private static double[] extent(double[] uv, double angle) {
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        double minX = Double.POSITIVE_INFINITY;
        double minY = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY;
        double maxY = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < uv.length / 2; i++) {
            double x = uv[i * 2] * cos - uv[i * 2 + 1] * sin;
            double y = uv[i * 2] * sin + uv[i * 2 + 1] * cos;
            minX = Math.min(minX, x);
            minY = Math.min(minY, y);
            maxX = Math.max(maxX, x);
            maxY = Math.max(maxY, y);
        }
        return new double[] {minX, minY, maxX, maxY};
    }

    private static List<double[]> convexHull(List<double[]> input) {
        List<double[]> pts = new ArrayList<>(input);
        pts.sort(Comparator.<double[]>comparingDouble(p -> p[0]).thenComparingDouble(p -> p[1]));
        if (pts.size() < 3) {
            return pts;
        }
        List<double[]> hull = new ArrayList<>();
        for (int pass = 0; pass < 2; pass++) {
            int start = hull.size();
            for (double[] p : pts) {
                while (hull.size() >= start + 2 && crossZ(hull.get(hull.size() - 2), hull.get(hull.size() - 1), p)
                        <= 0) {
                    hull.remove(hull.size() - 1);
                }
                hull.add(p);
            }
            hull.remove(hull.size() - 1);
            Collections.reverse(pts);
        }
        return hull.isEmpty() ? pts : hull;
    }

    private static double crossZ(double[] o, double[] a, double[] b) {
        return (a[0] - o[0]) * (b[1] - o[1]) - (a[1] - o[1]) * (b[0] - o[0]);
    }

    private static Result pack(Mesh mesh, List<Work> charts, Config config, double uvTotal) {
        int pad = config.paddingTexels();
        int limit = config.maxAtlasSize();
        double maxSide = 0;
        for (Work c : charts) {
            maxSide = Math.max(maxSide, Math.max(c.width, c.height));
        }
        double hi = Math.min((limit - pad) / maxSide, limit / Math.sqrt(uvTotal));
        double lo = 0;
        double best = 0;
        if (place(charts, hi, pad, limit, limit)) {
            best = hi;
        } else {
            for (int step = 0; step < BISECTION_STEPS; step++) {
                double mid = (lo + hi) / 2;
                if (place(charts, mid, pad, limit, limit)) {
                    best = mid;
                    lo = mid;
                } else {
                    hi = mid;
                }
            }
        }
        if (best <= 0) {
            throw new IllegalArgumentException("Charts passen nicht in den Atlas " + limit + "²");
        }
        double k = best;
        int bestW = limit;
        int bestH = limit;
        long bestArea = Long.MAX_VALUE;
        int stepW = Math.max(4, (limit / 24) / 4 * 4);
        int firstW = Math.max(4, (int) (uvTotal * k * k / limit) / 4 * 4);
        for (int w = firstW; w <= limit; w += stepW) {
            int h = stripHeight(charts, k, pad, w, limit);
            if (h > 0 && (long) w * h < bestArea) {
                bestArea = (long) w * h;
                bestW = w;
                bestH = h;
            }
        }
        // letzte Rechteck-Packung mit der besten Breite wiederholen, damit die Platzierungen im Chart stehen
        place(charts, k, pad, bestW, bestH);
        for (Work c : charts) {
            c.rotation = c.rotated ? ROTATIONS / 4 : 0;
            c.originX = c.placedX + pad / 2;
            c.originY = c.placedY + pad / 2;
        }
        int[] dims = {bestW, bestH};
        bitmapImprove(charts, k, pad, dims, uvTotal, limit);
        return buildResult(mesh, charts, k, pad, dims[0], dims[1]);
    }

    /**
     * Verkleinert den Atlas durch Packen der Texel-Masken (Charts können ineinandergreifen): Streifenpackung für
     * mehrere Breiten und Reihenfolgen (bei wenigen Charts zusätzlich zufällig gestörte), danach werden Breite und
     * Höhe der besten Packung schrittweise eingeengt. Gelingt keine kleinere Packung als die Rechteck-Packung,
     * bleibt diese unverändert.
     */
    private static void bitmapImprove(List<Work> charts, double k, int pad, int[] dims, double uvTotal, int limit) {
        int d = (pad + 1) / 2;
        double baseArea = (double) dims[0] * dims[1];
        if (uvTotal * k * k / baseArea > 0.985) {
            return;
        }
        long cells = 0;
        for (Work c : charts) {
            c.rasters = new Raster[ROTATIONS];
            for (int rot = 0; rot < ROTATIONS; rot++) {
                c.rasters[rot] = rasterize(c, rot, k, d);
            }
            cells += c.rasters[0].cells;
        }
        List<Integer[]> orders = new ArrayList<>();
        for (int kind = 0; kind < 2; kind++) {
            Integer[] order = new Integer[charts.size()];
            for (int i = 0; i < order.length; i++) {
                order[i] = i;
            }
            final int sortKind = kind;
            Arrays.sort(order, Comparator.comparingLong((Integer i) -> -sortKey(charts.get(i), sortKind))
                    .thenComparingInt(i -> i));
            orders.add(order);
        }
        double root = Math.sqrt(cells);
        int[][] bestSpots = null;
        long bestArea = (long) dims[0] * dims[1];
        int[] bestDims = dims.clone();
        java.util.Random rnd = new java.util.Random(4644L + charts.size());
        boolean few = charts.size() <= RANDOM_SEARCH_MAX_CHARTS;
        int fixed = few ? BITMAP_WIDTH_FACTORS.length * 2 : 4;
        int attempts = fixed + (few ? RANDOM_SEARCH_ATTEMPTS : RANDOM_SEARCH_ATTEMPTS_MANY);
        for (int attempt = 0; attempt < attempts; attempt++) {
            Integer[] order;
            double f;
            if (attempt < fixed) {
                order = orders.get(attempt % 2);
                f = few ? BITMAP_WIDTH_FACTORS[attempt / 2] : BITMAP_WIDTH_FACTORS[3 + attempt / 2 * 2];
            } else {
                order = orders.get(attempt % 2).clone();
                for (int swaps = 0; swaps < order.length; swaps++) {
                    int a = rnd.nextInt(order.length);
                    int b = Math.min(order.length - 1, Math.max(0, a + rnd.nextInt(5) - 2));
                    Integer tmp = order[a];
                    order[a] = order[b];
                    order[b] = tmp;
                }
                f = BITMAP_WIDTH_FACTORS[rnd.nextInt(BITMAP_WIDTH_FACTORS.length)];
            }
            int width = Math.min(limit, Math.max(4, (int) Math.ceil(root * f / 4.0) * 4));
            int[][] spots = bitmapPack(charts, order, width, limit);
            if (spots == null) {
                continue;
            }
            int[] extent = extent(charts, spots);
            if ((long) extent[0] * extent[1] < bestArea) {
                bestArea = (long) extent[0] * extent[1];
                bestSpots = spots;
                bestDims = extent;
            }
        }
        if (bestSpots != null) {
            squeeze(charts, bestSpots, bestDims);
            for (int i = 0; i < charts.size(); i++) {
                Work c = charts.get(i);
                c.rotation = bestSpots[i][2];
                c.originX = bestSpots[i][0] + d;
                c.originY = bestSpots[i][1] + d;
            }
            dims[0] = bestDims[0];
            dims[1] = bestDims[1];
        }
        for (Work c : charts) {
            c.rasters = null;
        }
    }

    /** Umschließende Breite und Höhe (Vielfache von 4) einer Packung. */
    private static int[] extent(List<Work> charts, int[][] spots) {
        int right = 0;
        int bottom = 0;
        for (int i = 0; i < spots.length; i++) {
            Raster r = charts.get(i).rasters[spots[i][2]];
            right = Math.max(right, spots[i][0] + r.width);
            bottom = Math.max(bottom, spots[i][1] + r.height);
        }
        return new int[] {Math.max(4, (right + 3) / 4 * 4), Math.max(4, (bottom + 3) / 4 * 4)};
    }

    /**
     * Engt die Packung ein: Charts, die über die um 4 Texel verkleinerte Breite (oder Höhe) hinausragen, werden
     * entfernt und im verbleibenden Freiraum neu platziert. Wiederholt, solange das gelingt.
     */
    private static void squeeze(List<Work> charts, int[][] spots, int[] dims) {
        for (int round = 0; round < SQUEEZE_ROUNDS; round++) {
            boolean progress = false;
            for (int axis = 0; axis < 2; axis++) {
                int newW = axis == 0 ? dims[0] - 4 : dims[0];
                int newH = axis == 1 ? dims[1] - 4 : dims[1];
                if (newW < 4 || newH < 4) {
                    continue;
                }
                int[][] trial = trySqueeze(charts, spots, dims, newW, newH);
                if (trial != null) {
                    for (int i = 0; i < spots.length; i++) {
                        spots[i] = trial[i];
                    }
                    int[] e = extent(charts, spots);
                    dims[0] = Math.min(newW, e[0]);
                    dims[1] = Math.min(newH, e[1]);
                    progress = true;
                }
            }
            if (!progress) {
                return;
            }
        }
    }

    private static int[][] trySqueeze(List<Work> charts, int[][] spots, int[] dims, int newW, int newH) {
        int occWords = (newW + 63) / 64 + 1;
        long[] occ = new long[occWords * newH];
        int[][] trial = new int[spots.length][];
        List<Integer> displaced = new ArrayList<>();
        for (int i = 0; i < spots.length; i++) {
            Raster r = charts.get(i).rasters[spots[i][2]];
            if (spots[i][0] + r.width <= newW && spots[i][1] + r.height <= newH) {
                stamp(occ, occWords, r, spots[i][0], spots[i][1]);
                trial[i] = spots[i].clone();
            } else {
                displaced.add(i);
            }
        }
        displaced.sort(Comparator.comparingLong((Integer i) -> -charts.get(i).rasters[0].cells));
        for (int i : displaced) {
            int[] spot = placeOne(occ, occWords, newW, newH, charts.get(i));
            if (spot == null) {
                return null;
            }
            trial[i] = spot;
        }
        return trial;
    }

    private static long sortKey(Work c, int kind) {
        Raster r = c.rasters[0];
        return kind == 0 ? r.cells : Math.max(r.width, r.height) * 1_000_000L + r.cells / 1000;
    }

    /**
     * Liefert Drehwinkel-Kosinus/-Sinus und die um die Ecke des umschließenden Rechtecks verschobene Ausdehnung
     * ({@code {cos, sin, minX, minY, width, height}}) des Charts in der Drehung {@code rot} (Vielfache von
     * {@code 360° / ROTATIONS}).
     */
    private static double[] rotationFrame(Work c, int rot) {
        if (c.frames == null) {
            c.frames = new double[ROTATIONS][];
        }
        if (c.frames[rot] == null) {
            double angle = 2.0 * Math.PI * rot / ROTATIONS;
            double cos = rot % (ROTATIONS / 4) == 0 ? Math.round(Math.cos(angle)) : Math.cos(angle);
            double sin = rot % (ROTATIONS / 4) == 0 ? Math.round(Math.sin(angle)) : Math.sin(angle);
            double minX = Double.POSITIVE_INFINITY;
            double minY = Double.POSITIVE_INFINITY;
            double maxX = Double.NEGATIVE_INFINITY;
            double maxY = Double.NEGATIVE_INFINITY;
            for (int i = 0; i < c.uv.length / 2; i++) {
                double x = c.uv[i * 2] * cos - c.uv[i * 2 + 1] * sin;
                double y = c.uv[i * 2] * sin + c.uv[i * 2 + 1] * cos;
                minX = Math.min(minX, x);
                minY = Math.min(minY, y);
                maxX = Math.max(maxX, x);
                maxY = Math.max(maxY, y);
            }
            c.frames[rot] = new double[] {cos, sin, minX, minY, maxX - minX, maxY - minY};
        }
        return c.frames[rot];
    }

    /** Transformiert einen lokalen Chart-Punkt ({@code lx}, {@code ly}) für die Drehung {@code rot}. */
    private static double[] rotate(Work c, int rot, double lx, double ly) {
        double[] f = rotationFrame(c, rot);
        return new double[] {lx * f[0] - ly * f[1] - f[2], lx * f[1] + ly * f[0] - f[3]};
    }

    private static Raster rasterize(Work c, int rot, double k, int d) {
        double[] frame = rotationFrame(c, rot);
        double extentX = frame[4] * k;
        double extentY = frame[5] * k;
        int w = (int) Math.ceil(extentX - 1e-9) + 2 * d;
        int h = (int) Math.ceil(extentY - 1e-9) + 2 * d;
        boolean[] cells = new boolean[w * h];
        double[] poly = new double[16];
        double[] clipped = new double[16];
        for (int t = 0; t < c.tris.length; t++) {
            double[] x = new double[3];
            double[] y = new double[3];
            for (int corner = 0; corner < 3; corner++) {
                double[] p = rotate(c, rot, c.uv[(t * 3 + corner) * 2], c.uv[(t * 3 + corner) * 2 + 1]);
                x[corner] = p[0] * k + d;
                y[corner] = p[1] * k + d;
            }
            double minY = Math.min(y[0], Math.min(y[1], y[2]));
            double maxY = Math.max(y[0], Math.max(y[1], y[2]));
            int row0 = Math.max(0, (int) Math.floor(minY));
            int row1 = Math.min(h - 1, (int) Math.ceil(maxY) - 1);
            for (int row = row0; row <= row1; row++) {
                for (int i = 0; i < 3; i++) {
                    poly[i * 2] = x[i];
                    poly[i * 2 + 1] = y[i];
                }
                int n = clipStrip(poly, 3, clipped, row, true);
                n = clipStrip(clipped, n, poly, row + 1, false);
                if (n == 0) {
                    continue;
                }
                double minX = Double.POSITIVE_INFINITY;
                double maxX = Double.NEGATIVE_INFINITY;
                for (int i = 0; i < n; i++) {
                    minX = Math.min(minX, poly[i * 2]);
                    maxX = Math.max(maxX, poly[i * 2]);
                }
                int col0 = Math.max(0, (int) Math.floor(minX));
                int col1 = Math.min(w - 1, (int) Math.ceil(maxX) - 1);
                for (int col = col0; col <= col1; col++) {
                    cells[row * w + col] = true;
                }
            }
        }
        dilate(cells, w, h, d);
        Raster r = new Raster();
        r.width = w;
        r.height = h;
        r.rowWords = (w + 63) / 64;
        r.bits = new long[r.rowWords * h];
        for (int row = 0; row < h; row++) {
            for (int col = 0; col < w; col++) {
                if (cells[row * w + col]) {
                    r.bits[row * r.rowWords + (col >> 6)] |= 1L << (col & 63);
                    r.cells++;
                }
            }
        }
        return r;
    }

    /** Beschneidet ein Polygon an {@code y >= bound} ({@code keepAbove}) bzw. {@code y <= bound}. */
    private static int clipStrip(double[] in, int n, double[] out, double bound, boolean keepAbove) {
        int count = 0;
        for (int i = 0; i < n; i++) {
            double ax = in[i * 2];
            double ay = in[i * 2 + 1];
            double bx = in[((i + 1) % n) * 2];
            double by = in[((i + 1) % n) * 2 + 1];
            boolean aIn = keepAbove ? ay >= bound : ay <= bound;
            boolean bIn = keepAbove ? by >= bound : by <= bound;
            if (aIn) {
                out[count * 2] = ax;
                out[count * 2 + 1] = ay;
                count++;
            }
            if (aIn != bIn) {
                double t = (bound - ay) / (by - ay);
                out[count * 2] = ax + (bx - ax) * t;
                out[count * 2 + 1] = bound;
                count++;
            }
        }
        return count;
    }

    /** Quadratische Dilatation (Chebyshev-Abstand {@code d}) in zwei getrennten Durchläufen. */
    private static void dilate(boolean[] cells, int w, int h, int d) {
        if (d <= 0) {
            return;
        }
        boolean[] tmp = new boolean[cells.length];
        for (int row = 0; row < h; row++) {
            int last = Integer.MIN_VALUE / 2;
            for (int col = 0; col < w; col++) {
                if (cells[row * w + col]) {
                    last = col;
                }
                tmp[row * w + col] = col - last <= d;
            }
            last = Integer.MAX_VALUE / 2;
            for (int col = w - 1; col >= 0; col--) {
                if (cells[row * w + col]) {
                    last = col;
                }
                if (last - col <= d) {
                    tmp[row * w + col] = true;
                }
            }
        }
        Arrays.fill(cells, false);
        for (int col = 0; col < w; col++) {
            int last = Integer.MIN_VALUE / 2;
            for (int row = 0; row < h; row++) {
                if (tmp[row * w + col]) {
                    last = row;
                }
                cells[row * w + col] = row - last <= d;
            }
            last = Integer.MAX_VALUE / 2;
            for (int row = h - 1; row >= 0; row--) {
                if (tmp[row * w + col]) {
                    last = row;
                }
                if (last - row <= d) {
                    cells[row * w + col] = true;
                }
            }
        }
    }

    /** Packt alle Texel-Masken in {@code width × height}; liefert {@code {x, y, rotation}} je Chart oder null. */
    private static int[][] bitmapPack(List<Work> charts, Integer[] order, int width, int height) {
        int occWords = (width + 63) / 64 + 1;
        long[] occ = new long[occWords * height];
        int[][] result = new int[charts.size()][];
        for (int index : order) {
            int[] spot = placeOne(occ, occWords, width, height, charts.get(index));
            if (spot == null) {
                return null;
            }
            result[index] = spot;
        }
        return result;
    }

    /** Platziert ein Chart an der tiefsten freien Stelle (beste Drehung), schiebt es zusammen und belegt es. */
    private static int[] placeOne(long[] occ, int occWords, int width, int height, Work c) {
        int bestX = -1;
        int bestY = -1;
        int bestRot = -1;
        int bestBottom = Integer.MAX_VALUE;
        for (int rot = 0; rot < ROTATIONS; rot++) {
            Raster r = c.rasters[rot];
            if (r.width > width || r.height > height) {
                continue;
            }
            int[] spot = firstFit(occ, occWords, width, height, r, bestBottom);
            if (spot != null && (spot[1] + r.height < bestBottom
                    || spot[1] + r.height == bestBottom && spot[0] < bestX)) {
                bestX = spot[0];
                bestY = spot[1];
                bestRot = rot;
                bestBottom = spot[1] + r.height;
            }
        }
        if (bestRot < 0) {
            return null;
        }
        Raster r = c.rasters[bestRot];
        boolean moved = true;
        while (moved) {
            moved = false;
            while (bestY > 0 && fits(occ, occWords, r, bestX, bestY - 1)) {
                bestY--;
                moved = true;
            }
            while (bestX > 0 && fits(occ, occWords, r, bestX - 1, bestY)) {
                bestX--;
                moved = true;
            }
        }
        stamp(occ, occWords, r, bestX, bestY);
        return new int[] {bestX, bestY, bestRot};
    }

    private static int[] firstFit(long[] occ, int occWords, int width, int height, Raster r, int bottomLimit) {
        int stride = Math.min(r.width, r.height) >= 96 ? 8 : BITMAP_STRIDE;
        for (int y = 0; y + r.height <= height && y + r.height < bottomLimit; y += stride) {
            for (int x = 0; x + r.width <= width; x += stride) {
                if (fits(occ, occWords, r, x, y)) {
                    return new int[] {x, y};
                }
            }
        }
        return null;
    }

    private static boolean fits(long[] occ, int occWords, Raster r, int x, int y) {
        int h = r.height;
        if (rowConflict(occ, occWords, r, x, y, 0) || rowConflict(occ, occWords, r, x, y, h - 1)
                || rowConflict(occ, occWords, r, x, y, h / 2)) {
            return false;
        }
        for (int row = 1; row < h - 1; row++) {
            if (rowConflict(occ, occWords, r, x, y, row)) {
                return false;
            }
        }
        return true;
    }

    private static boolean rowConflict(long[] occ, int occWords, Raster r, int x, int y, int row) {
        int shift = x & 63;
        int base = (y + row) * occWords + (x >> 6);
        int src = row * r.rowWords;
        for (int j = 0; j < r.rowWords; j++) {
            long word = r.bits[src + j];
            if (word == 0L) {
                continue;
            }
            if ((occ[base + j] & (word << shift)) != 0L) {
                return true;
            }
            if (shift != 0 && (occ[base + j + 1] & (word >>> (64 - shift))) != 0L) {
                return true;
            }
        }
        return false;
    }

    private static void stamp(long[] occ, int occWords, Raster r, int x, int y) {
        int shift = x & 63;
        for (int row = 0; row < r.height; row++) {
            int base = (y + row) * occWords + (x >> 6);
            for (int j = 0; j < r.rowWords; j++) {
                long word = r.bits[row * r.rowWords + j];
                occ[base + j] |= word << shift;
                if (shift != 0) {
                    occ[base + j + 1] |= word >>> (64 - shift);
                }
            }
        }
    }

    /** Kleinste Höhe (Vielfaches von 4) für die Breite {@code width} oder {@code -1}. */
    private static int stripHeight(List<Work> charts, double k, int pad, int width, int limit) {
        if (!place(charts, k, pad, width, limit)) {
            return -1;
        }
        int lo = 1;
        int hi = limit / 4;
        while (lo < hi) {
            int mid = (lo + hi) / 2;
            if (place(charts, k, pad, width, mid * 4)) {
                hi = mid;
            } else {
                lo = mid + 1;
            }
        }
        return hi * 4;
    }

    /** Packt die Rechtecke mit zwei Heuristiken; schreibt bei Erfolg die Platzierung in die Charts. */
    private static boolean place(List<Work> charts, double k, int pad, int width, int height) {
        for (Work c : charts) {
            c.cellW = (int) Math.ceil(c.width * k) + pad;
            c.cellH = (int) Math.ceil(c.height * k) + pad;
        }
        List<Work> byArea = new ArrayList<>(charts);
        byArea.sort(Comparator.comparingLong((Work c) -> -(long) c.cellW * c.cellH));
        List<Work> bySide = new ArrayList<>(charts);
        bySide.sort(Comparator.comparingInt((Work c) -> -Math.max(c.cellW, c.cellH)));
        for (int heuristic = 0; heuristic < 4; heuristic++) {
            List<Work> order = heuristic % 2 == 0 ? byArea : bySide;
            if (maxRects(order, width, height, heuristic / 2 == 0)) {
                return true;
            }
        }
        return false;
    }

    /** MaxRects mit 90°-Drehung; {@code shortSide}: Best-Short-Side-Fit, sonst Best-Area-Fit. */
    private static boolean maxRects(List<Work> order, int width, int height, boolean shortSide) {
        List<int[]> free = new ArrayList<>();
        free.add(new int[] {0, 0, width, height});
        for (Work c : order) {
            int bestScore1 = Integer.MAX_VALUE;
            int bestScore2 = Integer.MAX_VALUE;
            int bx = 0;
            int by = 0;
            boolean brot = false;
            boolean found = false;
            for (int[] f : free) {
                for (int rot = 0; rot < 2; rot++) {
                    int w = rot == 0 ? c.cellW : c.cellH;
                    int h = rot == 0 ? c.cellH : c.cellW;
                    if (w <= f[2] && h <= f[3]) {
                        int leftoverW = f[2] - w;
                        int leftoverH = f[3] - h;
                        int s1 = shortSide ? Math.min(leftoverW, leftoverH) : f[2] * f[3] - w * h;
                        int s2 = shortSide ? Math.max(leftoverW, leftoverH) : Math.min(leftoverW, leftoverH);
                        if (s1 < bestScore1 || s1 == bestScore1 && s2 < bestScore2) {
                            bestScore1 = s1;
                            bestScore2 = s2;
                            bx = f[0];
                            by = f[1];
                            brot = rot == 1;
                            found = true;
                        }
                    }
                }
            }
            if (!found) {
                return false;
            }
            c.placedX = bx;
            c.placedY = by;
            c.rotated = brot;
            int pw = brot ? c.cellH : c.cellW;
            int ph = brot ? c.cellW : c.cellH;
            splitFree(free, bx, by, pw, ph);
        }
        return true;
    }

    private static void splitFree(List<int[]> free, int x, int y, int w, int h) {
        List<int[]> added = new ArrayList<>();
        for (int i = free.size() - 1; i >= 0; i--) {
            int[] f = free.get(i);
            if (x >= f[0] + f[2] || x + w <= f[0] || y >= f[1] + f[3] || y + h <= f[1]) {
                continue;
            }
            free.remove(i);
            if (x > f[0]) {
                added.add(new int[] {f[0], f[1], x - f[0], f[3]});
            }
            if (x + w < f[0] + f[2]) {
                added.add(new int[] {x + w, f[1], f[0] + f[2] - x - w, f[3]});
            }
            if (y > f[1]) {
                added.add(new int[] {f[0], f[1], f[2], y - f[1]});
            }
            if (y + h < f[1] + f[3]) {
                added.add(new int[] {f[0], y + h, f[2], f[1] + f[3] - y - h});
            }
        }
        free.addAll(added);
        for (int i = free.size() - 1; i >= 0; i--) {
            int[] a = free.get(i);
            for (int j = 0; j < free.size(); j++) {
                int[] b = free.get(j);
                if (i != j && a[0] >= b[0] && a[1] >= b[1] && a[0] + a[2] <= b[0] + b[2]
                        && a[1] + a[3] <= b[1] + b[3]) {
                    free.remove(i);
                    break;
                }
            }
        }
    }

    private static Result buildResult(Mesh mesh, List<Work> charts, double k, int pad, int atlasW, int atlasH) {
        int total = 0;
        for (Work c : charts) {
            total += c.tris.length * 3;
        }
        float[] positions = new float[total * 3];
        float[] uvOut = new float[total * 2];
        int[] source = new int[total];
        int[] indices = new int[mesh.indices().length];
        List<Chart> chartList = new ArrayList<>();
        int vertex = 0;
        double uvSum = 0;
        double minDensity = Double.POSITIVE_INFINITY;
        double maxDensity = 0;
        int id = 0;
        for (Work c : charts) {
            Map<Integer, Integer> remap = new HashMap<>();
            double originX = c.originX;
            double originY = c.originY;
            for (int i = 0; i < c.tris.length; i++) {
                for (int corner = 0; corner < 3; corner++) {
                    int oldIndex = mesh.indices()[c.tris[i] * 3 + corner];
                    double lx = c.uv[(i * 3 + corner) * 2];
                    double ly = c.uv[(i * 3 + corner) * 2 + 1];
                    double[] rotated = rotate(c, c.rotation, lx, ly);
                    double px = rotated[0] * k;
                    double py = rotated[1] * k;
                    float u = (float) ((originX + px) / atlasW);
                    float v = (float) ((originY + py) / atlasH);
                    Integer existing = remap.get(oldIndex);
                    if (existing != null && uvOut[existing * 2] == u && uvOut[existing * 2 + 1] == v) {
                        indices[c.tris[i] * 3 + corner] = existing;
                        continue;
                    }
                    System.arraycopy(mesh.positions(), oldIndex * 3, positions, vertex * 3, 3);
                    uvOut[vertex * 2] = u;
                    uvOut[vertex * 2 + 1] = v;
                    source[vertex] = oldIndex;
                    remap.put(oldIndex, vertex);
                    indices[c.tris[i] * 3 + corner] = vertex;
                    vertex++;
                }
            }
            double uvArea = c.uvArea * k * k;
            uvSum += uvArea;
            minDensity = Math.min(minDensity, c.minDensity * k);
            maxDensity = Math.max(maxDensity, c.maxDensity * k);
            double[] frame = rotationFrame(c, c.rotation);
            double w = frame[4] * k;
            double h = frame[5] * k;
            chartList.add(new Chart(id++, c.tris.clone(), originX, originY, w, h, c.rotation, c.worldArea,
                    uvArea));
        }
        return new Result(Arrays.copyOf(positions, vertex * 3), indices, Arrays.copyOf(uvOut, vertex * 2),
                Arrays.copyOf(source, vertex), List.copyOf(chartList), atlasW, atlasH, pad,
                uvSum / ((double) atlasW * atlasH), k, minDensity, maxDensity);
    }
}
