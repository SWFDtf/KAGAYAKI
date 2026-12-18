package de.swfdtf.demo.bench;

import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWErrorCallback;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL33;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Unsichtbarer GLFW-Kontext (OpenGL 4.1 Core auf macOS) für die GPU-Tests der Benchmark-Szenen. Spiegelt
 * {@code de.swfdtf.gpu.GlTestContext} des Hauptprojekts, weil das Demo-Projekt ein eigenes Gradle-Projekt ist.
 */
final class DemoGlContext implements AutoCloseable {

    private final long window;

    private DemoGlContext(long window) {
        this.window = window;
    }

    /**
     * Erzeugt ein unsichtbares Fenster mit aktuellem Core-Profil-Kontext.
     *
     * @return aktiver Kontext
     */
    static DemoGlContext create() {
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
        long handle = GLFW.glfwCreateWindow(64, 64, "kagayaki-demo-gpuTest", 0L, 0L);
        if (handle == 0L) {
            GLFW.glfwTerminate();
            throw new IllegalStateException("Kein OpenGL-4.1-Core-Kontext verfügbar");
        }
        GLFW.glfwMakeContextCurrent(handle);
        GLFW.glfwSwapInterval(0);
        GL.createCapabilities();
        return new DemoGlContext(handle);
    }

    /**
     * Liefert die Renderer-Kennung des Treibers.
     *
     * @return {@code GL_RENDERER}
     */
    String renderer() {
        return GL11.glGetString(GL11.GL_RENDERER);
    }

    /**
     * Misst die GPU-Zeit eines Arbeitsblocks per {@code GL_TIME_ELAPSED}-Query.
     *
     * @param work GL-Aufrufe
     * @return GPU-Zeit in Nanosekunden
     */
    long gpuTimeNanos(Runnable work) {
        int query = GL15.glGenQueries();
        GL15.glBeginQuery(GL33.GL_TIME_ELAPSED, query);
        work.run();
        GL15.glEndQuery(GL33.GL_TIME_ELAPSED);
        long nanos = GL33.glGetQueryObjecti64(query, GL15.GL_QUERY_RESULT);
        GL15.glDeleteQueries(query);
        return nanos;
    }

    /** Prüft, dass kein GL-Fehler ansteht. */
    void assertNoGlError() {
        assertEquals(GL11.GL_NO_ERROR, GL11.glGetError(), "GL-Fehler");
    }

    @Override
    public void close() {
        GL.setCapabilities(null);
        GLFW.glfwDestroyWindow(window);
        GLFW.glfwTerminate();
    }
}
