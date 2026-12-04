package de.swfdtf.world;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.PriorityQueue;

/**
 * Baked mehrere Gebäude-/Prop-Meshes einer World-Cell zu einem einzigen, vereinfachten Proxy-Mesh mit
 * zusammengeführtem Atlas ({@code #3840}).
 *
 * <p>Ablauf: (1) Texturen aller Instanzen werden per Shelf-Packing in einen Atlas gelegt und die UVs umgerechnet,
 * (2) alle Instanzen werden mit ihrer Welttransformation zu einem Mesh vereinigt (Vertices werden je Instanz über die
 * Position geschweißt), (3) das Mesh wird per Quadric-Error-Metrics (Garland/Heckbert, Kantenkollaps mit
 * Flip-Schutz) bis zur Zieldreieckszahl vereinfacht. Der Kollaps erfolgt nur innerhalb einer Instanz, sodass Gebäude
 * nicht verschmelzen; eine geschlossene Instanz kann nicht unter vier Dreiecke fallen.</p>
 */
public final class HlodProxyBuilder {

    /**
     * Textur einer Instanz.
     *
     * @param width  Breite in Pixeln
     * @param height Höhe in Pixeln
     * @param argb   Pixel ({@code width * height}, zeilenweise)
     */
    public record Texture(int width, int height, int[] argb) {

        /** Prüft die Pixelzahl. */
        public Texture {
            if (width < 1 || height < 1 || argb.length != width * height) {
                throw new IllegalArgumentException("invalid texture");
            }
            argb = argb.clone();
        }
    }

    /**
     * Quell-Mesh einer Instanz in lokalen Koordinaten.
     *
     * @param positions {@code xyz} je Vertex
     * @param uvs       {@code uv} je Vertex (0..1 bezogen auf die Instanztextur)
     * @param indices   Dreiecksindizes
     */
    public record SourceMesh(float[] positions, float[] uvs, int[] indices) {

        /** Prüft Längen und kopiert die Arrays. */
        public SourceMesh {
            if (positions.length % 3 != 0 || uvs.length / 2 != positions.length / 3 || indices.length % 3 != 0) {
                throw new IllegalArgumentException("inconsistent mesh arrays");
            }
            positions = positions.clone();
            uvs = uvs.clone();
            indices = indices.clone();
        }

        /**
         * Dreieckszahl.
         *
         * @return Anzahl Dreiecke
         */
        public int triangleCount() {
            return indices.length / 3;
        }
    }

    /**
     * Platzierte Instanz (ein Drawcall im Original).
     *
     * @param mesh      Quell-Mesh
     * @param transform Welttransformation
     * @param texture   Textur der Instanz
     */
    public record Instance(SourceMesh mesh, Matrix4f transform, Texture texture) {

        /** Kopiert die Matrix. */
        public Instance {
            Objects.requireNonNull(mesh, "mesh");
            Objects.requireNonNull(texture, "texture");
            transform = new Matrix4f(transform);
        }
    }

    /**
     * Ergebnis: ein Proxy-Mesh mit Atlas.
     *
     * @param positions       {@code xyz} je Vertex (Weltkoordinaten)
     * @param uvs             {@code uv} je Vertex (Atlas)
     * @param indices         Dreiecksindizes
     * @param atlas           zusammengeführter Atlas
     * @param sourceDrawCalls Drawcalls der Original-Zelle
     * @param sourceTriangles Dreiecke der Original-Zelle
     */
    public record Proxy(float[] positions, float[] uvs, int[] indices, Texture atlas, int sourceDrawCalls,
                        int sourceTriangles) {

        /**
         * Dreieckszahl des Proxys.
         *
         * @return Anzahl Dreiecke
         */
        public int triangleCount() {
            return indices.length / 3;
        }

        /**
         * Anteil an der ursprünglichen Dreieckszahl.
         *
         * @return Verhältnis {@code 0..1}
         */
        public double triangleRatio() {
            return sourceTriangles == 0 ? 0.0 : (double) triangleCount() / sourceTriangles;
        }

        /**
         * Drawcalls des Proxys.
         *
         * @return immer {@code 1} (ein Mesh, ein Atlas)
         */
        public int drawCalls() {
            return 1;
        }
    }

    /** Standard-Umschaltdistanz zum Proxy in Metern. */
    public static final double DEFAULT_SWITCH_DISTANCE = 300.0;

    private HlodProxyBuilder() {
    }

    /**
     * Drawcalls einer Zelle bei einer Kameradistanz.
     *
     * @param instances      Original-Instanzen (je ein Drawcall)
     * @param distance       Distanz zur Zelle in Metern
     * @param switchDistance ab (exklusive) dieser Distanz wird der Proxy gezeichnet
     * @return {@code 1} beim Proxy, sonst die Instanzzahl
     */
    public static int drawCalls(int instances, double distance, double switchDistance) {
        return distance > switchDistance ? 1 : instances;
    }

    /**
     * Baked den Proxy einer Zelle.
     *
     * @param instances   Instanzen (mindestens eine)
     * @param targetRatio Zielanteil der Dreiecke ({@code 0 < r <= 1})
     * @return Proxy; {@link Proxy#triangleRatio()} kann über dem Ziel liegen, wenn geschlossene Instanzen nicht
     *         weiter vereinfacht werden können
     */
    public static Proxy build(List<Instance> instances, double targetRatio) {
        if (instances.isEmpty()) {
            throw new IllegalArgumentException("no instances");
        }
        if (!(targetRatio > 0.0 && targetRatio <= 1.0)) {
            throw new IllegalArgumentException("targetRatio must be in (0, 1]");
        }
        // 1. Atlas
        int[][] rects = new int[instances.size()][2];
        Texture atlas = packAtlas(instances, rects);
        // 2. Mesh vereinigen
        List<float[]> verts = new ArrayList<>();
        List<float[]> uv = new ArrayList<>();
        List<int[]> tris = new ArrayList<>();
        List<Integer> owner = new ArrayList<>();
        int sourceTris = 0;
        for (int i = 0; i < instances.size(); i++) {
            Instance inst = instances.get(i);
            sourceTris += inst.mesh().triangleCount();
            int[] weld = new int[inst.mesh().positions().length / 3];
            java.util.Map<String, Integer> keyToVertex = new java.util.HashMap<>();
            Vector3f p = new Vector3f();
            for (int v = 0; v < weld.length; v++) {
                p.set(inst.mesh().positions()[v * 3], inst.mesh().positions()[v * 3 + 1],
                        inst.mesh().positions()[v * 3 + 2]);
                inst.transform().transformPosition(p);
                String key = p.x + "|" + p.y + "|" + p.z;
                Integer existing = keyToVertex.get(key);
                if (existing == null) {
                    existing = verts.size();
                    keyToVertex.put(key, existing);
                    verts.add(new float[] {p.x, p.y, p.z});
                    float u = (rects[i][0] + inst.mesh().uvs()[v * 2] * inst.texture().width()) / atlas.width();
                    float w = (rects[i][1] + inst.mesh().uvs()[v * 2 + 1] * inst.texture().height()) / atlas.height();
                    uv.add(new float[] {u, w});
                    owner.add(i);
                }
                weld[v] = existing;
            }
            int[] idx = inst.mesh().indices();
            for (int t = 0; t < idx.length; t += 3) {
                int a = weld[idx[t]];
                int b = weld[idx[t + 1]];
                int c = weld[idx[t + 2]];
                if (a != b && b != c && a != c) {
                    tris.add(new int[] {a, b, c});
                }
            }
        }
        int target = Math.max(1, (int) Math.floor(targetRatio * sourceTris));
        Simplifier s = new Simplifier(verts, uv, tris, owner);
        s.simplify(target);
        return s.result(atlas, instances.size(), sourceTris);
    }

    private static Texture packAtlas(List<Instance> instances, int[][] rects) {
        int totalArea = 0;
        int maxWidth = 1;
        for (Instance i : instances) {
            totalArea += i.texture().width() * i.texture().height();
            maxWidth = Math.max(maxWidth, i.texture().width());
        }
        int side = 1;
        while (side < maxWidth || (long) side * side < (long) (totalArea * 1.3)) {
            side <<= 1;
        }
        while (true) {
            int x = 0;
            int y = 0;
            int shelf = 0;
            boolean fits = true;
            for (int k = 0; k < instances.size() && fits; k++) {
                Texture t = instances.get(k).texture();
                if (x + t.width() > side) {
                    x = 0;
                    y += shelf;
                    shelf = 0;
                }
                if (y + t.height() > side) {
                    fits = false;
                    break;
                }
                rects[k][0] = x;
                rects[k][1] = y;
                x += t.width();
                shelf = Math.max(shelf, t.height());
            }
            if (fits) {
                break;
            }
            side <<= 1;
        }
        int[] pixels = new int[side * side];
        for (int k = 0; k < instances.size(); k++) {
            Texture t = instances.get(k).texture();
            for (int row = 0; row < t.height(); row++) {
                System.arraycopy(t.argb(), row * t.width(), pixels, (rects[k][1] + row) * side + rects[k][0],
                        t.width());
            }
        }
        return new Texture(side, side, pixels);
    }

    /** Quadric-Error-Vereinfachung mit Kantenheap (lazy invalidiert über Versionszähler). */
    private static final class Simplifier {

        private final float[][] pos;
        private final float[][] uv;
        private final int[] owner;
        private final int[][] tri;
        private final boolean[] triAlive;
        private final double[][] quadric;
        private final List<List<Integer>> vertexTris;
        private final int[] version;
        private final boolean[] vertexAlive;
        private int liveTris;
        private final PriorityQueue<Edge> heap = new PriorityQueue<>((a, b) -> Double.compare(a.cost, b.cost));

        private record Edge(int a, int b, int va, int vb, double cost, float[] target) {
        }

        Simplifier(List<float[]> verts, List<float[]> uvs, List<int[]> tris, List<Integer> owners) {
            pos = verts.toArray(new float[0][]);
            uv = uvs.toArray(new float[0][]);
            owner = owners.stream().mapToInt(Integer::intValue).toArray();
            tri = tris.toArray(new int[0][]);
            triAlive = new boolean[tri.length];
            Arrays.fill(triAlive, true);
            liveTris = tri.length;
            quadric = new double[pos.length][10];
            version = new int[pos.length];
            vertexAlive = new boolean[pos.length];
            Arrays.fill(vertexAlive, true);
            vertexTris = new ArrayList<>(pos.length);
            for (int i = 0; i < pos.length; i++) {
                vertexTris.add(new ArrayList<>());
            }
            for (int t = 0; t < tri.length; t++) {
                double[] plane = plane(t);
                for (int c = 0; c < 3; c++) {
                    vertexTris.get(tri[t][c]).add(t);
                    addPlane(quadric[tri[t][c]], plane);
                }
            }
            for (int t = 0; t < tri.length; t++) {
                for (int c = 0; c < 3; c++) {
                    pushEdge(tri[t][c], tri[t][(c + 1) % 3]);
                }
            }
        }

        private double[] plane(int t) {
            float[] a = pos[tri[t][0]];
            float[] b = pos[tri[t][1]];
            float[] c = pos[tri[t][2]];
            double ux = b[0] - a[0];
            double uy = b[1] - a[1];
            double uz = b[2] - a[2];
            double vx = c[0] - a[0];
            double vy = c[1] - a[1];
            double vz = c[2] - a[2];
            double nx = uy * vz - uz * vy;
            double ny = uz * vx - ux * vz;
            double nz = ux * vy - uy * vx;
            double len = Math.sqrt(nx * nx + ny * ny + nz * nz);
            if (len < 1e-20) {
                return new double[] {0, 0, 0, 0};
            }
            nx /= len;
            ny /= len;
            nz /= len;
            return new double[] {nx, ny, nz, -(nx * a[0] + ny * a[1] + nz * a[2])};
        }

        private static void addPlane(double[] q, double[] p) {
            double a = p[0];
            double b = p[1];
            double c = p[2];
            double d = p[3];
            q[0] += a * a;
            q[1] += a * b;
            q[2] += a * c;
            q[3] += a * d;
            q[4] += b * b;
            q[5] += b * c;
            q[6] += b * d;
            q[7] += c * c;
            q[8] += c * d;
            q[9] += d * d;
        }

        private static double error(double[] q, double x, double y, double z) {
            return q[0] * x * x + 2 * q[1] * x * y + 2 * q[2] * x * z + 2 * q[3] * x + q[4] * y * y
                    + 2 * q[5] * y * z + 2 * q[6] * y + q[7] * z * z + 2 * q[8] * z + q[9];
        }

        private void pushEdge(int a, int b) {
            if (owner[a] != owner[b] || a == b) {
                return;
            }
            double[] q = new double[10];
            for (int i = 0; i < 10; i++) {
                q[i] = quadric[a][i] + quadric[b][i];
            }
            float[] pa = pos[a];
            float[] pb = pos[b];
            float[][] candidates = {pa, pb, {(pa[0] + pb[0]) / 2, (pa[1] + pb[1]) / 2, (pa[2] + pb[2]) / 2}};
            double best = Double.MAX_VALUE;
            float[] bestPos = pa;
            for (float[] c : candidates) {
                double e = error(q, c[0], c[1], c[2]);
                if (e < best) {
                    best = e;
                    bestPos = c;
                }
            }
            heap.add(new Edge(a, b, version[a], version[b], Math.max(0.0, best), bestPos));
        }

        void simplify(int targetTriangles) {
            while (liveTris > targetTriangles) {
                Edge e = heap.poll();
                if (e == null) {
                    return;
                }
                if (!vertexAlive[e.a] || !vertexAlive[e.b] || version[e.a] != e.va || version[e.b] != e.vb) {
                    continue;
                }
                collapse(e);
            }
        }

        private boolean flips(int from, int other, float[] target) {
            for (int t : vertexTris.get(from)) {
                if (!triAlive[t] || contains(t, other)) {
                    continue;
                }
                double[] before = plane(t);
                if (before[0] == 0 && before[1] == 0 && before[2] == 0) {
                    continue;
                }
                float[] saved = pos[from];
                pos[from] = target;
                double[] after = plane(t);
                pos[from] = saved;
                if (before[0] * after[0] + before[1] * after[1] + before[2] * after[2] < 0.2) {
                    return true;
                }
            }
            return false;
        }

        private boolean contains(int t, int v) {
            return tri[t][0] == v || tri[t][1] == v || tri[t][2] == v;
        }

        private void collapse(Edge e) {
            if (flips(e.a, e.b, e.target) || flips(e.b, e.a, e.target)) {
                return;
            }
            int keep = e.a;
            int drop = e.b;
            float[] ua = uv[keep];
            float[] ub = uv[drop];
            double da = dist2(pos[keep], e.target);
            double db = dist2(pos[drop], e.target);
            float[] newUv = da <= db ? ua : ub;
            pos[keep] = e.target;
            uv[keep] = newUv;
            for (int i = 0; i < 10; i++) {
                quadric[keep][i] += quadric[drop][i];
            }
            vertexAlive[drop] = false;
            version[keep]++;
            for (int t : vertexTris.get(drop)) {
                if (!triAlive[t]) {
                    continue;
                }
                for (int c = 0; c < 3; c++) {
                    if (tri[t][c] == drop) {
                        tri[t][c] = keep;
                    }
                }
                if (tri[t][0] == tri[t][1] || tri[t][1] == tri[t][2] || tri[t][0] == tri[t][2]) {
                    triAlive[t] = false;
                    liveTris--;
                } else {
                    vertexTris.get(keep).add(t);
                }
            }
            vertexTris.get(drop).clear();
            for (int t : new ArrayList<>(vertexTris.get(keep))) {
                if (!triAlive[t]) {
                    continue;
                }
                for (int c = 0; c < 3; c++) {
                    int x = tri[t][c];
                    int y = tri[t][(c + 1) % 3];
                    if (x == keep || y == keep) {
                        pushEdge(x, y);
                    }
                }
            }
        }

        private static double dist2(float[] a, float[] b) {
            double x = a[0] - b[0];
            double y = a[1] - b[1];
            double z = a[2] - b[2];
            return x * x + y * y + z * z;
        }

        Proxy result(Texture atlas, int drawCalls, int sourceTriangles) {
            int[] remap = new int[pos.length];
            Arrays.fill(remap, -1);
            List<Float> p = new ArrayList<>();
            List<Float> u = new ArrayList<>();
            List<Integer> idx = new ArrayList<>();
            int next = 0;
            for (int t = 0; t < tri.length; t++) {
                if (!triAlive[t]) {
                    continue;
                }
                for (int c = 0; c < 3; c++) {
                    int v = tri[t][c];
                    if (remap[v] < 0) {
                        remap[v] = next++;
                        p.add(pos[v][0]);
                        p.add(pos[v][1]);
                        p.add(pos[v][2]);
                        u.add(uv[v][0]);
                        u.add(uv[v][1]);
                    }
                    idx.add(remap[v]);
                }
            }
            float[] pa = new float[p.size()];
            for (int i = 0; i < pa.length; i++) {
                pa[i] = p.get(i);
            }
            float[] ua = new float[u.size()];
            for (int i = 0; i < ua.length; i++) {
                ua[i] = u.get(i);
            }
            return new Proxy(pa, ua, idx.stream().mapToInt(Integer::intValue).toArray(), atlas, drawCalls,
                    sourceTriangles);
        }
    }
}
