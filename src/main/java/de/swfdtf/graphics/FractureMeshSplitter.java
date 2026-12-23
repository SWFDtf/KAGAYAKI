package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Zerlegt ein Sprite entlang eines Voronoi-Musters in einzelne Scherben-Meshes mit exakten UVs und
 * Masseneigenschaften für die Physik ({@code #1550}).
 *
 * <p>Jede Zelle entsteht, indem das Sprite-Rechteck nacheinander an den Mittelsenkrechten zu allen anderen Keimen
 * beschnitten wird (Halbebenen-Clipping in {@code double}). Die Zellen sind konvex, überdecken das Sprite lückenlos
 * und werden als Fächer trianguliert. Lokale Koordinaten sind das Sprite-Rechteck {@code [0, w] × [0, h]}.</p>
 */
public final class FractureMeshSplitter {

    /**
     * Eine Scherbe.
     *
     * @param positions Eckpunkte {@code x,y} relativ zum Schwerpunkt
     * @param uvs       Texturkoordinaten {@code u,v} je Eckpunkt
     * @param triangles Indizes, je drei pro Dreieck
     * @param centroidX Schwerpunkt X im Sprite
     * @param centroidY Schwerpunkt Y im Sprite
     * @param area      Fläche (bei Dichte 1 zugleich die Masse)
     * @param inertia   polares Flächenträgheitsmoment um den Schwerpunkt
     */
    public record Shard(double[] positions, double[] uvs, int[] triangles, double centroidX, double centroidY,
                        double area, double inertia) {
    }

    private FractureMeshSplitter() {
    }

    /**
     * Erzeugt gleichverteilte, reproduzierbare Keime.
     *
     * @param width  Sprite-Breite
     * @param height Sprite-Höhe
     * @param count  Anzahl
     * @param seed   Startwert
     * @return Keime {@code x,y,…}
     */
    public static double[] randomSites(double width, double height, int count, long seed) {
        Random random = new Random(seed);
        double[] sites = new double[count * 2];
        for (int i = 0; i < count; i++) {
            sites[2 * i] = random.nextDouble() * width;
            sites[2 * i + 1] = random.nextDouble() * height;
        }
        return sites;
    }

    /**
     * Zerlegt das Sprite; doppelte Keime zählen nur einmal.
     *
     * @param width  Sprite-Breite ({@code > 0})
     * @param height Sprite-Höhe ({@code > 0})
     * @param sites  Keime {@code x,y,…} (mindestens einer, innerhalb oder auf dem Rand des Sprites)
     * @param uvRect UV-Ausschnitt {@code u0,v0,u1,v1} des Sprites im Atlas
     * @return Scherben
     * @throws IllegalArgumentException bei ungültigen Maßen oder Keimen außerhalb des Sprites
     */
    public static List<Shard> split(double width, double height, double[] sites, double[] uvRect) {
        if (!(width > 0.0) || !(height > 0.0) || sites.length < 2 || sites.length % 2 != 0 || uvRect.length != 4) {
            throw new IllegalArgumentException("Ungültige Sprite-Maße oder Keime");
        }
        List<double[]> unique = new ArrayList<>();
        for (int i = 0; i < sites.length; i += 2) {
            double x = sites[i];
            double y = sites[i + 1];
            if (!(x >= 0.0 && x <= width && y >= 0.0 && y <= height)) {
                throw new IllegalArgumentException("Keim außerhalb des Sprites");
            }
            if (unique.stream().noneMatch(s -> Math.hypot(s[0] - x, s[1] - y) < 1e-9 * Math.max(width, height))) {
                unique.add(new double[]{x, y});
            }
        }
        List<Shard> shards = new ArrayList<>();
        for (double[] site : unique) {
            List<double[]> cell = new ArrayList<>(List.of(new double[]{0, 0}, new double[]{width, 0},
                    new double[]{width, height}, new double[]{0, height}));
            for (double[] other : unique) {
                if (other != site) {
                    cell = clip(cell, site, other);
                }
            }
            Shard shard = shard(cell, width, height, uvRect);
            if (shard != null) {
                shards.add(shard);
            }
        }
        return shards;
    }

    /** Behält den Teil des Polygons, der näher an {@code a} als an {@code b} liegt. */
    private static List<double[]> clip(List<double[]> polygon, double[] a, double[] b) {
        double nx = b[0] - a[0];
        double ny = b[1] - a[1];
        double offset = (nx * (a[0] + b[0]) + ny * (a[1] + b[1])) * 0.5;
        List<double[]> out = new ArrayList<>();
        for (int i = 0; i < polygon.size(); i++) {
            double[] p = polygon.get(i);
            double[] q = polygon.get((i + 1) % polygon.size());
            double dp = nx * p[0] + ny * p[1] - offset;
            double dq = nx * q[0] + ny * q[1] - offset;
            if (dp <= 0.0) {
                out.add(p);
            }
            if (dp < 0.0 && dq > 0.0 || dp > 0.0 && dq < 0.0) {
                double t = dp / (dp - dq);
                out.add(new double[]{p[0] + t * (q[0] - p[0]), p[1] + t * (q[1] - p[1])});
            }
        }
        return out;
    }

    private static Shard shard(List<double[]> cell, double width, double height, double[] uvRect) {
        int n = cell.size();
        double twiceArea = 0.0;
        double cx = 0.0;
        double cy = 0.0;
        for (int i = 0; i < n; i++) {
            double[] p = cell.get(i);
            double[] q = cell.get((i + 1) % n);
            double cross = p[0] * q[1] - q[0] * p[1];
            twiceArea += cross;
            cx += (p[0] + q[0]) * cross;
            cy += (p[1] + q[1]) * cross;
        }
        if (n < 3 || !(twiceArea > 0.0)) {
            return null;
        }
        cx /= 3.0 * twiceArea;
        cy /= 3.0 * twiceArea;
        double[] positions = new double[n * 2];
        double[] uvs = new double[n * 2];
        for (int i = 0; i < n; i++) {
            double[] p = cell.get(i);
            positions[2 * i] = p[0] - cx;
            positions[2 * i + 1] = p[1] - cy;
            uvs[2 * i] = uvRect[0] + (uvRect[2] - uvRect[0]) * p[0] / width;
            uvs[2 * i + 1] = uvRect[1] + (uvRect[3] - uvRect[1]) * p[1] / height;
        }
        double inertia = 0.0;
        for (int i = 0; i < n; i++) {
            double ax = positions[2 * i];
            double ay = positions[2 * i + 1];
            double bx = positions[2 * ((i + 1) % n)];
            double by = positions[2 * ((i + 1) % n) + 1];
            inertia += (ax * by - bx * ay) * (ax * ax + ax * bx + bx * bx + ay * ay + ay * by + by * by) / 12.0;
        }
        int[] triangles = new int[(n - 2) * 3];
        for (int i = 0; i < n - 2; i++) {
            triangles[3 * i + 1] = i + 1;
            triangles[3 * i + 2] = i + 2;
        }
        return new Shard(positions, uvs, triangles, cx, cy, twiceArea * 0.5, inertia);
    }
}
