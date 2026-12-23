package de.swfdtf.graphics;

/**
 * Weicher Boden-Kontaktschatten unter 2.5D-Billboards, dessen Radius und Deckkraft mit der Höhe über dem Boden
 * abnehmen ({@code #1670}).
 *
 * <p>Falloff-Kurve mit {@code t = clamp(h / maxHeight, 0, 1)}: {@code f = (1 - t)²},
 * {@code radius = baseRadius · (minRadiusScale + (1 - minRadiusScale) · f)}, {@code alpha = baseAlpha · f}.</p>
 *
 * @param baseRadius     Radius bei Bodenkontakt in Metern
 * @param baseAlpha      Deckkraft bei Bodenkontakt
 * @param maxHeight      Höhe, ab der der Schatten verschwunden ist
 * @param minRadiusScale Radiusanteil bei maximaler Höhe
 */
public record GroundShadowDecal(double baseRadius, double baseAlpha, double maxHeight, double minRadiusScale) {

    /** Fragment-Shader des Decals; {@code vLocal} ist die Bodenposition relativ zur Figur in Metern. */
    public static final String FRAGMENT_GLSL = """
            #version 330 core
            in vec2 vLocal;
            uniform float uRadius;
            uniform float uAlpha;
            out vec4 fragColor;
            void main() {
                float d = length(vLocal) / uRadius;
                fragColor = vec4(0.0, 0.0, 0.0, uAlpha * (1.0 - smoothstep(0.5, 1.0, d)));
            }
            """;

    /**
     * Zustand des Decals für eine Figur.
     *
     * @param radius Radius in Metern
     * @param alpha  Deckkraft in der Mitte
     * @param y      Höhe der Bodenfläche, auf der das Decal liegt
     */
    public record State(double radius, double alpha, double y) {
    }

    /**
     * Berechnet das Decal aus Fußhöhe und Bodenhöhe.
     *
     * @param feetY   Welt-Y der Füße
     * @param groundY Welt-Y des Bodens direkt darunter
     * @return Zustand
     */
    public State at(double feetY, double groundY) {
        double t = Math.clamp((feetY - groundY) / maxHeight, 0.0, 1.0);
        double f = (1.0 - t) * (1.0 - t);
        return new State(baseRadius * (minRadiusScale + (1.0 - minRadiusScale) * f), baseAlpha * f, groundY);
    }
}
