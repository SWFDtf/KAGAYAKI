package de.swfdtf.graphics;

/**
 * Sobel-/Scharr-Normal-Maps aus Graustufen-Höhenkarten für Sprites ({@code #1460}).
 *
 * <p>Tangent-Space wie bei {@link SpriteNormalRimLighting}: {@code +x} rechts, {@code +y} in Richtung wachsender
 * Zeile der Höhenkarte, {@code +z} zum Betrachter. Die Normale ist {@code normalize(−∂h/∂x, −∂h/∂y, 1)}, Ränder
 * werden geklemmt. Für Terrain-Kacheln (y-oben) siehe {@link HeightmapNormals}.</p>
 */
public final class HeightToNormalPass {

    /** Ableitungskern. */
    public enum Kernel {
        /** 3×3-Sobel (1-2-1). */
        SOBEL(1, 2),
        /** 3×3-Scharr (3-10-3), rotationsgenauer. */
        SCHARR(3, 10);

        private final int side;
        private final int center;

        Kernel(int side, int center) {
            this.side = side;
            this.center = center;
        }
    }

    /** GLSL-Pendant zu {@link #generate}; Ausgabe ist die unkodierte Normale in RGB (Float-Ziel). */
    public static final String FRAGMENT_GLSL = """
            #version 330 core
            uniform sampler2D uHeightMap;
            uniform float uStrength;
            uniform float uSide;
            uniform float uCenter;
            out vec4 fragColor;
            float h(int dx, int dy) {
                ivec2 q = clamp(ivec2(gl_FragCoord.xy) + ivec2(dx, dy), ivec2(0), textureSize(uHeightMap, 0) - 1);
                return texelFetch(uHeightMap, q, 0).r;
            }
            void main() {
                float k = uStrength / (2.0 * (2.0 * uSide + uCenter));
                float gx = (uSide * (h(1, -1) - h(-1, -1)) + uCenter * (h(1, 0) - h(-1, 0))
                        + uSide * (h(1, 1) - h(-1, 1))) * k;
                float gy = (uSide * (h(-1, 1) - h(-1, -1)) + uCenter * (h(0, 1) - h(0, -1))
                        + uSide * (h(1, 1) - h(1, -1))) * k;
                fragColor = vec4(normalize(vec3(-gx, -gy, 1.0)), 1.0);
            }
            """;

    private HeightToNormalPass() {
    }

    /**
     * Erzeugt die Normal-Map.
     *
     * @param grid     Höhenkarte
     * @param kernel   Ableitungskern
     * @param strength Höhe in Texeln beim Wert {@code 1}
     * @return {@code 3 · width · height} Floats, Einheitsvektoren
     */
    public static float[] generate(HeightGrid grid, Kernel kernel, float strength) {
        int w = grid.width();
        int h = grid.height();
        float[] s = grid.samples();
        float a = kernel.side;
        float b = kernel.center;
        float k = strength / (2.0f * (2.0f * a + b));
        float[] out = new float[3 * w * h];
        for (int y = 0; y < h; y++) {
            int ym = Math.max(0, y - 1) * w;
            int y0 = y * w;
            int yp = Math.min(h - 1, y + 1) * w;
            for (int x = 0; x < w; x++) {
                int xm = Math.max(0, x - 1);
                int xp = Math.min(w - 1, x + 1);
                float gx = (a * (s[ym + xp] - s[ym + xm]) + b * (s[y0 + xp] - s[y0 + xm])
                        + a * (s[yp + xp] - s[yp + xm])) * k;
                float gy = (a * (s[yp + xm] - s[ym + xm]) + b * (s[yp + x] - s[ym + x])
                        + a * (s[yp + xp] - s[ym + xp])) * k;
                float inv = (float) (1.0 / Math.sqrt(gx * gx + gy * gy + 1.0));
                int o = 3 * (y0 + x);
                out[o] = -gx * inv;
                out[o + 1] = -gy * inv;
                out[o + 2] = inv;
            }
        }
        return out;
    }
}
