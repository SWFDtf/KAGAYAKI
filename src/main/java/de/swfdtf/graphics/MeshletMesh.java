package de.swfdtf.graphics;

import de.swfdtf.math.Vec3;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Zerlegt ein Mesh beim Import in Meshlets mit höchstens 64 Vertices samt Bounding-Sphere und Normalenkegel,
 * damit abgewandte Gruppen vor dem Draw-Call entfallen ({@code #1734}).
 */
public final class MeshletMesh {

    /** Höchstzahl verschiedener Vertices je Meshlet. */
    public static final int MAX_VERTICES = 64;

    /**
     * Ein Meshlet.
     *
     * @param firstIndex erster Index in {@link #indices()}
     * @param indexCount Zahl der Indizes
     * @param vertexCount verschiedene Vertices
     * @param center Mittelpunkt der Kugel
     * @param radius Radius der Kugel
     * @param axis Kegelachse
     * @param halfAngle halber Öffnungswinkel der Normalen
     */
    public record Meshlet(int firstIndex, int indexCount, int vertexCount, Vec3 center, double radius, Vec3 axis,
                          double halfAngle) {

        /**
         * Konservativer Test: true nur, wenn alle Dreiecke vom Augpunkt abgewandt sind.
         *
         * @param eye Kameraposition
         * @return ob das Meshlet entfallen darf
         */
        public boolean isBackfacing(Vec3 eye) {
            Vec3 v = center.sub(eye);
            double d = v.length();
            if (d <= radius) {
                return false;
            }
            double theta = Math.acos(Math.max(-1, Math.min(1, v.dot(axis) / d)));
            return theta + halfAngle <= Math.acos(radius / d);
        }
    }

    private final int[] indices;
    private final List<Meshlet> meshlets;

    private MeshletMesh(int[] indices, List<Meshlet> meshlets) {
        this.indices = indices;
        this.meshlets = meshlets;
    }

    /**
     * Zerlegt ein Mesh (Dreiecke gegen den Uhrzeigersinn = Vorderseite).
     *
     * @param mesh Quelle
     * @return Meshlets
     */
    public static MeshletMesh build(Mesh3D mesh) {
        float[] p = mesh.getPositions();
        int[] idx = mesh.getIndices();
        int triangles = idx.length / 3;
        Vec3[] normals = new Vec3[triangles];
        List<List<Integer>> byVertex = new ArrayList<>();
        for (int v = 0; v < p.length / 3; v++) {
            byVertex.add(new ArrayList<>());
        }
        for (int t = 0; t < triangles; t++) {
            Vec3 a = vertex(p, idx[t * 3]);
            normals[t] = vertex(p, idx[t * 3 + 1]).sub(a).cross(vertex(p, idx[t * 3 + 2]).sub(a)).normalize();
            for (int k = 0; k < 3; k++) {
                byVertex.get(idx[t * 3 + k]).add(t);
            }
        }
        boolean[] used = new boolean[triangles];
        int[] out = new int[idx.length];
        int written = 0;
        List<Meshlet> result = new ArrayList<>();
        for (int seed = 0; seed < triangles; seed++) {
            if (used[seed]) {
                continue;
            }
            Set<Integer> verts = new LinkedHashSet<>();
            Set<Integer> frontier = new LinkedHashSet<>();
            List<Integer> members = new ArrayList<>();
            Vec3 sum = Vec3.ZERO;
            int current = seed;
            while (current >= 0) {
                used[current] = true;
                members.add(current);
                sum = sum.add(normals[current]);
                for (int k = 0; k < 3; k++) {
                    int v = idx[current * 3 + k];
                    verts.add(v);
                    for (int n : byVertex.get(v)) {
                        if (!used[n]) {
                            frontier.add(n);
                        }
                    }
                }
                frontier.remove(current);
                current = best(frontier, idx, verts, normals, sum.normalize(), used);
            }
            int first = written;
            for (int t : members) {
                System.arraycopy(idx, t * 3, out, written, 3);
                written += 3;
            }
            result.add(bounds(p, members, verts, normals, sum.normalize(), first, written - first));
        }
        return new MeshletMesh(out, List.copyOf(result));
    }

    private static int best(Set<Integer> frontier, int[] idx, Set<Integer> verts, Vec3[] normals, Vec3 axis,
                            boolean[] used) {
        int best = -1;
        double bestScore = Double.MAX_VALUE;
        for (int t : frontier) {
            if (used[t]) {
                continue;
            }
            int added = 0;
            for (int k = 0; k < 3; k++) {
                added += verts.contains(idx[t * 3 + k]) ? 0 : 1;
            }
            double bend = 1 - normals[t].dot(axis);
            double score = added + 4 * bend;
            // Starke Knicke beginnen ein neues Meshlet, sonst wird der Kegel unbrauchbar weit.
            if (verts.size() + added <= MAX_VERTICES && bend < 0.5 && score < bestScore) {
                best = t;
                bestScore = score;
            }
        }
        return best;
    }

    private static Meshlet bounds(float[] p, List<Integer> members, Set<Integer> verts, Vec3[] normals, Vec3 axis,
                                  int first, int count) {
        Vec3 min = vertex(p, verts.iterator().next());
        Vec3 max = min;
        for (int v : verts) {
            Vec3 q = vertex(p, v);
            min = new Vec3(Math.min(min.x(), q.x()), Math.min(min.y(), q.y()), Math.min(min.z(), q.z()));
            max = new Vec3(Math.max(max.x(), q.x()), Math.max(max.y(), q.y()), Math.max(max.z(), q.z()));
        }
        Vec3 center = min.add(max).scale(0.5);
        double radius = 0;
        for (int v : verts) {
            radius = Math.max(radius, vertex(p, v).sub(center).length());
        }
        double half = 0;
        for (int t : members) {
            half = Math.max(half, Math.acos(Math.max(-1, Math.min(1, normals[t].dot(axis)))));
        }
        return new Meshlet(first, count, verts.size(), center, radius, axis, half);
    }

    private static Vec3 vertex(float[] p, int i) {
        return new Vec3(p[i * 3], p[i * 3 + 1], p[i * 3 + 2]);
    }

    /** {@return Dreiecksindizes, nach Meshlets gruppiert} */
    public int[] indices() {
        return indices.clone();
    }

    /** {@return Meshlets} */
    public List<Meshlet> meshlets() {
        return meshlets;
    }

    /**
     * Wählt die sichtbaren Meshlets für einen Augpunkt im Objektraum.
     *
     * @param eye Kameraposition
     * @return nicht abgewandte Meshlets (Bereiche für {@code glMultiDrawElements})
     */
    public List<Meshlet> visible(Vec3 eye) {
        return meshlets.stream().filter(m -> !m.isBackfacing(eye)).toList();
    }
}
