package de.swfdtf.gpu;

import de.swfdtf.core.ShaderBinaryCache;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.ShaderProgram;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL41;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** Echter Treiber: Zweitstart der 2D-Pipeline ohne Shader-Übersetzung ({@code #5561}). */
class ShaderBinaryCacheGpuTest {

    @TempDir
    Path dir;

    private ShaderBinaryCache start(ShaderBinaryCache.Backend backend) {
        ShaderBinaryCache cache = new ShaderBinaryCache(dir, backend);
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            System.out.println("#5561 GL_NUM_PROGRAM_BINARY_FORMATS="
                    + GL11.glGetInteger(GL41.GL_NUM_PROGRAM_BINARY_FORMATS) + " auf " + gl.renderer());
            ShaderProgram.setBinaryCache(cache);
            RenderPipeline2D pipeline = new RenderPipeline2D();
            pipeline.init(320, 180);
            pipeline.beginFrame(64, 64);
            pipeline.endFrame();
            pipeline.dispose();
            gl.assertNoGlError();
        } finally {
            ShaderProgram.setBinaryCache(null);
        }
        return cache;
    }

    @Test
    void secondStartCompilesNoShader() {
        ShaderBinaryCache first = start(new ShaderBinaryCache.GlBackend());
        ShaderBinaryCache second = start(new ShaderBinaryCache.GlBackend());
        assertEquals(5, first.compiledCount());
        // Ohne Binärformate (Apple: 0) greift der Übersetzungs-Fallback; das Kriterium ist dann nicht prüfbar.
        assumeTrue(second.compiledCount() != 5 || second.loadedCount() != 0,
                "Treiber liefert keine Programm-Binaries");
        assertEquals(0, second.compiledCount());
        assertEquals(5, second.loadedCount());
    }
}
