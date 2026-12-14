package de.swfdtf.gpu;

import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWErrorCallback;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL33;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Unsichtbarer GLFW-Kontext (OpenGL 3.3+ Core, auf macOS 4.1) für echte GPU-Tests im Source-Set {@code gpuTest}.
 *
 * <p>Verwendung: {@code try (GlTestContext gl = GlTestContext.create(w, h)) { ... gl.assertNoGlError(); }}.
 * Muss auf macOS auf dem Haupt-Thread laufen (Task {@code gpuTest} setzt {@code -XstartOnFirstThread}).
 */
public final class GlTestContext implements AutoCloseable {

    private final long window;
    private final int width;
    private final int height;

    private GlTestContext(long window, int width, int height) {
        this.window = window;
        this.width = width;
        this.height = height;
    }

    /**
     * Erzeugt ein unsichtbares Fenster mit aktuellem Core-Profil-Kontext.
     *
     * @param width Framebuffer-Breite des Fensters
     * @param height Framebuffer-Höhe des Fensters
     * @return aktiver Kontext
     */
    public static GlTestContext create(int width, int height) {
        GLFWErrorCallback.createPrint(System.err).set();
        if (!GLFW.glfwInit()) {
            throw new IllegalStateException("glfwInit fehlgeschlagen");
        }
        GLFW.glfwDefaultWindowHints();
        GLFW.glfwWindowHint(GLFW.GLFW_VISIBLE, GLFW.GLFW_FALSE);
        GLFW.glfwWindowHint(GLFW.GLFW_CONTEXT_VERSION_MAJOR, 4);
        GLFW.glfwWindowHint(GLFW.GLFW_CONTEXT_VERSION_MINOR, 1);
        GLFW.glfwWindowHint(GLFW.GLFW_OPENGL_PROFILE, GLFW.GLFW_OPENGL_CORE_PROFILE);
        GLFW.glfwWindowHint(GLFW.GLFW_OPENGL_FORWARD_COMPAT, GLFW.GLFW_TRUE);
        long handle = GLFW.glfwCreateWindow(width, height, "kagayaki-gpuTest", 0L, 0L);
        if (handle == 0L) {
            GLFW.glfwTerminate();
            throw new IllegalStateException("Kein OpenGL-4.1-Core-Kontext verfügbar");
        }
        GLFW.glfwMakeContextCurrent(handle);
        GL.createCapabilities();
        return new GlTestContext(handle, width, height);
    }

    /**
     * Liefert die Renderer-Kennung des Treibers (z. B. {@code Apple M3}).
     *
     * @return {@code GL_RENDERER}
     */
    public String renderer() {
        return GL11.glGetString(GL11.GL_RENDERER);
    }

    /**
     * Misst die GPU-Zeit eines Arbeitsblocks per {@code GL_TIME_ELAPSED}-Query.
     *
     * @param work GL-Aufrufe, deren GPU-Zeit gemessen wird
     * @return GPU-Zeit in Nanosekunden
     */
    public long gpuTimeNanos(Runnable work) {
        int query = GL15.glGenQueries();
        GL15.glBeginQuery(GL33.GL_TIME_ELAPSED, query);
        work.run();
        GL15.glEndQuery(GL33.GL_TIME_ELAPSED);
        long nanos = GL33.glGetQueryObjecti64(query, GL15.GL_QUERY_RESULT);
        GL15.glDeleteQueries(query);
        return nanos;
    }

    /** Prüft, dass kein GL-Fehler ansteht ({@code GL_NO_ERROR}). */
    public void assertNoGlError() {
        assertEquals(GL11.GL_NO_ERROR, GL11.glGetError(), "GL-Fehler");
    }

    /**
     * Liefert das GLFW-Fenster des Kontexts.
     *
     * @return GLFW-Fensterhandle
     */
    public long window() {
        return window;
    }

    /**
     * Liefert die Fensterbreite.
     *
     * @return Breite in Pixeln
     */
    public int width() {
        return width;
    }

    /**
     * Liefert die Fensterhöhe.
     *
     * @return Höhe in Pixeln
     */
    public int height() {
        return height;
    }

    @Override
    public void close() {
        GL.setCapabilities(null);
        GLFW.glfwDestroyWindow(window);
        GLFW.glfwTerminate();
    }
}
