package de.swfdtf.graphics;

/**
 * Subsurface-Scattering-Näherung für 2D-Haut und Laub ({@code #1458}): Wrapped-Diffuse plus Durchlicht über eine
 * Dickenmaske ({@code 0} = dünn, {@code 1} = massiv).
 *
 * <p>Der Lichtvektor zeigt zum Licht; {@code z < 0} heißt Licht hinter dem Sprite. Vorder- und Streulicht werden
 * per Screen-Blend ({@code 1 − (1 − a)(1 − b)}) gemischt, das Ergebnis bleibt damit in {@code [0, 1]}.</p>
 */
public final class WrapLight2D {

    private static final double[] SCATTER_TINT = {1.0, 0.35, 0.2};

    /** GLSL-Pendant zu {@link #shade}. */
    public static final String FRAGMENT_GLSL = """
            #version 330 core
            uniform vec3 uAlbedo;
            uniform vec3 uNormal;
            uniform vec3 uLightDir;
            uniform vec3 uLightColor;
            uniform float uWrap;
            uniform sampler2D uThickness;
            out vec4 fragColor;
            void main() {
                float thickness = clamp(texelFetch(uThickness, ivec2(gl_FragCoord.xy), 0).r, 0.0, 1.0);
                vec3 l = normalize(uLightDir);
                float wrap = clamp((dot(normalize(uNormal), l) + uWrap) / (1.0 + uWrap), 0.0, 1.0);
                vec3 front = clamp(uAlbedo * uLightColor * wrap, 0.0, 1.0);
                vec3 scatter = clamp(uAlbedo * uLightColor * vec3(1.0, 0.35, 0.2)
                        * (max(-l.z, 0.0) * (1.0 - thickness)), 0.0, 1.0);
                fragColor = vec4(1.0 - (1.0 - front) * (1.0 - scatter), 1.0);
            }
            """;

    private WrapLight2D() {
    }

    /**
     * Schattiert einen Texel.
     *
     * @param albedo     Albedo RGB
     * @param normal     Normale
     * @param lightDir   Richtung zum Licht
     * @param lightColor Lichtfarbe RGB
     * @param wrap       Wrap-Faktor ({@code 0} = Lambert)
     * @param thickness  Dickenmaske
     * @return RGB in {@code [0, 1]}
     */
    public static double[] shade(double[] albedo, double[] normal, double[] lightDir, double[] lightColor,
                                 double wrap, double thickness) {
        double nLen = Math.sqrt(normal[0] * normal[0] + normal[1] * normal[1] + normal[2] * normal[2]);
        double lLen = Math.sqrt(lightDir[0] * lightDir[0] + lightDir[1] * lightDir[1] + lightDir[2] * lightDir[2]);
        double ndl = (normal[0] * lightDir[0] + normal[1] * lightDir[1] + normal[2] * lightDir[2]) / (nLen * lLen);
        double diffuse = Math.clamp((ndl + wrap) / (1.0 + wrap), 0.0, 1.0);
        double through = Math.max(-lightDir[2] / lLen, 0.0) * (1.0 - Math.clamp(thickness, 0.0, 1.0));
        double[] out = new double[3];
        for (int c = 0; c < 3; c++) {
            double front = Math.clamp(albedo[c] * lightColor[c] * diffuse, 0.0, 1.0);
            double scatter = Math.clamp(albedo[c] * lightColor[c] * SCATTER_TINT[c] * through, 0.0, 1.0);
            out[c] = 1.0 - (1.0 - front) * (1.0 - scatter);
        }
        return out;
    }
}
