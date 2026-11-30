package de.swfdtf.gpu;

import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Rauchtest: echter GL-Kontext, Timer-Query und Clear ohne GL-Fehler. */
class GlContextSmokeTest {

    @Test
    void realContextClearsAndMeasuresGpuTimeWithoutError() {
        try (GlTestContext gl = GlTestContext.create(256, 256)) {
            String renderer = gl.renderer();
            System.out.println("GL_RENDERER=" + renderer + " GL_VERSION=" + GL11.glGetString(GL11.GL_VERSION));
            assertFalse(renderer == null || renderer.isBlank());
            long nanos = gl.gpuTimeNanos(() -> {
                GL11.glClearColor(0.2f, 0.3f, 0.4f, 1f);
                GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
            });
            assertTrue(nanos >= 0);
            gl.assertNoGlError();
        }
    }
}
