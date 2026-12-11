package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

/** Kleine GL-Hilfen der VFX-Renderer ({@code vfx} selbst ist GL-frei). */
final class VfxGlSupport {

    /** Vertex-Shader für ein Vollbild-Dreieck aus {@code gl_VertexID}. */
    static final String FULLSCREEN_VERTEX = """
            #version 330 core
            void main() {
                vec2 p = vec2(float((gl_VertexID << 1) & 2), float(gl_VertexID & 2));
                gl_Position = vec4(p * 2.0 - 1.0, 0.0, 1.0);
            }
            """;

    private VfxGlSupport() {
    }

    /**
     * Kompiliert und linkt ein Programm.
     *
     * @param vertex Vertex-Quelltext
     * @param fragment Fragment-Quelltext oder {@code null} (reines Transform-Feedback)
     * @param feedback Transform-Feedback-Varyings, je eines pro Puffer
     * @return Programm-ID
     * @throws IllegalStateException bei Kompilier- oder Linkfehlern
     */
    static int program(String vertex, String fragment, String... feedback) {
        int prog = GL20.glCreateProgram();
        int vs = shader(GL20.GL_VERTEX_SHADER, vertex);
        GL20.glAttachShader(prog, vs);
        int fs = fragment == null ? 0 : shader(GL20.GL_FRAGMENT_SHADER, fragment);
        if (fs != 0) {
            GL20.glAttachShader(prog, fs);
        }
        if (feedback.length > 0) {
            GL30.glTransformFeedbackVaryings(prog, feedback, GL30.GL_SEPARATE_ATTRIBS);
        }
        GL20.glLinkProgram(prog);
        GL20.glDeleteShader(vs);
        if (fs != 0) {
            GL20.glDeleteShader(fs);
        }
        if (GL20.glGetProgrami(prog, GL20.GL_LINK_STATUS) == GL11.GL_FALSE) {
            String log = GL20.glGetProgramInfoLog(prog);
            GL20.glDeleteProgram(prog);
            throw new IllegalStateException("Link-Fehler: " + log);
        }
        return prog;
    }

    private static int shader(int type, String source) {
        int id = GL20.glCreateShader(type);
        GL20.glShaderSource(id, source);
        GL20.glCompileShader(id);
        if (GL20.glGetShaderi(id, GL20.GL_COMPILE_STATUS) == GL11.GL_FALSE) {
            String log = GL20.glGetShaderInfoLog(id);
            GL20.glDeleteShader(id);
            throw new IllegalStateException("Shader-Fehler: " + log);
        }
        return id;
    }

    /**
     * Legt eine ungefilterte 2D-Textur an (Daten folgen per {@code glTexSubImage2D}).
     *
     * @param internalFormat internes Format
     * @param width Breite
     * @param height Höhe
     * @param format Pixelformat
     * @return Textur-ID (bleibt gebunden)
     */
    static int floatTexture(int internalFormat, int width, int height, int format) {
        int tex = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, internalFormat, width, height, 0, format, GL11.GL_FLOAT, 0L);
        return tex;
    }
}
