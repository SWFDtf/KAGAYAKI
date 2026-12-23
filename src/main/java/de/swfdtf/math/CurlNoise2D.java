package de.swfdtf.math;

/**
 * Divergenzfreie 2D-Strömungsfelder aus Gradientenrauschen per Curl-Operator ({@code #1105}).
 *
 * <p>Ein skalares Potential {@code ψ} aus seeded Perlin-Gradientenrauschen liefert das Feld
 * {@code u = (∂ψ/∂y, −∂ψ/∂x)}. Die Ableitungen sind zentrale Differenzen; deren gemischte Ableitungen kommutieren,
 * daher ist die Divergenz des Feldes bis auf Rundung null. Simplex- und Worley-Rauschen sind hier nicht umgesetzt.</p>
 */
public final class CurlNoise2D {

    private static final double STEP = 1e-4;
    private static final int[] GRAD_X = {1, -1, 1, -1, 1, -1, 1, -1, 0, 0, 0, 0};
    private static final int[] GRAD_Y = {1, 1, -1, -1, 0, 0, 0, 0, 1, -1, 1, -1};

    private final int[] perm = new int[512];

    /**
     * Erzeugt ein deterministisches Potential für den Seed.
     *
     * @param seed Seed; gleicher Seed liefert identisches Feld
     */
    public CurlNoise2D(long seed) {
        int[] base = new int[256];
        for (int i = 0; i < 256; i++) {
            base[i] = i;
        }
        SplitMix64 rng = new SplitMix64(seed);
        for (int i = 255; i > 0; i--) {
            int j = (int) Math.floorMod(rng.nextLong(), (long) i + 1L);
            int tmp = base[i];
            base[i] = base[j];
            base[j] = tmp;
        }
        for (int i = 0; i < 512; i++) {
            perm[i] = base[i & 255];
        }
    }

    /**
     * Gradientenrauschen {@code ψ(x, y)} (ungefähr in {@code [-1, 1]}).
     *
     * @param x x-Koordinate
     * @param y y-Koordinate
     * @return Rauschwert
     */
    public double noise(double x, double y) {
        int xi = (int) Math.floor(x);
        int yi = (int) Math.floor(y);
        double xf = x - xi;
        double yf = y - yi;
        int xa = xi & 255;
        int ya = yi & 255;
        double u = fade(xf);
        double v = fade(yf);
        double n00 = grad(perm[perm[xa] + ya], xf, yf);
        double n10 = grad(perm[perm[xa + 1] + ya], xf - 1.0, yf);
        double n01 = grad(perm[perm[xa] + ya + 1], xf, yf - 1.0);
        double n11 = grad(perm[perm[xa + 1] + ya + 1], xf - 1.0, yf - 1.0);
        double nx0 = lerp(u, n00, n10);
        double nx1 = lerp(u, n01, n11);
        return lerp(v, nx0, nx1);
    }

    /**
     * Divergenzfreies Strömungsfeld {@code (∂ψ/∂y, −∂ψ/∂x)}.
     *
     * @param x   x-Koordinate
     * @param y   y-Koordinate
     * @param out Ziel {@code {u, v}}
     * @return {@code out}
     */
    public double[] curl(double x, double y, double[] out) {
        out[0] = (noise(x, y + STEP) - noise(x, y - STEP)) / (2.0 * STEP);
        out[1] = -(noise(x + STEP, y) - noise(x - STEP, y)) / (2.0 * STEP);
        return out;
    }

    private static double fade(double t) {
        return t * t * t * (t * (t * 6.0 - 15.0) + 10.0);
    }

    private static double lerp(double t, double a, double b) {
        return a + t * (b - a);
    }

    private static double grad(int hash, double x, double y) {
        int h = hash % GRAD_X.length;
        return GRAD_X[h] * x + GRAD_Y[h] * y;
    }
}
