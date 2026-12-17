package de.swfdtf.xr;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.nio.FloatBuffer;

/**
 * GL-Durchgang des Kinomodus ({@code #6029}), OpenGL 3.3 Core.
 *
 * <p>{@link #capture(int, int)} übernimmt das fertige 2D-Bild aus dem gebundenen Framebuffer, {@link #render}
 * zeichnet es je Auge auf die gekrümmte Leinwand in einer dunklen, ruhigen Umgebung.</p>
 */
public final class XrTheaterPass implements AutoCloseable {

    private static final String VERTEX = """
            #version 330 core
            layout(location = 0) in vec3 aPosition;
            layout(location = 1) in vec2 aUv;
            uniform mat4 uViewProjection;
            out vec2 vUv;
            void main() {
                vUv = aUv;
                gl_Position = uViewProjection * vec4(aPosition, 1.0);
            }
            """;

    private static final String FRAGMENT = """
            #version 330 core
            in vec2 vUv;
            uniform sampler2D uScreen;
            out vec4 color;
            void main() {
                color = vec4(texture(uScreen, vUv).rgb, 1.0);
            }
            """;

    private final int program = XrGlPrograms.link(VERTEX, FRAGMENT);
    private final int vao = GL30.glGenVertexArrays();
    private final int vbo = GL15.glGenBuffers();
    private final int texture = GL11.glGenTextures();
    private final int vertexCount;

    /**
     * Lädt die Leinwandgeometrie.
     *
     * @param mode Leinwand
     */
    public XrTheaterPass(XrTheaterMode mode) {
        float[] vertices = mode.vertices();
        vertexCount = vertices.length / 5;
        FloatBuffer data = BufferUtils.createFloatBuffer(vertices.length).put(vertices).flip();
        GL30.glBindVertexArray(vao);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, data, GL15.GL_STATIC_DRAW);
        GL20.glVertexAttribPointer(0, 3, GL11.GL_FLOAT, false, 20, 0);
        GL20.glVertexAttribPointer(1, 2, GL11.GL_FLOAT, false, 20, 12);
        GL20.glEnableVertexAttribArray(0);
        GL20.glEnableVertexAttribArray(1);
        GL30.glBindVertexArray(0);
    }

    /**
     * Kopiert das 2D-Bild unten links aus dem gebundenen Lese-Framebuffer und erzeugt Mipmaps.
     *
     * @param width Breite
     * @param height Höhe
     */
    public void capture(int width, int height) {
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        GL11.glCopyTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, 0, 0, width, height, 0);
        GL30.glGenerateMipmap(GL11.GL_TEXTURE_2D);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR_MIPMAP_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
    }

    /**
     * Zeichnet Umgebung und Leinwand für ein Auge in das gebundene Ziel.
     *
     * @param eye Augen-Ansicht im {@code LOCAL}-Raum
     */
    public void render(XrView eye) {
        float[] matrix = StereoRenderer.multiply(StereoRenderer.projectionFromFov(eye.fov(), 0.05f, 100f),
                StereoRenderer.viewFromPose(eye.pose()));
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glClearColor(0.02f, 0.025f, 0.04f, 1);
        GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
        GL20.glUseProgram(program);
        GL20.glUniformMatrix4fv(GL20.glGetUniformLocation(program, "uViewProjection"), false, matrix);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        GL20.glUniform1i(GL20.glGetUniformLocation(program, "uScreen"), 0);
        GL30.glBindVertexArray(vao);
        GL11.glDrawArrays(GL11.GL_TRIANGLE_STRIP, 0, vertexCount);
        GL30.glBindVertexArray(0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
        GL20.glUseProgram(0);
    }

    @Override
    public void close() {
        GL20.glDeleteProgram(program);
        GL30.glDeleteVertexArrays(vao);
        GL15.glDeleteBuffers(vbo);
        GL11.glDeleteTextures(texture);
    }
}
