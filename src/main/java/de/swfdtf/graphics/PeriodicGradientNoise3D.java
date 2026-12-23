package de.swfdtf.graphics;

/**
 * Periodisches 3D-Gradientrauschen für driftende Nebeldichte im Froxel-Volumen ({@code #1759}).
 *
 * <p>Das Gitter wird auf jeder Achse mit der Periode {@code P} umgebrochen. Dadurch ist {@code f(x + P) = f(x)}
 * ohne Schnittkante im Volumen, und die Kurve bleibt an den Gitterrändern stetig. Ein Drift entlang der
 * z-Achse wird über eine Phase in {@code [0, 1)} gesteuert: Die Phase verschiebt z um {@code phase · P}, bei Phase
 * 1 ist das Ergebnis wieder das von Phase 0. Die Anbindung an die Injektion in {@link FroxelVolumetricFog}
 * fehlt in diesem Paket.
 */
public final class PeriodicGradientNoise3D {

    private static final double[][] GRADIENTS = {
        {1, 1, 0}, {-1, 1, 0}, {1, -1, 0}, {-1, -1, 0},
        {1, 0, 1}, {-1, 0, 1}, {1, 0, -1}, {-1, 0, -1},
        {0, 1, 1}, {0, -1, 1}, {0, 1, -1}, {0, -1, -1},
    };

    private final int period;
    private final long seed;

    /**
     * Erzeugt ein periodisches Rauschfeld.
     *
     * @param period Periode des Gitters auf jeder Achse, größer oder gleich 2
     * @param seed   Seed für die Gradienten
     * @throws IllegalArgumentException bei einer Periode kleiner 2
     */
    public PeriodicGradientNoise3D(int period, long seed) {
        if (period < 2) {
            throw new IllegalArgumentException("Periode muss >= 2 sein: " + period);
        }
        this.period = period;
        this.seed = seed;
    }

    /**
     * Rauschwert an einem Punkt, ungefähr im Bereich {@code [-1, 1]}.
     *
     * @param x x-Koordinate
     * @param y y-Koordinate
     * @param z z-Koordinate
     * @return periodischer Rauschwert
     */
    public double noise(double x, double y, double z) {
        double fx = Math.floor(x);
        double fy = Math.floor(y);
        double fz = Math.floor(z);
        int x0 = Math.floorMod((long) fx, period);
        int y0 = Math.floorMod((long) fy, period);
        int z0 = Math.floorMod((long) fz, period);
        int x1 = (x0 + 1) % period;
        int y1 = (y0 + 1) % period;
        int z1 = (z0 + 1) % period;
        double dx = x - fx;
        double dy = y - fy;
        double dz = z - fz;
        double u = fade(dx);
        double v = fade(dy);
        double w = fade(dz);

        double n000 = dot(x0, y0, z0, dx, dy, dz);
        double n100 = dot(x1, y0, z0, dx - 1, dy, dz);
        double n010 = dot(x0, y1, z0, dx, dy - 1, dz);
        double n110 = dot(x1, y1, z0, dx - 1, dy - 1, dz);
        double n001 = dot(x0, y0, z1, dx, dy, dz - 1);
        double n101 = dot(x1, y0, z1, dx - 1, dy, dz - 1);
        double n011 = dot(x0, y1, z1, dx, dy - 1, dz - 1);
        double n111 = dot(x1, y1, z1, dx - 1, dy - 1, dz - 1);

        double a = lerp(n000, n100, u);
        double b = lerp(n010, n110, u);
        double c = lerp(n001, n101, u);
        double d = lerp(n011, n111, u);
        return lerp(lerp(a, b, v), lerp(c, d, v), w);
    }

    /**
     * Rauschen mit Drift entlang z. Die Phase läuft von 0 bis 1 und schließt sich nahtlos.
     *
     * @param x     x-Koordinate
     * @param y     y-Koordinate
     * @param z     z-Koordinate
     * @param phase Phase in {@code [0, 1)}, Schleife über die Periode
     * @return periodischer Rauschwert
     */
    public double driftingNoise(double x, double y, double z, double phase) {
        return noise(x, y, z + phase * period);
    }

    private double dot(int ix, int iy, int iz, double dx, double dy, double dz) {
        long h = seed ^ (ix * 0x9E3779B97F4A7C15L) ^ (iy * 0xC2B2AE3D27D4EB4FL) ^ (iz * 0x165667B19E3779F9L);
        h ^= h >>> 33;
        h *= 0xFF51AFD7ED558CCDL;
        h ^= h >>> 33;
        int idx = (int) Math.floorMod(h, (long) GRADIENTS.length);
        double[] g = GRADIENTS[idx];
        return g[0] * dx + g[1] * dy + g[2] * dz;
    }

    private static double fade(double t) {
        return t * t * t * (t * (t * 6.0 - 15.0) + 10.0);
    }

    private static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }
}
