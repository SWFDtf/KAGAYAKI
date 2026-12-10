package de.swfdtf.graphics;

/**
 * CPU-Referenz des Light-Probe-Bakens ({@code #3850}): projiziert die Strahldichte einer {@link LightProbeScene}
 * über Fibonacci-Richtungen auf L2-Spherical-Harmonics. Der GPU-Pfad {@link LightProbeGlBaker} verwendet dieselben
 * Richtungen und Formeln.
 */
public final class LightProbeBaker {

    /** Standard-Strahlenzahl je Probe. */
    public static final int DEFAULT_DIRECTIONS = 512;

    /** Goldener Winkel in Radiant. */
    public static final double GOLDEN_ANGLE = 2.399963229728653;

    private LightProbeBaker() {
    }

    /**
     * Fibonacci-Richtung {@code i} von {@code n} auf der Einheitskugel.
     *
     * @param i Index {@code 0 ≤ i < n}
     * @param n Gesamtzahl
     * @return normierte Richtung {@code [x, y, z]}
     */
    public static double[] direction(int i, int n) {
        double y = 1.0 - (i + 0.5) * 2.0 / n;
        double r = Math.sqrt(Math.max(0.0, 1.0 - y * y));
        double phi = i * GOLDEN_ANGLE;
        return new double[]{Math.cos(phi) * r, y, Math.sin(phi) * r};
    }

    /**
     * Reelle SH-Basis bis L2 (Reihenfolge {@code Y00, Y1-1, Y10, Y11, Y2-2, Y2-1, Y20, Y21, Y22}).
     *
     * @param x Richtung X (normiert)
     * @param y Richtung Y
     * @param z Richtung Z
     * @return 9 Basiswerte
     */
    public static double[] basis(double x, double y, double z) {
        return new double[]{0.282095, 0.488603 * y, 0.488603 * z, 0.488603 * x, 1.092548 * x * y,
            1.092548 * y * z, 0.315392 * (3.0 * z * z - 1.0), 1.092548 * x * z, 0.546274 * (x * x - y * y)};
    }

    /**
     * Backt eine einzelne Probe.
     *
     * @param scene      Szene
     * @param x          Probenposition X
     * @param y          Probenposition Y
     * @param z          Probenposition Z
     * @param directions Strahlenzahl
     * @return 27 Koeffizienten ({@code coefficient · 3 + channel})
     */
    public static double[] bakeProbe(LightProbeScene scene, double x, double y, double z, int directions) {
        double[] sh = new double[LightProbeGrid.STRIDE];
        double weight = 4.0 * Math.PI / directions;
        for (int i = 0; i < directions; i++) {
            double[] d = direction(i, directions);
            double[] rad = scene.radiance(x, y, z, d[0], d[1], d[2]);
            double[] basis = basis(d[0], d[1], d[2]);
            for (int c = 0; c < LightProbeGrid.COEFFS; c++) {
                for (int ch = 0; ch < 3; ch++) {
                    sh[c * 3 + ch] += rad[ch] * basis[c] * weight;
                }
            }
        }
        return sh;
    }

    /**
     * Backt das gesamte Gitter auf der CPU; Probes in Geometrie werden aufgefüllt.
     *
     * @param grid       Gitter
     * @param scene      Szene
     * @param directions Strahlenzahl je Probe
     */
    public static void bake(LightProbeGrid grid, LightProbeScene scene, int directions) {
        for (int idx = 0; idx < grid.probeCount(); idx++) {
            double[] p = grid.position(idx);
            if (scene.isSolid(p[0], p[1], p[2])) {
                grid.markInvalid(idx);
            } else {
                grid.setProbe(idx, bakeProbe(scene, p[0], p[1], p[2], directions));
            }
        }
        grid.fillInvalid();
    }
}
