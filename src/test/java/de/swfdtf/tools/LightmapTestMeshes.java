package de.swfdtf.tools;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Erzeugt deterministische Testnetze für den Lightmap-UV-Unwrapper ({@code #4644}). */
final class LightmapTestMeshes {

    /** Ein benanntes Testnetz. */
    record Named(String name, LightmapUvGenerator.Mesh mesh) {
    }

    private LightmapTestMeshes() {
    }

    /** Sammelt Eckpunkte und Dreiecke. */
    private static final class Builder {
        private final List<Float> positions = new ArrayList<>();
        private final List<Integer> indices = new ArrayList<>();

        int vertex(double x, double y, double z) {
            positions.add((float) x);
            positions.add((float) y);
            positions.add((float) z);
            return positions.size() / 3 - 1;
        }

        void triangle(int a, int b, int c) {
            indices.add(a);
            indices.add(b);
            indices.add(c);
        }

        void quad(int a, int b, int c, int d) {
            triangle(a, b, c);
            triangle(a, c, d);
        }

        LightmapUvGenerator.Mesh build() {
            float[] p = new float[positions.size()];
            for (int i = 0; i < p.length; i++) {
                p[i] = positions.get(i);
            }
            return new LightmapUvGenerator.Mesh(p, indices.stream().mapToInt(Integer::intValue).toArray());
        }
    }

    /**
     * Liefert die 100 Testnetze typischer Level-Geometrie: Quader, Treppen, Säulen, Kapseln, Kugeln, Geländekacheln
     * und leicht verrauschte Felsen.
     */
    static List<Named> all() {
        List<Named> out = new ArrayList<>();
        Random rnd = new Random(4644);
        for (int i = 0; i < 24; i++) {
            double w = 0.5 + rnd.nextDouble() * 3;
            double h = 0.5 + rnd.nextDouble() * 3;
            double d = 0.5 + rnd.nextDouble() * 3;
            out.add(new Named("box" + i, box(w, h, d, 1 + i % 3)));
        }
        for (int i = 0; i < 12; i++) {
            out.add(new Named("stairs" + i, stairs(3 + i, 0.2 + rnd.nextDouble() * 0.3, 0.3 + rnd.nextDouble() * 0.4,
                    1.0 + rnd.nextDouble())));
        }
        for (int i = 0; i < 14; i++) {
            out.add(new Named("cylinder" + i, cylinder(6 + i * 2, 0.5 + rnd.nextDouble() * 3, 0.3 + rnd.nextDouble())));
        }
        for (int i = 0; i < 8; i++) {
            out.add(new Named("capsule" + i, capsule(8 + i, 12 + i * 2, 0.4 + rnd.nextDouble() * 0.4,
                    0.5 + rnd.nextDouble() * 2)));
        }
        for (int i = 0; i < 12; i++) {
            out.add(new Named("sphere" + i, sphere(6 + i, 8 + 2 * i, 1.0, 0.0, rnd)));
        }
        for (int i = 0; i < 10; i++) {
            out.add(new Named("terrain" + i, terrain(6 + i * 2, 0.2 + 0.15 * i, rnd)));
        }
        for (int i = 0; i < 20; i++) {
            out.add(new Named("rock" + i, sphere(8 + i / 2, 12 + i, 1.0, 0.03 + 0.006 * i, rnd)));
        }
        return out;
    }

    /** Liefert Kegel, Pyramiden und Tori, die mit dem Packer die 70 % nicht sicher erreichen. */
    static List<Named> hard() {
        List<Named> out = new ArrayList<>();
        Random rnd = new Random(4645);
        for (int i = 0; i < 8; i++) {
            out.add(new Named("cone" + i, cone(6 + 2 * i, 0.5 + rnd.nextDouble() * 2, 0.5 + rnd.nextDouble())));
        }
        for (int i = 0; i < 6; i++) {
            out.add(new Named("pyramid" + i, pyramid(3 + i, 0.8 + rnd.nextDouble(), 0.5 + rnd.nextDouble() * 2)));
        }
        for (int i = 0; i < 8; i++) {
            out.add(new Named("torus" + i, torus(12 + i * 2, 6 + i, 1.0, 0.25 + 0.05 * i)));
        }
        return out;
    }

    static LightmapUvGenerator.Mesh box(double w, double h, double d, int sub) {
        Builder b = new Builder();
        double[][] axes = {{1, 0, 0}, {0, 1, 0}, {0, 0, 1}};
        double[] size = {w, h, d};
        for (int axis = 0; axis < 3; axis++) {
            for (int side = 0; side < 2; side++) {
                int u = (axis + 1) % 3;
                int v = (axis + 2) % 3;
                double sign = side == 0 ? 1 : -1;
                int[][] grid = new int[sub + 1][sub + 1];
                for (int i = 0; i <= sub; i++) {
                    for (int j = 0; j <= sub; j++) {
                        double[] p = new double[3];
                        p[axis] = sign * size[axis] / 2;
                        p[u] = (i / (double) sub - 0.5) * size[u];
                        p[v] = (j / (double) sub - 0.5) * size[v];
                        grid[i][j] = b.vertex(p[0], p[1], p[2]);
                    }
                }
                for (int i = 0; i < sub; i++) {
                    for (int j = 0; j < sub; j++) {
                        if (side == 0) {
                            b.quad(grid[i][j], grid[i + 1][j], grid[i + 1][j + 1], grid[i][j + 1]);
                        } else {
                            b.quad(grid[i][j], grid[i][j + 1], grid[i + 1][j + 1], grid[i + 1][j]);
                        }
                    }
                }
            }
        }
        return b.build();
    }

    static LightmapUvGenerator.Mesh cylinder(int segments, double height, double radius) {
        Builder b = new Builder();
        int[] bottom = new int[segments];
        int[] top = new int[segments];
        for (int i = 0; i < segments; i++) {
            double a = 2 * Math.PI * i / segments;
            bottom[i] = b.vertex(radius * Math.cos(a), -height / 2, radius * Math.sin(a));
            top[i] = b.vertex(radius * Math.cos(a), height / 2, radius * Math.sin(a));
        }
        for (int i = 0; i < segments; i++) {
            int j = (i + 1) % segments;
            b.quad(bottom[i], bottom[j], top[j], top[i]);
        }
        int cb = b.vertex(0, -height / 2, 0);
        int ct = b.vertex(0, height / 2, 0);
        for (int i = 0; i < segments; i++) {
            int j = (i + 1) % segments;
            b.triangle(cb, bottom[i], bottom[j]);
            b.triangle(ct, top[j], top[i]);
        }
        return b.build();
    }

    static LightmapUvGenerator.Mesh sphere(int lat, int lon, double radius, double noise, Random rnd) {
        Builder b = new Builder();
        int[][] ring = new int[lat + 1][lon];
        int north = -1;
        int south = -1;
        double[] jitter = new double[(lat + 1) * lon];
        for (int i = 0; i < jitter.length; i++) {
            jitter[i] = 1.0 + noise * (rnd.nextDouble() - 0.5);
        }
        for (int i = 0; i <= lat; i++) {
            double theta = Math.PI * i / lat;
            for (int j = 0; j < lon; j++) {
                double phi = 2 * Math.PI * j / lon;
                double r = radius * jitter[i * lon + j];
                if (i == 0) {
                    if (north < 0) {
                        north = b.vertex(0, radius, 0);
                    }
                    ring[i][j] = north;
                } else if (i == lat) {
                    if (south < 0) {
                        south = b.vertex(0, -radius, 0);
                    }
                    ring[i][j] = south;
                } else {
                    ring[i][j] = b.vertex(r * Math.sin(theta) * Math.cos(phi), r * Math.cos(theta),
                            r * Math.sin(theta) * Math.sin(phi));
                }
            }
        }
        for (int i = 0; i < lat; i++) {
            for (int j = 0; j < lon; j++) {
                int k = (j + 1) % lon;
                if (i == 0) {
                    b.triangle(ring[i][j], ring[i + 1][k], ring[i + 1][j]);
                } else if (i == lat - 1) {
                    b.triangle(ring[i][j], ring[i][k], ring[i + 1][j]);
                } else {
                    b.quad(ring[i][j], ring[i][k], ring[i + 1][k], ring[i + 1][j]);
                }
            }
        }
        return b.build();
    }

    static LightmapUvGenerator.Mesh torus(int major, int minor, double radius, double tube) {
        Builder b = new Builder();
        int[][] g = new int[major][minor];
        for (int i = 0; i < major; i++) {
            double a = 2 * Math.PI * i / major;
            for (int j = 0; j < minor; j++) {
                double c = 2 * Math.PI * j / minor;
                double r = radius + tube * Math.cos(c);
                g[i][j] = b.vertex(r * Math.cos(a), tube * Math.sin(c), r * Math.sin(a));
            }
        }
        for (int i = 0; i < major; i++) {
            for (int j = 0; j < minor; j++) {
                int i2 = (i + 1) % major;
                int j2 = (j + 1) % minor;
                b.quad(g[i][j], g[i][j2], g[i2][j2], g[i2][j]);
            }
        }
        return b.build();
    }

    static LightmapUvGenerator.Mesh cone(int segments, double height, double radius) {
        Builder b = new Builder();
        int apex = b.vertex(0, height / 2, 0);
        int center = b.vertex(0, -height / 2, 0);
        int[] ring = new int[segments];
        for (int i = 0; i < segments; i++) {
            double a = 2 * Math.PI * i / segments;
            ring[i] = b.vertex(radius * Math.cos(a), -height / 2, radius * Math.sin(a));
        }
        for (int i = 0; i < segments; i++) {
            int j = (i + 1) % segments;
            b.triangle(apex, ring[j], ring[i]);
            b.triangle(center, ring[i], ring[j]);
        }
        return b.build();
    }

    static LightmapUvGenerator.Mesh capsule(int lat, int lon, double radius, double length) {
        LightmapUvGenerator.Mesh s = sphere(lat * 2, lon, radius, 0.0, new Random(1));
        float[] p = s.positions();
        for (int i = 0; i < p.length / 3; i++) {
            p[i * 3 + 1] += p[i * 3 + 1] >= 0 ? length / 2 : -length / 2;
        }
        return new LightmapUvGenerator.Mesh(p, s.indices());
    }

    static LightmapUvGenerator.Mesh stairs(int steps, double stepHeight, double stepDepth, double width) {
        Builder b = new Builder();
        for (int s = 0; s < steps; s++) {
            addBox(b, 0, 0, s * stepDepth, width, (s + 1) * stepHeight, (s + 1) * stepDepth);
        }
        return b.build();
    }

    private static void addBox(Builder b, double x0, double y0, double z0, double x1, double y1, double z1) {
        int[] v = new int[8];
        for (int i = 0; i < 8; i++) {
            v[i] = b.vertex((i & 1) == 0 ? x0 : x1, (i & 2) == 0 ? y0 : y1, (i & 4) == 0 ? z0 : z1);
        }
        b.quad(v[0], v[2], v[3], v[1]);
        b.quad(v[4], v[5], v[7], v[6]);
        b.quad(v[0], v[1], v[5], v[4]);
        b.quad(v[2], v[6], v[7], v[3]);
        b.quad(v[0], v[4], v[6], v[2]);
        b.quad(v[1], v[3], v[7], v[5]);
    }

    static LightmapUvGenerator.Mesh pyramid(int sides, double radius, double height) {
        Builder b = new Builder();
        int apex = b.vertex(0, height, 0);
        int center = b.vertex(0, 0, 0);
        int[] ring = new int[sides];
        for (int i = 0; i < sides; i++) {
            double a = 2 * Math.PI * i / sides;
            ring[i] = b.vertex(radius * Math.cos(a), 0, radius * Math.sin(a));
        }
        for (int i = 0; i < sides; i++) {
            int j = (i + 1) % sides;
            b.triangle(apex, ring[j], ring[i]);
            b.triangle(center, ring[i], ring[j]);
        }
        return b.build();
    }

    static LightmapUvGenerator.Mesh terrain(int cells, double amplitude, Random rnd) {
        Builder b = new Builder();
        int[][] g = new int[cells + 1][cells + 1];
        double px = rnd.nextDouble() * 6;
        double pz = rnd.nextDouble() * 6;
        for (int i = 0; i <= cells; i++) {
            for (int j = 0; j <= cells; j++) {
                double y = amplitude * (Math.sin(i * 0.7 + px) + Math.cos(j * 0.5 + pz)) / 2;
                g[i][j] = b.vertex(i, y, j);
            }
        }
        for (int i = 0; i < cells; i++) {
            for (int j = 0; j < cells; j++) {
                b.quad(g[i][j], g[i][j + 1], g[i + 1][j + 1], g[i + 1][j]);
            }
        }
        return b.build();
    }
}
