package de.swfdtf.graphics;

/**
 * Emissive-Mask-Bloom-Routing ({@code #1455}): Nur der Emissionskanal des MRT-Ziels speist den HDR-Bloom. Die
 * Farbe (helle UI, weißer Text) wird nie gefiltert und kann deshalb keinen Halo erzeugen.
 *
 * <p>Bilder sind linear, {@code 3 · width · height} Floats. Der Bloom ist ein separabler Gauß-Filter mit
 * {@code sigma = radius / 2}, Ränder werden geklemmt.</p>
 */
public final class SelectiveEmissionPass {

    /** Separabler Gauß-Durchgang über den Emissionspuffer; {@code uStep} ist {@code (1,0)} oder {@code (0,1)}. */
    public static final String BLUR_FRAGMENT_GLSL = """
            #version 330 core
            uniform sampler2D uSource;
            uniform ivec2 uStep;
            uniform int uRadius;
            out vec4 fragColor;
            void main() {
                ivec2 size = textureSize(uSource, 0);
                float sigma = float(uRadius) * 0.5;
                vec3 sum = vec3(0.0);
                float total = 0.0;
                for (int i = -uRadius; i <= uRadius; i++) {
                    ivec2 q = clamp(ivec2(gl_FragCoord.xy) + uStep * i, ivec2(0), size - 1);
                    float w = exp(-float(i * i) / (2.0 * sigma * sigma));
                    sum += texelFetch(uSource, q, 0).rgb * w;
                    total += w;
                }
                fragColor = vec4(sum / total, 1.0);
            }
            """;

    /** Addiert den gefilterten Emissions-Bloom auf die Farbe. */
    public static final String COMPOSITE_FRAGMENT_GLSL = """
            #version 330 core
            uniform sampler2D uColor;
            uniform sampler2D uBloom;
            uniform float uStrength;
            out vec4 fragColor;
            void main() {
                ivec2 px = ivec2(gl_FragCoord.xy);
                fragColor = vec4(texelFetch(uColor, px, 0).rgb + uStrength * texelFetch(uBloom, px, 0).rgb, 1.0);
            }
            """;

    private SelectiveEmissionPass() {
    }

    /**
     * Berechnet Farbe plus Bloom des Emissionskanals.
     *
     * @param color    Farb-Attachment
     * @param emission Emissions-Attachment
     * @param width    Breite
     * @param height   Höhe
     * @param radius   Filterradius in Pixeln ({@code >= 1})
     * @param strength Bloom-Stärke
     * @return Ergebnisbild
     * @throws IllegalArgumentException bei unpassenden Größen oder {@code radius < 1}
     */
    public static float[] composite(float[] color, float[] emission, int width, int height, int radius,
                                    float strength) {
        if (color.length != 3 * width * height || emission.length != color.length || radius < 1) {
            throw new IllegalArgumentException("Puffergröße oder Radius passt nicht");
        }
        float[] bloom = blur(blur(emission, width, height, radius, 1, 0), width, height, radius, 0, 1);
        float[] out = color.clone();
        for (int i = 0; i < out.length; i++) {
            out[i] += strength * bloom[i];
        }
        return out;
    }

    private static float[] blur(float[] src, int w, int h, int radius, int sx, int sy) {
        double sigma = radius * 0.5;
        double[] weights = new double[2 * radius + 1];
        double total = 0.0;
        for (int i = -radius; i <= radius; i++) {
            weights[i + radius] = Math.exp(-(i * i) / (2.0 * sigma * sigma));
            total += weights[i + radius];
        }
        float[] out = new float[src.length];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                for (int c = 0; c < 3; c++) {
                    double sum = 0.0;
                    for (int i = -radius; i <= radius; i++) {
                        int qx = Math.clamp(x + sx * i, 0, w - 1);
                        int qy = Math.clamp(y + sy * i, 0, h - 1);
                        sum += src[3 * (qy * w + qx) + c] * weights[i + radius];
                    }
                    out[3 * (y * w + x) + c] = (float) (sum / total);
                }
            }
        }
        return out;
    }
}
