package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * Enge Polygon-Meshes um Sprites zur Einsparung von Overdraw ({@code #1491}).
 *
 * <p>{@link #convex} liefert die konvexe Hülle der deckenden Pixel, {@link #concave} ein konkaves Mesh aus
 * waagerechten Streifen. Beide decken jedes deckende Pixel vollständig ab. Koordinaten sind Pixel, Ursprung in
 * der Ecke der ersten Zeile.</p>
 */
public final class SpritePolygonPacker {

    /**
     * Dreiecksmesh.
     *
     * @param vertices {@code x, y} je Vertex
     * @param indices  Dreiecksindizes
     */
    public record Mesh(float[] vertices, int[] indices) {

        /**
         * Gesamtfläche der Dreiecke.
         *
         * @return Fläche in Pixeln
         */
        public double area() {
            double sum = 0;
            for (int i = 0; i < indices.length; i += 3) {
                int a = indices[i] * 2;
                int b = indices[i + 1] * 2;
                int c = indices[i + 2] * 2;
                sum += Math.abs((vertices[b] - vertices[a]) * (vertices[c + 1] - vertices[a + 1])
                        - (vertices[c] - vertices[a]) * (vertices[b + 1] - vertices[a + 1])) / 2;
            }
            return sum;
        }
    }

    private SpritePolygonPacker() {
    }

    /**
     * Konvexe Hülle aller deckenden Pixel als Dreiecksfächer.
     *
     * @param alpha     Alphawerte {@code 0..255}, zeilenweise
     * @param width     Breite
     * @param height    Höhe
     * @param threshold Pixel mit Alpha über diesem Wert zählen
     * @return Mesh, leer bei vollständig transparentem Bild
     */
    public static Mesh convex(byte[] alpha, int width, int height, int threshold) {
        List<int[]> points = new ArrayList<>();
        for (int y = 0; y < height; y++) {
            int min = width;
            int max = -1;
            for (int x = 0; x < width; x++) {
                if ((alpha[y * width + x] & 255) > threshold) {
                    min = Math.min(min, x);
                    max = x;
                }
            }
            if (max >= 0) {
                points.add(new int[] {min, y});
                points.add(new int[] {min, y + 1});
                points.add(new int[] {max + 1, y});
                points.add(new int[] {max + 1, y + 1});
            }
        }
        if (points.isEmpty()) {
            return new Mesh(new float[0], new int[0]);
        }
        points.sort(Comparator.<int[]>comparingInt(p -> p[0]).thenComparingInt(p -> p[1]));
        int[][] hull = new int[points.size() * 2][];
        int size = 0;
        for (int[] p : points) {
            while (size >= 2 && cross(hull[size - 2], hull[size - 1], p) <= 0) {
                size--;
            }
            hull[size++] = p;
        }
        int lower = size + 1;
        for (int i = points.size() - 2; i >= 0; i--) {
            int[] p = points.get(i);
            while (size >= lower && cross(hull[size - 2], hull[size - 1], p) <= 0) {
                size--;
            }
            hull[size++] = p;
        }
        int count = size - 1;
        float[] vertices = new float[count * 2];
        for (int i = 0; i < count; i++) {
            vertices[i * 2] = hull[i][0];
            vertices[i * 2 + 1] = hull[i][1];
        }
        int[] indices = new int[(count - 2) * 3];
        for (int i = 0; i < count - 2; i++) {
            indices[i * 3 + 1] = i + 1;
            indices[i * 3 + 2] = i + 2;
        }
        return new Mesh(vertices, indices);
    }

    private static long cross(int[] o, int[] a, int[] b) {
        return (long) (a[0] - o[0]) * (b[1] - o[1]) - (long) (a[1] - o[1]) * (b[0] - o[0]);
    }

    /**
     * Konkaves Mesh: je Streifen ein Rechteck pro zusammenhängendem deckendem Spaltenbereich.
     *
     * @param alpha     Alphawerte {@code 0..255}, zeilenweise
     * @param width     Breite
     * @param height    Höhe
     * @param threshold Pixel mit Alpha über diesem Wert zählen
     * @param bandSize  Streifenhöhe in Pixeln; kleiner = enger, mehr Dreiecke
     * @return Mesh
     */
    public static Mesh concave(byte[] alpha, int width, int height, int threshold, int bandSize) {
        if (bandSize < 1) {
            throw new IllegalArgumentException("Streifenhöhe muss positiv sein");
        }
        List<int[]> rects = new ArrayList<>();
        boolean[] used = new boolean[width];
        for (int y0 = 0; y0 < height; y0 += bandSize) {
            int y1 = Math.min(height, y0 + bandSize);
            Arrays.fill(used, false);
            for (int y = y0; y < y1; y++) {
                for (int x = 0; x < width; x++) {
                    used[x] |= (alpha[y * width + x] & 255) > threshold;
                }
            }
            for (int x = 0; x < width; x++) {
                if (used[x]) {
                    int start = x;
                    while (x < width && used[x]) {
                        x++;
                    }
                    rects.add(new int[] {start, y0, x, y1});
                }
            }
        }
        float[] vertices = new float[rects.size() * 8];
        int[] indices = new int[rects.size() * 6];
        for (int i = 0; i < rects.size(); i++) {
            int[] r = rects.get(i);
            float[] corners = {r[0], r[1], r[2], r[1], r[2], r[3], r[0], r[3]};
            System.arraycopy(corners, 0, vertices, i * 8, 8);
            int v = i * 4;
            System.arraycopy(new int[] {v, v + 1, v + 2, v, v + 2, v + 3}, 0, indices, i * 6, 6);
        }
        return new Mesh(vertices, indices);
    }
}
