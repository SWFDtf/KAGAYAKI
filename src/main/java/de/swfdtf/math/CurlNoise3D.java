package de.swfdtf.math;

/**
 * Divergenzfreie 3D-Wirbelfelder für Partikel, Rauch und Strömungen per Curl-Operator ({@code #1748}).
 *
 * <p>Drei unabhängige Simplex-Potentiale {@code (Ψx, Ψy, Ψz)} liefern das Feld
 * {@code v = ∇ × Ψ}. Die Ableitungen werden per zentraler Differenz mit Schrittweite {@code 1e-4} berechnet; für
 * jede Komponente von {@code v} entsteht so eine Divergenzfreiheit bis auf den Diskretisierungsfehler.</p>
 */
public final class CurlNoise3D {

    private static final double H = 1e-4;

    private final Noise3D px;
    private final Noise3D py;
    private final Noise3D pz;

    /**
     * Erzeugt ein Wirbelfeld für einen Seed.
     *
     * @param seed Seed; gleicher Seed liefert identisches Feld
     */
    public CurlNoise3D(long seed) {
        this.px = new Noise3D(seed);
        this.py = new Noise3D(seed * 31L + 1L);
        this.pz = new Noise3D(seed * 31L + 2L);
    }

    /**
     * Geschwindigkeit des Wirbelfeldes an einer Position.
     *
     * @param x x-Koordinate
     * @param y y-Koordinate
     * @param z z-Koordinate
     * @return Vektor {@code ∇ × Ψ}
     */
    public Vec3 velocity(double x, double y, double z) {
        double dPzdy = (pz.simplex(x, y + H, z) - pz.simplex(x, y - H, z)) / (2.0 * H);
        double dPydz = (py.simplex(x, y, z + H) - py.simplex(x, y, z - H)) / (2.0 * H);
        double dPxdz = (px.simplex(x, y, z + H) - px.simplex(x, y, z - H)) / (2.0 * H);
        double dPzdx = (pz.simplex(x + H, y, z) - pz.simplex(x - H, y, z)) / (2.0 * H);
        double dPydx = (py.simplex(x + H, y, z) - py.simplex(x - H, y, z)) / (2.0 * H);
        double dPxdy = (px.simplex(x, y + H, z) - px.simplex(x, y - H, z)) / (2.0 * H);
        return new Vec3(dPzdy - dPydz, dPxdz - dPzdx, dPydx - dPxdy);
    }
}
