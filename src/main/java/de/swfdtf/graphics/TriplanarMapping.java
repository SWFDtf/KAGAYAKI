package de.swfdtf.graphics;

/**
 * Triplanares Texture-Mapping aus Weltkoordinaten ({@code #1683}).
 *
 * <p>Die drei Projektionen {@code zy}, {@code xz} und {@code xy} werden mit den potenzierten Beträgen der
 * Normale gewichtet. Jede Projektion nutzt denselben Maßstab, daher ist die Texel-Dichte auf senkrechten und
 * waagerechten Flächen gleich.</p>
 */
public final class TriplanarMapping {

    /** GLSL-Funktion {@code triplanar(tex, worldPos, normal, scale, sharpness)}. */
    public static final String FUNCTION_GLSL = """
            vec4 triplanar(sampler2D tex, vec3 p, vec3 n, float scale, float sharpness) {
                vec3 w = pow(abs(normalize(n)), vec3(sharpness));
                w /= w.x + w.y + w.z;
                return texture(tex, p.zy * scale) * w.x + texture(tex, p.xz * scale) * w.y
                        + texture(tex, p.xy * scale) * w.z;
            }
            """;

    private TriplanarMapping() {
    }

    /**
     * Mischgewichte der Projektionen entlang X, Y und Z.
     *
     * @param nx Normale X
     * @param ny Normale Y
     * @param nz Normale Z
     * @param sharpness Exponent (größer = schmalere Übergänge)
     * @return Gewichte mit Summe 1
     */
    public static double[] weights(double nx, double ny, double nz, double sharpness) {
        double length = Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (length == 0.0) {
            throw new IllegalArgumentException("Normale darf nicht null sein");
        }
        double x = Math.pow(Math.abs(nx) / length, sharpness);
        double y = Math.pow(Math.abs(ny) / length, sharpness);
        double z = Math.pow(Math.abs(nz) / length, sharpness);
        double sum = x + y + z;
        return new double[] {x / sum, y / sum, z / sum};
    }
}
