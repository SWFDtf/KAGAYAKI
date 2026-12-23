package de.swfdtf.vfx;

/**
 * Zerlegt weißes 2D-Licht beim Durchgang durch ein Keil-Prisma in sieben Wellenlängenbänder ({@code #1607}).
 *
 * <p>Der Brechungsindex je Band folgt der Cauchy-Formel {@code n(λ) = A + B / λ²} mit {@code A = 1,5046} und
 * {@code B = 4200 nm²} (Kronglas-Näherung). Die Ablenkung je Band ergibt sich aus dem Snellius-Gesetz an beiden
 * Flächen des Prismas: {@code sin θ₂ = sin θ₁ / n}, {@code r₂ = α − θ₂}, {@code sin θ₃ = n · sin r₂} und
 * {@code δ = θ₁ + θ₃ − α}. Die Bänder sind von Rot ({@code 700 nm}) bis Violett ({@code 400 nm}) geordnet; wegen
 * des größeren Index für kurze Wellen wächst die Ablenkung in dieser Reihenfolge streng monoton. Dies ist die
 * CPU-Referenz der Strahlgeometrie; die Farbdarstellung im Shader ist nicht enthalten.</p>
 */
public final class SpectralDispersion2D {

    /** Anzahl der Wellenlängenbänder. */
    public static final int BANDS = 7;

    private static final double[] WAVELENGTHS_NM = {700, 650, 600, 550, 500, 450, 400};
    private static final double CAUCHY_A = 1.5046;
    private static final double CAUCHY_B = 4200.0;

    private SpectralDispersion2D() {
    }

    /**
     * Wellenlängen der Bänder von Rot nach Violett.
     *
     * @return Kopie der sieben Wellenlängen in Nanometern
     */
    public static double[] wavelengthsNm() {
        return WAVELENGTHS_NM.clone();
    }

    /**
     * Brechungsindex nach Cauchy.
     *
     * @param wavelengthNm Wellenlänge in Nanometern ({@code > 0})
     * @return Brechungsindex des Glases
     * @throws IllegalArgumentException bei nicht positiver Wellenlänge
     */
    public static double refractiveIndex(double wavelengthNm) {
        if (!(wavelengthNm > 0)) {
            throw new IllegalArgumentException("Wellenlänge muss > 0 sein");
        }
        return CAUCHY_A + CAUCHY_B / (wavelengthNm * wavelengthNm);
    }

    /**
     * Ablenkung je Band durch ein Prisma.
     *
     * @param incidenceRad Einfallswinkel an der ersten Fläche in Radiant ({@code 0 <= x < pi/2})
     * @param apexRad brechender Winkel des Prismas in Radiant ({@code 0 < x < pi})
     * @return Ablenkung je Band in Radiant, Reihenfolge Rot bis Violett
     * @throws IllegalArgumentException bei ungültigen Winkeln oder Totalreflexion an der zweiten Fläche
     */
    public static double[] deviations(double incidenceRad, double apexRad) {
        if (!(incidenceRad >= 0 && incidenceRad < Math.PI / 2) || !(apexRad > 0 && apexRad < Math.PI)) {
            throw new IllegalArgumentException("ungültige Winkel");
        }
        double[] out = new double[BANDS];
        for (int band = 0; band < BANDS; band++) {
            double n = refractiveIndex(WAVELENGTHS_NM[band]);
            double theta2 = Math.asin(Math.sin(incidenceRad) / n);
            double inside = apexRad - theta2;
            double sinExit = n * Math.sin(inside);
            if (sinExit >= 1.0) {
                throw new IllegalArgumentException("Totalreflexion an der zweiten Fläche");
            }
            double theta3 = Math.asin(sinExit);
            out[band] = incidenceRad + theta3 - apexRad;
        }
        return out;
    }
}
