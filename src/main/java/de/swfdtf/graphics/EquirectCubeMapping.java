package de.swfdtf.graphics;

/**
 * Abbildung zwischen Equirectangular-Koordinaten (Panorama) und Richtungsvektoren ({@code #1762}).
 *
 * <p>Die Koordinate {@code (u, v)} liegt in {@code [0, 1]²}, mit {@code u} für die Länge (0 ist −180°, 1 ist +180°)
 * und {@code v} für die Breite (0 ist Zenit, 1 ist Nadir, 0,5 ist der Horizont). Die Richtung zeigt bei {@code u = 0,5}
 * und {@code v = 0,5} nach {@code -z}, dem üblichen OpenGL-Vorwärts. Die Umrechnung zur Cubemap nutzt dieselben
 * Richtungen. Der Import von {@code .hdr} über STB und der GPU-Shader sind nicht enthalten.
 */
public final class EquirectCubeMapping {

    private EquirectCubeMapping() {
    }

    /**
     * Richtung zu einer Equirectangular-Koordinate.
     *
     * @param u Länge in {@code [0, 1]}
     * @param v Breite in {@code [0, 1]}
     * @return Einheitsvektor {@code {x, y, z}}
     */
    public static double[] directionOf(double u, double v) {
        double lon = (u - 0.5) * 2.0 * Math.PI;
        double lat = (0.5 - v) * Math.PI;
        double cosLat = Math.cos(lat);
        return new double[] {cosLat * Math.sin(lon), Math.sin(lat), -cosLat * Math.cos(lon)};
    }

    /**
     * Equirectangular-Koordinate zu einer Richtung.
     *
     * @param x Richtungskomponente x
     * @param y Richtungskomponente y
     * @param z Richtungskomponente z
     * @return {@code {u, v}} in {@code [0, 1]²}
     */
    public static double[] uvOf(double x, double y, double z) {
        double lon = Math.atan2(x, -z);
        double lat = Math.asin(Math.max(-1.0, Math.min(1.0, y / Math.sqrt(x * x + y * y + z * z))));
        return new double[] {lon / (2.0 * Math.PI) + 0.5, 0.5 - lat / Math.PI};
    }
}
