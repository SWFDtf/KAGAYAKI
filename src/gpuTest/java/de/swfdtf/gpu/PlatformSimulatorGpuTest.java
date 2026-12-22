package de.swfdtf.gpu;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.tools.StudioWindowController;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Profilauswahl ändert die Größe eines echten GLFW-Spielfensters ({@code #5485}, {@code #5486}). */
class PlatformSimulatorGpuTest {

    @Test
    void profileResizesGameWindowAndRestoresIt(@TempDir Path dir) {
        try (GlTestContext context = GlTestContext.create(640, 360)) {
            StudioWindowController controller = new StudioWindowController();
            controller.init(new EngineAPI(EngineConfig.builder().projectDir(dir).headless(true).build()),
                    0L, context.window());
            try {
                controller.selectTargetProfile("steam-deck");
                assertSize(context.window(), 1280, 800);
                controller.selectTargetProfile(null);
                assertSize(context.window(), 640, 360);
            } finally {
                controller.dispose();
            }
        }
    }

    private static void assertSize(long window, int width, int height) {
        int[] w = new int[1];
        int[] h = new int[1];
        GLFW.glfwPollEvents();
        GLFW.glfwGetWindowSize(window, w, h);
        assertEquals(width, w[0]);
        assertEquals(height, h[0]);
    }
}
