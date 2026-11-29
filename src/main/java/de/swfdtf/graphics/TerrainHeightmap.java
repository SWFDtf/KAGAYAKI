package de.swfdtf.graphics;

import java.util.Arrays;

/**
 * Regelmäßige Höhenkarte für Terrain ({@code #3825}, {@code #3827}): {@code samplesX × samplesZ} Höhenwerte als
 * {@code float} im Abstand {@code spacing}, Sample {@code (0, 0)} liegt im Weltursprung. Bietet bilineares Abtasten
 * (exakt auf Gitterpunkten), rechteckiges Lesen/Schreiben für Editor-Deltas und einen Inhalts-Hash.
 */
public final class TerrainHeightmap {

    private final int samplesX;
    private final int samplesZ;
    private final double spacing;
    private final float[] heights;

    /**
     * Erzeugt eine flache Höhenkarte (alle Höhen {@code 0}).
     *
     * @param samplesX Samples entlang X ({@code >= 2})
     * @param samplesZ Samples entlang Z ({@code >= 2})
     * @param spacing  Abstand benachbarter Samples ({@code > 0})
     * @throws IllegalArgumentException bei ungültigen Maßen
     */
    public TerrainHeightmap(int samplesX, int samplesZ, double spacing) {
        if (samplesX < 2 || samplesZ < 2 || !(spacing > 0.0)) {
            throw new IllegalArgumentException("ungültige Höhenkartenmaße");
        }
        this.samplesX = samplesX;
        this.samplesZ = samplesZ;
        this.spacing = spacing;
        this.heights = new float[Math.multiplyExact(samplesX, samplesZ)];
    }

    /**
     * Samples entlang X.
     *
     * @return Anzahl
     */
    public int samplesX() {
        return samplesX;
    }

    /**
     * Samples entlang Z.
     *
     * @return Anzahl
     */
    public int samplesZ() {
        return samplesZ;
    }

    /**
     * Sample-Abstand.
     *
     * @return Abstand in Welteinheiten
     */
    public double spacing() {
        return spacing;
    }

    private int index(int ix, int iz) {
        if (ix < 0 || iz < 0 || ix >= samplesX || iz >= samplesZ) {
            throw new IndexOutOfBoundsException("Sample außerhalb: " + ix + "," + iz);
        }
        return iz * samplesX + ix;
    }

    /**
     * Höhe eines Samples.
     *
     * @param ix Index X
     * @param iz Index Z
     * @return Höhe
     */
    public float height(int ix, int iz) {
        return heights[index(ix, iz)];
    }

    /**
     * Setzt die Höhe eines Samples.
     *
     * @param ix     Index X
     * @param iz     Index Z
     * @param height Höhe (endlich)
     */
    public void setHeight(int ix, int iz, float height) {
        if (!Float.isFinite(height)) {
            throw new IllegalArgumentException("Höhe muss endlich sein");
        }
        heights[index(ix, iz)] = height;
    }

    /**
     * Bilinear abgetastete Höhe an einer Weltposition (außerhalb auf den Rand geklemmt). Auf Gitterpunkten ist das
     * Ergebnis exakt der Sample-Wert.
     *
     * @param x Welt X
     * @param z Welt Z
     * @return Höhe
     */
    public double sample(double x, double z) {
        double gx = Math.max(0.0, Math.min(samplesX - 1.0, x / spacing));
        double gz = Math.max(0.0, Math.min(samplesZ - 1.0, z / spacing));
        int x0 = Math.min((int) gx, samplesX - 2);
        int z0 = Math.min((int) gz, samplesZ - 2);
        double fx = gx - x0;
        double fz = gz - z0;
        int o = z0 * samplesX + x0;
        double h00 = heights[o];
        double h10 = heights[o + 1];
        double h01 = heights[o + samplesX];
        double h11 = heights[o + samplesX + 1];
        double a = h00 + (h10 - h00) * fx;
        double b = h01 + (h11 - h01) * fx;
        return a + (b - a) * fz;
    }

    /**
     * Minimum und Maximum der Samples im Rechteck {@code [x0, x1] × [z0, z1]} (inklusive).
     *
     * @param x0 erster Index X
     * @param z0 erster Index Z
     * @param x1 letzter Index X
     * @param z1 letzter Index Z
     * @return {@code {min, max}}
     */
    public float[] minMax(int x0, int z0, int x1, int z1) {
        index(x0, z0);
        index(x1, z1);
        float min = Float.POSITIVE_INFINITY;
        float max = Float.NEGATIVE_INFINITY;
        for (int z = z0; z <= z1; z++) {
            int row = z * samplesX;
            for (int x = x0; x <= x1; x++) {
                float h = heights[row + x];
                min = Math.min(min, h);
                max = Math.max(max, h);
            }
        }
        return new float[] {min, max};
    }

    /**
     * Liest ein Rechteck zeilenweise.
     *
     * @param x0  erster Index X
     * @param z0  erster Index Z
     * @param w   Breite in Samples
     * @param h   Höhe in Samples
     * @param out Ziel der Länge {@code >= w * h}
     */
    public void readRect(int x0, int z0, int w, int h, float[] out) {
        checkRect(x0, z0, w, h, out.length);
        for (int j = 0; j < h; j++) {
            System.arraycopy(heights, (z0 + j) * samplesX + x0, out, j * w, w);
        }
    }

    /**
     * Schreibt ein Rechteck zeilenweise.
     *
     * @param x0  erster Index X
     * @param z0  erster Index Z
     * @param w   Breite in Samples
     * @param h   Höhe in Samples
     * @param src Quelle der Länge {@code >= w * h}
     */
    public void writeRect(int x0, int z0, int w, int h, float[] src) {
        checkRect(x0, z0, w, h, src.length);
        for (int j = 0; j < h; j++) {
            System.arraycopy(src, j * w, heights, (z0 + j) * samplesX + x0, w);
        }
    }

    private void checkRect(int x0, int z0, int w, int h, int length) {
        if (w < 0 || h < 0 || x0 < 0 || z0 < 0 || x0 + w > samplesX || z0 + h > samplesZ) {
            throw new IndexOutOfBoundsException("Rechteck außerhalb: " + x0 + "," + z0 + " " + w + "x" + h);
        }
        if (length < w * h) {
            throw new IllegalArgumentException("Puffer zu klein");
        }
    }

    /**
     * Inhalts-Hash (FNV-1a über die Bitmuster aller Höhen).
     *
     * @return Hash
     */
    public long contentHash() {
        long hash = 0xCBF29CE484222325L;
        hash = (hash ^ samplesX) * 0x100000001B3L;
        hash = (hash ^ samplesZ) * 0x100000001B3L;
        for (float v : heights) {
            hash = (hash ^ Float.floatToRawIntBits(v)) * 0x100000001B3L;
        }
        return hash;
    }

    /**
     * Kopie aller Höhen (zeilenweise, Z-Major).
     *
     * @return neue Kopie
     */
    public float[] toArray() {
        return Arrays.copyOf(heights, heights.length);
    }
}
