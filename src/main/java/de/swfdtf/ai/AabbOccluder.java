package de.swfdtf.ai;

/**
 * Achsenparalleler Quader als Sichtokkluder ({@code #4438}), z. B. Wand oder halbhohe Deckung.
 */
public final class AabbOccluder implements SightOccluder {

    private final double[] min;
    private final double[] max;

    /**
     * Legt den Quader über seine Eckpunkte fest.
     *
     * @param minX Minimum x
     * @param minY Minimum y
     * @param minZ Minimum z
     * @param maxX Maximum x
     * @param maxY Maximum y
     * @param maxZ Maximum z
     */
    public AabbOccluder(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        min = new double[] {minX, minY, minZ};
        max = new double[] {maxX, maxY, maxZ};
    }

    /** {@inheritDoc} */
    @Override
    public boolean blocks(double ox, double oy, double oz, double tx, double ty, double tz) {
        return SegmentBox.intersects(ox, oy, oz, tx, ty, tz, min, max);
    }
}
