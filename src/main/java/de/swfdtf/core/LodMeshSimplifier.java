package de.swfdtf.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.PriorityQueue;
import java.util.Set;

/**
 * Automatische LOD-Stufen per Quadric-Error-Metrics und Kantenkollaps ({@code #1709}).
 *
 * <p>Die Topologie ist der Index-Mesh: UV-Nähte und Materialgrenzen liegen als getrennte Vertices vor (wie in
 * glTF/OBJ). Randkanten (genau ein Dreieck), Kanten zwischen Materialien und nicht-mannigfaltige Kanten sperren
 * ihre Endpunkte. Gesperrte Vertices werden nie entfernt oder bewegt, daher bleibt die Menge der Randkanten
 * unverändert und das Ergebnis ist rissfrei.</p>
 *
 * <p>Ein Kollaps zieht eine Kante auf einen der beiden <em>vorhandenen</em> Endpunkte zusammen (keine Interpolation).
 * Er wird verworfen, wenn die Verbindungsbedingung verletzt ist, wenn ein Dreieck umklappt (Normale oder UV-Fläche)
 * oder wenn sich die UV des entfernten Vertex um mehr als {@code maxUvStep} ändern würde. Auswahl und Reihenfolge
 * sind deterministisch (Kosten, dann Vertex-Indizes).</p>
 *
 * <p>Die Klasse ist unabhängig von {@code world.HlodProxyBuilder} (dort ist der Simplifier privat). Nicht
 * thread-sicher.</p>
 */
public final class LodMeshSimplifier {

    /**
     * Ergebnis: Vertexdaten (kompaktiert) und Dreiecke.
     *
     * @param positions Positionen (3 Floats je Vertex)
     * @param uvs       UV-Koordinaten (2 Floats je Vertex)
     * @param indices   Dreiecksindizes (3 je Dreieck)
     * @param materials Material je Dreieck
     */
    public record Result(float[] positions, float[] uvs, int[] indices, int[] materials) {

        /**
         * Kopiert alle Arrays.
         *
         * @param positions Positionen (3 Floats je Vertex)
         * @param uvs       UV-Koordinaten (2 Floats je Vertex)
         * @param indices   Dreiecksindizes (3 je Dreieck)
         * @param materials Material je Dreieck
         */
        public Result {
            positions = positions.clone();
            uvs = uvs.clone();
            indices = indices.clone();
            materials = materials.clone();
        }
    }

    private static final int QUADRIC_LENGTH = 10;

    private final int vertexCount;
    private final double[] px;
    private final double[] py;
    private final double[] pz;
    private final double[] u;
    private final double[] v;
    private final int[] tri;
    private final int[] material;
    private final boolean[] alive;
    private final boolean[] locked;
    private final double[][] quadric;
    private final List<Set<Integer>> incident = new ArrayList<>();
    private final double maxUvStep;
    private int aliveCount;

    private LodMeshSimplifier(float[] positions, float[] uvs, int[] indices, int[] materials, double maxUvStep) {
        this.vertexCount = positions.length / 3;
        this.px = new double[vertexCount];
        this.py = new double[vertexCount];
        this.pz = new double[vertexCount];
        this.u = new double[vertexCount];
        this.v = new double[vertexCount];
        for (int i = 0; i < vertexCount; i++) {
            px[i] = positions[i * 3];
            py[i] = positions[i * 3 + 1];
            pz[i] = positions[i * 3 + 2];
            u[i] = uvs[i * 2];
            v[i] = uvs[i * 2 + 1];
        }
        this.tri = indices.clone();
        this.material = materials.clone();
        this.alive = new boolean[materials.length];
        Arrays.fill(alive, true);
        this.aliveCount = materials.length;
        this.locked = new boolean[vertexCount];
        this.quadric = new double[vertexCount][QUADRIC_LENGTH];
        this.maxUvStep = maxUvStep;
        for (int i = 0; i < vertexCount; i++) {
            incident.add(new HashSet<>());
        }
        for (int t = 0; t < materials.length; t++) {
            for (int c = 0; c < 3; c++) {
                incident.get(tri[t * 3 + c]).add(t);
            }
        }
    }

    /**
     * Vereinfacht einen Mesh auf einen Anteil seiner Dreiecke.
     *
     * @param positions Positionen (3 Floats je Vertex)
     * @param uvs       UV-Koordinaten (2 Floats je Vertex)
     * @param indices   Dreiecksindizes (3 je Dreieck)
     * @param materials Material je Dreieck
     * @param ratio     Zielanteil der Dreiecke in {@code (0, 1]}
     * @param maxUvStep größte erlaubte UV-Verschiebung eines entfernten Vertex (Abstand im UV-Raum)
     * @return vereinfachtes Netz
     * @throws NullPointerException     wenn ein Array {@code null} ist
     * @throws IllegalArgumentException bei ungültigen Längen, Indizes, Anteil oder Schwelle
     */
    public static Result simplify(float[] positions, float[] uvs, int[] indices, int[] materials, double ratio,
                                  double maxUvStep) {
        Objects.requireNonNull(positions, "positions");
        Objects.requireNonNull(uvs, "uvs");
        Objects.requireNonNull(indices, "indices");
        Objects.requireNonNull(materials, "materials");
        validate(positions, uvs, indices, materials, ratio, maxUvStep);
        LodMeshSimplifier mesh = new LodMeshSimplifier(positions, uvs, indices, materials, maxUvStep);
        mesh.lockBoundaries();
        mesh.buildQuadrics();
        mesh.collapseTo(Math.max(1, (int) Math.round(ratio * materials.length)));
        return mesh.compact();
    }

    private static void validate(float[] positions, float[] uvs, int[] indices, int[] materials, double ratio,
                                 double maxUvStep) {
        if (positions.length % 3 != 0 || uvs.length != positions.length / 3 * 2) {
            throw new IllegalArgumentException("positions need 3 floats, uvs 2 floats per vertex");
        }
        if (indices.length != materials.length * 3) {
            throw new IllegalArgumentException("indices need 3 entries per material entry");
        }
        int vertices = positions.length / 3;
        for (int index : indices) {
            if (index < 0 || index >= vertices) {
                throw new IllegalArgumentException("index " + index + " outside [0, " + vertices + ")");
            }
        }
        if (!(ratio > 0.0 && ratio <= 1.0)) {
            throw new IllegalArgumentException("ratio must be in (0, 1]");
        }
        if (!(maxUvStep >= 0.0)) {
            throw new IllegalArgumentException("maxUvStep must be >= 0");
        }
    }

    /** Sperrt Endpunkte von Randkanten, Materialgrenzen und nicht-mannigfaltigen Kanten. */
    private void lockBoundaries() {
        Map<Long, int[]> edges = new HashMap<>();
        for (int t = 0; t < aliveCount; t++) {
            for (int c = 0; c < 3; c++) {
                int a = tri[t * 3 + c];
                int b = tri[t * 3 + (c + 1) % 3];
                int faceMaterial = material[t];
                int[] info = edges.computeIfAbsent(edgeKey(a, b), k -> new int[] {0, faceMaterial, a, b});
                info[0]++;
                if (info[1] != material[t]) {
                    locked[a] = true;
                    locked[b] = true;
                }
            }
        }
        for (int[] info : edges.values()) {
            if (info[0] != 2) {
                locked[info[2]] = true;
                locked[info[3]] = true;
            }
        }
    }

    /** Fehlerquadriken: Ebenen aller Dreiecke, gewichtet mit der Fläche, je Vertex aufsummiert. */
    private void buildQuadrics() {
        for (int t = 0; t < aliveCount; t++) {
            int a = tri[t * 3];
            int b = tri[t * 3 + 1];
            int c = tri[t * 3 + 2];
            double[] n = normal(a, b, c);
            double length = Math.sqrt(n[0] * n[0] + n[1] * n[1] + n[2] * n[2]);
            if (length == 0.0) {
                continue;
            }
            double area = length / 2.0;
            double nx = n[0] / length;
            double ny = n[1] / length;
            double nz = n[2] / length;
            double d = -(nx * px[a] + ny * py[a] + nz * pz[a]);
            double[] plane = {nx, ny, nz, d};
            for (int vertex : new int[] {a, b, c}) {
                addPlaneQuadric(quadric[vertex], plane, area);
            }
        }
    }

    private static void addPlaneQuadric(double[] q, double[] p, double weight) {
        q[0] += weight * p[0] * p[0];
        q[1] += weight * p[0] * p[1];
        q[2] += weight * p[0] * p[2];
        q[3] += weight * p[0] * p[3];
        q[4] += weight * p[1] * p[1];
        q[5] += weight * p[1] * p[2];
        q[6] += weight * p[1] * p[3];
        q[7] += weight * p[2] * p[2];
        q[8] += weight * p[2] * p[3];
        q[9] += weight * p[3] * p[3];
    }

    private void collapseTo(int targetTriangles) {
        PriorityQueue<Candidate> queue = new PriorityQueue<>();
        for (int t = 0; t < tri.length / 3; t++) {
            if (!alive[t]) {
                continue;
            }
            for (int c = 0; c < 3; c++) {
                int a = tri[t * 3 + c];
                int b = tri[t * 3 + (c + 1) % 3];
                pushCandidate(queue, a, b);
            }
        }
        while (aliveCount > targetTriangles && !queue.isEmpty()) {
            Candidate candidate = queue.poll();
            if (!edgeExists(candidate.a, candidate.b)) {
                continue;
            }
            double current = bestCost(candidate.a, candidate.b);
            if (current != candidate.cost) {
                candidate.cost = current;
                queue.add(candidate);
                continue;
            }
            int keep = keepEndpoint(candidate.a, candidate.b);
            int remove = keep == candidate.a ? candidate.b : candidate.a;
            if (!canCollapse(remove, keep)) {
                int other = remove;
                remove = keep;
                keep = other;
                if (!canCollapse(remove, keep)) {
                    continue;
                }
            }
            collapse(remove, keep);
            for (int t : incident.get(keep)) {
                if (!alive[t]) {
                    continue;
                }
                for (int c = 0; c < 3; c++) {
                    int x = tri[t * 3 + c];
                    if (x != keep && !locked[x]) {
                        pushCandidate(queue, keep, x);
                    }
                }
            }
        }
    }

    private void pushCandidate(PriorityQueue<Candidate> queue, int a, int b) {
        if (a == b || locked[a] || locked[b]) {
            return;
        }
        queue.add(new Candidate(Math.min(a, b), Math.max(a, b), bestCost(a, b)));
    }

    /** Kosten des besten Endpunkts: Fehler der summierten Quadrik an der Position des behaltenen Vertex. */
    private double bestCost(int a, int b) {
        return Math.min(error(a, b, a), error(a, b, b));
    }

    private int keepEndpoint(int a, int b) {
        return error(a, b, a) <= error(a, b, b) ? a : b;
    }

    private double error(int a, int b, int at) {
        double[] q = new double[QUADRIC_LENGTH];
        for (int i = 0; i < QUADRIC_LENGTH; i++) {
            q[i] = quadric[a][i] + quadric[b][i];
        }
        double x = px[at];
        double y = py[at];
        double z = pz[at];
        return q[0] * x * x + 2 * q[1] * x * y + 2 * q[2] * x * z + 2 * q[3] * x
                + q[4] * y * y + 2 * q[5] * y * z + 2 * q[6] * y
                + q[7] * z * z + 2 * q[8] * z + q[9];
    }

    private boolean edgeExists(int a, int b) {
        for (int t : incident.get(a)) {
            if (alive[t] && contains(t, b)) {
                return true;
            }
        }
        return false;
    }

    private boolean contains(int t, int vertex) {
        return tri[t * 3] == vertex || tri[t * 3 + 1] == vertex || tri[t * 3 + 2] == vertex;
    }

    private boolean canCollapse(int remove, int keep) {
        if (locked[remove] || locked[keep]) {
            return false;
        }
        List<Integer> shared = new ArrayList<>();
        for (int t : incident.get(remove)) {
            if (alive[t] && contains(t, keep)) {
                shared.add(t);
            }
        }
        if (shared.size() != 2) {
            return false;
        }
        Set<Integer> apexes = new HashSet<>();
        for (int t : shared) {
            apexes.add(apexOf(t, remove, keep));
        }
        Set<Integer> neighborsRemove = neighbors(remove);
        Set<Integer> neighborsKeep = neighbors(keep);
        Set<Integer> common = new HashSet<>(neighborsRemove);
        common.retainAll(neighborsKeep);
        if (!common.equals(apexes)) {
            return false;
        }
        if (Math.hypot(u[remove] - u[keep], v[remove] - v[keep]) > maxUvStep) {
            return false;
        }
        for (int t : incident.get(remove)) {
            if (!alive[t] || contains(t, keep)) {
                continue;
            }
            if (!stableAfterMove(t, remove, keep)) {
                return false;
            }
        }
        return true;
    }

    private int apexOf(int t, int remove, int keep) {
        for (int c = 0; c < 3; c++) {
            int x = tri[t * 3 + c];
            if (x != remove && x != keep) {
                return x;
            }
        }
        throw new IllegalStateException("triangle without apex");
    }

    private Set<Integer> neighbors(int vertex) {
        Set<Integer> out = new HashSet<>();
        for (int t : incident.get(vertex)) {
            if (!alive[t]) {
                continue;
            }
            for (int c = 0; c < 3; c++) {
                int x = tri[t * 3 + c];
                if (x != vertex) {
                    out.add(x);
                }
            }
        }
        return out;
    }

    /** Prüft, ob das Dreieck nach dem Ersetzen von {@code remove} durch {@code keep} nicht umklappt. */
    private boolean stableAfterMove(int t, int remove, int keep) {
        int a = tri[t * 3];
        int b = tri[t * 3 + 1];
        int c = tri[t * 3 + 2];
        double[] before = normal(a, b, c);
        double[] after = normal(replace(a, remove, keep), replace(b, remove, keep), replace(c, remove, keep));
        if (dot(before, after) <= 0.0 || length(after) == 0.0) {
            return false;
        }
        double uvBefore = uvArea(a, b, c);
        double uvAfter = uvArea(replace(a, remove, keep), replace(b, remove, keep), replace(c, remove, keep));
        return uvBefore == 0.0 ? uvAfter == 0.0 : uvBefore * uvAfter > 0.0;
    }

    private int replace(int vertex, int remove, int keep) {
        return vertex == remove ? keep : vertex;
    }

    private void collapse(int remove, int keep) {
        List<Integer> faces = new ArrayList<>(incident.get(remove));
        for (int t : faces) {
            if (!alive[t]) {
                continue;
            }
            if (contains(t, keep)) {
                alive[t] = false;
                aliveCount--;
                for (int c = 0; c < 3; c++) {
                    incident.get(tri[t * 3 + c]).remove(t);
                }
            } else {
                for (int c = 0; c < 3; c++) {
                    if (tri[t * 3 + c] == remove) {
                        tri[t * 3 + c] = keep;
                    }
                }
                incident.get(keep).add(t);
            }
        }
        incident.get(remove).clear();
        for (int i = 0; i < QUADRIC_LENGTH; i++) {
            quadric[keep][i] += quadric[remove][i];
        }
    }

    private Result compact() {
        int[] newIndex = new int[vertexCount];
        Arrays.fill(newIndex, -1);
        List<Integer> used = new ArrayList<>();
        int triangles = tri.length / 3;
        List<Integer> kept = new ArrayList<>();
        for (int t = 0; t < triangles; t++) {
            if (!alive[t]) {
                continue;
            }
            kept.add(t);
            for (int c = 0; c < 3; c++) {
                int vertex = tri[t * 3 + c];
                if (newIndex[vertex] < 0) {
                    newIndex[vertex] = used.size();
                    used.add(vertex);
                }
            }
        }
        float[] positions = new float[used.size() * 3];
        float[] uvs = new float[used.size() * 2];
        for (int i = 0; i < used.size(); i++) {
            int vertex = used.get(i);
            positions[i * 3] = (float) px[vertex];
            positions[i * 3 + 1] = (float) py[vertex];
            positions[i * 3 + 2] = (float) pz[vertex];
            uvs[i * 2] = (float) u[vertex];
            uvs[i * 2 + 1] = (float) v[vertex];
        }
        int[] indices = new int[kept.size() * 3];
        int[] materials = new int[kept.size()];
        for (int i = 0; i < kept.size(); i++) {
            int t = kept.get(i);
            for (int c = 0; c < 3; c++) {
                indices[i * 3 + c] = newIndex[tri[t * 3 + c]];
            }
            materials[i] = material[t];
        }
        return new Result(positions, uvs, indices, materials);
    }

    private double[] normal(int a, int b, int c) {
        double ex = px[b] - px[a];
        double ey = py[b] - py[a];
        double ez = pz[b] - pz[a];
        double fx = px[c] - px[a];
        double fy = py[c] - py[a];
        double fz = pz[c] - pz[a];
        return new double[] {ey * fz - ez * fy, ez * fx - ex * fz, ex * fy - ey * fx};
    }

    private double uvArea(int a, int b, int c) {
        return (u[b] - u[a]) * (v[c] - v[a]) - (u[c] - u[a]) * (v[b] - v[a]);
    }

    private static double dot(double[] a, double[] b) {
        return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    }

    private static double length(double[] a) {
        return Math.sqrt(dot(a, a));
    }

    private static long edgeKey(int a, int b) {
        return ((long) Math.min(a, b) << 32) | (Math.max(a, b) & 0xFFFFFFFFL);
    }

    /** Kollaps-Kandidat; wird über Kosten, dann Vertex-Indizes geordnet. */
    private static final class Candidate implements Comparable<Candidate> {
        final int a;
        final int b;
        double cost;

        Candidate(int a, int b, double cost) {
            this.a = a;
            this.b = b;
            this.cost = cost;
        }

        @Override
        public int compareTo(Candidate other) {
            int byCost = Double.compare(cost, other.cost);
            if (byCost != 0) {
                return byCost;
            }
            int byA = Integer.compare(a, other.a);
            return byA != 0 ? byA : Integer.compare(b, other.b);
        }
    }
}
