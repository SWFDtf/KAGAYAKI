package de.swfdtf.physics;

import de.swfdtf.math.Vec3;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * Statisches Dreiecksnetz mit Midpoint-Split-BVH und Kanten-Nachbarschaft ({@code #3646}).
 *
 * <p>Der BVH wird einmalig über die Dreiecksschwerpunkte aufgebaut: jeder Knoten teilt die Dreiecke an der Mitte
 * der längsten Schwerpunktachse; Blätter enthalten höchstens {@link #LEAF_SIZE} Dreiecke. Eckpunkte mit identischen
 * Koordinaten werden verschweißt, so dass die Kantenadjazenz auch bei „zerlegten“ Netzen (jedes Dreieck eigene
 * Ecken) stimmt. Die Adjazenz ermöglicht das Internal-Edge-Normal-Welding in {@link TerrainContacts}.</p>
 */
public final class TriangleMeshShape extends TerrainShape {

    /** Maximale Dreieckszahl je BVH-Blatt. */
    public static final int LEAF_SIZE = 4;

    private final double[] xyz;
    private final int[] indices;
    private final int[] neighbors;
    private final double[] triBounds;
    private final Aabb bounds;

    // BVH (Struct-of-Arrays): innere Knoten haben left/right >= 0; Blätter first/count.
    private double[] nodeBounds = new double[0];
    private int[] nodeLeft = new int[0];
    private int[] nodeRight = new int[0];
    private int[] nodeFirst = new int[0];
    private int[] nodeCount = new int[0];
    private int nodes;
    private final int[] order;
    private int depth;

    /**
     * Erzeugt ein Netz.
     *
     * @param vertices Eckpunkte {@code x0, y0, z0, x1, ...}
     * @param indices  Dreiecksindizes (Vielfaches von 3, Umlauf gegen den Uhrzeigersinn von der Vorderseite)
     */
    public TriangleMeshShape(double[] vertices, int[] indices) {
        if (indices.length == 0 || indices.length % 3 != 0) {
            throw new IllegalArgumentException("indices must be a non-empty multiple of 3");
        }
        this.xyz = vertices.clone();
        this.indices = indices.clone();
        for (int i : indices) {
            if (i < 0 || 3 * i + 2 >= xyz.length) {
                throw new IllegalArgumentException("index out of range: " + i);
            }
        }
        int tris = indices.length / 3;
        this.triBounds = new double[tris * 6];
        double minX = Double.MAX_VALUE;
        double minY = Double.MAX_VALUE;
        double minZ = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE;
        double maxY = -Double.MAX_VALUE;
        double maxZ = -Double.MAX_VALUE;
        for (int t = 0; t < tris; t++) {
            double[] b = {Double.MAX_VALUE, Double.MAX_VALUE, Double.MAX_VALUE,
                -Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE};
            for (int c = 0; c < 3; c++) {
                int v = indices[3 * t + c];
                for (int a = 0; a < 3; a++) {
                    double value = xyz[3 * v + a];
                    b[a] = Math.min(b[a], value);
                    b[3 + a] = Math.max(b[3 + a], value);
                }
            }
            System.arraycopy(b, 0, triBounds, 6 * t, 6);
            minX = Math.min(minX, b[0]);
            minY = Math.min(minY, b[1]);
            minZ = Math.min(minZ, b[2]);
            maxX = Math.max(maxX, b[3]);
            maxY = Math.max(maxY, b[4]);
            maxZ = Math.max(maxZ, b[5]);
        }
        this.bounds = new Aabb(minX, minY, minZ, maxX, maxY, maxZ);
        this.neighbors = buildAdjacency(tris);
        this.order = new int[tris];
        for (int i = 0; i < tris; i++) {
            order[i] = i;
        }
        int capacity = Math.max(1, 2 * tris);
        nodeBounds = new double[capacity * 6];
        nodeLeft = new int[capacity];
        nodeRight = new int[capacity];
        nodeFirst = new int[capacity];
        nodeCount = new int[capacity];
        build(0, tris, 1);
    }

    private int[] buildAdjacency(int tris) {
        // Eckpunkte mit identischen Koordinaten verschweißen.
        int vertexCount = xyz.length / 3;
        int[] canonical = new int[vertexCount];
        Map<String, Integer> byPosition = new HashMap<>(vertexCount * 2);
        for (int v = 0; v < vertexCount; v++) {
            String key = Double.doubleToLongBits(xyz[3 * v] + 0.0) + ":" + Double.doubleToLongBits(xyz[3 * v + 1] + 0.0)
                    + ":" + Double.doubleToLongBits(xyz[3 * v + 2] + 0.0);
            Integer prev = byPosition.putIfAbsent(key, v);
            canonical[v] = prev == null ? v : prev;
        }
        int[] result = new int[tris * 3];
        Arrays.fill(result, -1);
        // Je Kante: erste und zweite Half-Edge (3 * Dreieck + Kante); eine dritte macht sie nicht-mannigfaltig.
        Map<Long, int[]> edges = new HashMap<>(tris * 6);
        for (int t = 0; t < tris; t++) {
            for (int e = 0; e < 3; e++) {
                int a = canonical[indices[3 * t + e]];
                int b = canonical[indices[3 * t + (e + 1) % 3]];
                long key = ((long) Math.min(a, b) << 32) | Math.max(a, b);
                int[] slot = edges.computeIfAbsent(key, k -> new int[] {-1, -1, 0});
                if (slot[0] < 0) {
                    slot[0] = 3 * t + e;
                } else if (slot[1] < 0) {
                    slot[1] = 3 * t + e;
                }
                slot[2]++;
            }
        }
        for (int[] slot : edges.values()) {
            if (slot[2] == 2) {
                result[slot[0]] = slot[1] / 3;
                result[slot[1]] = slot[0] / 3;
            }
        }
        return result;
    }

    private int build(int first, int count, int level) {
        int node = nodes++;
        depth = Math.max(depth, level);
        double minX = Double.MAX_VALUE;
        double minY = Double.MAX_VALUE;
        double minZ = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE;
        double maxY = -Double.MAX_VALUE;
        double maxZ = -Double.MAX_VALUE;
        double cMin0 = Double.MAX_VALUE;
        double cMin1 = Double.MAX_VALUE;
        double cMin2 = Double.MAX_VALUE;
        double cMax0 = -Double.MAX_VALUE;
        double cMax1 = -Double.MAX_VALUE;
        double cMax2 = -Double.MAX_VALUE;
        for (int i = first; i < first + count; i++) {
            int o = 6 * order[i];
            minX = Math.min(minX, triBounds[o]);
            minY = Math.min(minY, triBounds[o + 1]);
            minZ = Math.min(minZ, triBounds[o + 2]);
            maxX = Math.max(maxX, triBounds[o + 3]);
            maxY = Math.max(maxY, triBounds[o + 4]);
            maxZ = Math.max(maxZ, triBounds[o + 5]);
            double c0 = triBounds[o] + triBounds[o + 3];
            double c1 = triBounds[o + 1] + triBounds[o + 4];
            double c2 = triBounds[o + 2] + triBounds[o + 5];
            cMin0 = Math.min(cMin0, c0);
            cMin1 = Math.min(cMin1, c1);
            cMin2 = Math.min(cMin2, c2);
            cMax0 = Math.max(cMax0, c0);
            cMax1 = Math.max(cMax1, c1);
            cMax2 = Math.max(cMax2, c2);
        }
        nodeBounds[6 * node] = minX;
        nodeBounds[6 * node + 1] = minY;
        nodeBounds[6 * node + 2] = minZ;
        nodeBounds[6 * node + 3] = maxX;
        nodeBounds[6 * node + 4] = maxY;
        nodeBounds[6 * node + 5] = maxZ;
        nodeLeft[node] = -1;
        nodeRight[node] = -1;
        if (count <= LEAF_SIZE) {
            nodeFirst[node] = first;
            nodeCount[node] = count;
            return node;
        }
        double e0 = cMax0 - cMin0;
        double e1 = cMax1 - cMin1;
        double e2 = cMax2 - cMin2;
        int axis = e0 >= e1 && e0 >= e2 ? 0 : e1 >= e2 ? 1 : 2;
        double mid = 0.5 * (axis == 0 ? cMin0 + cMax0 : axis == 1 ? cMin1 + cMax1 : cMin2 + cMax2);
        int i = first;
        int j = first + count - 1;
        while (i <= j) {
            int o = 6 * order[i];
            double c = triBounds[o + axis] + triBounds[o + 3 + axis];
            if (c < mid) {
                i++;
            } else {
                int tmp = order[i];
                order[i] = order[j];
                order[j] = tmp;
                j--;
            }
        }
        int leftCount = i - first;
        if (leftCount == 0 || leftCount == count) {
            leftCount = count / 2; // Mitte trennt nicht: nach Anzahl teilen
        }
        nodeCount[node] = 0;
        int left = build(first, leftCount, level + 1);
        int right = build(first + leftCount, count - leftCount, level + 1);
        nodeLeft[node] = left;
        nodeRight[node] = right;
        return node;
    }

    /**
     * Tiefe des BVH.
     *
     * @return Zahl der Ebenen
     */
    public int bvhDepth() {
        return depth;
    }

    /**
     * Anzahl der BVH-Knoten.
     *
     * @return Knotenzahl
     */
    public int bvhNodeCount() {
        return nodes;
    }

    @Override
    public Aabb localBounds() {
        return bounds;
    }

    @Override
    public int triangleCount() {
        return indices.length / 3;
    }

    @Override
    public Vec3 vertex(int triangle, int corner) {
        int v = indices[3 * triangle + corner];
        return new Vec3(xyz[3 * v], xyz[3 * v + 1], xyz[3 * v + 2]);
    }

    @Override
    public int neighbor(int triangle, int edge) {
        return neighbors[3 * triangle + edge];
    }

    @Override
    public void query(Aabb box, TriangleVisitor visitor) {
        int[] stack = new int[Math.max(64, depth * 2 + 2)];
        int sp = 0;
        stack[sp++] = 0;
        while (sp > 0) {
            int node = stack[--sp];
            int o = 6 * node;
            if (box.maxX() < nodeBounds[o] || box.minX() > nodeBounds[o + 3]
                    || box.maxY() < nodeBounds[o + 1] || box.minY() > nodeBounds[o + 4]
                    || box.maxZ() < nodeBounds[o + 2] || box.minZ() > nodeBounds[o + 5]) {
                continue;
            }
            if (nodeLeft[node] < 0) {
                for (int i = nodeFirst[node]; i < nodeFirst[node] + nodeCount[node]; i++) {
                    int t = order[i];
                    int b = 6 * t;
                    if (box.maxX() >= triBounds[b] && box.minX() <= triBounds[b + 3]
                            && box.maxY() >= triBounds[b + 1] && box.minY() <= triBounds[b + 4]
                            && box.maxZ() >= triBounds[b + 2] && box.minZ() <= triBounds[b + 5]) {
                        visitor.accept(t);
                    }
                }
            } else {
                stack[sp++] = nodeRight[node];
                stack[sp++] = nodeLeft[node];
            }
        }
    }
}
