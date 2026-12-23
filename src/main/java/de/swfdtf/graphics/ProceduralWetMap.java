package de.swfdtf.graphics;

/**
 * Prozeduraler Pfützen- und Nass-Normal-Generator ({@code #1574}).
 *
 * <p>Erzeugt aus periodischem Wertrauschen eine Höhenkarte und leitet daraus eine Normal-Map im Format {@code ARGB}
 * mit Alpha 255 ab. Die Höhenfunktion ist auf beiden Achsen periodisch, daher schließen gegenüberliegende Kanten
 * nahtlos. Flache Pfützenbereiche erhalten die Normale {@code (0, 0, 1)}.
 */
public final class ProceduralWetMap {

    private static final int CELLS = 8;
    private static final double PUDDLE_THRESHOLD = 0.62;

    private ProceduralWetMap() {
    }

    /**
     * Erzeugt eine kachelbare Normal-Map.
     *
     * @param width Breite in Pixeln, positiv
     * @param height Höhe in Pixeln, positiv
     * @param seed Startwert des Rauschens
     * @param strength Stärke der Höhenänderung, nicht negativ
     * @return Pixel als {@code ARGB}, zeilenweise von oben nach unten
     */
    public static int[] normalMap(int width, int height, long seed, double strength) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Größe muss positiv sein");
        }
        if (strength < 0.0) {
            throw new IllegalArgumentException("strength darf nicht negativ sein");
        }
        int[] out = new int[width * height];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int xl = (x - 1 + width) % width;
                int xr = (x + 1) % width;
                int yu = (y - 1 + height) % height;
                int yd = (y + 1) % height;
                double dhdx = (heightAt(xr, y, width, height, seed) - heightAt(xl, y, width, height, seed)) / 2.0;
                double dhdy = (heightAt(x, yd, width, height, seed) - heightAt(x, yu, width, height, seed)) / 2.0;
                double nx;
                double ny;
                double nz;
                if (isPuddle(x, y, width, height, seed)) {
                    nx = 0.0;
                    ny = 0.0;
                    nz = 1.0;
                } else {
                    nx = -strength * dhdx;
                    ny = -strength * dhdy;
                    nz = 1.0;
                }
                double len = Math.sqrt(nx * nx + ny * ny + nz * nz);
                out[y * width + x] = encode(nx / len, ny / len, nz / len);
            }
        }
        return out;
    }

    private static boolean isPuddle(int x, int y, int width, int height, long seed) {
        double u = (double) x * CELLS / width / 2.0;
        double v = (double) y * CELLS / height / 2.0;
        return valueNoise(u, v, CELLS / 2, seed + 3) > PUDDLE_THRESHOLD;
    }

    private static double heightAt(int x, int y, int width, int height, long seed) {
        double u = (double) x * CELLS / width;
        double v = (double) y * CELLS / height;
        return 0.6 * valueNoise(u, v, CELLS, seed)
                + 0.3 * valueNoise(2.0 * u, 2.0 * v, 2 * CELLS, seed + 1)
                + 0.1 * valueNoise(4.0 * u, 4.0 * v, 4 * CELLS, seed + 2);
    }

    private static double valueNoise(double u, double v, int period, long seed) {
        int iu = (int) Math.floor(u);
        int iv = (int) Math.floor(v);
        double fu = u - iu;
        double fv = v - iv;
        double su = fu * fu * (3.0 - 2.0 * fu);
        double sv = fv * fv * (3.0 - 2.0 * fv);
        int x0 = Math.floorMod(iu, period);
        int x1 = Math.floorMod(iu + 1, period);
        int y0 = Math.floorMod(iv, period);
        int y1 = Math.floorMod(iv + 1, period);
        double a = lattice(x0, y0, seed);
        double b = lattice(x1, y0, seed);
        double c = lattice(x0, y1, seed);
        double d = lattice(x1, y1, seed);
        double top = a + (b - a) * su;
        double bottom = c + (d - c) * su;
        return top + (bottom - top) * sv;
    }

    private static double lattice(int ix, int iy, long seed) {
        long h = seed * 0x9E3779B97F4A7C15L ^ ix * 0xC2B2AE3D27D4EB4FL ^ iy * 0x165667B19E3779F9L;
        h ^= h >>> 33;
        h *= 0xFF51AFD7ED558CCDL;
        h ^= h >>> 33;
        h *= 0xC4CEB9FE1A85EC53L;
        h ^= h >>> 33;
        return (h >>> 11) * 0x1.0p-53;
    }

    private static int encode(double nx, double ny, double nz) {
        int r = channel(nx);
        int g = channel(ny);
        int b = channel(nz);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private static int channel(double value) {
        return (int) Math.round((value * 0.5 + 0.5) * 255.0);
    }
}
