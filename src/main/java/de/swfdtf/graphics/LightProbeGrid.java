package de.swfdtf.graphics;

/**
 * Regelmäßiges Gitter von L2-Spherical-Harmonics-Light-Probes über einer Welt-Zelle ({@code #3850}).
 *
 * <p>Je Probe stehen 9 SH-Koeffizienten à RGB (Layout {@code probe * 27 + coefficient * 3 + channel}) im
 * {@link #coefficients()}-Feld. Die Probes werden automatisch zellzentriert über die Zelle verteilt
 * ({@link #forCell}); Probes in fester Geometrie bleiben {@linkplain #isValid ungültig} und werden mit
 * {@link #fillInvalid()} aus gültigen Nachbarn aufgefüllt, damit beim Durchlaufen keine schwarzen Löcher entstehen.
 * {@link #diffuse} interpoliert trilinear und faltet mit dem Cosinus-Kernel.</p>
 */
public final class LightProbeGrid {

    /** SH-Koeffizienten je Probe (L2). */
    public static final int COEFFS = 9;

    /** Floats je Probe ({@code 9 × RGB}). */
    public static final int STRIDE = COEFFS * 3;

    private static final double[] COSINE = {Math.PI, 2 * Math.PI / 3, 2 * Math.PI / 3, 2 * Math.PI / 3,
        Math.PI / 4, Math.PI / 4, Math.PI / 4, Math.PI / 4, Math.PI / 4};

    private final double originX;
    private final double originY;
    private final double originZ;
    private final double spacingX;
    private final double spacingY;
    private final double spacingZ;
    private final int countX;
    private final int countY;
    private final int countZ;
    private final float[] coefficients;
    private final boolean[] valid;

    /**
     * Erzeugt ein Gitter mit expliziten Abständen.
     *
     * @param originX  Position der Probe {@code (0,0,0)} X
     * @param originY  Position der Probe {@code (0,0,0)} Y
     * @param originZ  Position der Probe {@code (0,0,0)} Z
     * @param spacingX Abstand in X
     * @param spacingY Abstand in Y
     * @param spacingZ Abstand in Z
     * @param countX   Probes in X
     * @param countY   Probes in Y
     * @param countZ   Probes in Z
     * @throws IllegalArgumentException wenn eine Anzahl {@code < 1} oder ein Abstand {@code <= 0} ist
     */
    public LightProbeGrid(double originX, double originY, double originZ, double spacingX, double spacingY,
                          double spacingZ, int countX, int countY, int countZ) {
        if (countX < 1 || countY < 1 || countZ < 1 || spacingX <= 0 || spacingY <= 0 || spacingZ <= 0) {
            throw new IllegalArgumentException("Anzahl >= 1 und Abstand > 0 erforderlich");
        }
        this.originX = originX;
        this.originY = originY;
        this.originZ = originZ;
        this.spacingX = spacingX;
        this.spacingY = spacingY;
        this.spacingZ = spacingZ;
        this.countX = countX;
        this.countY = countY;
        this.countZ = countZ;
        this.coefficients = new float[countX * countY * countZ * STRIDE];
        this.valid = new boolean[countX * countY * countZ];
    }

    /**
     * Platziert Probes automatisch zellzentriert in einer Welt-Zelle.
     *
     * @param minX   Zelle: kleinste X-Koordinate
     * @param minY   Zelle: kleinste Y-Koordinate
     * @param minZ   Zelle: kleinste Z-Koordinate
     * @param maxX   Zelle: größte X-Koordinate
     * @param maxY   Zelle: größte Y-Koordinate
     * @param maxZ   Zelle: größte Z-Koordinate
     * @param countX Probes in X
     * @param countY Probes in Y
     * @param countZ Probes in Z
     * @return Gitter (noch ungebacken)
     */
    public static LightProbeGrid forCell(double minX, double minY, double minZ, double maxX, double maxY,
                                         double maxZ, int countX, int countY, int countZ) {
        double sx = (maxX - minX) / countX;
        double sy = (maxY - minY) / countY;
        double sz = (maxZ - minZ) / countZ;
        return new LightProbeGrid(minX + sx / 2, minY + sy / 2, minZ + sz / 2, sx, sy, sz, countX, countY, countZ);
    }

    /**
     * Probes in X.
     *
     * @return Anzahl
     */
    public int countX() {
        return countX;
    }

    /**
     * Probes in Y.
     *
     * @return Anzahl
     */
    public int countY() {
        return countY;
    }

    /**
     * Probes in Z.
     *
     * @return Anzahl
     */
    public int countZ() {
        return countZ;
    }

    /**
     * Gesamtzahl der Probes.
     *
     * @return {@code countX · countY · countZ}
     */
    public int probeCount() {
        return valid.length;
    }

    /**
     * Linearer Index einer Probe.
     *
     * @param i X-Index
     * @param j Y-Index
     * @param k Z-Index
     * @return Index ({@code (k · countY + j) · countX + i})
     */
    public int index(int i, int j, int k) {
        return (k * countY + j) * countX + i;
    }

    /**
     * Weltposition einer Probe.
     *
     * @param index linearer Index
     * @return {@code [x, y, z]}
     */
    public double[] position(int index) {
        int i = index % countX;
        int j = index / countX % countY;
        int k = index / (countX * countY);
        return new double[]{originX + i * spacingX, originY + j * spacingY, originZ + k * spacingZ};
    }

    /**
     * Rohdaten der SH-Koeffizienten (Layout {@code probe · 27 + coefficient · 3 + channel}).
     *
     * @return Feld (direkt, nicht kopiert)
     */
    public float[] coefficients() {
        return coefficients;
    }

    /**
     * Setzt die 27 Koeffizienten einer Probe und markiert sie als gültig.
     *
     * @param index linearer Index
     * @param sh27  Koeffizienten ({@code 9 × RGB})
     */
    public void setProbe(int index, double[] sh27) {
        for (int i = 0; i < STRIDE; i++) {
            coefficients[index * STRIDE + i] = (float) sh27[i];
        }
        valid[index] = true;
    }

    /**
     * Markiert eine Probe als ungültig (liegt in Geometrie).
     *
     * @param index linearer Index
     */
    public void markInvalid(int index) {
        valid[index] = false;
    }

    /**
     * Gibt an, ob eine Probe gebacken und gültig ist.
     *
     * @param index linearer Index
     * @return {@code true}, wenn gültig
     */
    public boolean isValid(int index) {
        return valid[index];
    }

    /**
     * Füllt ungültige Probes schichtweise mit dem Mittel ihrer bereits gültigen Nachbarn (6er-Nachbarschaft).
     *
     * @return Anzahl aufgefüllter Probes
     * @throws IllegalStateException wenn keine einzige Probe gültig ist
     */
    public int fillInvalid() {
        int filled = 0;
        int remaining = 0;
        for (boolean v : valid) {
            remaining += v ? 0 : 1;
        }
        if (remaining == valid.length) {
            throw new IllegalStateException("keine gültige Probe zum Auffüllen");
        }
        int[][] dirs = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
        while (remaining > 0) {
            boolean[] next = valid.clone();
            int before = remaining;
            for (int k = 0; k < countZ; k++) {
                for (int j = 0; j < countY; j++) {
                    for (int i = 0; i < countX; i++) {
                        int idx = index(i, j, k);
                        if (valid[idx]) {
                            continue;
                        }
                        double[] sum = new double[STRIDE];
                        int n = 0;
                        for (int[] d : dirs) {
                            int a = i + d[0];
                            int b = j + d[1];
                            int c = k + d[2];
                            if (a < 0 || b < 0 || c < 0 || a >= countX || b >= countY || c >= countZ
                                    || !valid[index(a, b, c)]) {
                                continue;
                            }
                            for (int e = 0; e < STRIDE; e++) {
                                sum[e] += coefficients[index(a, b, c) * STRIDE + e];
                            }
                            n++;
                        }
                        if (n > 0) {
                            for (int e = 0; e < STRIDE; e++) {
                                coefficients[idx * STRIDE + e] = (float) (sum[e] / n);
                            }
                            next[idx] = true;
                            remaining--;
                            filled++;
                        }
                    }
                }
            }
            System.arraycopy(next, 0, valid, 0, valid.length);
            if (remaining == before) {
                break;
            }
        }
        return filled;
    }

    /**
     * Diffuse Beleuchtung (Irradiance / π, je Kanal {@code >= 0}) an einer Position für eine Flächennormale; die
     * Koeffizienten werden trilinear interpoliert und mit dem Cosinus-Kernel gefaltet.
     *
     * @param x  Position X
     * @param y  Position Y
     * @param z  Position Z
     * @param nx Normale X (normiert)
     * @param ny Normale Y
     * @param nz Normale Z
     * @return RGB
     */
    public double[] diffuse(double x, double y, double z, double nx, double ny, double nz) {
        double gx = clamp((x - originX) / spacingX, countX - 1);
        double gy = clamp((y - originY) / spacingY, countY - 1);
        double gz = clamp((z - originZ) / spacingZ, countZ - 1);
        int i0 = Math.min((int) gx, Math.max(countX - 2, 0));
        int j0 = Math.min((int) gy, Math.max(countY - 2, 0));
        int k0 = Math.min((int) gz, Math.max(countZ - 2, 0));
        double fx = gx - i0;
        double fy = gy - j0;
        double fz = gz - k0;
        double[] sh = new double[STRIDE];
        for (int dk = 0; dk < 2; dk++) {
            for (int dj = 0; dj < 2; dj++) {
                for (int di = 0; di < 2; di++) {
                    int a = Math.min(i0 + di, countX - 1);
                    int b = Math.min(j0 + dj, countY - 1);
                    int c = Math.min(k0 + dk, countZ - 1);
                    double w = (di == 0 ? 1 - fx : fx) * (dj == 0 ? 1 - fy : fy) * (dk == 0 ? 1 - fz : fz);
                    int base = index(a, b, c) * STRIDE;
                    for (int e = 0; e < STRIDE; e++) {
                        sh[e] += w * coefficients[base + e];
                    }
                }
            }
        }
        double[] basis = LightProbeBaker.basis(nx, ny, nz);
        double[] out = new double[3];
        for (int c = 0; c < COEFFS; c++) {
            for (int ch = 0; ch < 3; ch++) {
                out[ch] += COSINE[c] * basis[c] * sh[c * 3 + ch];
            }
        }
        for (int ch = 0; ch < 3; ch++) {
            out[ch] = Math.max(out[ch] / Math.PI, 0.0);
        }
        return out;
    }

    private static double clamp(double v, double max) {
        return Math.max(0.0, Math.min(v, max));
    }
}
