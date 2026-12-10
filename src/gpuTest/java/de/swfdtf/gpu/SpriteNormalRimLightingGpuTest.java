package de.swfdtf.gpu;

import de.swfdtf.graphics.SpriteNormalRimLighting;
import de.swfdtf.graphics.SpriteNormalRimLighting.Light;
import de.swfdtf.graphics.SpriteNormalRimLighting.Params;
import de.swfdtf.graphics.SpriteNormalRimLighting.Sprite;
import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1646} auf echter GPU: Der Shader {@link SpriteNormalRimLighting#FRAGMENT_SHADER_GLSL} beleuchtet eine
 * Figur mit Normal-Map-Falten, Emissive-Maske und tiefengeprüftem Rim für seitlich vorbeiziehende Punktlichter wie die
 * CPU-Referenz.
 */
class SpriteNormalRimLightingGpuTest {

    private static final int N = 64;

    private static Sprite figure() {
        float[] albedo = new float[4 * N * N];
        float[] normal = new float[3 * N * N];
        float[] emissive = new float[4 * N * N];
        for (int y = 0; y < N; y++) {
            for (int x = 0; x < N; x++) {
                int i = y * N + x;
                boolean in = Math.hypot(x + 0.5 - N / 2.0, y + 0.5 - N / 2.0) <= 24.0;
                albedo[4 * i] = in ? 0.8f : 0f;
                albedo[4 * i + 1] = in ? 0.7f : 0f;
                albedo[4 * i + 2] = in ? 0.6f : 0f;
                albedo[4 * i + 3] = in ? 1f : 0f;
                double nx = 0.6 * Math.sin(2.0 * Math.PI * (x + 0.5) / 16.0);
                normal[3 * i] = (float) (nx * 0.5 + 0.5);
                normal[3 * i + 1] = 0.5f;
                normal[3 * i + 2] = (float) (Math.sqrt(1.0 - nx * nx) * 0.5 + 0.5);
                boolean eye = Math.hypot(x + 0.5 - 40.0, y + 0.5 - 24.0) <= 2.5;
                emissive[4 * i] = 2.0f;
                emissive[4 * i + 1] = 1.0f;
                emissive[4 * i + 2] = 0.2f;
                emissive[4 * i + 3] = eye ? 1f : 0f;
            }
        }
        return new Sprite(N, N, albedo, normal, emissive, 16.0, 5.0);
    }

    private static float[] rgba(float[] rgb) {
        float[] out = new float[N * N * 4];
        for (int i = 0; i < N * N; i++) {
            out[4 * i] = rgb[3 * i];
            out[4 * i + 1] = rgb[3 * i + 1];
            out[4 * i + 2] = rgb[3 * i + 2];
            out[4 * i + 3] = 1f;
        }
        return out;
    }

    @Test
    void gpuLightingAndRimMatchCpuReferenceWhileLightPassesBy() {
        Sprite sprite = figure();
        float[] scene = new float[N * N];
        Arrays.fill(scene, 50f);
        for (int y = 0; y < N; y++) {
            for (int x = 54; x < N; x++) {
                scene[y * N + x] = 2f;
            }
        }
        try (GlTestContext gl = GlTestContext.create(64, 64);
             SpriteNormalRimLighting.GlPass pass = new SpriteNormalRimLighting.GlPass()) {
            int albedo = GlPassSupport.texture(GL30.GL_RGBA32F, N, N, GL11.GL_RGBA, sprite.albedo());
            int normal = GlPassSupport.texture(GL30.GL_RGBA32F, N, N, GL11.GL_RGBA, rgba(sprite.normal()));
            int emissive = GlPassSupport.texture(GL30.GL_RGBA32F, N, N, GL11.GL_RGBA, sprite.emissive());
            int depth = GlPassSupport.texture(GL30.GL_R32F, N, N, GL11.GL_RED, scene);
            int dst = GlPassSupport.texture(GL30.GL_RGBA32F, N, N, GL11.GL_RGBA, null);
            GlPassSupport.framebuffer(dst, N, N);
            Params params = Params.defaults();
            int total = 0;
            int mismatch = 0;
            double worst = 0.0;
            double rimPeak = 0.0;
            for (double lx : new double[]{-6.0, -2.5, 0.0, 2.5, 6.0}) {
                List<Light> lights = List.of(new Light(new Vec3(lx, 0.3, 1.5), 4f, 3.5f, 3f, 12.0),
                        new Light(new Vec3(-lx, -0.5, 2.0), 0.5f, 0.8f, 2f, 10.0));
                float[] cpu = SpriteNormalRimLighting.render(sprite, lights, scene, params);
                float[] cpuNoRim = SpriteNormalRimLighting.render(sprite, lights, scene, params.withRimIntensity(0.0));
                pass.render(albedo, normal, emissive, depth, sprite, lights, params);
                float[] gpu = GlPassSupport.read(N, N, GL11.GL_RGBA, 4);
                for (int i = 0; i < N * N * 4; i += 4) {
                    for (int c = 0; c < 3; c++) {
                        total++;
                        double err = Math.abs(gpu[i + c] - cpu[i + c]);
                        double tol = 2e-3 + 0.01 * Math.abs(cpu[i + c]);
                        worst = Math.max(worst, err);
                        rimPeak = Math.max(rimPeak, cpu[i + c] - cpuNoRim[i + c]);
                        if (err > tol) {
                            mismatch++;
                        }
                    }
                }
            }
            gl.assertNoGlError();
            System.out.printf("[#1646 GPU] %s: %d Kanalwerte, Abweichungen > Toleranz %d, größte Abweichung %.5f, "
                    + "Rim-Spitze %.2f%n", gl.renderer(), total, mismatch, worst, rimPeak);
            assertTrue(rimPeak > 0.5, "Rim wurde verglichen");
            assertTrue(mismatch <= total / 500, "GPU = CPU: " + mismatch + " Abweichungen von " + total);
        }
    }
}
