package de.swfdtf.core;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.nio.ByteBuffer;

/**
 * Echtes OpenGL-Backend des {@link RenderDevice} ({@code #3226}): führt einen {@link RenderCommandBuffer} auf der
 * GPU in einem Offscreen-Framebuffer aus und liest das Ergebnis per {@code glReadPixels} in das
 * {@link RenderTarget} zurück (GPU-Frame-Capture).
 *
 * <p>Benötigt beim Erzeugen und bei jedem {@link #submit} einen aktuellen OpenGL-3.3-Core-Kontext (oder neuer).
 * Mischmodi: {@link RenderBlendMode#REPLACE} ohne Blending, vormultipliziertes Alpha {@code (ONE,
 * ONE_MINUS_SRC_ALPHA)}, additiv {@code (ONE, ONE)} — identisch zur Semantik des {@link SoftwareRasterizer}.</p>
 */
public final class NativeGlRenderDevice implements RenderDevice {

    private static final String VERTEX = """
            layout(location = 0) in vec2 aPos;
            layout(location = 1) in vec4 aColor;
            out vec4 vColor;
            void main() {
                vColor = aColor;
                gl_Position = vec4(aPos, 0.0, 1.0);
            }
            """;

    private static final String FRAGMENT = """
            in vec4 vColor;
            out vec4 fragColor;
            void main() {
                fragColor = vColor;
            }
            """;

    private final int maxTextureSize;
    private int program;
    private int vao;
    private int vbo;

    /**
     * Erzeugt das Gerät im aktuellen GL-Kontext.
     */
    public NativeGlRenderDevice() {
        this.maxTextureSize = GL11.glGetInteger(GL11.GL_MAX_TEXTURE_SIZE);
    }

    @Override
    public String backendName() {
        return "GL33-native";
    }

    @Override
    public ShaderDialect shaderDialect() {
        return ShaderDialect.GLSL_330_CORE;
    }

    @Override
    public int maxTextureSize() {
        return maxTextureSize;
    }

    @Override
    public boolean supportsRenderTargetFormat(RenderTargetFormat format) {
        return format == RenderTargetFormat.RGBA8 || format == RenderTargetFormat.RGBA16F;
    }

    @Override
    public void submit(RenderCommandBuffer commands, RenderTarget target) {
        ensureProgram();
        int w = target.width();
        int h = target.height();
        int texture = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        int internal = target.format() == RenderTargetFormat.RGBA8 ? GL11.GL_RGBA8 : GL30.GL_RGBA16F;
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, internal, w, h, 0, GL11.GL_RGBA, GL11.GL_FLOAT, (ByteBuffer) null);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        int fbo = GL30.glGenFramebuffers();
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, texture, 0);
        if (GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER) != GL30.GL_FRAMEBUFFER_COMPLETE) {
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
            GL30.glDeleteFramebuffers(fbo);
            GL11.glDeleteTextures(texture);
            throw new IllegalStateException("Framebuffer unvollständig für " + target.format());
        }
        GL11.glViewport(0, 0, w, h);
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glDisable(GL11.GL_CULL_FACE);
        boolean scissor = false;
        GL20.glUseProgram(program);
        GL30.glBindVertexArray(vao);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);
        for (RenderCommandBuffer.Command command : commands.commands()) {
            switch (command) {
                case RenderCommandBuffer.Clear c -> {
                    GL11.glDisable(GL11.GL_SCISSOR_TEST);
                    GL11.glClearColor(c.r(), c.g(), c.b(), c.a());
                    GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
                    if (scissor) {
                        GL11.glEnable(GL11.GL_SCISSOR_TEST);
                    }
                }
                case RenderCommandBuffer.Viewport v -> GL11.glViewport(v.x(), v.y(), v.width(), v.height());
                case RenderCommandBuffer.Scissor s -> {
                    scissor = s.enabled();
                    if (scissor) {
                        GL11.glScissor(s.x(), s.y(), s.width(), s.height());
                        GL11.glEnable(GL11.GL_SCISSOR_TEST);
                    } else {
                        GL11.glDisable(GL11.GL_SCISSOR_TEST);
                    }
                }
                case RenderCommandBuffer.Blend b -> applyBlend(b.mode());
                case RenderCommandBuffer.DrawTriangles d -> {
                    float[] vertices = d.rawVertices();
                    GL15.glBufferData(GL15.GL_ARRAY_BUFFER, vertices, GL15.GL_STREAM_DRAW);
                    GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, vertices.length / RenderCommandBuffer.FLOATS_PER_VERTEX);
                }
            }
        }
        float[] pixels = target.raw();
        GL11.glPixelStorei(GL11.GL_PACK_ALIGNMENT, 4);
        GL11.glReadPixels(0, 0, w, h, GL11.GL_RGBA, GL11.GL_FLOAT, pixels);
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
        GL11.glDisable(GL11.GL_BLEND);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
        GL30.glBindVertexArray(0);
        GL20.glUseProgram(0);
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
        GL30.glDeleteFramebuffers(fbo);
        GL11.glDeleteTextures(texture);
    }

    private static void applyBlend(RenderBlendMode mode) {
        switch (mode) {
            case REPLACE -> GL11.glDisable(GL11.GL_BLEND);
            case PREMULTIPLIED_ALPHA -> {
                GL11.glEnable(GL11.GL_BLEND);
                GL11.glBlendFunc(GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
            }
            case ADDITIVE -> {
                GL11.glEnable(GL11.GL_BLEND);
                GL11.glBlendFunc(GL11.GL_ONE, GL11.GL_ONE);
            }
        }
    }

    private void ensureProgram() {
        if (program != 0) {
            return;
        }
        int vs = compile(GL20.GL_VERTEX_SHADER, shaderDialect().apply(VERTEX));
        int fs = compile(GL20.GL_FRAGMENT_SHADER, shaderDialect().apply(FRAGMENT));
        int p = GL20.glCreateProgram();
        GL20.glAttachShader(p, vs);
        GL20.glAttachShader(p, fs);
        GL20.glLinkProgram(p);
        GL20.glDeleteShader(vs);
        GL20.glDeleteShader(fs);
        if (GL20.glGetProgrami(p, GL20.GL_LINK_STATUS) != GL11.GL_TRUE) {
            String log = GL20.glGetProgramInfoLog(p);
            GL20.glDeleteProgram(p);
            throw new IllegalStateException("Capture-Shader nicht linkbar: " + log);
        }
        program = p;
        vao = GL30.glGenVertexArrays();
        vbo = GL15.glGenBuffers();
        GL30.glBindVertexArray(vao);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);
        int stride = RenderCommandBuffer.FLOATS_PER_VERTEX * Float.BYTES;
        GL20.glEnableVertexAttribArray(0);
        GL20.glVertexAttribPointer(0, 2, GL11.GL_FLOAT, false, stride, 0L);
        GL20.glEnableVertexAttribArray(1);
        GL20.glVertexAttribPointer(1, 4, GL11.GL_FLOAT, false, stride, 2L * Float.BYTES);
        GL30.glBindVertexArray(0);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
    }

    private static int compile(int type, String source) {
        int shader = GL20.glCreateShader(type);
        GL20.glShaderSource(shader, source);
        GL20.glCompileShader(shader);
        if (GL20.glGetShaderi(shader, GL20.GL_COMPILE_STATUS) != GL11.GL_TRUE) {
            String log = GL20.glGetShaderInfoLog(shader);
            GL20.glDeleteShader(shader);
            throw new IllegalStateException("Capture-Shader nicht kompilierbar: " + log);
        }
        return shader;
    }

    /**
     * Gibt Programm und Puffer frei (Kontext muss aktuell sein).
     */
    public void dispose() {
        if (program != 0) {
            GL20.glDeleteProgram(program);
            GL30.glDeleteVertexArrays(vao);
            GL15.glDeleteBuffers(vbo);
            program = 0;
        }
    }
}
