package de.swfdtf.math;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Gleichmäßige Abtastung der Einheitskugel: Fibonacci-Gitter und Icosphere ({@code #1785}).
 *
 * <p>Das Fibonacci-Gitter legt {@code n} Punkte mit dem goldenen Winkel auf die Kugel; die z-Koordinaten sind
 * flächengleich verteilt. Die Icosphere entsteht durch wiederholtes Unterteilen eines Ikosaeders, wobei die
 * Mittelpunkte auf die Kugel projiziert werden. Beide liefern Samples für Probe-Rigs, Himmelsabtastungen und
 * Partikel-Emitter.</p>
 */
public final class SphereDistribution {

    private static final double GOLDEN_ANGLE = Math.PI * (3.0 - Math.sqrt(5.0));

    private SphereDistribution() {
    }

    /**
     * Fibonacci-Gitter mit {@code n} Punkten auf der Einheitskugel.
     *
     * @param n Punktzahl, positiv
     * @return Punkte als {@code [x0, y0, z0, x1, …]}, Länge {@code 3·n}
     * @throws IllegalArgumentException bei nicht positiver Punktzahl
     */
    public static double[] fibonacci(int n) {
        if (n <= 0) {
            throw new IllegalArgumentException("Punktzahl muss positiv sein: " + n);
        }
        double[] out = new double[3 * n];
        for (int i = 0; i < n; i++) {
            double z = 1.0 - 2.0 * (i + 0.5) / n;
            double r = Math.sqrt(Math.max(0.0, 1.0 - z * z));
            double phi = i * GOLDEN_ANGLE;
            out[3 * i] = r * StrictMath.cos(phi);
            out[3 * i + 1] = r * StrictMath.sin(phi);
            out[3 * i + 2] = z;
        }
        return out;
    }

    /**
     * Icosphere nach {@code subdivisions} Verfeinerungsschritten; enthält {@code 10·4^s + 2} Eckpunkte.
     *
     * @param subdivisions Verfeinerungsstufe {@code s ≥ 0}
     * @return Eckpunkte als {@code [x0, y0, z0, …]} auf der Einheitskugel
     * @throws IllegalArgumentException bei negativer Stufe
     */
    public static double[] icosphere(int subdivisions) {
        if (subdivisions < 0) {
            throw new IllegalArgumentException("Stufe darf nicht negativ sein: " + subdivisions);
        }
        double t = (1.0 + Math.sqrt(5.0)) / 2.0;
        List<Vec3> vertices = new ArrayList<>(List.of(
                new Vec3(-1, t, 0), new Vec3(1, t, 0), new Vec3(-1, -t, 0), new Vec3(1, -t, 0),
                new Vec3(0, -1, t), new Vec3(0, 1, t), new Vec3(0, -1, -t), new Vec3(0, 1, -t),
                new Vec3(t, 0, -1), new Vec3(t, 0, 1), new Vec3(-t, 0, -1), new Vec3(-t, 0, 1)));
        for (int i = 0; i < vertices.size(); i++) {
            vertices.set(i, vertices.get(i).normalize());
        }
        int[][] faces = {
            {0, 11, 5}, {0, 5, 1}, {0, 1, 7}, {0, 7, 10}, {0, 10, 11},
            {1, 5, 9}, {5, 11, 4}, {11, 10, 2}, {10, 7, 6}, {7, 1, 8},
            {3, 9, 4}, {3, 4, 2}, {3, 2, 6}, {3, 6, 8}, {3, 8, 9},
            {4, 9, 5}, {2, 4, 11}, {6, 2, 10}, {8, 6, 7}, {9, 8, 1},
        };
        List<int[]> current = new ArrayList<>();
        for (int[] f : faces) {
            current.add(f);
        }
        for (int s = 0; s < subdivisions; s++) {
            Map<Long, Integer> midpoints = new HashMap<>();
            List<int[]> next = new ArrayList<>(current.size() * 4);
            for (int[] f : current) {
                int ab = midpoint(vertices, midpoints, f[0], f[1]);
                int bc = midpoint(vertices, midpoints, f[1], f[2]);
                int ca = midpoint(vertices, midpoints, f[2], f[0]);
                next.add(new int[] {f[0], ab, ca});
                next.add(new int[] {f[1], bc, ab});
                next.add(new int[] {f[2], ca, bc});
                next.add(new int[] {ab, bc, ca});
            }
            current = next;
        }
        double[] out = new double[3 * vertices.size()];
        for (int i = 0; i < vertices.size(); i++) {
            Vec3 v = vertices.get(i);
            out[3 * i] = v.x();
            out[3 * i + 1] = v.y();
            out[3 * i + 2] = v.z();
        }
        return out;
    }

    private static int midpoint(List<Vec3> vertices, Map<Long, Integer> cache, int a, int b) {
        long key = ((long) Math.min(a, b) << 32) | Math.max(a, b);
        Integer existing = cache.get(key);
        if (existing != null) {
            return existing;
        }
        Vec3 mid = vertices.get(a).add(vertices.get(b)).normalize();
        vertices.add(mid);
        int index = vertices.size() - 1;
        cache.put(key, index);
        return index;
    }
}
