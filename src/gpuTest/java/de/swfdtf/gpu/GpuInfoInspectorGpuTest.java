package de.swfdtf.gpu;

import de.swfdtf.tools.GpuInfoInspector;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ersatzbeleg für {@code #5587} auf dem lokalen Treiber: der Inspektor listet jede Extension, die OpenGL über
 * {@code glGetStringi} meldet. Die geforderte GLES-Liste des Emulators bleibt offen.
 */
class GpuInfoInspectorGpuTest {

    @Test
    void inspectorListsEveryExtensionReportedByRealDriver() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            int count = GL30.glGetInteger(GL30.GL_NUM_EXTENSIONS);
            Set<String> driverExtensions = new HashSet<>();
            for (int i = 0; i < count; i++) {
                driverExtensions.add(GL30.glGetStringi(GL30.GL_EXTENSIONS, i));
            }
            gl.assertNoGlError();

            GpuInfoInspector.GpuInfo info = GpuInfoInspector.parse(
                    GL11.glGetString(GL11.GL_RENDERER),
                    GL11.glGetString(GL11.GL_VENDOR),
                    GL11.glGetString(GL11.GL_VERSION),
                    String.join(" ", driverExtensions),
                    Map.of("GL_MAX_TEXTURE_SIZE", (long) GL11.glGetInteger(GL11.GL_MAX_TEXTURE_SIZE)));

            assertEquals(driverExtensions.size(), info.extensions().size());
            assertTrue(info.extensions().containsAll(driverExtensions));
            assertTrue(GpuInfoInspector.render(info).contains("GL_MAX_TEXTURE_SIZE"));
        }
    }
}
