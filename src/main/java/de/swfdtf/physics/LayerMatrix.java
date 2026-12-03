package de.swfdtf.physics;

/**
 * Symmetrische 32×32-Kollisionsmatrix über Ebenen-Indizes {@code 0..31} ({@code #3633}).
 *
 * <p>Ein Körper gehört über seine {@link RigidBody#categoryBits() Kategorie-Bits} zu einer oder mehreren Ebenen
 * (Bit {@code i} = Ebene {@code i}). Zwei Körper dürfen kollidieren, wenn mindestens ein Ebenenpaar
 * {@code (i, j)} mit {@code i} aus Kategorie A und {@code j} aus Kategorie B in der Matrix freigegeben ist. Die
 * Matrix ist standardmäßig vollständig freigegeben und stets symmetrisch ({@link #setCollides(int, int, boolean)}
 * schreibt beide Einträge).</p>
 */
public final class LayerMatrix {

    /** Anzahl der Ebenen. */
    public static final int LAYERS = 32;

    private final int[] rows = new int[LAYERS];

    /**
     * Erzeugt eine Matrix, in der alle Ebenen miteinander kollidieren.
     */
    public LayerMatrix() {
        java.util.Arrays.fill(rows, -1);
    }

    /**
     * Gibt ein Ebenenpaar frei oder sperrt es (symmetrisch).
     *
     * @param layerA   erste Ebene {@code 0..31}
     * @param layerB   zweite Ebene {@code 0..31}
     * @param collides {@code true} = Kollision erlaubt
     */
    public void setCollides(int layerA, int layerB, boolean collides) {
        check(layerA);
        check(layerB);
        if (collides) {
            rows[layerA] |= 1 << layerB;
            rows[layerB] |= 1 << layerA;
        } else {
            rows[layerA] &= ~(1 << layerB);
            rows[layerB] &= ~(1 << layerA);
        }
    }

    /**
     * Prüft ein Ebenenpaar.
     *
     * @param layerA erste Ebene {@code 0..31}
     * @param layerB zweite Ebene {@code 0..31}
     * @return {@code true}, wenn die Kollision erlaubt ist
     */
    public boolean collides(int layerA, int layerB) {
        check(layerA);
        check(layerB);
        return (rows[layerA] & (1 << layerB)) != 0;
    }

    /**
     * Prüft zwei Kategorie-Bitmasken: erlaubt, wenn mindestens ein Ebenenpaar freigegeben ist.
     *
     * @param categoryA Kategorie-Bits von A
     * @param categoryB Kategorie-Bits von B
     * @return {@code true}, wenn die Kollision erlaubt ist
     */
    public boolean collidesMasks(int categoryA, int categoryB) {
        int bits = categoryA;
        while (bits != 0) {
            int layer = Integer.numberOfTrailingZeros(bits);
            if ((rows[layer] & categoryB) != 0) {
                return true;
            }
            bits &= bits - 1;
        }
        return false;
    }

    private static void check(int layer) {
        if (layer < 0 || layer >= LAYERS) {
            throw new IllegalArgumentException("layer must be in 0..31");
        }
    }
}
