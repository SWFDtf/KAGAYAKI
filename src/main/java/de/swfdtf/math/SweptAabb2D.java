package de.swfdtf.math;

/**
 * Kontinuierliche Kollision bewegter achsenparalleler Boxen: exakter Zeitpunkt des ersten Kontakts
 * ({@code #1103}).
 *
 * <p>Die bewegte Box wird um die Halbgrößen des Ziels aufgeweitet (Minkowski-Summe); der Strahl vom Mittelpunkt mit
 * der Verschiebung {@code v · dt} wird per Slab-Verfahren gegen die Box geschnitten. {@code t ∈ [0, 1]} ist der
 * Anteil des Schritts bis zum Kontakt, die Normale zeigt aus dem getroffenen Ziel heraus.</p>
 */
public final class SweptAabb2D {

    /**
     * Erster Kontakt.
     *
     * @param t  Anteil des Schritts in {@code [0, 1]}
     * @param nx x-Komponente der Kontaktnormale
     * @param ny y-Komponente der Kontaktnormale
     */
    public record Hit(double t, double nx, double ny) {
    }

    private SweptAabb2D() {
    }

    /**
     * Erster Kontakt einer bewegten Box mit einer ruhenden Box im Schritt {@code dx, dy}.
     *
     * @param movingX     Mittelpunkt x der bewegten Box
     * @param movingY     Mittelpunkt y der bewegten Box
     * @param movingHalfW halbe Breite der bewegten Box (≥ 0)
     * @param movingHalfH halbe Höhe der bewegten Box (≥ 0)
     * @param dx          Verschiebung in x während des Schritts
     * @param dy          Verschiebung in y während des Schritts
     * @param staticX     Mittelpunkt x der ruhenden Box
     * @param staticY     Mittelpunkt y der ruhenden Box
     * @param staticHalfW halbe Breite der ruhenden Box (≥ 0)
     * @param staticHalfH halbe Höhe der ruhenden Box (≥ 0)
     * @return Kontakt oder {@code null}, wenn der Schritt die Box nicht trifft
     */
    public static Hit sweep(double movingX, double movingY, double movingHalfW, double movingHalfH,
                            double dx, double dy, double staticX, double staticY,
                            double staticHalfW, double staticHalfH) {
        double ex = movingHalfW + staticHalfW;
        double ey = movingHalfH + staticHalfH;
        double[] tx = slab(movingX, dx, staticX, ex);
        double[] ty = slab(movingY, dy, staticY, ey);
        if (tx == null || ty == null) {
            return null;
        }
        double enter = Math.max(tx[0], ty[0]);
        double exit = Math.min(tx[1], ty[1]);
        if (enter > exit || exit < 0.0 || enter > 1.0) {
            return null;
        }
        if (enter < 0.0) {
            return new Hit(0.0, 0.0, 0.0);
        }
        if (tx[0] > ty[0]) {
            return new Hit(enter, dx > 0.0 ? -1.0 : 1.0, 0.0);
        }
        return new Hit(enter, 0.0, dy > 0.0 ? -1.0 : 1.0);
    }

    /** Slab-Intervall {@code [tEnter, tExit]} einer Achse, {@code null} bei paralleler Bahn außerhalb. */
    private static double[] slab(double origin, double delta, double center, double extent) {
        double lo = center - extent;
        double hi = center + extent;
        if (delta == 0.0) {
            return origin >= lo && origin <= hi ? new double[] {Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY}
                    : null;
        }
        double t1 = (lo - origin) / delta;
        double t2 = (hi - origin) / delta;
        return new double[] {Math.min(t1, t2), Math.max(t1, t2)};
    }
}
