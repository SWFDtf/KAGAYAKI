package de.swfdtf.vfx;

import java.util.Random;

/**
 * Divergenzfreies 2D-Vektorfeld (Curl-Noise) zum Treiben von Partikeln ({@code #1474}).
 *
 * <p>Das Feld ist die Rotation eines Strömungspotentials {@code psi(x, y)} aus mehreren Sinus-Moden:
 * {@code v = (d psi / d y, -d psi / d x)}. Dadurch ist die Divergenz exakt null, und Partikel häufen sich nicht
 * in Senken an. Die Advektion erfolgt mit einem Mittelpunktsverfahren (RK2), das Flächen bei kleinen Schritten
 * nahezu erhält. Das Feld ist zustandslos bis auf die Moden, Partikelarrays sind Paare {@code (x, y)}.</p>
 */
public final class CurlAdvectionModule {

    /** Anzahl der Sinus-Moden des Strömungspotentials. */
    public static final int MODES = 4;

    private final float[] amplitude = new float[MODES];
    private final float[] kx = new float[MODES];
    private final float[] ky = new float[MODES];
    private final float[] phase = new float[MODES];
    private final float strength;

    /**
     * Erstellt ein Feld mit deterministischen, seedabhängigen Moden.
     *
     * @param seed Seed für die Modenwahl
     * @param scale Skala der Wirbel in Welteinheiten ({@code > 0}; größer heißt größere Wirbel)
     * @param strength Stärke des Feldes ({@code >= 0})
     * @throws IllegalArgumentException bei ungültigen Parametern
     */
    public CurlAdvectionModule(long seed, float scale, float strength) {
        if (!(scale > 0f) || !Float.isFinite(scale) || !(strength >= 0f) || !Float.isFinite(strength)) {
            throw new IllegalArgumentException("Ungültige Curl-Parameter");
        }
        Random random = new Random(seed);
        float norm = 0f;
        for (int i = 0; i < MODES; i++) {
            float wavelength = scale * (0.5f + random.nextFloat());
            float angle = (float) (random.nextDouble() * 2 * Math.PI);
            float k = (float) (2 * Math.PI / wavelength);
            kx[i] = (float) (k * Math.cos(angle));
            ky[i] = (float) (k * Math.sin(angle));
            phase[i] = (float) (random.nextDouble() * 2 * Math.PI);
            amplitude[i] = 1f / (i + 1);
            norm += amplitude[i];
        }
        for (int i = 0; i < MODES; i++) {
            amplitude[i] /= norm;
        }
        this.strength = strength;
    }

    /**
     * Berechnet die Geschwindigkeit an einer Stelle.
     *
     * @param x Position X
     * @param y Position Y
     * @param out Ziel mit zwei Elementen {@code (vx, vy)}
     */
    public void velocity(float x, float y, float[] out) {
        double vx = 0;
        double vy = 0;
        for (int i = 0; i < MODES; i++) {
            double theta = kx[i] * x + ky[i] * y + phase[i];
            double c = Math.cos(theta) * amplitude[i];
            vx += ky[i] * c;
            vy -= kx[i] * c;
        }
        out[0] = (float) (strength * vx);
        out[1] = (float) (strength * vy);
    }

    /**
     * Advektiert Partikel mit einem Mittelpunktsschritt (RK2).
     *
     * @param positions Paare {@code (x, y)}, wird in place verändert
     * @param dt Zeitschritt ({@code > 0})
     */
    public void advect(float[] positions, float dt) {
        float[] v = new float[2];
        for (int i = 0; i + 1 < positions.length; i += 2) {
            velocity(positions[i], positions[i + 1], v);
            float mx = positions[i] + 0.5f * dt * v[0];
            float my = positions[i + 1] + 0.5f * dt * v[1];
            velocity(mx, my, v);
            positions[i] += dt * v[0];
            positions[i + 1] += dt * v[1];
        }
    }
}
