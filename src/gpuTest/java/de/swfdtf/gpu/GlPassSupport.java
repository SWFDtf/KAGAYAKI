package de.swfdtf.gpu;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL32;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Gemeinsame Hilfen der Welle-P1-26-GPU-Tests: Shader-Kompilierung, Vollbild-Dreieck und
 * Gleitkomma-Renderziele samt Readback.
 */
final class GlPassSupport {

    /** Vertex-Shader mit Vollbild-Dreieck aus {@code gl_VertexID} und Varying {@code vUv}. */
    static final String FULLSCREEN_VERTEX = """
            #version 330 core
            out vec2 vUv;
            void main() {
                vec2 p = vec2(float((gl_VertexID << 1) & 2), float(gl_VertexID & 2));
                vUv = p;
                gl_Position = vec4(p * 2.0 - 1.0, 0.0, 1.0);
            }
            """;

    private GlPassSupport() {
    }

    /**
     * Kompiliert und linkt ein Programm; bei Fehlern wird mit dem Info-Log abgebrochen.
     *
     * @param vertex   Vertex-Quelltext
     * @param fragment Fragment-Quelltext
     * @param feedback Namen der Transform-Feedback-Varyings (leer = keine)
     * @return Programm-ID
     */
    static int program(String vertex, String fragment, String... feedback) {
        int vs = shader(GL20.GL_VERTEX_SHADER, vertex);
        int fs = shader(GL20.GL_FRAGMENT_SHADER, fragment);
        int prog = GL20.glCreateProgram();
        GL20.glAttachShader(prog, vs);
        GL20.glAttachShader(prog, fs);
        if (feedback.length > 0) {
            GL30.glTransformFeedbackVaryings(prog, feedback, GL30.GL_INTERLEAVED_ATTRIBS);
        }
        GL20.glLinkProgram(prog);
        if (GL20.glGetProgrami(prog, GL20.GL_LINK_STATUS) == GL11.GL_FALSE) {
            throw new IllegalStateException("Link-Fehler: " + GL20.glGetProgramInfoLog(prog));
        }
        GL20.glDeleteShader(vs);
        GL20.glDeleteShader(fs);
        return prog;
    }

    private static int shader(int type, String src) {
        int id = GL20.glCreateShader(type);
        GL20.glShaderSource(id, src);
        GL20.glCompileShader(id);
        if (GL20.glGetShaderi(id, GL20.GL_COMPILE_STATUS) == GL11.GL_FALSE) {
            throw new IllegalStateException("Shader-Fehler: " + GL20.glGetShaderInfoLog(id));
        }
        return id;
    }

    /**
     * Legt eine 2D-Float-Textur an.
     *
     * @param internalFormat internes Format (z. B. {@code GL_RGBA16F})
     * @param width          Breite
     * @param height         Höhe
     * @param format         Pixelformat der Daten (z. B. {@code GL_RGBA})
     * @param data           Float-Daten oder {@code null}
     * @return Textur-ID
     */
    static int texture(int internalFormat, int width, int height, int format, float[] data) {
        int tex = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL32.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL32.GL_CLAMP_TO_EDGE);
        if (data == null) {
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, internalFormat, width, height, 0, format, GL11.GL_FLOAT,
                    (ByteBuffer) null);
        } else {
            FloatBuffer fb = ByteBuffer.allocateDirect(data.length * 4).order(ByteOrder.nativeOrder())
                    .asFloatBuffer();
            fb.put(data).flip();
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, internalFormat, width, height, 0, format, GL11.GL_FLOAT, fb);
        }
        return tex;
    }

    /**
     * Erzeugt ein FBO mit einer Farbtextur und aktiviert es samt Viewport.
     *
     * @param tex    Farbtextur
     * @param width  Breite
     * @param height Höhe
     * @return FBO-ID
     */
    static int framebuffer(int tex, int width, int height) {
        int fbo = GL30.glGenFramebuffers();
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, tex, 0);
        assertEquals(GL30.GL_FRAMEBUFFER_COMPLETE, GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER),
                "FBO vollständig");
        GL11.glViewport(0, 0, width, height);
        return fbo;
    }

    /**
     * Liest das aktuelle FBO als Float-Array.
     *
     * @param width    Breite
     * @param height   Höhe
     * @param format   {@code GL_RGBA} oder {@code GL_RED}
     * @param channels Kanäle je Pixel
     * @return Pixelwerte
     */
    static float[] read(int width, int height, int format, int channels) {
        FloatBuffer fb = ByteBuffer.allocateDirect(width * height * channels * 4).order(ByteOrder.nativeOrder())
                .asFloatBuffer();
        GL11.glReadPixels(0, 0, width, height, format, GL11.GL_FLOAT, fb);
        float[] out = new float[width * height * channels];
        fb.get(out);
        return out;
    }
}
