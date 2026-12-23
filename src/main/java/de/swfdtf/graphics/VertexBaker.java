package de.swfdtf.graphics;

import de.swfdtf.math.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.stream.IntStream;

/**
 * Backt beim Mesh-Import je Vertex Ambient Occlusion (Monte-Carlo-Strahlen) und Kantenkrümmung
 * ({@code #1735}). Die Strahlen werden je Vertex geseedet, das Ergebnis hängt also nicht von der
 * Thread-Verteilung ab. Der Strahltest ist linear über alle Dreiecke und für Import-Zeit gedacht.
 */
public final class VertexBaker {

    /**
     * Ergebnis.
     *
     * @param ao 0 = vollständig verdeckt, 1 = frei
     * @param curvature -1 = scharfe Fuge, 0 = eben, 1 = konvexe Kante ab 90 Grad
     */
    public record Baked(float[] ao, float[] curvature) {
    }

    private VertexBaker() {
    }

    /**
     * Backt beide Attribute.
     *
     * @param mesh Mesh mit Vertex-Normalen
     * @param rays Strahlen je Vertex
     * @param maxDistance Reichweite der Verdeckung
     * @param seed Zufallsstartwert
     * @return Werte je Vertex
     */
    public static Baked bake(Mesh3D mesh, int rays, double maxDistance, long seed) {
        if (rays < 1 || !(maxDistance > 0)) {
            throw new IllegalArgumentException("rays >= 1 und maxDistance > 0 nötig");
        }
        float[] p = mesh.getPositions();
        float[] normals = mesh.getNormals();
        int[] idx = mesh.getIndices();
        int n = p.length / 3;
        Vec3[] pos = new Vec3[n];
        Vec3[] inward = new Vec3[n];
        for (int i = 0; i < n; i++) {
            pos[i] = new Vec3(p[i * 3], p[i * 3 + 1], p[i * 3 + 2]);
            inward[i] = Vec3.ZERO;
        }
        for (int t = 0; t < idx.length; t += 3) {
            Vec3 centroid = pos[idx[t]].add(pos[idx[t + 1]]).add(pos[idx[t + 2]]).scale(1.0 / 3);
            for (int k = 0; k < 3; k++) {
                int v = idx[t + k];
                inward[v] = inward[v].add(centroid.sub(pos[v]).normalize());
            }
        }
        float[] ao = new float[n];
        IntStream.range(0, n).parallel().forEach(i -> {
            Vec3 normal = new Vec3(normals[i * 3], normals[i * 3 + 1], normals[i * 3 + 2]).normalize();
            Vec3 tangent = normal.anyPerpendicular().normalize();
            Vec3 bitangent = normal.cross(tangent);
            // Leicht in die angrenzenden Flächen rücken, damit Eckvertices nicht auf einer Nachbarwand starten.
            Vec3 origin = pos[i].add(normal.scale(1e-4)).add(inward[i].normalize().scale(1e-4));
            SplittableRandom random = new SplittableRandom(seed * 31 + i);
            int open = 0;
            for (int r = 0; r < rays; r++) {
                double u = random.nextDouble();
                double phi = 2 * Math.PI * random.nextDouble();
                double s = Math.sqrt(u);
                Vec3 dir = tangent.scale(s * Math.cos(phi)).add(bitangent.scale(s * Math.sin(phi)))
                        .add(normal.scale(Math.sqrt(1 - u)));
                if (!occluded(origin, dir, pos, idx, maxDistance)) {
                    open++;
                }
            }
            ao[i] = (float) open / rays;
        });
        return new Baked(ao, curvature(pos, idx));
    }

    private static boolean occluded(Vec3 o, Vec3 d, Vec3[] pos, int[] idx, double max) {
        for (int t = 0; t < idx.length; t += 3) {
            Vec3 a = pos[idx[t]];
            Vec3 e1 = pos[idx[t + 1]].sub(a);
            Vec3 e2 = pos[idx[t + 2]].sub(a);
            Vec3 h = d.cross(e2);
            double det = e1.dot(h);
            if (Math.abs(det) < 1e-12) {
                continue;
            }
            Vec3 s = o.sub(a);
            double u = s.dot(h) / det;
            Vec3 q = s.cross(e1);
            double v = d.dot(q) / det;
            double dist = e2.dot(q) / det;
            if (u >= 0 && v >= 0 && u + v <= 1 && dist > 1e-6 && dist < max) {
                return true;
            }
        }
        return false;
    }

    private static float[] curvature(Vec3[] pos, int[] idx) {
        // Positionsgleiche Vertices verschweißen (harte Kanten haben getrennte Vertices).
        Map<Vec3, Integer> ids = new HashMap<>();
        int[] weld = new int[pos.length];
        for (int i = 0; i < pos.length; i++) {
            weld[i] = ids.computeIfAbsent(pos[i], key -> ids.size());
        }
        record Side(Vec3 normal, Vec3 opposite) {
        }

        Map<Long, Side> open = new HashMap<>();
        double[] convex = new double[ids.size()];
        double[] concave = new double[ids.size()];
        for (int t = 0; t < idx.length; t += 3) {
            Vec3 a = pos[idx[t]];
            Vec3 normal = pos[idx[t + 1]].sub(a).cross(pos[idx[t + 2]].sub(a)).normalize();
            for (int k = 0; k < 3; k++) {
                int i = weld[idx[t + k]];
                int j = weld[idx[t + (k + 1) % 3]];
                Vec3 opposite = pos[idx[t + (k + 2) % 3]];
                long key = (long) Math.min(i, j) << 32 | Math.max(i, j);
                Side other = open.putIfAbsent(key, new Side(normal, opposite));
                if (other == null) {
                    continue;
                }
                double angle = Math.acos(Math.max(-1, Math.min(1, normal.dot(other.normal()))));
                boolean isConvex = other.normal().dot(opposite.sub(pos[idx[t + k]])) < 0;
                double value = Math.min(1, angle / (Math.PI / 2));
                for (int v : new int[] {i, j}) {
                    if (isConvex) {
                        convex[v] = Math.max(convex[v], value);
                    } else {
                        concave[v] = Math.max(concave[v], value);
                    }
                }
            }
        }
        float[] out = new float[pos.length];
        for (int i = 0; i < pos.length; i++) {
            int w = weld[i];
            out[i] = (float) (convex[w] > 0 ? convex[w] : -concave[w]);
        }
        return out;
    }
}
