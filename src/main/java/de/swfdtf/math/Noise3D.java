package de.swfdtf.math;

import java.util.Random;

/**
 * Allokationsfreie 3D-Rauschfunktionen: Simplex, Fractal-Brownian-Motion und Worley/Cellular F1 ({@code #1787}).
 *
 * <p>Die Instanz hält nur die seeded Permutationstabelle; jede Auswertung ist eine reine Funktion ohne Objekte pro
 * Aufruf und damit thread-sicher. Der Simplex-Kern hat den Radius {@code √0.5} (Falloff {@code (0,5 − d²)⁴}), dadurch
 * ist die Funktion überall {@code C²}-stetig. Ausgaben werden auf {@code [-1, 1]} geklemmt.</p>
 */
public final class Noise3D {

    private static final double F3 = 1.0 / 3.0;
    private static final double G3 = 1.0 / 6.0;
    private static final double SCALE = 32.0;
    private static final int[][] GRADIENTS = {
        {1, 1, 0}, {-1, 1, 0}, {1, -1, 0}, {-1, -1, 0},
        {1, 0, 1}, {-1, 0, 1}, {1, 0, -1}, {-1, 0, -1},
        {0, 1, 1}, {0, -1, 1}, {0, 1, -1}, {0, -1, -1},
    };

    private final int[] perm = new int[512];

    /**
     * Erzeugt einen Rauschgenerator mit fester Permutation.
     *
     * @param seed Seed; gleicher Seed liefert identische Werte auf jeder JVM
     */
    public Noise3D(long seed) {
        int[] base = new int[256];
        for (int i = 0; i < 256; i++) {
            base[i] = i;
        }
        Random rnd = new Random(seed);
        for (int i = 255; i > 0; i--) {
            int j = rnd.nextInt(i + 1);
            int tmp = base[i];
            base[i] = base[j];
            base[j] = tmp;
        }
        for (int i = 0; i < 512; i++) {
            perm[i] = base[i & 255];
        }
    }

    /**
     * 3D-Simplex-Rauschen.
     *
     * @param x x-Koordinate
     * @param y y-Koordinate
     * @param z z-Koordinate
     * @return Wert in {@code [-1, 1]}
     */
    public double simplex(double x, double y, double z) {
        double s = (x + y + z) * F3;
        int i = fastFloor(x + s);
        int j = fastFloor(y + s);
        int k = fastFloor(z + s);
        double t = (i + j + k) * G3;
        double x0 = x - (i - t);
        double y0 = y - (j - t);
        double z0 = z - (k - t);

        int i1;
        int j1;
        int k1;
        int i2;
        int j2;
        int k2;
        if (x0 >= y0) {
            if (y0 >= z0) {
                i1 = 1;
                j1 = 0;
                k1 = 0;
                i2 = 1;
                j2 = 1;
                k2 = 0;
            } else if (x0 >= z0) {
                i1 = 1;
                j1 = 0;
                k1 = 0;
                i2 = 1;
                j2 = 0;
                k2 = 1;
            } else {
                i1 = 0;
                j1 = 0;
                k1 = 1;
                i2 = 1;
                j2 = 0;
                k2 = 1;
            }
        } else {
            if (y0 < z0) {
                i1 = 0;
                j1 = 0;
                k1 = 1;
                i2 = 0;
                j2 = 1;
                k2 = 1;
            } else if (x0 < z0) {
                i1 = 0;
                j1 = 1;
                k1 = 0;
                i2 = 0;
                j2 = 1;
                k2 = 1;
            } else {
                i1 = 0;
                j1 = 1;
                k1 = 0;
                i2 = 1;
                j2 = 1;
                k2 = 0;
            }
        }
        double x1 = x0 - i1 + G3;
        double y1 = y0 - j1 + G3;
        double z1 = z0 - k1 + G3;
        double x2 = x0 - i2 + 2.0 * G3;
        double y2 = y0 - j2 + 2.0 * G3;
        double z2 = z0 - k2 + 2.0 * G3;
        double x3 = x0 - 1.0 + 3.0 * G3;
        double y3 = y0 - 1.0 + 3.0 * G3;
        double z3 = z0 - 1.0 + 3.0 * G3;

        int ii = i & 255;
        int jj = j & 255;
        int kk = k & 255;
        double n = corner(ii, jj, kk, x0, y0, z0)
                + corner(ii + i1, jj + j1, kk + k1, x1, y1, z1)
                + corner(ii + i2, jj + j2, kk + k2, x2, y2, z2)
                + corner(ii + 1, jj + 1, kk + 1, x3, y3, z3);
        return clamp(SCALE * n);
    }

    /**
     * Fractal-Brownian-Motion über dem Simplex-Rauschen, auf {@code [-1, 1]} normiert.
     *
     * @param x          x-Koordinate
     * @param y          y-Koordinate
     * @param z          z-Koordinate
     * @param octaves    Oktavenzahl, mindestens 1
     * @param lacunarity Frequenzfaktor je Oktave
     * @param gain       Amplitudenfaktor je Oktave, im Bereich {@code (0, 1)}
     * @return Wert in {@code [-1, 1]}
     * @throws IllegalArgumentException bei ungültigen Oktaven oder Faktoren
     */
    public double fbm(double x, double y, double z, int octaves, double lacunarity, double gain) {
        if (octaves < 1 || !(gain > 0.0 && gain < 1.0) || !(lacunarity > 0.0)) {
            throw new IllegalArgumentException("ungültige FBM-Parameter");
        }
        double sum = 0.0;
        double amp = 1.0;
        double norm = 0.0;
        double f = 1.0;
        for (int o = 0; o < octaves; o++) {
            sum += amp * simplex(x * f, y * f, z * f);
            norm += amp;
            amp *= gain;
            f *= lacunarity;
        }
        return clamp(sum / norm);
    }

    /**
     * Worley/Cellular F1: Abstand zum nächsten Merkmalspunkt, je Gitterzelle ein gejitterter Punkt.
     *
     * @param x x-Koordinate
     * @param y y-Koordinate
     * @param z z-Koordinate
     * @return Abstand in {@code [0, √3]} (für Einheitszellen)
     */
    public double worleyF1(double x, double y, double z) {
        int xi = fastFloor(x);
        int yi = fastFloor(y);
        int zi = fastFloor(z);
        double best = Double.POSITIVE_INFINITY;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    int cx = xi + dx;
                    int cy = yi + dy;
                    int cz = zi + dz;
                    int h = hash(cx, cy, cz);
                    double px = cx + unit(h) - x;
                    double py = cy + unit(h >>> 8) - y;
                    double pz = cz + unit(h >>> 16) - z;
                    double d = px * px + py * py + pz * pz;
                    if (d < best) {
                        best = d;
                    }
                }
            }
        }
        return Math.sqrt(best);
    }

    private double corner(int ii, int jj, int kk, double x, double y, double z) {
        double t = 0.5 - x * x - y * y - z * z;
        if (t < 0.0) {
            return 0.0;
        }
        int[] g = GRADIENTS[perm[ii + perm[jj + perm[kk]]] % 12];
        double t2 = t * t;
        return t2 * t2 * (g[0] * x + g[1] * y + g[2] * z);
    }

    private int hash(int x, int y, int z) {
        int h = perm[(perm[(perm[x & 255] + y) & 255] + z) & 255];
        return h * 0x9E3779B1 + (h >>> 3);
    }

    private static double unit(int h) {
        return ((h & 0xFF) + 0.5) / 256.0;
    }

    private static int fastFloor(double v) {
        int i = (int) v;
        return v < i ? i - 1 : i;
    }

    private static double clamp(double v) {
        return Math.max(-1.0, Math.min(1.0, v));
    }
}
