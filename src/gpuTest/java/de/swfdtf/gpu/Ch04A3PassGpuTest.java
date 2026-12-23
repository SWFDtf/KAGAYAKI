package de.swfdtf.gpu;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.swfdtf.graphics.CollisionParticleSimulator;
import de.swfdtf.graphics.HexBokehDofPass;
import de.swfdtf.graphics.LensEffectsPass;
import de.swfdtf.graphics.PlanarWaterPass;
import de.swfdtf.graphics.StencilSilhouettePass;
import de.swfdtf.graphics.TileMotionBlurPass;
import java.lang.management.ManagementFactory;
import org.joml.Matrix4f;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

/** Pässe der Ziele #1689 bis #1691 und #1693 bis #1695 auf echtem OpenGL. */
class Ch04A3PassGpuTest {

    private interface Texel {
        float[] at(int x, int y);
    }

    private static int texture(int w, int h, Texel texel) {
        float[] data = new float[w * h * 4];
        if (texel != null) {
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    System.arraycopy(texel.at(x, y), 0, data, (y * w + x) * 4, 4);
                }
            }
        }
        return GlPassSupport.texture(GL30.GL_RGBA32F, w, h, GL11.GL_RGBA, data);
    }

    private static void linear() {
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
    }

    private static float[] read(int fbo, int w, int h) {
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
        return GlPassSupport.read(w, h, GL11.GL_RGBA, 4);
    }

    @Test
    void hotspotPickingHitsDespiteLensDistortion() {
        try (GlTestContext gl = GlTestContext.create(64, 64); LensEffectsPass pass = new LensEffectsPass()) {
            int w = 512;
            int h = 256;
            double hx = 1.1;
            double hy = 0.55;
            int scene = texture(w, h, (x, y) -> {
                double dx = ((x + 0.5) / w * 2 - 1) * 2 - hx;
                double dy = (y + 0.5) / h * 2 - 1 - hy;
                float v = dx * dx + dy * dy < 0.05 * 0.05 ? 1 : 0;
                return new float[] {v, v, v, 1};
            });
            linear();
            int fbo = GlPassSupport.framebuffer(texture(w, h, null), w, h);
            LensEffectsPass.Lens lens = LensEffectsPass.Lens.forFocalLength(18, 1, 2);
            pass.render(scene, fbo, w, h, lens);
            float[] out = read(fbo, w, h);
            double sum = 0;
            double cx = 0;
            double cy = 0;
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    float g = out[(y * w + x) * 4 + 1];
                    sum += g;
                    cx += g * ((x + 0.5) / w * 2 - 1) * 2;
                    cy += g * ((y + 0.5) / h * 2 - 1);
                }
            }
            double[] picked = LensEffectsPass.toSource(lens, cx / sum, cy / sum);
            assertArrayEquals(new double[] {hx, hy}, picked, 0.015);
            assertTrue(Math.hypot(cx / sum - hx, cy / sum - hy) > 0.08, "Verzerrung wirksam");
            gl.assertNoGlError();
        }
    }

    @Test
    void blurredForegroundBleedsSoftlyOverSharpMiddleGround() {
        try (GlTestContext gl = GlTestContext.create(64, 64); HexBokehDofPass pass = new HexBokehDofPass(256, 256)) {
            int color = texture(256, 256, (x, y) -> x < 128 ? new float[] {1, 0, 0, 1} : new float[] {0, 0, 1, 1});
            int depth = texture(256, 256, (x, y) -> new float[] {x < 128 ? 0.6f : 2f, 0, 0, 0});
            int fbo = GlPassSupport.framebuffer(texture(256, 256, null), 256, 256);
            pass.render(color, depth, fbo, 50, 1.4, 2);
            float[] out = read(fbo, 256, 256);
            int row = 128 * 256;
            assertTrue(out[(row + 131) * 4] > 0.1f, "Vordergrund blutet aus: " + out[(row + 131) * 4]);
            for (int x = 112; x < 160; x++) {
                float step = out[(row + x) * 4] - out[(row + x + 1) * 4];
                assertTrue(step < 0.2f && step > -0.05f, "keine Halokante bei " + x + ": " + step);
            }
            assertEquals(0f, out[(row + 200) * 4], 1e-6f);
            assertEquals(1f, out[(row + 200) * 4 + 2], 1e-6f);
            gl.assertNoGlError();
        }
    }

    @Test
    void cameraPanBlursStaticBackgroundWithoutForegroundBleeding() {
        Matrix4f projection = new Matrix4f().perspective(1f, 2f, 0.1f, 100f);
        Matrix4f previous = new Matrix4f(projection).lookAt(0, 0, 0, 0, 0, -1, 0, 1, 0);
        Matrix4f current = new Matrix4f(projection).lookAt(1.2f, 0, 0, 1.2f, 0, -1, 0, 1, 0);
        float[] velocity = TileMotionBlurPass.cameraVelocity(previous, current, 0, 0, -10, 128, 64);
        assertTrue(velocity[0] < -5 && Math.abs(velocity[1]) < 1e-3, "Gegenrichtung: " + velocity[0]);
        try (GlTestContext gl = GlTestContext.create(64, 64);
             TileMotionBlurPass pass = new TileMotionBlurPass(128, 64)) {
            // Vordergrund: rotes Quadrat, das mit der Kamera ruht; Hintergrund: grün-blaue Streifen
            java.util.function.IntBinaryOperator front = (x, y) -> x >= 56 && x < 72 && y >= 24 && y < 40 ? 1 : 0;
            int color = texture(128, 64, (x, y) -> front.applyAsInt(x, y) == 1 ? new float[] {1, 0, 0, 1}
                    : x / 4 % 2 == 0 ? new float[] {0, 1, 0, 1} : new float[] {0, 0, 1, 1});
            int motion = texture(128, 64, (x, y) -> front.applyAsInt(x, y) == 1 ? new float[4]
                    : new float[] {velocity[0], velocity[1], 0, 0});
            int depth = texture(128, 64, (x, y) -> new float[] {front.applyAsInt(x, y) == 1 ? 1 : 10, 0, 0, 0});
            int fbo = GlPassSupport.framebuffer(texture(128, 64, null), 128, 64);
            pass.render(color, motion, depth, fbo);
            float[] out = read(fbo, 128, 64);
            for (int x = 20; x < 36; x++) {
                float green = out[(8 * 128 + x) * 4 + 1];
                assertTrue(green > 0.2f && green < 0.8f, "Hintergrund unscharf: " + green);
            }
            for (int y = 24; y < 40; y++) {
                for (int x = 40; x < 90; x++) {
                    float red = out[(y * 128 + x) * 4];
                    if (front.applyAsInt(x, y) == 1) {
                        assertTrue(red > 0.99f, "Vordergrund scharf: " + red);
                    } else {
                        assertEquals(0f, red, 1e-6f, "kein Ausbluten bei " + x);
                    }
                }
            }
            gl.assertNoGlError();
        }
    }

    private static final String QUAD_VERTEX = """
            #version 330 core
            uniform vec4 uRect;
            uniform float uZ;
            void main() {
                vec2 p = vec2(float(gl_VertexID & 1), float(gl_VertexID >> 1));
                gl_Position = vec4(mix(uRect.xy, uRect.zw, p), uZ, 1.0);
            }
            """;

    private static final String QUAD_FRAGMENT = """
            #version 330 core
            out vec4 color;
            void main() { color = vec4(1.0); }
            """;

    private static void quad(int program, float x0, float y0, float x1, float y1, float z) {
        GL20.glUniform4f(GL20.glGetUniformLocation(program, "uRect"), x0, y0, x1, y1);
        GL20.glUniform1f(GL20.glGetUniformLocation(program, "uZ"), z);
        GL11.glDrawArrays(GL11.GL_TRIANGLE_STRIP, 0, 4);
    }

    @Test
    void silhouetteAppearsExactlyWhereDepthFailsAndRefMatches() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            int program = GlPassSupport.program(QUAD_VERTEX, QUAD_FRAGMENT);
            GlPassSupport.framebuffer(texture(64, 64, null), 64, 64);
            int renderbuffer = GL30.glGenRenderbuffers();
            GL30.glBindRenderbuffer(GL30.GL_RENDERBUFFER, renderbuffer);
            GL30.glRenderbufferStorage(GL30.GL_RENDERBUFFER, GL30.GL_DEPTH24_STENCIL8, 64, 64);
            GL30.glFramebufferRenderbuffer(GL30.GL_FRAMEBUFFER, GL30.GL_DEPTH_STENCIL_ATTACHMENT,
                    GL30.GL_RENDERBUFFER, renderbuffer);
            GL30.glBindVertexArray(GL30.glGenVertexArrays());
            GL20.glUseProgram(program);
            GL11.glClear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_STENCIL_BUFFER_BIT);
            StencilSilhouettePass.markOccluder(0x10);
            quad(program, -1, -1, 0, 1, 0);
            StencilSilhouettePass.markOccluder(0x20);
            quad(program, 0, -1, 0.5f, 1, 0);
            GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
            StencilSilhouettePass.drawSilhouette(0x10);
            // untere Figurhälfte hinter den Verdeckern, obere davor
            quad(program, -0.5f, -0.5f, 0.75f, 0, 0.5f);
            quad(program, -0.5f, 0, 0.75f, 0.5f, -0.5f);
            StencilSilhouettePass.end();
            float[] out = GlPassSupport.read(64, 64, GL11.GL_RGBA, 4);
            for (int y = 0; y < 64; y++) {
                for (int x = 0; x < 64; x++) {
                    boolean expected = x >= 16 && x < 32 && y >= 16 && y < 32;
                    assertEquals(expected ? 1f : 0f, out[(y * 64 + x) * 4], 0f, x + "," + y);
                }
            }
            gl.assertNoGlError();
        }
    }

    @Test
    void sunkenPierTurnsDeepBlueGreenWithDepth() {
        try (GlTestContext gl = GlTestContext.create(64, 64); PlanarWaterPass pass = new PlanarWaterPass()) {
            float[] wood = {0.55f, 0.4f, 0.25f};
            int scene = texture(64, 64, (x, y) -> new float[] {wood[0], wood[1], wood[2], 1});
            linear();
            int depth = texture(64, 64, (x, y) -> new float[] {x < 32 ? 2f : x < 48 ? 0.2f : 0.005f, 0, 0, 0});
            int fbo = GlPassSupport.framebuffer(texture(64, 64, null), 64, 64);
            PlanarWaterPass.Water water = new PlanarWaterPass.Water(new float[] {0.9f, 0.25f, 0.3f},
                    new float[] {0.01f, 0.18f, 0.22f}, 0, 0, 0.05f);
            pass.render(scene, depth, fbo, 64, 64, water, 0);
            float[] out = read(fbo, 64, 64);
            float[] deep = java.util.Arrays.copyOfRange(out, 8 * 4, 8 * 4 + 3);
            assertArrayEquals(PlanarWaterPass.absorb(water, wood, 2), deep, 0.005f);
            assertTrue(deep[1] > deep[0] * 1.5f && deep[2] > deep[0] * 1.5f, "blau-grün");
            assertTrue(out[40 * 4] > out[40 * 4 + 1], "flach bleibt holzfarben");
            assertTrue(out[60 * 4] > 0.6f && out[60 * 4 + 2] > 0.6f, "Uferschaum");
            PlanarWaterPass.Water lively = new PlanarWaterPass.Water(water.absorption(), water.deepColor(), 0.01f,
                    1, 0.05f);
            pass.render(scene, depth, fbo, 64, 64, lively, 0);
            float[] first = read(fbo, 64, 64);
            pass.render(scene, depth, fbo, 64, 64, lively, 1.3f);
            float[] second = read(fbo, 64, 64);
            assertTrue(!java.util.Arrays.equals(first, second), "Kaustik animiert");
            gl.assertNoGlError();
        }
    }

    @Test
    void fiftyThousandCollidingParticlesStayAboveDepthSurface() {
        int count = 50_000;
        float[] initial = new float[count * 8];
        java.util.Random random = new java.util.Random(1);
        for (int i = 0; i < count; i++) {
            initial[i * 8] = random.nextFloat() * 1.6f - 0.8f;
            initial[i * 8 + 1] = random.nextFloat() * 1.6f - 0.8f;
            initial[i * 8 + 2] = 0.45f + random.nextFloat() * 0.04f;
            initial[i * 8 + 3] = 100;
            initial[i * 8 + 6] = 0.5f;
        }
        try (GlTestContext gl = GlTestContext.create(64, 64);
             CollisionParticleSimulator particles = new CollisionParticleSimulator(initial)) {
            int depth = texture(64, 64, (x, y) -> new float[] {0.5f, 0, 0, 0});
            float[] gravity = {0, 0, 0.5f};
            long uploaded = particles.uploadedBytes();
            for (int i = 0; i < 12; i++) {
                particles.step(depth, 1f / 60, gravity, 0.5f);
            }
            float[] state = particles.readBack();
            int bounced = 0;
            for (int i = 0; i < count; i++) {
                assertTrue(state[i * 8 + 2] <= 0.5001f, "durch die Oberfläche: " + state[i * 8 + 2]);
                bounced += state[i * 8 + 6] < 0 ? 1 : 0;
            }
            assertTrue(bounced > count / 4, "abgeprallt: " + bounced);
            GL11.glFinish();
            long best = Long.MAX_VALUE;
            for (int i = 0; i < 200; i++) {
                long start = System.nanoTime();
                particles.step(depth, 1f / 60, gravity, 0.5f);
                GL11.glFinish();
                best = Math.min(best, System.nanoTime() - start);
            }
            System.out.println("#1695 50.000 Partikel: " + best + " ns je Schritt inkl. glFinish, " + gl.renderer());
            int cores = Runtime.getRuntime().availableProcessors();
            double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
            if (cores >= 8 && load >= 0 && load < 0.75 * cores) {
                assertTrue(best < 1_200_000, "GPU-Zeit: " + best);
            }
            assertEquals(uploaded, particles.uploadedBytes());
            gl.assertNoGlError();
        }
    }
}
