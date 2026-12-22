package de.swfdtf.gpu;

import de.swfdtf.core.DeviceTierClassifier;
import de.swfdtf.core.QualityPreset;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.Arrays;
import java.util.Locale;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5541} auf echter GPU: Das Low-Tier-Profil hält im Benchmark stabile 30 FPS.
 *
 * <p>Der Test übernimmt Auflösung und Partikelzahl direkt aus {@link QualityPreset#forTier}. Das Szenario ist ein
 * synthetischer Partikel-Workload (alpha-gemischte Quads in einem Render-Ziel mit der Startauflösung), kein Spielbild.
 * Ein Beleg für die volle Render-Pipeline steht daher aus.</p>
 */
class LowTierQualityBenchmarkGpuTest {

    private static final int WINDOW_WIDTH = 1920;
    private static final int WINDOW_HEIGHT = 1080;
    private static final int MAX_PARTICLES = 8_000;
    private static final int WARMUP_FRAMES = 30;
    private static final int MEASURED_FRAMES = 300;
    private static final double BUDGET_MS = 1000.0 / 30.0;
    private static final long SEED = 5541L;

    private static final String VERTEX = """
            #version 330 core
            layout(location = 0) in vec2 aPos;
            layout(location = 1) in vec4 aColor;
            out vec4 vColor;
            void main() {
                gl_Position = vec4(aPos, 0.0, 1.0);
                vColor = aColor;
            }
            """;

    private static final String FRAGMENT = """
            #version 330 core
            in vec4 vColor;
            out vec4 fragColor;
            void main() {
                fragColor = vColor;
            }
            """;

    @Test
    void lowTierPresetHoldsThirtyFramesPerSecondInParticleBenchmark() {
        QualityPreset preset = QualityPreset.forTier(DeviceTierClassifier.Tier.LOW);
        assertFalse(preset.postProcessing(), "Low-Tier-Profil hat keine Nachbearbeitung");
        int width = (int) Math.round(WINDOW_WIDTH * preset.resolutionScale());
        int height = (int) Math.round(WINDOW_HEIGHT * preset.resolutionScale());
        int particles = preset.particleCount(MAX_PARTICLES);

        try (GlTestContext gl = GlTestContext.create(WINDOW_WIDTH, WINDOW_HEIGHT)) {
            long[] frameNs = runBenchmark(width, height, particles);
            gl.assertNoGlError();
            Arrays.sort(frameNs);
            double medianMs = frameNs[frameNs.length / 2] / 1.0e6;
            double p95Ms = frameNs[(int) Math.ceil(frameNs.length * 0.95) - 1] / 1.0e6;
            double meanMs = Arrays.stream(frameNs).average().orElse(0.0) / 1.0e6;
            System.out.println(String.format(Locale.ROOT,
                    "Low-Tier-Benchmark auf %s: %dx%d, %d Partikel, "
                            + "median %.2f ms, p95 %.2f ms, mittel %.2f ms (%.1f FPS)",
                    gl.renderer(), width, height, particles, medianMs, p95Ms, meanMs, 1000.0 / meanMs));
            assertTrue(p95Ms <= BUDGET_MS, "p95 " + p95Ms + " ms überschreitet 33.3 ms");
            assertTrue(1000.0 / meanMs >= 30.0, "mittlere Bildrate unter 30 FPS");
        }
    }

    private static long[] runBenchmark(int width, int height, int particles) {
        int program = GlPassSupport.program(VERTEX, FRAGMENT);
        int vao = GL30.glGenVertexArrays();
        GL30.glBindVertexArray(vao);
        int vbo = GL15.glGenBuffers();
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);
        FloatBuffer quads = particleQuads(particles);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, quads, GL15.GL_STATIC_DRAW);
        GL20.glVertexAttribPointer(0, 2, GL11.GL_FLOAT, false, 6 * Float.BYTES, 0L);
        GL20.glEnableVertexAttribArray(0);
        GL20.glVertexAttribPointer(1, 4, GL11.GL_FLOAT, false, 6 * Float.BYTES, 2L * Float.BYTES);
        GL20.glEnableVertexAttribArray(1);

        int texture = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, width, height, 0, GL11.GL_RGBA,
                GL11.GL_UNSIGNED_BYTE, (ByteBuffer) null);
        int fbo = GL30.glGenFramebuffers();
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, texture, 0);
        if (GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER) != GL30.GL_FRAMEBUFFER_COMPLETE) {
            throw new IllegalStateException("Render-Ziel unvollständig");
        }

        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glViewport(0, 0, width, height);
        GL20.glUseProgram(program);

        long[] frameNs = new long[MEASURED_FRAMES];
        for (int frame = 0; frame < WARMUP_FRAMES + MEASURED_FRAMES; frame++) {
            long start = System.nanoTime();
            GL11.glClearColor(0f, 0f, 0f, 1f);
            GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
            GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, particles * 6);
            GL11.glFinish();
            long elapsed = System.nanoTime() - start;
            if (frame >= WARMUP_FRAMES) {
                frameNs[frame - WARMUP_FRAMES] = elapsed;
            }
        }
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
        GL30.glDeleteFramebuffers(fbo);
        GL11.glDeleteTextures(texture);
        GL15.glDeleteBuffers(vbo);
        GL30.glDeleteVertexArrays(vao);
        GL20.glDeleteProgram(program);
        return frameNs;
    }

    /** Erzeugt pro Partikel ein Quad (zwei Dreiecke, je Eckpunkt Position und RGBA-Farbe). */
    private static FloatBuffer particleQuads(int particles) {
        Random rnd = new Random(SEED);
        FloatBuffer buffer = ByteBuffer.allocateDirect(particles * 6 * 6 * Float.BYTES)
                .order(ByteOrder.nativeOrder()).asFloatBuffer();
        for (int p = 0; p < particles; p++) {
            float cx = rnd.nextFloat() * 2f - 1f;
            float cy = rnd.nextFloat() * 2f - 1f;
            float half = 0.01f + rnd.nextFloat() * 0.02f;
            float r = rnd.nextFloat();
            float g = rnd.nextFloat();
            float b = rnd.nextFloat();
            float[][] corners = {
                {cx - half, cy - half}, {cx + half, cy - half}, {cx + half, cy + half},
                {cx - half, cy - half}, {cx + half, cy + half}, {cx - half, cy + half}
            };
            for (float[] corner : corners) {
                buffer.put(corner[0]).put(corner[1]).put(r).put(g).put(b).put(0.5f);
            }
        }
        buffer.flip();
        return buffer;
    }
}
