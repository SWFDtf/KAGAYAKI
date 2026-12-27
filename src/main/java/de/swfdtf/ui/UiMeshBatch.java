package de.swfdtf.ui;

import de.swfdtf.graphics.RenderPipeline2D;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;

import java.nio.FloatBuffer;
import java.util.Arrays;

/**
 * Sammelt farbige Dreiecke (Linien, Flächen, Kreise) und zeichnet sie mit einem einzigen Draw-Call, weil
 * {@link RenderPipeline2D} je Rechteck einen Aufruf absetzt. Ohne initialisierte Pipeline wird nur gesammelt.
 */
final class UiMeshBatch {

    private static final int STRIDE = 6;

    private float[] data = new float[STRIDE * 1024];
    private int size;
    private FloatBuffer buffer;
    private int program;
    private int vao;
    private int vbo;
    private int projectionLocation;
    private int lastVertexCount;

    void clear() {
        size = 0;
    }

    int vertexCount() {
        return size / STRIDE;
    }

    int lastFlushedVertexCount() {
        return lastVertexCount;
    }

    private void vertex(float x, float y, float[] premul) {
        if (size + STRIDE > data.length) {
            data = Arrays.copyOf(data, data.length * 2);
        }
        data[size++] = x;
        data[size++] = y;
        data[size++] = premul[0];
        data[size++] = premul[1];
        data[size++] = premul[2];
        data[size++] = premul[3];
    }

    void triangle(float x0, float y0, float x1, float y1, float x2, float y2, float[] premul) {
        vertex(x0, y0, premul);
        vertex(x1, y1, premul);
        vertex(x2, y2, premul);
    }

    void rect(float x, float y, float w, float h, float[] premul) {
        triangle(x, y, x + w, y, x + w, y + h, premul);
        triangle(x, y, x + w, y + h, x, y + h, premul);
    }

    void line(float x0, float y0, float x1, float y1, float width, float[] premul) {
        float dx = x1 - x0;
        float dy = y1 - y0;
        float length = (float) Math.sqrt(dx * dx + dy * dy);
        if (length < 1.0e-4f) {
            return;
        }
        float nx = -dy / length * width / 2.0f;
        float ny = dx / length * width / 2.0f;
        triangle(x0 + nx, y0 + ny, x1 + nx, y1 + ny, x1 - nx, y1 - ny, premul);
        triangle(x0 + nx, y0 + ny, x1 - nx, y1 - ny, x0 - nx, y0 - ny, premul);
    }

    void circle(float cx, float cy, float radius, int segments, float[] premul) {
        float px = cx + radius;
        float py = cy;
        for (int i = 1; i <= segments; i++) {
            double a = 2.0 * Math.PI * i / segments;
            float x = cx + (float) Math.cos(a) * radius;
            float y = cy + (float) Math.sin(a) * radius;
            triangle(cx, cy, px, py, x, y, premul);
            px = x;
            py = y;
        }
    }

    void flush(RenderPipeline2D pipeline) {
        RenderPipeline2D.flushPendingQuads();
        lastVertexCount = vertexCount();
        if (size == 0 || !UiRenderSupport.isPipelineReady(pipeline)) {
            size = 0;
            return;
        }
        if (program == 0) {
            create();
        }
        if (buffer == null || buffer.capacity() < size) {
            MemoryUtil.memFree(buffer);
            buffer = MemoryUtil.memAllocFloat(data.length);
        }
        buffer.clear();
        buffer.put(data, 0, size).flip();
        GL20.glUseProgram(program);
        float[] projection = new float[16];
        pipeline.getLogicalProjection().get(projection);
        GL20.glUniformMatrix4fv(projectionLocation, false, projection);
        GL30.glBindVertexArray(vao);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, buffer, GL15.GL_STREAM_DRAW);
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, lastVertexCount);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
        GL30.glBindVertexArray(0);
        GL20.glUseProgram(0);
        size = 0;
    }

    private void create() {
        int vs = compile(GL20.GL_VERTEX_SHADER, """
                #version 330 core
                layout(location = 0) in vec2 aPos;
                layout(location = 1) in vec4 aColor;
                uniform mat4 uProjection;
                out vec4 vColor;
                void main() {
                    vColor = aColor;
                    gl_Position = uProjection * vec4(aPos, 0.0, 1.0);
                }
                """);
        int fs = compile(GL20.GL_FRAGMENT_SHADER, """
                #version 330 core
                in vec4 vColor;
                out vec4 fragColor;
                void main() {
                    fragColor = vColor;
                }
                """);
        program = GL20.glCreateProgram();
        GL20.glAttachShader(program, vs);
        GL20.glAttachShader(program, fs);
        GL20.glLinkProgram(program);
        GL20.glDeleteShader(vs);
        GL20.glDeleteShader(fs);
        if (GL20.glGetProgrami(program, GL20.GL_LINK_STATUS) == GL11.GL_FALSE) {
            throw new IllegalStateException("Mesh-Shader: " + GL20.glGetProgramInfoLog(program));
        }
        projectionLocation = GL20.glGetUniformLocation(program, "uProjection");
        vao = GL30.glGenVertexArrays();
        vbo = GL15.glGenBuffers();
        GL30.glBindVertexArray(vao);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);
        GL20.glEnableVertexAttribArray(0);
        GL20.glVertexAttribPointer(0, 2, GL11.GL_FLOAT, false, STRIDE * Float.BYTES, 0L);
        GL20.glEnableVertexAttribArray(1);
        GL20.glVertexAttribPointer(1, 4, GL11.GL_FLOAT, false, STRIDE * Float.BYTES, 2L * Float.BYTES);
        GL30.glBindVertexArray(0);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
    }

    private static int compile(int type, String source) {
        int shader = GL20.glCreateShader(type);
        GL20.glShaderSource(shader, source);
        GL20.glCompileShader(shader);
        if (GL20.glGetShaderi(shader, GL20.GL_COMPILE_STATUS) == GL11.GL_FALSE) {
            throw new IllegalStateException("Mesh-Shader: " + GL20.glGetShaderInfoLog(shader));
        }
        return shader;
    }

    void dispose() {
        if (program != 0) {
            GL20.glDeleteProgram(program);
            GL15.glDeleteBuffers(vbo);
            GL30.glDeleteVertexArrays(vao);
            program = 0;
        }
        MemoryUtil.memFree(buffer);
        buffer = null;
    }
}
