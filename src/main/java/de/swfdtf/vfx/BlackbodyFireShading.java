package de.swfdtf.vfx;

/**
 * Physikalische Schwarzkörper-Emission nach Planck für volumetrisches Feuer und Rauch ({@code #4946}).
 *
 * <p>Integriert das Planck-Strahlungsgesetz über 380–780 nm gegen die CIE-1931-2°-Normspektralwertkurven
 * (analytischer Fit nach Wyman, Sloan &amp; Shirley 2013), wandelt nach linearem sRGB bzw. sRGB (IEC 61966-2-1)
 * und mischt optional mit Rauchdichte per Beer-Lambert-Transmission.</p>
 */
public final class BlackbodyFireShading {

    private static final double C2_NM_K = 1.438776877e7;
    private static final double LAMBDA_MIN = 380.0;
    private static final double LAMBDA_MAX = 780.0;
    private static final double LAMBDA_STEP = 5.0;

    /**
     * Erzeugt ein Schwarzkörper-Shading-Modul.
     */
    public BlackbodyFireShading() {
    }

    /**
     * Berechnet die normierte CIE-1931-Chromazität {@code [x, y, z]} für eine Temperatur in Kelvin.
     *
     * @param kelvin Farbtemperatur in Kelvin (&gt; 0)
     * @return {@code [x, y, z]} mit {@code x + y + z = 1}
     */
    public static float[] temperatureToXyzChromaticity(double kelvin) {
        if (!(kelvin > 0.0) || !Double.isFinite(kelvin)) {
            throw new IllegalArgumentException("kelvin muss > 0 sein");
        }
        double x = 0.0;
        double y = 0.0;
        double z = 0.0;
        for (double lambda = LAMBDA_MIN; lambda <= LAMBDA_MAX; lambda += LAMBDA_STEP) {
            double rad = planckRadiance(lambda, kelvin);
            x += rad * cieX(lambda);
            y += rad * cieY(lambda);
            z += rad * cieZ(lambda);
        }
        double sum = x + y + z;
        if (sum <= 0.0) {
            return new float[] {0f, 0f, 0f};
        }
        return new float[] {(float) (x / sum), (float) (y / sum), (float) (z / sum)};
    }

    /**
     * Berechnet die auf Maximum {@code 1.0} normierte lineare sRGB-Farbe (D65) eines Schwarzkörpers.
     *
     * @param kelvin Temperatur in Kelvin (&gt; 0)
     * @return lineares {@code [r, g, b]} in {@code [0, 1]}
     */
    public static float[] temperatureToLinearRgb(double kelvin) {
        float[] xyz = temperatureToXyzChromaticity(kelvin);
        double x = xyz[0];
        double y = xyz[1];
        double z = xyz[2];
        double r = Math.max(0.0, 3.2406 * x - 1.5372 * y - 0.4986 * z);
        double g = Math.max(0.0, -0.9689 * x + 1.8758 * y + 0.0415 * z);
        double b = Math.max(0.0, 0.0557 * x - 0.2040 * y + 1.0570 * z);
        double max = Math.max(r, Math.max(g, b));
        if (max > 0.0) {
            r /= max;
            g /= max;
            b /= max;
        }
        return new float[] {(float) r, (float) g, (float) b};
    }

    /**
     * Berechnet die gammakodierte sRGB-Farbe eines Schwarzkörpers (normiert auf Maximalwert {@code 1.0}).
     *
     * @param kelvin Temperatur in Kelvin (&gt; 0)
     * @return {@code [r, g, b]} im sRGB-Raum {@code [0, 1]}
     */
    public static float[] temperatureToSrgb(double kelvin) {
        float[] lin = temperatureToLinearRgb(kelvin);
        return new float[] {linearToSrgb(lin[0]), linearToSrgb(lin[1]), linearToSrgb(lin[2])};
    }

    /**
     * Kombiniert Schwarzkörper-Emission mit Rauchdichte (Beer-Lambert-Dämpfung und Rauch-Streuanteil).
     *
     * @param kelvin Flammentemperatur in Kelvin
     * @param emissionIntensity Emissionsstärke (&ge; 0)
     * @param smokeDensity Rauchdichte (&ge; 0)
     * @param smokeAlbedo Graustufen-Albedo des Rauchs in {@code [0, 1]}
     * @param ambientLight Umgebungslichtstärke (&ge; 0)
     * @return lineares {@code [r, g, b]}
     */
    public static float[] shadeFireAndSmoke(double kelvin, float emissionIntensity,
                                            float smokeDensity, float smokeAlbedo, float ambientLight) {
        float[] emit = temperatureToLinearRgb(kelvin);
        float transmittance = (float) Math.exp(-Math.max(0f, smokeDensity));
        float scatter = (1f - transmittance) * Math.max(0f, smokeAlbedo) * Math.max(0f, ambientLight);
        float e = Math.max(0f, emissionIntensity) * transmittance;
        return new float[] {
                emit[0] * e + scatter,
                emit[1] * e + scatter,
                emit[2] * e + scatter
        };
    }

    /**
     * Konvertiert einen einzelnen linearen Kanal nach sRGB (IEC 61966-2-1).
     *
     * @param c linearer Wert in {@code [0, 1]}
     * @return sRGB-Wert in {@code [0, 1]}
     */
    public static float linearToSrgb(float c) {
        float v = Math.max(0f, Math.min(1f, c));
        return v <= 0.0031308f ? 12.92f * v : (float) (1.055 * Math.pow(v, 1.0 / 2.4) - 0.055);
    }

    private static double planckRadiance(double lambdaNm, double kelvin) {
        double exponent = C2_NM_K / (lambdaNm * kelvin);
        if (exponent > 700.0) {
            return 0.0;
        }
        double denom = Math.expm1(exponent);
        double l5 = lambdaNm * lambdaNm * lambdaNm * lambdaNm * lambdaNm;
        return denom > 0.0 ? 1.0 / (l5 * denom) : 0.0;
    }

    private static double cieX(double w) {
        double t1 = (w - 442.0) * (w < 442.0 ? 0.0624 : 0.0374);
        double t2 = (w - 599.8) * (w < 599.8 ? 0.0264 : 0.0323);
        double t3 = (w - 501.1) * (w < 501.1 ? 0.0490 : 0.0382);
        return 0.362 * Math.exp(-0.5 * t1 * t1)
                + 1.056 * Math.exp(-0.5 * t2 * t2)
                - 0.065 * Math.exp(-0.5 * t3 * t3);
    }

    private static double cieY(double w) {
        double t1 = (w - 568.8) * (w < 568.8 ? 0.0213 : 0.0247);
        double t2 = (w - 530.9) * (w < 530.9 ? 0.0613 : 0.0322);
        return 0.821 * Math.exp(-0.5 * t1 * t1) + 0.286 * Math.exp(-0.5 * t2 * t2);
    }

    private static double cieZ(double w) {
        double t1 = (w - 437.0) * (w < 437.0 ? 0.0845 : 0.0278);
        double t2 = (w - 459.0) * (w < 459.0 ? 0.0385 : 0.0725);
        return 1.217 * Math.exp(-0.5 * t1 * t1) + 0.681 * Math.exp(-0.5 * t2 * t2);
    }
}
