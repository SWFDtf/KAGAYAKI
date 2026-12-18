package de.swfdtf.tools;

import de.swfdtf.graphics.ShaderProgram;
import de.swfdtf.graphics.ShaderTranspiler;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11;

/**
 * Pipeline-Fabrik des {@link ShaderHotReloader} für OpenGL ({@code #4650}): kompiliert und linkt
 * {@link ShaderProgram}s auf dem Hintergrund-Thread in einem eigenen, mit dem Render-Kontext geteilten GLFW-Kontext,
 * damit der Render-Thread nicht blockiert. Das fertige Programm wird mit {@code glFinish()} sichtbar gemacht und vom
 * Render-Thread bei {@code destroy} gelöscht.
 *
 * <p>Das versteckte Fenster des geteilten Kontexts muss auf dem Haupt-Thread erzeugt werden (macOS); siehe
 * {@link #createSharedContext(long)}.</p>
 */
public final class GlShaderPipelineFactory implements ShaderHotReloader.PipelineFactory<ShaderProgram> {

    private final long sharedWindow;
    private boolean bound;

    /**
     * Erzeugt die Fabrik.
     *
     * @param sharedWindow GLFW-Fenster, das mit dem Render-Kontext Objekte teilt (aus {@link #createSharedContext})
     */
    public GlShaderPipelineFactory(long sharedWindow) {
        this.sharedWindow = sharedWindow;
    }

    /**
     * Erzeugt ein verstecktes Fenster, dessen Kontext die Objekte des Kontexts von {@code share} teilt. Muss auf dem
     * Haupt-Thread aufgerufen werden.
     *
     * @param share Render-Fenster
     * @return Fensterhandle für {@link #GlShaderPipelineFactory(long)}
     */
    public static long createSharedContext(long share) {
        GLFW.glfwWindowHint(GLFW.GLFW_VISIBLE, GLFW.GLFW_FALSE);
        long window = GLFW.glfwCreateWindow(1, 1, "kagayaki-shader-compile", 0L, share);
        if (window == 0L) {
            throw new IllegalStateException("Geteilter OpenGL-Kontext nicht verfügbar");
        }
        return window;
    }

    @Override
    public ShaderProgram create(ShaderHotReloader.Program program) throws ShaderHotReloader.ShaderCompileException {
        if (!bound) {
            GLFW.glfwMakeContextCurrent(sharedWindow);
            GL.createCapabilities();
            bound = true;
        }
        String vertex = program.glsl(ShaderTranspiler.Stage.VERTEX);
        String fragment = program.glsl(ShaderTranspiler.Stage.FRAGMENT);
        if (vertex == null || fragment == null) {
            throw new ShaderHotReloader.ShaderCompileException("Programm braucht Vertex- und Fragment-Stufe", null, 0);
        }
        try {
            ShaderProgram compiled = new ShaderProgram(vertex, fragment);
            GL11.glFinish();
            return compiled;
        } catch (IllegalStateException e) {
            String message = String.valueOf(e.getMessage());
            ShaderTranspiler.Stage stage = message.contains("vertex") ? ShaderTranspiler.Stage.VERTEX
                    : message.contains("fragment") ? ShaderTranspiler.Stage.FRAGMENT : null;
            throw new ShaderHotReloader.ShaderCompileException(message, stage,
                    ShaderHotReloader.lineFromLog(message));
        }
    }

    @Override
    public void destroy(ShaderProgram pipeline) {
        pipeline.dispose();
    }
}
