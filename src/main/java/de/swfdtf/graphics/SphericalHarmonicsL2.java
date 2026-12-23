package de.swfdtf.graphics;

/**
 * Vorberechnete Himmelsbeleuchtung mit Spherical Harmonics bis Ordnung 2 ({@code #1809}, CPU-Modell).
 *
 * <p>Eine Himmelsstrahlung {@code L(ω)} wird über neun reelle SH-Basisfunktionen projiziert. Die Projektion nutzt
 * eine deterministische Fibonacci-Abtastung der Kugel mit gleichen Flächengewichten {@code 4π / N}. Die Irradianz
 * für eine Normale {@code n} folgt aus der Faltung mit der Lambert-Kosinuskeule: Band {@code l} wird mit
 * {@code A₀ = π}, {@code A₁ = 2π/3}, {@code A₂ = π/4} multipliziert. Die Farbe ist RGB, die Werte sind lineare
 * Strahlungseinheiten. Es gibt keine Abschattung und keine GPU-Anbindung; Echtzeit-Zeitmessung ist nicht enthalten.</p>
 */
public final class SphericalHarmonicsL2 {

    /** Anzahl der SH-Koeffizienten bis Ordnung 2. */
    public static final int COEFFICIENTS = 9;

    private static final double GOLDEN_ANGLE = 2.399963229728653;
    private static final double[] BAND_CONVOLUTION = {Math.PI, 2 * Math.PI / 3, Math.PI / 4};
    private static final int[] BAND_OF = {0, 1, 1, 1, 2, 2, 2, 2, 2};

    private final double[][] coefficients;

    /**
     * Himmelsstrahlung als Funktion der Richtung.
     */
    public interface SkyFunction {

        /**
         * Schreibt die lineare RGB-Strahlung für die Richtung in {@code rgbOut}.
         *
         * @param x Richtungs-x-Komponente, Einheitsvektor
         * @param y Richtungs-y-Komponente, Einheitsvektor
         * @param z Richtungs-z-Komponente, Einheitsvektor
         * @param rgbOut Ausgabe mit Länge 3 für Rot, Grün, Blau
         */
        void radiance(double x, double y, double z, double[] rgbOut);
    }

    private SphericalHarmonicsL2(double[][] coefficients) {
        this.coefficients = coefficients;
    }

    /**
     * Projiziert eine Himmelsstrahlung in neun SH-Koeffizienten je Farbkanal.
     *
     * @param sky Himmelsfunktion
     * @param samples Anzahl der Abtastpunkte, größer als 0
     * @return projizierte Beleuchtung
     * @throws IllegalArgumentException bei nicht positiver Abtastzahl
     */
    public static SphericalHarmonicsL2 project(SkyFunction sky, int samples) {
        if (sky == null || samples <= 0) {
            throw new IllegalArgumentException("Himmelsfunktion und positive Abtastzahl nötig");
        }
        double[][] c = new double[COEFFICIENTS][3];
        double[] rgb = new double[3];
        double[] y = new double[COEFFICIENTS];
        double weight = 4 * Math.PI / samples;
        for (int i = 0; i < samples; i++) {
            double z = 1 - (2.0 * i + 1) / samples;
            double r = Math.sqrt(Math.max(0, 1 - z * z));
            double phi = i * GOLDEN_ANGLE;
            double x = r * Math.cos(phi);
            double yy = r * Math.sin(phi);
            sky.radiance(x, yy, z, rgb);
            basis(x, yy, z, y);
            for (int j = 0; j < COEFFICIENTS; j++) {
                for (int ch = 0; ch < 3; ch++) {
                    c[j][ch] += weight * rgb[ch] * y[j];
                }
            }
        }
        return new SphericalHarmonicsL2(c);
    }

    /**
     * Irradianz für eine Oberflächennormale, RGB.
     *
     * @param nx Normale x (wird normiert)
     * @param ny Normale y
     * @param nz Normale z
     * @return RGB-Irradianz als neues Array der Länge 3
     * @throws IllegalArgumentException bei Nullvektor
     */
    public double[] irradiance(double nx, double ny, double nz) {
        double len = Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (len == 0) {
            throw new IllegalArgumentException("Nullnormale");
        }
        double[] y = new double[COEFFICIENTS];
        basis(nx / len, ny / len, nz / len, y);
        double[] out = new double[3];
        for (int j = 0; j < COEFFICIENTS; j++) {
            double f = BAND_CONVOLUTION[BAND_OF[j]] * y[j];
            for (int ch = 0; ch < 3; ch++) {
                out[ch] += f * coefficients[j][ch];
            }
        }
        return out;
    }

    /**
     * Reelle SH-Basisfunktionen bis Ordnung 2 (Ramamoorthi und Hanrahan).
     *
     * @param x Richtung x
     * @param y Richtung y
     * @param z Richtung z
     * @param out Ausgabe der Länge {@link #COEFFICIENTS}
     */
    private static void basis(double x, double y, double z, double[] out) {
        out[0] = 0.282095;
        out[1] = 0.488603 * y;
        out[2] = 0.488603 * z;
        out[3] = 0.488603 * x;
        out[4] = 1.092548 * x * y;
        out[5] = 1.092548 * y * z;
        out[6] = 0.315392 * (3 * z * z - 1);
        out[7] = 1.092548 * x * z;
        out[8] = 0.546274 * (x * x - y * y);
    }
}
