package de.swfdtf.graphics;

/**
 * Verdrängungskarte für Gras: Akteure biegen Halme radial weg, danach federn sie kritisch gedämpft zurück und
 * sind nach etwa 1,2 s wieder in Ruhe ({@code #1726}).
 */
public final class GrassBendMap {

    /** Eigenfrequenz: {@code (1+ωt)·e^(-ωt)} ist bei t = 1,2 s unter 2 %. */
    public static final double OMEGA = 5.9 / 1.2;

    private final int resolution;
    private final double size;
    private final float[] bend;
    private final float[] velocity;

    /**
     * Erzeugt eine quadratische Karte mit Ursprung (0, 0).
     *
     * @param resolution Zellen je Kante
     * @param size Kantenlänge in Welteinheiten
     */
    public GrassBendMap(int resolution, double size) {
        if (resolution < 2 || !(size > 0)) {
            throw new IllegalArgumentException("resolution >= 2 und size > 0 nötig");
        }
        this.resolution = resolution;
        this.size = size;
        bend = new float[resolution * resolution * 2];
        velocity = new float[bend.length];
    }

    /**
     * Drückt das Gras um einen Akteur radial weg.
     *
     * @param x Akteur x
     * @param z Akteur z
     * @param radius Wirkradius
     */
    public void press(double x, double z, double radius) {
        double cell = size / resolution;
        int i0 = Math.max(0, (int) ((x - radius) / cell));
        int i1 = Math.min(resolution - 1, (int) ((x + radius) / cell));
        int j0 = Math.max(0, (int) ((z - radius) / cell));
        int j1 = Math.min(resolution - 1, (int) ((z + radius) / cell));
        for (int j = j0; j <= j1; j++) {
            for (int i = i0; i <= i1; i++) {
                double dx = (i + 0.5) * cell - x;
                double dz = (j + 0.5) * cell - z;
                double d = Math.hypot(dx, dz);
                int o = (j * resolution + i) * 2;
                double strength = 1 - d / radius;
                if (d > 1e-6 && strength > Math.hypot(bend[o], bend[o + 1])) {
                    bend[o] = (float) (dx / d * strength);
                    bend[o + 1] = (float) (dz / d * strength);
                    velocity[o] = 0;
                    velocity[o + 1] = 0;
                }
            }
        }
    }

    /**
     * Federt exakt (bildratenunabhängig) zurück.
     *
     * @param dt Zeitschritt
     */
    public void update(double dt) {
        double decay = Math.exp(-OMEGA * dt);
        for (int i = 0; i < bend.length; i++) {
            double x = bend[i];
            double v = velocity[i];
            double k = v + OMEGA * x;
            bend[i] = (float) ((x + k * dt) * decay);
            velocity[i] = (float) ((v - OMEGA * k * dt) * decay);
        }
    }

    /**
     * Biegung an einer Zelle.
     *
     * @param i Spalte
     * @param j Zeile
     * @return {x, z}
     */
    public float[] bendAt(int i, int j) {
        int o = (j * resolution + i) * 2;
        return new float[] {bend[o], bend[o + 1]};
    }

    /** {@return Zellen je Kante} */
    public int resolution() {
        return resolution;
    }

    /** {@return Kantenlänge} */
    public double size() {
        return size;
    }

    /** {@return Rohdaten (x, z je Zelle) für die Textur, nicht verändern} */
    float[] data() {
        return bend;
    }
}
