package de.swfdtf.gpu;

import de.swfdtf.core.PipelineStateCache;
import de.swfdtf.graphics.ShaderTranspiler;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * #5516 (OpenGL-Ersatz, kein Vulkan/WebGPU): der zweite Kontext wärmt die gespeicherten Effekt-Pipelines beim Laden
 * vor; der erste Effektaufruf danach bleibt unter 33 ms.
 */
class PipelineStateCacheGpuTest {

    @Test
    void secondStartHasNoSpikeOnFirstEffectCall(@TempDir Path temp) {
        int recorded;
        try (GlTestContext gl = GlTestContext.create(256, 256)) {
            PipelineStateCache cache = PipelineStateCache.open(temp, device(gl));
            for (ShaderTranspiler.ProgramSource program : ShaderTranspiler.engineCoreShaders()) {
                Map<String, String> stages = new HashMap<>();
                program.stages().forEach(stage -> stages.put(stage.stage().name(), stage.glsl()));
                if (stages.containsKey("VERTEX") && stages.containsKey("FRAGMENT")) {
                    PipelineStateCache.Description description =
                            new PipelineStateCache.Description(program.name(), stages);
                    // Aufgezeichnet wird nur, was auf diesem Treiber (GL 4.1) wirklich eine Pipeline ergibt.
                    try {
                        GL20.glDeleteProgram(link(description));
                        cache.record(description);
                    } catch (IllegalStateException e) {
                        System.out.println("#5516: nicht aufgezeichnet: " + description.id());
                    }
                }
            }
            recorded = cache.descriptions().size();
            cache.save();
        }
        try (GlTestContext gl = GlTestContext.create(256, 256)) {
            PipelineStateCache cache = PipelineStateCache.open(temp, device(gl));
            int vao = GL30.glGenVertexArrays();
            GL30.glBindVertexArray(vao);
            List<Integer> programs = new ArrayList<>();
            int warmed = cache.prewarm(description -> {
                int program = link(description);
                programs.add(program);
                draw(program);
            });
            assertEquals(recorded, warmed);
            GL11.glFinish();
            long worst = 0;
            for (int program : programs) {
                long start = System.nanoTime();
                draw(program);
                GL11.glFinish();
                worst = Math.max(worst, System.nanoTime() - start);
            }
            System.out.printf(Locale.ROOT, "#5516: %d Pipelines, erster Effektaufruf max %.3f ms%n",
                    warmed, worst / 1e6);
            assertTrue(worst < 33_000_000L, "Frame-Spitze " + worst + " ns");
            programs.forEach(GL20::glDeleteProgram);
            GL30.glDeleteVertexArrays(vao);
        }
    }

    private static String device(GlTestContext gl) {
        return gl.renderer() + '|' + GL11.glGetString(GL11.GL_VERSION);
    }

    private static void draw(int program) {
        GL20.glUseProgram(program);
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
    }

    private static int link(PipelineStateCache.Description description) {
        int program = GL20.glCreateProgram();
        attach(program, GL20.GL_VERTEX_SHADER, description.stages().get("VERTEX"));
        attach(program, GL20.GL_FRAGMENT_SHADER, description.stages().get("FRAGMENT"));
        GL20.glLinkProgram(program);
        if (GL20.glGetProgrami(program, GL20.GL_LINK_STATUS) == GL11.GL_FALSE) {
            String log = GL20.glGetProgramInfoLog(program);
            GL20.glDeleteProgram(program);
            throw new IllegalStateException(description.id() + ": " + log);
        }
        return program;
    }

    private static void attach(int program, int type, String source) {
        int shader = GL20.glCreateShader(type);
        GL20.glShaderSource(shader, source);
        GL20.glCompileShader(shader);
        GL20.glAttachShader(program, shader);
        GL20.glDeleteShader(shader);
    }
}
