package de.swfdtf.math;

/**
 * OpenSimplex2- &amp; FBM-Noise-Pipeline ({@code #4448}): thread-sichere, allokationsfreie 2D-Noise-Evaluatoren
 * (Value, Perlin, OpenSimplex2, Worley/Cellular) mit Fractal-Brownian-Motion, Ridged-Multifractal und
 * Domain-Warping.
 *
 * <p>Alle Evaluatoren sind reine statische Funktionen von {@code (seed, x, y)}: kein veränderlicher Zustand, keine
 * Objekte pro Sample, daher beliebig parallel aufrufbar und bitgenau reproduzierbar (nur IEEE-754-Grundoperationen
 * und Ganzzahl-Hashes; kein {@code Math.sin}). Jede Ausgabe liegt garantiert in {@code [-1, 1]} (Normierung plus
 * abschließende Klemmung gegen Rundungsausreißer). {@link #fill} wertet ganze Raster über
 * {@link SimdParallelForBatcher} chunkweise parallel aus.</p>
 *
 * <p>OpenSimplex2 folgt dem 2D-„Fast“-Verfahren von K. Spencer (OpenSimplex2, CC0/Public Domain): Skew auf das
 * Dreiecksgitter, drei Gitterpunkte mit Falloff {@code (0,5 − d²)⁴}, 24 Gradienten aus einer Hash-Tabelle.</p>
 */
public final class NoisePipeline {

    /** Basis-Noise-Typ. */
    public enum Basis {
        /** Interpoliertes Werte-Rauschen (Quintic-Fade). */
        VALUE,
        /** Klassisches Perlin-Gradientenrauschen. */
        PERLIN,
        /** OpenSimplex2 (Fast, 2D). */
        OPEN_SIMPLEX2,
        /** Worley/Cellular (F1-Distanz, auf {@code [-1, 1]} abgebildet). */
        WORLEY
    }

    private static final long PRIME_X = 0x5205402B9270C86FL;
    private static final long PRIME_Y = 0x598CD327003817B5L;
    private static final long HASH_MULTIPLIER = 0x53A3F72DEEC546F5L;
    private static final double SKEW_2D = 0.366025403784439;
    private static final double UNSKEW_2D = -0.21132486540518713;
    private static final float RSQUARED_2D = 0.5f;
    private static final int N_GRADS_EXPONENT = 7;
    private static final int N_GRADS = 1 << N_GRADS_EXPONENT;
    /** Normierer, der das Maximum der OpenSimplex2-Summe auf ≈1 abbildet. */
    private static final double NORMALIZER_2D = 0.01001634121365712;
    private static final float[] GRADIENTS_2D = new float[N_GRADS * 2];
    private static final float[] UNIT_GRADIENTS = new float[N_GRADS * 2];
    /** Perlin-Normierung: Maximum von 2D-Gradientenrauschen mit Einheitsgradienten ist {@code √0,5}. */
    private static final float PERLIN_SCALE = (float) Math.sqrt(2.0);

    static {
        // 24 Richtungen (8 bei 22,5° + k·45°, 16 bei 7,5° + k·22,5°), zyklisch auf 128 Einträge verteilt.
        double[] base = new double[48];
        for (int i = 0; i < 8; i++) {
            double a = Math.toRadians(22.5 + 45.0 * i);
            base[2 * i] = Math.cos(a);
            base[2 * i + 1] = Math.sin(a);
        }
        for (int i = 0; i < 16; i++) {
            double a = Math.toRadians(7.5 + 22.5 * i);
            base[16 + 2 * i] = Math.cos(a);
            base[16 + 2 * i + 1] = Math.sin(a);
        }
        for (int i = 0, j = 0; i < GRADIENTS_2D.length; i++, j++) {
            if (j == base.length) {
                j = 0;
            }
            GRADIENTS_2D[i] = (float) (base[j] / NORMALIZER_2D);
            UNIT_GRADIENTS[i] = (float) base[j];
        }
    }

    private NoisePipeline() {
    }

    /**
     * Wertet einen Basis-Typ aus.
     *
     * @param basis Noise-Typ
     * @param seed Seed
     * @param x Koordinate X
     * @param y Koordinate Y
     * @return Wert in {@code [-1, 1]}
     */
    public static float evaluate(Basis basis, long seed, double x, double y) {
        return switch (basis) {
            case VALUE -> value2(seed, x, y);
            case PERLIN -> perlin2(seed, x, y);
            case OPEN_SIMPLEX2 -> openSimplex2(seed, x, y);
            case WORLEY -> worley2(seed, x, y);
        };
    }

    /**
     * OpenSimplex2-Rauschen (2D).
     *
     * @param seed Seed
     * @param x Koordinate X
     * @param y Koordinate Y
     * @return Wert in {@code [-1, 1]}
     */
    public static float openSimplex2(long seed, double x, double y) {
        double s = SKEW_2D * (x + y);
        double xs = x + s;
        double ys = y + s;
        int xsb = fastFloor(xs);
        int ysb = fastFloor(ys);
        float xi = (float) (xs - xsb);
        float yi = (float) (ys - ysb);
        long xsbp = xsb * PRIME_X;
        long ysbp = ysb * PRIME_Y;
        float t = (xi + yi) * (float) UNSKEW_2D;
        float dx0 = xi + t;
        float dy0 = yi + t;
        float value = 0f;
        float a0 = RSQUARED_2D - dx0 * dx0 - dy0 * dy0;
        if (a0 > 0f) {
            value = (a0 * a0) * (a0 * a0) * grad(seed, xsbp, ysbp, dx0, dy0);
        }
        float a1 = (float) (2 * (1 + 2 * UNSKEW_2D) * (1 / UNSKEW_2D + 2)) * t
                + ((float) (-2 * (1 + 2 * UNSKEW_2D) * (1 + 2 * UNSKEW_2D)) + a0);
        if (a1 > 0f) {
            float dx1 = dx0 - (float) (1 + 2 * UNSKEW_2D);
            float dy1 = dy0 - (float) (1 + 2 * UNSKEW_2D);
            value += (a1 * a1) * (a1 * a1) * grad(seed, xsbp + PRIME_X, ysbp + PRIME_Y, dx1, dy1);
        }
        float dx2;
        float dy2;
        long xp;
        long yp;
        if (dy0 > dx0) {
            dx2 = dx0 - (float) UNSKEW_2D;
            dy2 = dy0 - (float) (UNSKEW_2D + 1);
            xp = xsbp;
            yp = ysbp + PRIME_Y;
        } else {
            dx2 = dx0 - (float) (UNSKEW_2D + 1);
            dy2 = dy0 - (float) UNSKEW_2D;
            xp = xsbp + PRIME_X;
            yp = ysbp;
        }
        float a2 = RSQUARED_2D - dx2 * dx2 - dy2 * dy2;
        if (a2 > 0f) {
            value += (a2 * a2) * (a2 * a2) * grad(seed, xp, yp, dx2, dy2);
        }
        return clamp(value);
    }

    /**
     * Klassisches Perlin-Gradientenrauschen (2D, Quintic-Fade).
     *
     * @param seed Seed
     * @param x Koordinate X
     * @param y Koordinate Y
     * @return Wert in {@code [-1, 1]}
     */
    public static float perlin2(long seed, double x, double y) {
        int x0 = fastFloor(x);
        int y0 = fastFloor(y);
        float fx = (float) (x - x0);
        float fy = (float) (y - y0);
        long px = x0 * PRIME_X;
        long py = y0 * PRIME_Y;
        float n00 = unitGrad(seed, px, py, fx, fy);
        float n10 = unitGrad(seed, px + PRIME_X, py, fx - 1f, fy);
        float n01 = unitGrad(seed, px, py + PRIME_Y, fx, fy - 1f);
        float n11 = unitGrad(seed, px + PRIME_X, py + PRIME_Y, fx - 1f, fy - 1f);
        float u = fade(fx);
        float v = fade(fy);
        float nx0 = n00 + u * (n10 - n00);
        float nx1 = n01 + u * (n11 - n01);
        return clamp((nx0 + v * (nx1 - nx0)) * PERLIN_SCALE);
    }

    /**
     * Werte-Rauschen (2D): pseudozufällige Gitterwerte, Quintic-interpoliert.
     *
     * @param seed Seed
     * @param x Koordinate X
     * @param y Koordinate Y
     * @return Wert in {@code [-1, 1]}
     */
    public static float value2(long seed, double x, double y) {
        int x0 = fastFloor(x);
        int y0 = fastFloor(y);
        float fx = (float) (x - x0);
        float fy = (float) (y - y0);
        long px = x0 * PRIME_X;
        long py = y0 * PRIME_Y;
        float v00 = latticeValue(seed, px, py);
        float v10 = latticeValue(seed, px + PRIME_X, py);
        float v01 = latticeValue(seed, px, py + PRIME_Y);
        float v11 = latticeValue(seed, px + PRIME_X, py + PRIME_Y);
        float u = fade(fx);
        float v = fade(fy);
        float a = v00 + u * (v10 - v00);
        float b = v01 + u * (v11 - v01);
        return clamp(a + v * (b - a));
    }

    /**
     * Worley/Cellular-Rauschen (2D): F1-Distanz zum nächsten Feature-Punkt (ein Punkt pro Zelle, 3×3-Suche),
     * abgebildet als {@code 2·min(F1, 1) − 1}.
     *
     * @param seed Seed
     * @param x Koordinate X
     * @param y Koordinate Y
     * @return Wert in {@code [-1, 1]}
     */
    public static float worley2(long seed, double x, double y) {
        int xc = fastFloor(x);
        int yc = fastFloor(y);
        float fx = (float) (x - xc);
        float fy = (float) (y - yc);
        float best = Float.MAX_VALUE;
        for (int oy = -1; oy <= 1; oy++) {
            for (int ox = -1; ox <= 1; ox++) {
                long h = hash(seed, (xc + ox) * PRIME_X, (yc + oy) * PRIME_Y);
                float jx = ((h >>> 40) & 0xFFFFFF) * 0x1.0p-24f;
                float jy = ((h >>> 16) & 0xFFFFFF) * 0x1.0p-24f;
                float dx = ox + jx - fx;
                float dy = oy + jy - fy;
                best = Math.min(best, dx * dx + dy * dy);
            }
        }
        float f1 = (float) Math.sqrt(best);
        return clamp(2f * Math.min(f1, 1f) - 1f);
    }

    /**
     * Fractal-Brownian-Motion: Summe von {@code octaves} Oktaven, normiert auf die Amplitudensumme.
     *
     * @param basis Basis-Noise
     * @param seed Seed (jede Oktave erhält einen abgeleiteten Seed)
     * @param x Koordinate X
     * @param y Koordinate Y
     * @param octaves Oktaven (&ge; 1)
     * @param lacunarity Frequenzfaktor je Oktave (typisch 2)
     * @param gain Amplitudenfaktor je Oktave (typisch 0,5)
     * @return Wert in {@code [-1, 1]}
     * @throws IllegalArgumentException bei {@code octaves < 1}
     */
    public static float fbm(Basis basis, long seed, double x, double y, int octaves, double lacunarity,
                            float gain) {
        checkOctaves(octaves);
        float sum = 0f;
        float amp = 1f;
        float norm = 0f;
        double freq = 1.0;
        for (int o = 0; o < octaves; o++) {
            sum += amp * evaluate(basis, seed + o, x * freq, y * freq);
            norm += amp;
            amp *= gain;
            freq *= lacunarity;
        }
        return clamp(sum / norm);
    }

    /**
     * Ridged-Multifractal (Musgrave): Oktaven aus {@code (1 − |n|)²}, gewichtet mit dem vorigen Signal, normiert
     * und auf {@code [-1, 1]} abgebildet.
     *
     * @param basis Basis-Noise
     * @param seed Seed
     * @param x Koordinate X
     * @param y Koordinate Y
     * @param octaves Oktaven (&ge; 1)
     * @param lacunarity Frequenzfaktor je Oktave
     * @param gain Amplitudenfaktor je Oktave
     * @return Wert in {@code [-1, 1]}
     * @throws IllegalArgumentException bei {@code octaves < 1}
     */
    public static float ridged(Basis basis, long seed, double x, double y, int octaves, double lacunarity,
                               float gain) {
        checkOctaves(octaves);
        float sum = 0f;
        float amp = 1f;
        float norm = 0f;
        float weight = 1f;
        double freq = 1.0;
        for (int o = 0; o < octaves; o++) {
            float signal = 1f - Math.abs(evaluate(basis, seed + o, x * freq, y * freq));
            signal *= signal * weight;
            weight = Math.min(1f, Math.max(0f, signal * 2f));
            sum += amp * signal;
            norm += amp;
            amp *= gain;
            freq *= lacunarity;
        }
        return clamp(2f * (sum / norm) - 1f);
    }

    /**
     * Domain-Warping: verschiebt die Koordinate um ein FBM-Vektorfeld der Stärke {@code strength} und wertet dort
     * FBM aus ({@code f(p + strength · (fbm₁(p), fbm₂(p)))}).
     *
     * @param basis Basis-Noise
     * @param seed Seed
     * @param x Koordinate X
     * @param y Koordinate Y
     * @param octaves Oktaven (&ge; 1)
     * @param strength Verschiebungsstärke in Koordinateneinheiten
     * @return Wert in {@code [-1, 1]}
     * @throws IllegalArgumentException bei {@code octaves < 1}
     */
    public static float domainWarp(Basis basis, long seed, double x, double y, int octaves, float strength) {
        double wx = x + strength * fbm(basis, seed ^ 0x5DEECE66DL, x, y, octaves, 2.0, 0.5f);
        double wy = y + strength * fbm(basis, seed ^ 0xB5297A4DL, x + 5.2, y + 1.3, octaves, 2.0, 0.5f);
        return fbm(basis, seed, wx, wy, octaves, 2.0, 0.5f);
    }

    /**
     * Füllt ein Raster {@code out[row * width + col]} mit {@code basis(seed, x0 + col·step, y0 + row·step)},
     * parallel in Chunks von {@link SimdParallelForBatcher#chunkSize()} Samples (ein Basisaufruf pro Sample, keine
     * Allokation im Kern).
     *
     * @param basis Basis-Noise
     * @param seed Seed
     * @param out Ausgabe (Länge &ge; {@code width·height})
     * @param width Spalten
     * @param height Zeilen
     * @param x0 Startkoordinate X
     * @param y0 Startkoordinate Y
     * @param step Abstand zwischen Samples
     * @param batcher Parallel-For-Batcher
     * @throws IllegalArgumentException bei negativer Größe, mehr als {@code Integer.MAX_VALUE} Samples oder zu
     *         kleinem Ausgabepuffer
     */
    public static void fill(Basis basis, long seed, float[] out, int width, int height, double x0, double y0,
                            double step, SimdParallelForBatcher batcher) {
        if (width < 0 || height < 0 || (long) width * height > Integer.MAX_VALUE
                || out.length < (long) width * height) {
            throw new IllegalArgumentException("output too small for " + width + "x" + height);
        }
        if (width == 0) {
            return;
        }
        batcher.forEachChunk(width * height, (from, to) -> {
            int i = from;
            while (i < to) {
                int row = i / width;
                int col = i - row * width;
                int end = Math.min(to, (row + 1) * width);
                fillSegment(basis, seed, out, i, col, end - i, x0, y0 + row * step, step);
                i = end;
            }
        });
    }

    /** Ein Zeilenabschnitt; der Typ-Switch steht außerhalb der Sample-Schleife, damit jede Schleife monomorph ist. */
    private static void fillSegment(Basis basis, long seed, float[] out, int base, int col0, int n, double x0,
                                    double y, double step) {
        switch (basis) {
            case VALUE -> {
                for (int k = 0; k < n; k++) {
                    out[base + k] = value2(seed, x0 + (col0 + k) * step, y);
                }
            }
            case PERLIN -> {
                for (int k = 0; k < n; k++) {
                    out[base + k] = perlin2(seed, x0 + (col0 + k) * step, y);
                }
            }
            case OPEN_SIMPLEX2 -> {
                for (int k = 0; k < n; k++) {
                    out[base + k] = openSimplex2(seed, x0 + (col0 + k) * step, y);
                }
            }
            case WORLEY -> {
                for (int k = 0; k < n; k++) {
                    out[base + k] = worley2(seed, x0 + (col0 + k) * step, y);
                }
            }
            default -> throw new IllegalArgumentException("unknown basis " + basis);
        }
    }

    private static float grad(long seed, long xsvp, long ysvp, float dx, float dy) {
        long hash = seed ^ xsvp ^ ysvp;
        hash *= HASH_MULTIPLIER;
        hash ^= hash >> (64 - N_GRADS_EXPONENT + 1);
        int gi = (int) hash & ((N_GRADS - 1) << 1);
        return GRADIENTS_2D[gi] * dx + GRADIENTS_2D[gi | 1] * dy;
    }

    private static float unitGrad(long seed, long px, long py, float dx, float dy) {
        long hash = (seed ^ px ^ py) * HASH_MULTIPLIER;
        hash ^= hash >> (64 - N_GRADS_EXPONENT + 1);
        int gi = (int) hash & ((N_GRADS - 1) << 1);
        return UNIT_GRADIENTS[gi] * dx + UNIT_GRADIENTS[gi | 1] * dy;
    }

    private static float latticeValue(long seed, long px, long py) {
        long h = hash(seed, px, py);
        return ((h >>> 40) * 0x1.0p-24f) * 2f - 1f;
    }

    private static long hash(long seed, long px, long py) {
        return SplitMix64.mix64((seed ^ px ^ py) * HASH_MULTIPLIER);
    }

    private static float fade(float t) {
        return t * t * t * (t * (t * 6f - 15f) + 10f);
    }

    private static int fastFloor(double v) {
        int i = (int) v;
        return v < i ? i - 1 : i;
    }

    private static float clamp(float v) {
        return Math.max(-1f, Math.min(1f, v));
    }

    private static void checkOctaves(int octaves) {
        if (octaves < 1) {
            throw new IllegalArgumentException("octaves must be >= 1: " + octaves);
        }
    }
}
