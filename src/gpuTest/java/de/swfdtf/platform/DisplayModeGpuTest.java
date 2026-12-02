package de.swfdtf.platform;

import de.swfdtf.gpu.GlTestContext;

import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Belegt {@code #5451} mit echtem GLFW/OpenGL (Apple M3, macOS): Moduswechsel Fenster, randloses Vollbild,
 * exklusives Vollbild und zurück zur Laufzeit, ohne dass der GL-Kontext verloren geht (gleiches Kontext-Handle,
 * Texturen und Framebuffer-Objekte bleiben gültig und lesbar, kein GL-Fehler). Exklusives Vollbild nutzt den
 * größten gelisteten (nativen) Videomodus; GLFW stellt den Desktopmodus beim Verlassen zurück. Schläft das Display,
 * meldet GLFW keinen Monitor und der Test wird übersprungen. Windows und Linux stehen hier nicht zur Verfügung.
 */
class DisplayModeGpuTest {

    @Test
    void modeSwitchesAtRuntimeKeepGlContextAliveOnMacOs() {
        try (GlTestContext gl = GlTestContext.create(640, 360)) {
            long window = GLFW.glfwGetCurrentContext();
            assertNotEquals(0L, window);
            GlfwDisplayBackend backend = new GlfwDisplayBackend(window);
            DisplayModeController controller = new DisplayModeController(backend, true);
            assumeTrue(!backend.monitors().isEmpty(), "kein Monitor (Display schläft?)");
            DisplayBackend.Monitor primary = backend.monitors().get(0);
            // Der skalierte Desktopmodus (z. B. 1710x1112) ist in GLFWs Liste nicht enthalten; es wird der native
            // (größte) gelistete Modus verwendet, den GLFW beim Verlassen des Vollbilds wieder zurückstellt.
            List<DisplayBackend.VideoMode> modes = backend.videoModes(0);
            assertTrue(!modes.isEmpty(), "Videomodi vorhanden");
            DisplayBackend.VideoMode current = modes.get(modes.size() - 1);
            System.out.println("#5451 Monitor " + primary + ", exklusiv mit " + current);

            int texture = GL11.glGenTextures();
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
            ByteBuffer pixels = ByteBuffer.allocateDirect(4 * 4 * 4).order(ByteOrder.nativeOrder());
            for (int i = 0; i < 64; i++) {
                pixels.put((byte) (i * 3));
            }
            pixels.flip();
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, 4, 4, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE,
                    pixels);
            int fbo = GL30.glGenFramebuffers();
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
            GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D,
                    texture, 0);
            assertEquals(GL30.GL_FRAMEBUFFER_COMPLETE, GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER));
            gl.assertNoGlError();

            List<String> trail = new ArrayList<>();
            trail.add(controller.mode().name());
            DisplayModeController.Mode[] sequence = new DisplayModeController.Mode[3];
            for (int round = 0; round < 2; round++) {
                sequence[0] = controller.setBorderless(0);
                verifyContextAlive(gl, controller, window, texture, pixels);
                sequence[1] = controller.setExclusive(0, current);
                verifyContextAlive(gl, controller, window, texture, pixels);
                sequence[2] = controller.setWindowed();
                verifyContextAlive(gl, controller, window, texture, pixels);
                for (DisplayModeController.Mode mode : sequence) {
                    trail.add(mode.name());
                }
            }
            assertEquals(DisplayModeController.Mode.WINDOWED, controller.mode());
            System.out.println("#5451 Moduskette ohne Kontextverlust (" + gl.renderer() + "): " + trail);

            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
            GL30.glDeleteFramebuffers(fbo);
            GL11.glDeleteTextures(texture);
        }
    }

    private static void verifyContextAlive(GlTestContext gl, DisplayModeController controller, long window,
                                           int texture, ByteBuffer expected) {
        assertEquals(window, GLFW.glfwGetCurrentContext(), "Kontext bleibt aktuell");
        assertEquals(controller.contextHandle(), GLFW.glfwGetCurrentContext());
        assertTrue(GL11.glIsTexture(texture), "Textur nach Moduswechsel noch gültig");
        ByteBuffer back = ByteBuffer.allocateDirect(64).order(ByteOrder.nativeOrder());
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        GL11.glGetTexImage(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, back);
        for (int i = 0; i < 64; i++) {
            assertEquals(expected.get(i), back.get(i), "Texel " + i);
        }
        gl.assertNoGlError();
    }
}
