package de.swfdtf.platform;

import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Setzt den vom {@link GlfwPlatformSelector} gewählten Init-Hint in echtem GLFW und prüft die tatsächlich aktive
 * Plattform (hier macOS: Cocoa) ({@code #5431}). Wayland/X11 sind auf diesem Rechner nicht verfügbar.
 */
class GlfwPlatformHintGpuTest {

    @Test
    void selectedHintIsAcceptedByRealGlfwAndReportedBack() {
        List<String> log = new ArrayList<>();
        GlfwPlatformSelector.Selection selection = new GlfwPlatformSelector(new WaylandRegistryProbe(), log::add)
                .select(System.getProperty("os.name"), Map.of());
        assertTrue(selection.backend() == GlfwPlatformSelector.Backend.COCOA
                || selection.backend() == GlfwPlatformSelector.Backend.X11
                || selection.backend() == GlfwPlatformSelector.Backend.WIN32
                || selection.backend() == GlfwPlatformSelector.Backend.NONE);
        selection.applyTo(GLFW::glfwInitHint);
        assertTrue(GLFW.glfwInit(), "glfwInit mit gesetztem Plattform-Hint");
        try {
            if (selection.backend() == GlfwPlatformSelector.Backend.COCOA) {
                assertEquals(GLFW.GLFW_PLATFORM_COCOA, GLFW.glfwGetPlatform());
            }
            System.out.println(log.get(0) + ", GLFW meldet Plattform 0x" + Integer.toHexString(GLFW.glfwGetPlatform()));
        } finally {
            GLFW.glfwTerminate();
        }
    }
}
