package de.swfdtf.gpu;

import de.swfdtf.graphics.LitSpriteMaterial;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1433} auf echter GPU: Der Shader aus {@link LitSpriteMaterial#LIT_FUNCTIONS_GLSL} liefert über
 * {@code roughness} 0 bis 1 (Kugelnormalen, umlaufendes Licht, Metall/Dielektrikum im Wechsel) keine NaN-Pixel und
 * stimmt mit der CPU-Referenz überein.
 */
class LitSpriteMaterialGpuTest {

    private static final int SIZE = 96;
    private static final double LZ = Math.sqrt(1.0 - 0.95 * 0.95);

    private static final String FRAGMENT = "#version 330 core\n" + LitSpriteMaterial.LIT_FUNCTIONS_GLSL + """
            in vec2 vUv;
            out vec4 fragColor;
            void main() {
                vec2 p = vUv * 2.0 - 1.0;
                float rr = dot(p, p);
                vec3 n = rr < 1.0 ? vec3(p, sqrt(1.0 - rr)) : vec3(normalize(p), 0.0);
                float ang = vUv.y * 6.28318530718;
                vec3 l = vec3(cos(ang) * 0.95, sin(ang) * 0.95, sqrt(1.0 - 0.9025));
                float metal = mod(floor(vUv.x * 8.0), 2.0);
                vec3 c = shadeLit(n, l, vec3(0.0, 0.0, 1.0), vec3(0.8, 0.5, 0.2), vUv.x, metal, vec3(0.0),
                                  vec3(3.0));
                fragColor = vec4(c, 1.0);
            }
            """;

    @Test
    void gpuShadingHasNoNaNPixelsAndMatchesCpuReference() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            int dst = GlPassSupport.texture(GL30.GL_RGBA32F, SIZE, SIZE, GL11.GL_RGBA, null);
            GlPassSupport.framebuffer(dst, SIZE, SIZE);
            GL30.glBindVertexArray(GL30.glGenVertexArrays());
            int prog = GlPassSupport.program(GlPassSupport.FULLSCREEN_VERTEX, FRAGMENT);
            GL20.glUseProgram(prog);
            GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
            float[] out = GlPassSupport.read(SIZE, SIZE, GL11.GL_RGBA, 4);
            gl.assertNoGlError();

            int nan = 0;
            int mismatch = 0;
            double worstRel = 0;
            double peak = 0;
            for (int y = 0; y < SIZE; y++) {
                for (int x = 0; x < SIZE; x++) {
                    double u = (x + 0.5) / SIZE;
                    double v = (y + 0.5) / SIZE;
                    double px = u * 2 - 1;
                    double py = v * 2 - 1;
                    double rr = px * px + py * py;
                    double[] n = rr < 1 ? new double[]{px, py, Math.sqrt(1 - rr)}
                            : new double[]{px / Math.sqrt(rr), py / Math.sqrt(rr), 0};
                    double ang = v * 2 * Math.PI;
                    double[] l = {Math.cos(ang) * 0.95, Math.sin(ang) * 0.95, LZ};
                    float metal = (float) (Math.floor(u * 8) % 2);
                    float[] ref = new LitSpriteMaterial(new float[]{0.8f, 0.5f, 0.2f}, (float) u, metal,
                            new float[3]).shade(n, l, new double[]{0, 0, 1}, new float[]{3, 3, 3});
                    for (int c = 0; c < 3; c++) {
                        float g = out[(y * SIZE + x) * 4 + c];
                        if (Float.isNaN(g) || Float.isInfinite(g)) {
                            nan++;
                            continue;
                        }
                        peak = Math.max(peak, g);
                        double rel = Math.abs(g - ref[c]) / Math.max(Math.abs(ref[c]), 0.05);
                        worstRel = Math.max(worstRel, rel);
                        if (rel > 0.03) {
                            mismatch++;
                        }
                    }
                }
            }
            System.out.printf("[#1433 GPU] %s: NaN-Pixel %d, Abweichung > 3 %%: %d von %d, größte relative "
                    + "Abweichung %.4f, Spitzenwert %.1f%n", gl.renderer(), nan, mismatch, SIZE * SIZE * 3,
                    worstRel, peak);
            assertEquals(0, nan, "keine NaN-/Inf-Pixel");
            assertFalse(peak <= 0, "etwas wurde gezeichnet");
            assertTrue(mismatch <= SIZE * SIZE * 3 / 200, "GPU = CPU: " + mismatch + " Abweichungen");
        }
    }
}
