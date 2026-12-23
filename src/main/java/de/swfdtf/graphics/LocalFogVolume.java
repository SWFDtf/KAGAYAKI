package de.swfdtf.graphics;

import de.swfdtf.math.Vec3;

/**
 * Lokales Bodennebel-Volumen als orientierte Box mit weichem Randabfall ({@code #1675}). Außerhalb der Box ist die
 * Dichte exakt {@code 0.0}; innerhalb steigt sie über die Breite {@code falloff} glatt auf {@code density}.
 *
 * @param center      Mittelpunkt
 * @param halfExtents halbe Kantenlängen im lokalen Raum
 * @param yaw         Drehung um die Y-Achse in Radiant
 * @param falloff     Breite des Randabfalls ({@code > 0})
 * @param density     Extinktion {@code σt} im Kern
 */
public record LocalFogVolume(Vec3 center, Vec3 halfExtents, double yaw, double falloff, double density) {

    /** Prüft die Parameter. */
    public LocalFogVolume {
        if (!(falloff > 0.0) || density < 0.0) {
            throw new IllegalArgumentException("falloff > 0 und density >= 0 erwartet");
        }
    }

    /**
     * Lokale Dichte an einem Weltpunkt.
     *
     * @param p Punkt
     * @return Zusatz-Extinktion
     */
    public double densityAt(Vec3 p) {
        Vec3 r = p.sub(center);
        double c = Math.cos(yaw);
        double s = Math.sin(yaw);
        double x = c * r.x() - s * r.z();
        double z = s * r.x() + c * r.z();
        double inside = Math.min(halfExtents.x() - Math.abs(x),
                Math.min(halfExtents.y() - Math.abs(r.y()), halfExtents.z() - Math.abs(z)));
        if (inside <= 0.0) {
            return 0.0;
        }
        double t = Math.min(1.0, inside / falloff);
        return density * t * t * (3.0 - 2.0 * t);
    }

    /**
     * Welt-zu-Box-Matrix für den Shader.
     *
     * @return 16 Floats, spaltenweise
     */
    public float[] worldToLocal() {
        float c = (float) Math.cos(yaw);
        float s = (float) Math.sin(yaw);
        float x = (float) center.x();
        float y = (float) center.y();
        float z = (float) center.z();
        return new float[] {c, 0, s, 0, 0, 1, 0, 0, -s, 0, c, 0, -c * x + s * z, -y, -s * x - c * z, 1};
    }
}
