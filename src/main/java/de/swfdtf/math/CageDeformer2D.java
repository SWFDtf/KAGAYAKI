package de.swfdtf.math;

/**
 * Käfig-basierte Deformation einzelner 2D-Punkte mit baryzentrischen Gewichten ({@code #1557}).
 *
 * <p>Die Gewichte werden über {@link MeanValueCoordinates2D} berechnet. Ein Punkt wird als Summe der
 * Käfigecken mit diesen Gewichten in die verformte Käfigposition übertragen. Die Gewichte summieren sich zu
 * {@code 1} und sind für konvexe Käfige nicht negativ.</p>
 *
 * <p>Abweichung vom Ziel: Das Ziel nennt harmonische (Laplace-)Gewichte. Diese Klasse verwendet
 * Mittelwert-Koordinaten. Harmonische Gewichte für beliebige geschlossene Käfige sind offen.</p>
 */
public final class CageDeformer2D {

    private CageDeformer2D() {
    }

    /**
     * Gewichte eines Punktes bezüglich eines Käfigs.
     *
     * @param cage Käfigecken als {@code [x0, y0, …]}
     * @param px   x-Koordinate des Punkts
     * @param py   y-Koordinate des Punkts
     * @return Gewicht je Käfigecke, Summe {@code 1}
     * @throws IllegalArgumentException bei ungültigem Käfig
     */
    public static double[] weights(double[] cage, double px, double py) {
        int n = cage.length / 2;
        return MeanValueCoordinates2D.weights(cage, px, py, new double[n]);
    }

    /**
     * Verformt einen Punkt, dessen Käfig von {@code restCage} nach {@code deformedCage} bewegt wurde.
     *
     * @param restCage     Ruhe-Käfig {@code [x0, y0, …]}
     * @param deformedCage verformter Käfig mit gleicher Eckenzahl
     * @param px           x-Koordinate des Punkts im Ruhe-Käfig
     * @param py           y-Koordinate des Punkts im Ruhe-Käfig
     * @return {@code [x, y]} der verformten Position
     * @throws IllegalArgumentException bei unterschiedlicher Eckenzahl oder ungültigem Käfig
     */
    public static double[] deform(double[] restCage, double[] deformedCage, double px, double py) {
        if (restCage.length != deformedCage.length) {
            throw new IllegalArgumentException("Käfige haben unterschiedliche Eckenzahl");
        }
        double[] w = weights(restCage, px, py);
        double x = 0;
        double y = 0;
        for (int i = 0; i < w.length; i++) {
            x += w[i] * deformedCage[2 * i];
            y += w[i] * deformedCage[2 * i + 1];
        }
        return new double[] {x, y};
    }
}
