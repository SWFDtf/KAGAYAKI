package de.swfdtf.gpu;

import de.swfdtf.graphics.BurnEdgeDissolve;
import de.swfdtf.graphics.FoliageSwayShader;
import de.swfdtf.graphics.GoboProjector2D;
import de.swfdtf.graphics.Ssao2DPass;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Ziele {@code #1461}, {@code #1462}, {@code #1468}, {@code #1486} auf echter GPU. */
class Ch03A2LightGpuTest {

    private static final int N = 128;

    @Test
    void goboStaysInsideItsConeEvenWithRepeatWrap() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            float[] scene = new float[N * N * 4];
            Arrays.fill(scene, 0.5f);
            float[] gobo = new float[8 * 8 * 4];
            for (int i = 0; i < 64; i++) {
                gobo[4 * i] = i % 8 == 0 ? 1f : 0f;
                gobo[4 * i + 1] = i % 8 != 0 && i % 8 != 7 ? 1f : 0f;
                gobo[4 * i + 2] = i % 8 == 7 ? 1f : 0f;
                gobo[4 * i + 3] = 1f;
            }
            int sceneTex = GlPassSupport.texture(GL30.GL_RGBA32F, N, N, GL11.GL_RGBA, scene);
            int goboTex = GlPassSupport.texture(GL30.GL_RGBA32F, 8, 8, GL11.GL_RGBA, gobo);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_REPEAT);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_REPEAT);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
            Ch03A2Support.target(N, N);
            int p = Ch03A2Support.use(GoboProjector2D.FRAGMENT_GLSL);
            Ch03A2Support.bind(p, "uScene", 0, sceneTex);
            Ch03A2Support.bind(p, "uGobo", 1, goboTex);
            GL20.glUniform2f(Ch03A2Support.at(p, "uSize"), N, N);
            for (GoboProjector2D.Light light : new GoboProjector2D.Light[] {
                new GoboProjector2D.Light(64, 8, 0, 1, Math.toRadians(25), 110),
                new GoboProjector2D.Light(64, 64, 1, 0, 0, 40)}) {
                GL20.glUniform2f(Ch03A2Support.at(p, "uLightPos"), (float) light.x(), (float) light.y());
                GL20.glUniform2f(Ch03A2Support.at(p, "uLightDir"), (float) light.dirX(), (float) light.dirY());
                GL20.glUniform1f(Ch03A2Support.at(p, "uTanHalf"), (float) light.tanHalf());
                GL20.glUniform1f(Ch03A2Support.at(p, "uRange"), (float) light.range());
                GL20.glUniform3f(Ch03A2Support.at(p, "uColor"), 1f, 0.5f, 1f);
                float[] out = Ch03A2Support.draw(N, N);
                int lit = 0;
                for (int i = 0; i < N * N; i++) {
                    double[] hit = GoboProjector2D.project(light, i % N + 0.5, i / N + 0.5);
                    if (hit == null) {
                        assertEquals(0.5f, out[4 * i], 0f, "außerhalb unverändert");
                        assertEquals(0.5f, out[4 * i + 1], 0f);
                        assertEquals(0.5f, out[4 * i + 2], 0f);
                    } else {
                        lit++;
                        assertTrue(out[4 * i + 1] <= 0.5f + 0.25f + 1e-4f, "Farbfilter dämpft Grün");
                        if (hit[0] < 1.0 / 16) {
                            assertEquals(0.5f, out[4 * i + 2], 1e-6f, "kein Wrap vom rechten Rand");
                        }
                        if (hit[0] > 15.0 / 16) {
                            assertEquals(0.5f, out[4 * i], 1e-6f, "kein Wrap vom linken Rand");
                        }
                    }
                }
                assertTrue(lit > 500);
            }
            gl.assertNoGlError();
        }
    }

    @Test
    void ssaoMatchesCpuReference() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            float[] depth = new float[N * N];
            float[] height = new float[N * N];
            for (int i = 0; i < N * N; i++) {
                int x = i % N;
                int y = i / N;
                boolean chair = x >= 20 && x < 50 && y >= 40 && y < 90;
                boolean near = x >= 90 && y >= 20;
                depth[i] = near ? 2f : chair ? 9.9f : 10f;
                height[i] = near ? 40f : chair ? y - 39 : 0f;
            }
            Ssao2DPass pass = new Ssao2DPass(10, 0.5, 6, 2.5);
            float[] cpu = pass.render(depth, height, N, N);
            int d = GlPassSupport.texture(GL30.GL_R32F, N, N, GL11.GL_RED, depth);
            int h = GlPassSupport.texture(GL30.GL_R32F, N, N, GL11.GL_RED, height);
            Ch03A2Support.target(N, N);
            int p = Ch03A2Support.use(Ssao2DPass.FRAGMENT_GLSL);
            Ch03A2Support.bind(p, "uDepth", 0, d);
            Ch03A2Support.bind(p, "uHeight", 1, h);
            GL20.glUniform2iv(Ch03A2Support.at(p, "uOffsets"), pass.offsets());
            GL20.glUniform1fv(Ch03A2Support.at(p, "uWeights"), pass.weights());
            GL20.glUniform1f(Ch03A2Support.at(p, "uDepthRange"), 0.5f);
            GL20.glUniform1f(Ch03A2Support.at(p, "uHeightScale"), 6f);
            GL20.glUniform1f(Ch03A2Support.at(p, "uStrength"), 2.5f);
            float[] out = Ch03A2Support.draw(N, N);
            gl.assertNoGlError();
            for (int i = 0; i < N * N; i++) {
                assertEquals(cpu[i], out[4 * i], 1e-4f, "Pixel " + i);
            }
            assertTrue(out[4 * (39 * N + 35)] < 0.9f, "Kontakt unter dem Stuhl");
            assertEquals(1f, out[4 * (60 * N + 85)], 0f, "kein Halo neben dem Vordergrund");
        }
    }

    @Test
    void burnWidthAndHdrColorAreIndependent() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            float[] sprite = new float[N * 4];
            Arrays.fill(sprite, 1f);
            float[] mask = new float[N];
            for (int i = 0; i < N; i++) {
                mask[i] = (i + 0.5f) / N;
            }
            int s = GlPassSupport.texture(GL30.GL_RGBA16F, N, 1, GL11.GL_RGBA, sprite);
            int m = GlPassSupport.texture(GL30.GL_R32F, N, 1, GL11.GL_RED, mask);
            GlPassSupport.framebuffer(GlPassSupport.texture(GL30.GL_RGBA16F, N, 1, GL11.GL_RGBA, null), N, 1);
            int p = Ch03A2Support.use(BurnEdgeDissolve.FRAGMENT_GLSL);
            Ch03A2Support.bind(p, "uSprite", 0, s);
            Ch03A2Support.bind(p, "uMask", 1, m);
            GL20.glUniform1f(Ch03A2Support.at(p, "uAshWidth"), 0.1f);
            GL20.glUniform3f(Ch03A2Support.at(p, "uAshColor"), 0.1f, 0.1f, 0.1f);
            float[] narrow = burn(p, 0.5f, 0.1f, 8f);
            float[] wide = burn(p, 0.5f, 0.25f, 8f);
            float[] recolored = burn(p, 0.5f, 0.1f, 3f);
            assertEquals(0.1 * N, count(narrow, 8f), 1.0);
            assertEquals(0.25 * N, count(wide, 8f), 1.0);
            for (int i = 0; i < N; i++) {
                assertEquals(narrow[4 * i] == 8f, recolored[4 * i] == 3f, "Band unabhängig von der Farbe");
                BurnEdgeDissolve.Zone zone = BurnEdgeDissolve.zone(mask[i], 0.5f, 0.1f, 0.1f);
                assertEquals(zone == BurnEdgeDissolve.Zone.EMBER, narrow[4 * i] == 8f);
            }
            assertEquals(N, count(burn(p, 0f, 0.1f, 8f), 1f));
            assertEquals(N, count(burn(p, 1f, 0.1f, 8f), 0f));
            gl.assertNoGlError();
        }
    }

    private static float[] burn(int p, float progress, float width, float emissive) {
        GL20.glUniform1f(Ch03A2Support.at(p, "uProgress"), progress);
        GL20.glUniform1f(Ch03A2Support.at(p, "uEdgeWidth"), width);
        GL20.glUniform3f(Ch03A2Support.at(p, "uEmissive"), emissive, emissive / 2, 0f);
        return Ch03A2Support.draw(N, 1);
    }

    private static int count(float[] rgba, float red) {
        int n = 0;
        for (int i = 0; i < rgba.length; i += 4) {
            n += rgba[i] == red ? 1 : 0;
        }
        return n;
    }

    @Test
    void anchoredRootVerticesNeverMove() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            float[] vertices = {
                13.37f, 0.25f, 0f, 0.3f, 0f, 0f, 0f, 0f,
                -7.1f, 99.9f, 1f, 0.3f, 0f, 0f, 0f, 0f,
            };
            GL30.glBindVertexArray(GL30.glGenVertexArrays());
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, GL15.glGenBuffers());
            GL15.glBufferData(GL15.GL_ARRAY_BUFFER, vertices, GL15.GL_STATIC_DRAW);
            GL20.glVertexAttribPointer(0, 2, GL11.GL_FLOAT, false, 32, 0L);
            GL20.glVertexAttribPointer(1, 4, GL11.GL_FLOAT, false, 32, 8L);
            GL20.glEnableVertexAttribArray(0);
            GL20.glEnableVertexAttribArray(1);
            int p = GlPassSupport.program(FoliageSwayShader.VERTEX_GLSL, FoliageSwayShader.FRAGMENT_GLSL, "vPos");
            GL20.glUseProgram(p);
            int out = GL15.glGenBuffers();
            GL30.glBindBufferBase(GL30.GL_TRANSFORM_FEEDBACK_BUFFER, 0, out);
            GL15.glBufferData(GL30.GL_TRANSFORM_FEEDBACK_BUFFER, 16L, GL15.GL_STREAM_READ);
            FoliageSwayShader.Wind wind = new FoliageSwayShader.Wind(12, 3, 0.8, 50, 2, 0.25);
            GL20.glUniform2f(Ch03A2Support.at(p, "uWind"), 12f, 3f);
            GL20.glUniform1f(Ch03A2Support.at(p, "uFrequency"), 0.8f);
            GL20.glUniform1f(Ch03A2Support.at(p, "uWavelength"), 50f);
            GL20.glUniform1f(Ch03A2Support.at(p, "uBreath"), 2f);
            GL20.glUniform1f(Ch03A2Support.at(p, "uBreathFrequency"), 0.25f);
            GL11.glEnable(GL30.GL_RASTERIZER_DISCARD);
            double moved = 0;
            for (int step = 0; step < 100; step++) {
                float time = step * 0.137f;
                GL20.glUniform1f(Ch03A2Support.at(p, "uTime"), time);
                GL30.glBeginTransformFeedback(GL11.GL_POINTS);
                GL11.glDrawArrays(GL11.GL_POINTS, 0, 2);
                GL30.glEndTransformFeedback();
                float[] pos = new float[4];
                GL15.glGetBufferSubData(GL30.GL_TRANSFORM_FEEDBACK_BUFFER, 0L, pos);
                assertArrayEquals(new float[] {13.37f, 0.25f}, new float[] {pos[0], pos[1]}, 0f);
                double[] cpu = FoliageSwayShader.displace(wind, time, -7.1f, 99.9f, 1, 0.3f);
                assertEquals(cpu[0], pos[2], 1e-3);
                assertEquals(cpu[1], pos[3], 1e-3);
                moved = Math.max(moved, Math.abs(pos[2] + 7.1f));
            }
            assertTrue(moved > 5);
            gl.assertNoGlError();
        }
    }
}
