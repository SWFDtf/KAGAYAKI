package de.swfdtf.gpu;

import de.swfdtf.graphics.RenderGraphProfiler;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1707} auf echter GPU: Shadow, Depth, Clustered, Volumetric und PostFX werden je mit
 * {@code GL_TIME_ELAPSED} gemessen ({@link RenderGraphProfiler#openGl()}). Die Auswertung ({@code collect})
 * darf den Hauptthread nicht blockieren; gemessen wird ihre CPU-Zeit je Aufruf.
 */
class RenderGraphNamedPassesGpuTest {

    private static final String[] PASSES = {"Shadow", "Depth", "Clustered", "Volumetric", "PostFX"};
    private static final int FRAMES = 60;
    private static final int DRAWS_PER_PASS = 200;

    private static final String VS = """
            #version 330 core
            void main() {
                vec2 p = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2);
                gl_Position = vec4(p * 2.0 - 1.0, 0.0, 1.0);
            }
            """;

    private static final String FS = """
            #version 330 core
            uniform vec4 uColor;
            out vec4 frag;
            void main() {
                frag = uColor;
            }
            """;

    @Test
    void fivePassesReportGpuTimeAndCollectDoesNotBlock() {
        try (GlTestContext gl = GlTestContext.create(256, 256)) {
            int program = link();
            int vao = GL30.glGenVertexArrays();
            GL30.glBindVertexArray(vao);
            int colorLocation = GL20.glGetUniformLocation(program, "uColor");
            RenderGraphProfiler profiler = new RenderGraphProfiler(RenderGraphProfiler.openGl());

            List<Long> collectNanos = new ArrayList<>();
            for (int frame = 0; frame < FRAMES; frame++) {
                profiler.beginFrame();
                for (int p = 0; p < PASSES.length; p++) {
                    final float shade = (p + 1) / 6f;
                    profiler.pass(PASSES[p], 256L * 256L, 256L * 256L * 4L, DRAWS_PER_PASS, () -> {
                        GL20.glUseProgram(program);
                        GL20.glUniform4f(colorLocation, shade, shade, shade, 1f);
                        for (int d = 0; d < DRAWS_PER_PASS; d++) {
                            GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
                        }
                    });
                }
                profiler.endFrame();
                long start = System.nanoTime();
                profiler.collect();
                collectNanos.add(System.nanoTime() - start);
            }
            // Nachlauf ohne neue Bilder: Die Auswertung holt verspätete Ergebnisse nach, ohne zu warten.
            for (int extra = 0; extra < 2_000 && !allPassesReported(profiler); extra++) {
                profiler.collect();
            }

            Set<String> names = new HashSet<>();
            for (RenderGraphProfiler.PassStats stats : profiler.timeline().passes()) {
                names.add(stats.name());
                assertTrue(stats.nanos() > 0, stats.name() + " ohne GPU-Zeit");
            }
            for (String name : PASSES) {
                assertTrue(names.contains(name), "Pass fehlt: " + name);
            }
            gl.assertNoGlError();

            collectNanos.sort(Long::compare);
            long median = collectNanos.get(collectNanos.size() / 2);
            long max = collectNanos.get(collectNanos.size() - 1);
            System.out.printf("RenderGraph collect(): median %d ns, max %d ns%n", median, max);
            // Kriterium „0,0 ms“ wird als CPU-Zeit je Aufruf geprüft (Schwelle 0,1 ms), nur auf ruhigen Rechnern.
            int cores = Runtime.getRuntime().availableProcessors();
            double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
            Assumptions.assumeTrue(cores >= 8 && load >= 0 && load < 0.75 * cores, "Zeitgrenze nur ruhig");
            assertTrue(median < 100_000L, "collect() Median " + median + " ns");
        }
    }

    private static boolean allPassesReported(RenderGraphProfiler profiler) {
        Set<String> names = new HashSet<>();
        for (RenderGraphProfiler.PassStats stats : profiler.timeline().passes()) {
            names.add(stats.name());
        }
        return names.containsAll(List.of(PASSES));
    }

    private static int link() {
        int vs = compile(GL20.GL_VERTEX_SHADER, VS);
        int fs = compile(GL20.GL_FRAGMENT_SHADER, FS);
        int program = GL20.glCreateProgram();
        GL20.glAttachShader(program, vs);
        GL20.glAttachShader(program, fs);
        GL20.glLinkProgram(program);
        if (GL20.glGetProgrami(program, GL20.GL_LINK_STATUS) == GL11.GL_FALSE) {
            throw new IllegalStateException("link: " + GL20.glGetProgramInfoLog(program));
        }
        return program;
    }

    private static int compile(int type, String source) {
        int shader = GL20.glCreateShader(type);
        GL20.glShaderSource(shader, source);
        GL20.glCompileShader(shader);
        if (GL20.glGetShaderi(shader, GL20.GL_COMPILE_STATUS) == GL11.GL_FALSE) {
            throw new IllegalStateException("compile: " + GL20.glGetShaderInfoLog(shader));
        }
        return shader;
    }
}
