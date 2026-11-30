package de.swfdtf.ui;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * P0-Welle 23 ({@code #1223}): Multi-Monitor-Abdocken mit Share-Group und isolierten VAOs gegen das headless
 * Referenz-Backend {@link SimulatedGlWindowBackend}.
 */
class MultiMonitorWindowManagerTest {

    private static final List<NativeWindowBackend.MonitorDescriptor> MONITORS = List.of(
            new NativeWindowBackend.MonitorDescriptor(0, "Haupt", 0, 0, 2560, 1440, 1.0f, 1.0f),
            new NativeWindowBackend.MonitorDescriptor(1, "Retina", 2560, 0, 1728, 1117, 2.0f, 2.0f));

    @Test
    void undockToSecondMonitorWithDifferentDpiRendersWithinOneFrameWithoutGlError() {
        SimulatedGlWindowBackend gl = new SimulatedGlWindowBackend(MONITORS);
        MultiMonitorWindowManager mgr = new MultiMonitorWindowManager(gl, "KAGAYAKI Studio", 1600, 900);
        mgr.registerSharedTexture("panel.content", MultiMonitorWindowManager.SharedKind.TEXTURE, 512, 512);
        mgr.registerSharedTexture("font.atlas", MultiMonitorWindowManager.SharedKind.FONT_ATLAS, 1024, 1024);
        mgr.registerSharedBuffer("quad", new float[] {-1, -1, 1, -1, 1, 1, -1, -1, 1, 1, -1, 1});
        DockLayoutEngine dock = new DockLayoutEngine(DockLayoutEngineTest.buildNested(3));
        String panel = "panel-3-a";
        String originWell = dock.wellOf(panel).orElseThrow().id();

        MultiMonitorWindowManager.PanelWindow win = mgr.undock(dock, panel, 1, 800, 600);
        assertEquals(1, win.monitorIndex());
        assertTrue(dock.wellOf(panel).isEmpty(), "Panel aus dem Docking-Baum gelöst");
        MultiMonitorWindowManager.FrameReport first = mgr.renderFrame(panel, f -> {
            f.draw("quad", "panel.content", 6);
            f.draw("quad", "font.atlas", 6);
        });
        assertEquals(1, first.frameIndex(), "innerhalb des ersten Frames gerendert");
        assertEquals(NativeWindowBackend.GL_NO_ERROR, first.glError());
        assertEquals(1600, first.framebufferWidth(), "DPI-Faktor 2,0 → doppelte Framebuffer-Breite");
        assertEquals(1200, first.framebufferHeight());
        assertArrayEquals(new int[] {0, 0, 1600, 1200}, gl.viewportOf(win.window()));
        assertEquals(1, first.vaosCreated(), "VAO kontextlokal neu aufgebaut, Puffer geteilt");
        assertEquals(2, gl.drawCalls(win.window()));
        assertEquals(1, gl.swapCount(win.window()));

        mgr.moveToMonitor(panel, 0);
        MultiMonitorWindowManager.FrameReport second = mgr.renderFrame(panel, f -> f.draw("quad", "font.atlas", 6));
        assertEquals(NativeWindowBackend.GL_NO_ERROR, second.glError());
        assertEquals(800, second.framebufferWidth());
        assertEquals(0, second.vaosCreated());

        assertEquals(originWell, mgr.redock(dock, panel).orElseThrow());
        assertEquals(originWell, dock.wellOf(panel).orElseThrow().id());
        assertTrue(mgr.undockedWindows().isEmpty());
        mgr.dispose();
        assertTrue(gl.openWindows().isEmpty());
    }

    @Test
    void referenceBackendEnforcesVaoIsolationAndShareGroups() {
        SimulatedGlWindowBackend gl = new SimulatedGlWindowBackend(MONITORS);
        long primary = gl.createWindow("A", 0, 0, 100, 100, 0L);
        gl.makeContextCurrent(primary);
        int tex = gl.createTexture(4, 4);
        int vbo = gl.createBuffer(new float[] {0, 0, 1, 0, 0, 1});
        int primaryVao = gl.createVertexArray(vbo);
        long shared = gl.createWindow("B", 2600, 0, 100, 100, primary);
        long isolated = gl.createWindow("C", 2600, 0, 100, 100, 0L);

        gl.makeContextCurrent(shared);
        gl.drawTextured(primaryVao + 41, tex, 3);
        assertEquals(NativeWindowBackend.GL_INVALID_OPERATION, gl.getError(), "fremdes VAO ist nicht sichtbar");
        int ownVao = gl.createVertexArray(vbo);
        gl.drawTextured(ownVao, tex, 3);
        assertEquals(NativeWindowBackend.GL_NO_ERROR, gl.getError(), "Textur und VBO sind geteilt");

        gl.makeContextCurrent(isolated);
        gl.createVertexArray(vbo);
        assertEquals(NativeWindowBackend.GL_INVALID_OPERATION, gl.getError(), "ohne Share-Group kein Zugriff");
        assertArrayEquals(new int[] {200, 200}, gl.framebufferSize(isolated));

        gl.makeContextCurrent(0L);
        gl.viewport(0, 0, 1, 1);
        assertEquals(NativeWindowBackend.GL_INVALID_OPERATION, gl.getError());
    }
}
