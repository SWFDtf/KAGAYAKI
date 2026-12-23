package de.swfdtf.vfx;

/**
 * Dünnschicht-Interferenz für Seifenblasen und Ölfilme ({@code #1529}).
 *
 * <p>Die Schicht hat den Brechungsindex {@value #N_FILM} und ist beidseitig von Luft umgeben. Die Reflexion
 * folgt der Airy-Formel mit den Fresnel-Amplitudenkoeffizienten {@code r1 = −r2 = r} an den Grenzflächen. Die
 * Phase ist {@code δ = 4π · n · d · cos θt / λ} mit dem Brechungswinkel {@code θt} im Film. Die Reflexion ist
 * {@code R = 2r²(1 − cos δ) / (1 + r⁴ − 2r² cos δ)}. Das Spektrum wird über die CIE-1931-Fit-Funktionen
 * (Wyman et al. 2013) in sRGB umgerechnet; die Kanäle werden je auf den Equal-Energy-Weißwert normiert (Näherung).
 * Maxima liegen bei {@code λ = 2 · n · d · cos θt / (m + ½)}, daraus ergibt sich die Newton-Farbskala. Die Klasse
 * ist zustandslos.</p>
 */
public final class ThinFilmIridescence {

    /** Brechungsindex der Seifenschicht. */
    public static final double N_FILM = 1.33;

    /** Kleinste sichtbare Wellenlänge in Nanometern. */
    public static final double LAMBDA_MIN = 380.0;
    /** Größte sichtbare Wellenlänge in Nanometern. */
    public static final double LAMBDA_MAX = 780.0;

    private static final double LAMBDA_STEP = 5.0;

    private ThinFilmIridescence() {
    }

    /**
     * Berechnet die Reflektivität bei einer Wellenlänge.
     *
     * @param thicknessNm Filmdicke in Nanometern ({@code >= 0})
     * @param lambdaNm Wellenlänge in Nanometern ({@code > 0})
     * @param incidenceRad Einfallswinkel in Radiant, {@code 0} ist senkrecht
     * @return Reflektivität im Bereich {@code [0, 1]}
     * @throws IllegalArgumentException bei ungültigen Werten
     */
    public static double reflectance(double thicknessNm, double lambdaNm, double incidenceRad) {
        if (!(thicknessNm >= 0.0) || !(lambdaNm > 0.0) || !(incidenceRad >= 0.0 && incidenceRad < Math.PI / 2)) {
            throw new IllegalArgumentException("Ungültige Dünnschicht-Parameter");
        }
        double sinT = Math.sin(incidenceRad) / N_FILM;
        double cosT = Math.sqrt(1.0 - sinT * sinT);
        double r = (1.0 - N_FILM) / (1.0 + N_FILM);
        double delta = 4.0 * Math.PI * N_FILM * thicknessNm * cosT / lambdaNm;
        double cosD = Math.cos(delta);
        double r2 = r * r;
        double numerator = 2.0 * r2 * (1.0 - cosD);
        double denominator = 1.0 + r2 * r2 - 2.0 * r2 * cosD;
        return numerator / denominator;
    }

    /**
     * Berechnet die sRGB-Farbe einer Filmdicke.
     *
     * @param thicknessNm Filmdicke in Nanometern ({@code >= 0})
     * @param incidenceRad Einfallswinkel in Radiant
     * @param rgbOut Ziel mit drei Werten im Bereich {@code [0, 1]}
     * @throws IllegalArgumentException bei ungültigen Werten
     */
    public static void color(double thicknessNm, double incidenceRad, double[] rgbOut) {
        double x = 0;
        double y = 0;
        double z = 0;
        double wx = 0;
        double wy = 0;
        double wz = 0;
        for (double lambda = LAMBDA_MIN; lambda <= LAMBDA_MAX + 1e-9; lambda += LAMBDA_STEP) {
            double rl = reflectance(thicknessNm, lambda, incidenceRad);
            double cx = cieX(lambda);
            double cy = cieY(lambda);
            double cz = cieZ(lambda);
            x += rl * cx;
            y += rl * cy;
            z += rl * cz;
            wx += cx;
            wy += cy;
            wz += cz;
        }
        double rLin = (3.2406 * (x / wx) - 1.5372 * (y / wy) - 0.4986 * (z / wz));
        double gLin = (-0.9689 * (x / wx) + 1.8758 * (y / wy) + 0.0415 * (z / wz));
        double bLin = (0.0557 * (x / wx) - 0.2040 * (y / wy) + 1.0570 * (z / wz));
        rgbOut[0] = gamma(rLin);
        rgbOut[1] = gamma(gLin);
        rgbOut[2] = gamma(bLin);
    }

    private static double gamma(double linear) {
        double c = Math.min(1.0, Math.max(0.0, linear));
        return c <= 0.0031308 ? 12.92 * c : 1.055 * Math.pow(c, 1.0 / 2.4) - 0.055;
    }

    private static double lobe(double lambda, double mu, double s1, double s2) {
        double sigma = lambda < mu ? s1 : s2;
        double t = (lambda - mu) / sigma;
        return Math.exp(-0.5 * t * t);
    }

    private static double cieX(double l) {
        return 1.056 * lobe(l, 599.8, 37.9, 31.0) + 0.362 * lobe(l, 442.0, 16.0, 26.7)
                - 0.065 * lobe(l, 501.1, 20.4, 26.2);
    }

    private static double cieY(double l) {
        return 0.821 * lobe(l, 568.8, 46.9, 40.5) + 0.286 * lobe(l, 530.9, 16.3, 31.1);
    }

    private static double cieZ(double l) {
        return 1.217 * lobe(l, 437.0, 11.8, 36.0) + 0.681 * lobe(l, 459.0, 26.0, 13.8);
    }
}
