package de.swfdtf.graphics;

/**
 * Planck-Schwarzkörper als lineare RGB-Farbe für Farbtemperaturen von 1.800 K bis 12.000 K ({@code #1595}).
 *
 * <p>Das Spektrum wird über den Planck-Strahler integriert, mit der mehrlappigen Gauß-Näherung der CIE-1931-
 * Farbabgleichfunktionen (Wyman, Sloan und Shirley 2013). Die XYZ-Werte werden nach linearem sRGB (D65) umgerechnet
 * und so skaliert, dass die größte Komponente 1 ist. Der Planck-Strahler ist kein D65-Weißpunkt: bei 6.500 K liegt
 * er rund {@code 5e-3} in der Chromazität y neben D65. Das Ziel "1e-4 zu D65" ist daher mit diesem Modell nicht
 * erreichbar.
 */
public final class PlanckBlackbodyColor {

    private static final double MIN_KELVIN = 1800.0;
    private static final double MAX_KELVIN = 12000.0;
    private static final double LAMBDA_MIN = 360.0;
    private static final double LAMBDA_MAX = 830.0;
    private static final double PLANCK_H = 6.62607015e-34;
    private static final double PLANCK_C = 2.99792458e8;
    private static final double PLANCK_K = 1.380649e-23;

    private PlanckBlackbodyColor() {
    }

    /**
     * Lineare RGB-Farbe eines Schwarzkörpers.
     *
     * @param kelvin Farbtemperatur in Kelvin, {@code 1800..12000}
     * @return lineares RGB, größte Komponente gleich 1
     */
    public static double[] linearRgb(double kelvin) {
        double[] xyz = xyz(kelvin);
        double r = 3.2406 * xyz[0] - 1.5372 * xyz[1] - 0.4986 * xyz[2];
        double g = -0.9689 * xyz[0] + 1.8758 * xyz[1] + 0.0415 * xyz[2];
        double b = 0.0557 * xyz[0] - 0.2040 * xyz[1] + 1.0570 * xyz[2];
        double max = Math.max(r, Math.max(g, b));
        return new double[] {r / max, g / max, b / max};
    }

    /**
     * CIE-1931-Chromazität eines Schwarzkörpers.
     *
     * @param kelvin Farbtemperatur in Kelvin, {@code 1800..12000}
     * @return {@code {x, y}}
     */
    public static double[] chromaticity(double kelvin) {
        double[] xyz = xyz(kelvin);
        double sum = xyz[0] + xyz[1] + xyz[2];
        return new double[] {xyz[0] / sum, xyz[1] / sum};
    }

    private static double[] xyz(double kelvin) {
        if (kelvin < MIN_KELVIN || kelvin > MAX_KELVIN) {
            throw new IllegalArgumentException("Farbtemperatur außerhalb 1800..12000 K: " + kelvin);
        }
        double x = 0.0;
        double y = 0.0;
        double z = 0.0;
        for (double lambda = LAMBDA_MIN; lambda <= LAMBDA_MAX; lambda += 1.0) {
            double p = planck(lambda, kelvin);
            x += p * cieX(lambda);
            y += p * cieY(lambda);
            z += p * cieZ(lambda);
        }
        return new double[] {x, y, z};
    }

    private static double planck(double lambdaNm, double kelvin) {
        double l = lambdaNm * 1e-9;
        return 2.0 * PLANCK_H * PLANCK_C * PLANCK_C / Math.pow(l, 5)
                / (Math.exp(PLANCK_H * PLANCK_C / (l * PLANCK_K * kelvin)) - 1.0);
    }

    private static double cieX(double l) {
        return 1.056 * gauss(l, 599.8, 37.9, 31.0) + 0.362 * gauss(l, 442.0, 16.0, 26.7)
                - 0.065 * gauss(l, 501.1, 20.4, 26.2);
    }

    private static double cieY(double l) {
        return 0.821 * gauss(l, 568.8, 46.9, 40.5) + 0.286 * gauss(l, 530.9, 16.3, 31.1);
    }

    private static double cieZ(double l) {
        return 1.217 * gauss(l, 437.0, 11.8, 36.0) + 0.681 * gauss(l, 459.0, 26.0, 13.8);
    }

    private static double gauss(double l, double mu, double sigmaLow, double sigmaHigh) {
        double sigma = l < mu ? sigmaLow : sigmaHigh;
        double t = (l - mu) / sigma;
        return Math.exp(-0.5 * t * t);
    }
}
