package de.swfdtf.platform;

import org.lwjgl.glfw.GLFW;

import java.util.Optional;

/**
 * Echte System-Zwischenablage über GLFW ({@code #5504}).
 *
 * <p>Setzt ein initialisiertes GLFW voraus und darf nur auf dem Haupt-Thread benutzt werden.</p>
 */
public final class GlfwPlatformClipboard implements PlatformClipboard {

    private final long window;

    /**
     * Erzeugt die Anbindung.
     *
     * @param window GLFW-Fensterhandle oder {@code 0}
     */
    public GlfwPlatformClipboard(long window) {
        this.window = window;
    }

    @Override
    public Optional<String> getText() {
        return Optional.ofNullable(GLFW.glfwGetClipboardString(window)).filter(text -> !text.isEmpty());
    }

    @Override
    public void setText(String text) {
        GLFW.glfwSetClipboardString(window, text);
    }
}
