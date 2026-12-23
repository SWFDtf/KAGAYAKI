package de.swfdtf.ui;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Rückholen abgedockter Fenster beim Abstecken eines Monitors ({@code #1252}). */
class MonitorReattachmentTest {

    @Test
    void disconnectingTheSecondMonitorMovesAllPanesFullyIntoTheVisibleWorkArea() {
        NativeWindowBackend.MonitorDescriptor primary =
                new NativeWindowBackend.MonitorDescriptor(0, "Haupt", 0, 25, 1440, 875, 2.0f, 2.0f);
        SimulatedGlWindowBackend gl = new SimulatedGlWindowBackend(List.of(primary,
                new NativeWindowBackend.MonitorDescriptor(1, "Zweit", 1440, 0, 2560, 1440, 1.0f, 1.0f)));
        MultiMonitorWindowManager manager = new MultiMonitorWindowManager(gl, "Studio", 1200, 800);
        manager.undock(null, "konsole", 1, 2000, 1300);
        manager.undock(null, "inspector", 1, 600, 500);
        MultiMonitorWindowManager.PanelWindow stays = manager.undock(null, "log", 0, 400, 300);

        gl.disconnectMonitor(1);

        assertEquals(3, manager.undockedWindows().size());
        for (MultiMonitorWindowManager.PanelWindow w : manager.undockedWindows()) {
            assertEquals(0, w.monitorIndex(), w.panelId());
            assertTrue(w.x() >= 0 && w.x() + w.width() <= 1440, w.toString());
            assertTrue(w.y() >= 25 && w.y() + w.height() <= 900, w.toString());
            int[] fb = gl.framebufferSize(w.window());
            assertEquals(w.width() * 2, fb[0], "Fenstergröße im Backend angepasst");
        }
        assertEquals(stays, manager.undockedWindows().get(2), "sichtbares Fenster bleibt");
        assertTrue(manager.reattachOrphanedWindows().isEmpty());
    }
}
