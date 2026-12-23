package de.swfdtf.graphics;

import de.swfdtf.math.Vec3;

/**
 * Projektion einer 2D-Maskentextur (Gobo/Cookie) durch Spot- und Richtungslichter im 3D-Raum ({@code #1668}). Spots
 * teilen perspektivisch durch die Tiefe entlang der Lichtachse, Richtungslichter projizieren orthografisch; dadurch
 * bleibt das Muster auf beliebig geneigten Flächen unverzerrt.
 *
 * @param position    Lichtposition (bei Richtungslicht: Ursprung des Musters)
 * @param direction   normierte Strahlrichtung
 * @param right       normierte u-Achse, senkrecht zu {@code direction}
 * @param up          normierte v-Achse
 * @param halfExtent  Spot: {@code tan} des halben Öffnungswinkels; Richtungslicht: halbe Kantenlänge in Metern
 * @param directional {@code true} für Richtungslicht
 */
public record LightCookieProjection(Vec3 position, Vec3 direction, Vec3 right, Vec3 up, double halfExtent,
                                    boolean directional) {

    /** GLSL-Baustein: {@code float cookie(vec3 p)} liefert den Maskenwert, außerhalb des Kegels 0. */
    public static final String GLSL = """
            uniform sampler2D uCookie;
            uniform vec3 uCookiePos;
            uniform vec3 uCookieDir;
            uniform vec3 uCookieRight;
            uniform vec3 uCookieUp;
            uniform float uCookieExtent;
            uniform int uCookieDirectional;
            float cookie(vec3 p) {
                vec3 rel = p - uCookiePos;
                float z = dot(rel, uCookieDir);
                if (uCookieDirectional == 0 && z <= 0.0) {
                    return 0.0;
                }
                float scale = uCookieDirectional == 0 ? z * uCookieExtent : uCookieExtent;
                vec2 uv = vec2(dot(rel, uCookieRight), dot(rel, uCookieUp)) / scale * 0.5 + 0.5;
                if (any(lessThan(uv, vec2(0.0))) || any(greaterThan(uv, vec2(1.0)))) {
                    return 0.0;
                }
                return textureLod(uCookie, uv, 0.0).r;
            }
            """;

    /**
     * Textur-UV eines Weltpunkts.
     *
     * @param p Weltpunkt
     * @return {@code {u, v}} oder {@code null} außerhalb der Projektion bzw. hinter dem Spot
     */
    public double[] uv(Vec3 p) {
        Vec3 rel = p.sub(position);
        double z = rel.dot(direction);
        if (!directional && z <= 0.0) {
            return null;
        }
        double scale = directional ? halfExtent : z * halfExtent;
        double u = rel.dot(right) / scale * 0.5 + 0.5;
        double v = rel.dot(up) / scale * 0.5 + 0.5;
        return u < 0 || u > 1 || v < 0 || v > 1 ? null : new double[] {u, v};
    }
}
