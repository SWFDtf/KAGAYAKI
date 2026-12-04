package de.swfdtf.world;

/**
 * Tile-Satz für den {@link WfcSolver} ({@code #4443}): Gewichte und Adjazenzregeln je Richtung.
 *
 * <p>Richtungen: {@code 0 = +x}, {@code 1 = -x}, {@code 2 = +y}, {@code 3 = -y}, {@code 4 = +z}, {@code 5 = -z};
 * die Gegenrichtung ist {@code dir ^ 1}. 2D-Sätze verwenden die Richtungen 0–3, 3D-Sätze 0–5. Adjazenzen werden
 * stets symmetrisch eingetragen. Nach der Konfiguration nur noch lesend verwenden (thread-sicher).</p>
 */
public final class WfcTileSet {

    private final int dimensions;
    private final double[] weights;
    private final int words;
    private final long[][][] allowed;

    /**
     * Erzeugt einen leeren Satz ohne erlaubte Nachbarschaften.
     *
     * @param dimensions 2 oder 3
     * @param weights    Auswahlgewicht je Kachel (alle größer als 0)
     */
    public WfcTileSet(int dimensions, double[] weights) {
        if ((dimensions != 2 && dimensions != 3) || weights.length == 0) {
            throw new IllegalArgumentException("dimensions must be 2 or 3 and tiles must not be empty");
        }
        for (double w : weights) {
            if (!(w > 0.0) || Double.isInfinite(w)) {
                throw new IllegalArgumentException("weights must be finite and > 0");
            }
        }
        this.dimensions = dimensions;
        this.weights = weights.clone();
        this.words = (weights.length + 63) / 64;
        this.allowed = new long[dimensions * 2][weights.length][words];
    }

    /**
     * Erlaubt, dass Kachel {@code b} in Richtung {@code dir} neben Kachel {@code a} liegt (und umgekehrt).
     *
     * @param dir Richtung von {@code a} nach {@code b}
     * @param a   Kachelindex
     * @param b   Kachelindex
     */
    public void allow(int dir, int a, int b) {
        allowed[dir][a][b >>> 6] |= 1L << (b & 63);
        allowed[dir ^ 1][b][a >>> 6] |= 1L << (a & 63);
    }

    /**
     * Prüft eine Nachbarschaft.
     *
     * @param dir Richtung von {@code a} nach {@code b}
     * @param a   Kachelindex
     * @param b   Kachelindex
     * @return {@code true}, wenn erlaubt
     */
    public boolean isAllowed(int dir, int a, int b) {
        return (allowed[dir][a][b >>> 6] & (1L << (b & 63))) != 0;
    }

    /**
     * Anzahl der Kacheltypen.
     *
     * @return Anzahl
     */
    public int tileCount() {
        return weights.length;
    }

    /**
     * Dimension des Satzes.
     *
     * @return 2 oder 3
     */
    public int dimensions() {
        return dimensions;
    }

    /**
     * Gewicht einer Kachel.
     *
     * @param tile Kachelindex
     * @return Gewicht
     */
    public double weight(int tile) {
        return weights[tile];
    }

    int words() {
        return words;
    }

    long[] mask(int dir, int tile) {
        return allowed[dir][tile];
    }
}
