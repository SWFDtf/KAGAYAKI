package de.swfdtf.demo.bench;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;

/**
 * Kleine OpenGL-Hilfen der Benchmark-Szenen: Shader-Kompilierung mit Fehlerprotokoll und GL-Fehlerprüfung.
 * Alle Methoden verlangen einen aktuellen GL-Kontext.
 */
final class GlSupport {

    private GlSupport() {
    }

    /**
     * Kompiliert und linkt ein Shader-Programm.
     *
     * @param vertexSource   GLSL-Vertex-Shader
     * @param fragmentSource GLSL-Fragment-Shader
     * @return Programm-Handle
     * @throws IllegalStateException bei Kompilier- oder Linkfehlern (mit Treiberprotokoll)
     */
    static int program(String vertexSource, String fragmentSource) {
        int vs = shader(GL20.GL_VERTEX_SHADER, vertexSource);
        int fs = shader(GL20.GL_FRAGMENT_SHADER, fragmentSource);
        int program = GL20.glCreateProgram();
        GL20.glAttachShader(program, vs);
        GL20.glAttachShader(program, fs);
        GL20.glLinkProgram(program);
        boolean linked = GL20.glGetProgrami(program, GL20.GL_LINK_STATUS) != GL11.GL_FALSE;
        String log = GL20.glGetProgramInfoLog(program);
        GL20.glDeleteShader(vs);
        GL20.glDeleteShader(fs);
        if (!linked) {
            GL20.glDeleteProgram(program);
            throw new IllegalStateException("Shader-Link fehlgeschlagen: " + log);
        }
        return program;
    }

    private static int shader(int type, String source) {
        int shader = GL20.glCreateShader(type);
        GL20.glShaderSource(shader, source);
        GL20.glCompileShader(shader);
        if (GL20.glGetShaderi(shader, GL20.GL_COMPILE_STATUS) == GL11.GL_FALSE) {
            String log = GL20.glGetShaderInfoLog(shader);
            GL20.glDeleteShader(shader);
            throw new IllegalStateException("Shader-Kompilierung fehlgeschlagen: " + log);
        }
        return shader;
    }

    /**
     * Wirft bei einem anstehenden GL-Fehler.
     *
     * @param where Ort für die Fehlermeldung
     * @throws IllegalStateException wenn {@code glGetError} nicht {@code GL_NO_ERROR} liefert
     */
    static void checkError(String where) {
        int error = GL11.glGetError();
        if (error != GL11.GL_NO_ERROR) {
            throw new IllegalStateException("GL-Fehler 0x" + Integer.toHexString(error) + " bei " + where);
        }
    }
}
