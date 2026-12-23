package de.swfdtf.gpu;

import de.swfdtf.ui.GlfwNativeWindowBackend;
import de.swfdtf.ui.MultiMonitorWindowManager;
import de.swfdtf.ui.NativeWindowBackend;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Abdocken in ein echtes GLFW-Fenster mit geteiltem Kontext ({@code #1223}). Deckt nur die angeschlossenen
 * Monitore ab; bei nur einem Monitor bleibt der Wechsel des DPI-Faktors ungeprüft.
 */
class MultiMonitorGlfwGpuTest {

    @Test
    void firstFrameOfAnUndockedPanelHasNoGlError() {
        try (GlTestContext gl = GlTestContext.create(16, 16)) {
            GlfwNativeWindowBackend backend = new GlfwNativeWindowBackend();
            MultiMonitorWindowManager manager = new MultiMonitorWindowManager(backend, "Studio", 320, 240);
            try {
                manager.registerSharedTexture("panel", MultiMonitorWindowManager.SharedKind.TEXTURE, 64, 64);
                manager.registerSharedTexture("font", MultiMonitorWindowManager.SharedKind.FONT_ATLAS, 64, 64);
                manager.registerSharedBuffer("quad", new float[] {-1, -1, 1, -1, 1, 1, -1, -1, 1, 1, -1, 1});
                manager.undock(null, "konsole", backend.monitors().size() - 1, 200, 150);

                MultiMonitorWindowManager.FrameReport report = manager.renderFrame("konsole", frame -> {
                    frame.draw("quad", "panel", 6);
                    frame.draw("quad", "font", 6);
                });

                assertEquals(1, report.frameIndex());
                assertEquals(NativeWindowBackend.GL_NO_ERROR, report.glError());
                assertEquals(1, report.vaosCreated());
            } finally {
                manager.dispose();
            }
        }
    }
}
