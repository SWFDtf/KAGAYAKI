package de.swfdtf.gpu;

import de.swfdtf.core.GpuTimestampProfiler;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL33;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1245} auf echter GPU: Shadow-, Geometry-, PostFX-, Text- und Studio-UI-Pass (je eigenes Render-Ziel)
 * werden mit doppelt gepufferten {@code GL_TIMESTAMP}-Queries instrumentiert; die Pass-Summe weicht je Frame um
 * höchstens 5 % von der Frame-GPU-Zeit ab (gegen die Frame-Zeitstempel und gegen eine unabhängige
 * {@code GL_TIME_ELAPSED}-Query). Der Loop läuft im 60-Hz-Takt ohne {@code glFinish} und ohne blockierende
 * Query-Abfragen. Apple-OpenGL 4.1 (Metal) meldet 0 Zählerbits für {@code GL_TIMESTAMP} — dort wird der Test
 * übersprungen (Kriterium auf dieser Hardware nicht messbar).
 */
class GpuTimestampProfilerGpuTest {

    private static final int W = 1280;
    private static final int H = 720;
    private static final int FRAMES = 120;
    private static final long FRAME_PERIOD_NANOS = 16_666_667L;
    private static final GpuTimestampProfiler.Pass[] PASSES = GpuTimestampProfiler.Pass.values();

    private static final String VS = """
            #version 330 core
            void main() {
                vec2 p = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2);
                gl_Position = vec4(p * 2.0 - 1.0, 0.0, 1.0);
            }
            """;
    private static final String FS = """
            #version 330 core
            uniform int uIter;
            out vec4 color;
            void main() {
                vec2 uv = gl_FragCoord.xy * 0.001;
                float a = 0.0;
                for (int i = 0; i < uIter; i++) {
                    a += sin(uv.x * float(i) + a) * cos(uv.y + float(i) * 0.37);
                }
                color = vec4(fract(a), uv, 1.0);
            }
            """;

    @Test
    void passSumMatchesFrameGpuTimeWithinFivePercentWithoutStall() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            int counterBits = GpuTimestampProfiler.timestampCounterBits();
            System.out.printf("#1245: %s, GL_TIMESTAMP-Zählerbits = %d%n", gl.renderer(), counterBits);
            Assumptions.assumeTrue(counterBits > 0, "Treiber ohne GL_TIMESTAMP (" + gl.renderer()
                    + "): Kriterium auf dieser GPU nicht messbar");
            int program = program();
            int iterLoc = GL20.glGetUniformLocation(program, "uIter");
            int vao = GL30.glGenVertexArrays();
            // Jeder Pass rendert wie in der Engine in sein eigenes Ziel (Shadow-Map, G-Buffer, PostFX, Text, UI)
            int[][] targetSize = {{2048, 2048}, {W, H}, {W, H}, {W, H}, {W, H}};
            int[] fbos = new int[targetSize.length];
            int[] textures = new int[targetSize.length];
            for (int i = 0; i < fbos.length; i++) {
                textures[i] = GL11.glGenTextures();
                GL11.glBindTexture(GL11.GL_TEXTURE_2D, textures[i]);
                GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, targetSize[i][0], targetSize[i][1], 0,
                        GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, (ByteBuffer) null);
                fbos[i] = GL30.glGenFramebuffers();
                GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbos[i]);
                GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D,
                        textures[i], 0);
                assertEquals(GL30.GL_FRAMEBUFFER_COMPLETE, GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER));
            }
            GL20.glUseProgram(program);
            GL30.glBindVertexArray(vao);

            // Arbeitslast je Pass (Fullscreen-Draws × Schleifeniterationen)
            int[] draws = {2, 4, 2, 1, 1};
            int[] iters = {40, 60, 30, 20, 10};
            int[] elapsedQueries = new int[FRAMES];
            List<GpuTimestampProfiler.FrameTiming> timings = new ArrayList<>();
            try (GpuTimestampProfiler profiler = new GpuTimestampProfiler(GpuTimestampProfiler.openGl(), 2)) {
                for (int f = 0; f < FRAMES; f++) {
                    long frameStart = System.nanoTime();
                    elapsedQueries[f] = GL15.glGenQueries();
                    GL15.glBeginQuery(GL33.GL_TIME_ELAPSED, elapsedQueries[f]);
                    profiler.beginFrame();
                    for (int p = 0; p < PASSES.length; p++) {
                        profiler.beginPass(PASSES[p]);
                        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbos[p]);
                        GL11.glViewport(0, 0, targetSize[p][0], targetSize[p][1]);
                        GL20.glUniform1i(iterLoc, iters[p]);
                        for (int d = 0; d < draws[p]; d++) {
                            GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
                        }
                        profiler.endPass(PASSES[p]);
                    }
                    profiler.endFrame();
                    GL15.glEndQuery(GL33.GL_TIME_ELAPSED);
                    GL11.glFlush();
                    profiler.poll().ifPresent(timings::add);
                    // 60-Hz-Takt wie ein vsync-begrenzter Spiel-Loop (Wartezeit auf der CPU, kein GPU-Sync)
                    long next = frameStart + FRAME_PERIOD_NANOS;
                    while (System.nanoTime() < next) {
                        Thread.onSpinWait();
                    }
                }
                // Ausklingen ohne neue Arbeit: nur nicht-blockierende Abholung, kein glFinish
                long deadline = System.nanoTime() + 2_000_000_000L;
                while (System.nanoTime() < deadline) {
                    profiler.collectAvailable();
                    for (var t = profiler.poll(); t.isPresent(); t = profiler.poll()) {
                        timings.add(t.get());
                    }
                    Thread.onSpinWait();
                }
                System.out.printf("#1245: %d Frames ausgewertet, %d verworfen (nicht rechtzeitig verfügbar)%n",
                        timings.size(), profiler.droppedFrames());
            }
            gl.assertNoGlError();
            assertTrue(timings.size() >= FRAMES / 2, "zu wenige ausgewertete Frames: " + timings.size());

            double worstTs = 0;
            double worstElapsed = 0;
            for (GpuTimestampProfiler.FrameTiming t : timings) {
                for (GpuTimestampProfiler.Pass p : PASSES) {
                    assertTrue(t.pass(p) > 0, "Pass " + p + " ohne GPU-Zeit: " + t);
                }
                assertTrue(t.frameNanos() > 0, "Frame-GPU-Zeit muss > 0 sein: " + t);
                worstTs = Math.max(worstTs, t.deviation());
                // Unabhängige Referenz erst nach dem Loop abholen (außerhalb des Profilings)
                long elapsed = GL33.glGetQueryObjecti64(elapsedQueries[(int) t.frameIndex()], GL15.GL_QUERY_RESULT);
                worstElapsed = Math.max(worstElapsed, Math.abs(t.sumPassNanos() - elapsed) / (double) elapsed);
            }
            for (int q : elapsedQueries) {
                GL15.glDeleteQueries(q);
            }
            System.out.printf("#1245: max. Abweichung Pass-Summe vs. Frame-Zeitstempel %.2f %%, vs. GL_TIME_ELAPSED"
                    + " %.2f %%; Beispiel %s%n", worstTs * 100, worstElapsed * 100, timings.get(timings.size() / 2));
            assertTrue(worstTs <= 0.05, "Abweichung gegen Frame-Zeitstempel: " + worstTs);
            assertTrue(worstElapsed <= 0.05, "Abweichung gegen GL_TIME_ELAPSED: " + worstElapsed);

            GL30.glBindVertexArray(0);
            GL30.glDeleteVertexArrays(vao);
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
            for (int i = 0; i < fbos.length; i++) {
                GL30.glDeleteFramebuffers(fbos[i]);
                GL11.glDeleteTextures(textures[i]);
            }
            GL20.glDeleteProgram(program);
            gl.assertNoGlError();
        }
    }

    private static int program() {
        int vs = shader(GL20.GL_VERTEX_SHADER, VS);
        int fs = shader(GL20.GL_FRAGMENT_SHADER, FS);
        int p = GL20.glCreateProgram();
        GL20.glAttachShader(p, vs);
        GL20.glAttachShader(p, fs);
        GL20.glLinkProgram(p);
        assertEquals(GL11.GL_TRUE, GL20.glGetProgrami(p, GL20.GL_LINK_STATUS), GL20.glGetProgramInfoLog(p));
        GL20.glDeleteShader(vs);
        GL20.glDeleteShader(fs);
        return p;
    }

    private static int shader(int type, String src) {
        int s = GL20.glCreateShader(type);
        GL20.glShaderSource(s, src);
        GL20.glCompileShader(s);
        assertEquals(GL11.GL_TRUE, GL20.glGetShaderi(s, GL20.GL_COMPILE_STATUS), GL20.glGetShaderInfoLog(s));
        return s;
    }
}
