package de.swfdtf.gpu;

import de.swfdtf.graphics.WindowManager;
import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.system.JNI;
import org.lwjgl.system.Platform;
import org.lwjgl.system.macosx.ObjCRuntime;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Prüft mit einem echten GLFW-Fenster, dass {@link WindowManager#cancelCloseRequests()} eine Schließanfrage
 * verwirft ({@code #5455}). Unter macOS löst der Test die Aktion des Menüeintrags „Beenden“ aus, die auch Cmd+Q
 * ausführt ({@code [NSApp terminate:]}); GLFW beantwortet sie mit einer Schließanfrage für jedes Fenster.
 */
class QuitCancelGpuTest {

    @Test
    void closeRequestIsDiscardedSoTheSavePromptCanKeepTheAppRunning() {
        WindowManager windows = new WindowManager();
        try {
            windows.initStandaloneWindow("kagayaki-quit-test", 320, 200, false);
            windows.pollEvents();
            assertFalse(windows.anyWindowShouldClose());

            GLFW.glfwSetWindowShouldClose(windows.getGameWindow().getHandle(), true);
            assertTrue(windows.anyWindowShouldClose(), "Schließanfrage gesetzt");

            windows.cancelCloseRequests();
            assertFalse(windows.anyWindowShouldClose(), "Anfrage verworfen, das Fenster bleibt");
        } finally {
            windows.dispose();
        }
    }

    @Test
    void macQuitMenuActionRaisesACloseRequestThatCanBeCancelled() {
        assumeTrue(Platform.get() == Platform.MACOSX, "nur macOS");
        WindowManager windows = new WindowManager();
        try {
            windows.initStandaloneWindow("kagayaki-quit-test", 320, 200, false);
            windows.pollEvents();
            assertFalse(windows.anyWindowShouldClose());

            long msgSend = ObjCRuntime.getLibrary().getFunctionAddress("objc_msgSend");
            long app = JNI.invokePPP(ObjCRuntime.objc_getClass("NSApplication"),
                    ObjCRuntime.sel_getUid("sharedApplication"), msgSend);
            JNI.invokePPPV(app, ObjCRuntime.sel_getUid("terminate:"), 0L, msgSend);

            assertTrue(windows.anyWindowShouldClose(), "Cmd+Q-Aktion löst eine Schließanfrage aus");
            windows.cancelCloseRequests();
            windows.pollEvents();
            assertFalse(windows.anyWindowShouldClose(), "Fenster bleibt nach dem Verwerfen offen");
        } finally {
            windows.dispose();
        }
    }
}
