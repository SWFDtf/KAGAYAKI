package de.swfdtf.ai;

/**
 * Segment-gegen-Box-Test nach dem Slab-Verfahren, gemeinsam genutzt von {@link AabbOccluder} und
 * {@link AabbSoundOcclusion}. Allokationsfrei bis auf einen kleinen Bereichsvektor pro Aufruf.
 */
final class SegmentBox {

    private SegmentBox() {
    }

    /**
     * Prüft, ob das Segment von {@code (ox, oy, oz)} nach {@code (tx, ty, tz)} die Box schneidet.
     *
     * @param ox Ursprung x
     * @param oy Ursprung y
     * @param oz Ursprung z
     * @param tx Ziel x
     * @param ty Ziel y
     * @param tz Ziel z
     * @param min Minimalecke der Box (x, y, z)
     * @param max Maximalecke der Box (x, y, z)
     * @return {@code true}, wenn sich Segment und Box berühren oder schneiden
     */
    static boolean intersects(double ox, double oy, double oz, double tx, double ty, double tz,
                              double[] min, double[] max) {
        double[] range = {0.0, 1.0};
        return clip(ox, tx - ox, min[0], max[0], range)
                && clip(oy, ty - oy, min[1], max[1], range)
                && clip(oz, tz - oz, min[2], max[2], range);
    }

    private static boolean clip(double origin, double delta, double lo, double hi, double[] range) {
        if (delta == 0.0) {
            return origin >= lo && origin <= hi;
        }
        double t1 = (lo - origin) / delta;
        double t2 = (hi - origin) / delta;
        range[0] = Math.max(range[0], Math.min(t1, t2));
        range[1] = Math.min(range[1], Math.max(t1, t2));
        return range[0] <= range[1];
    }
}
