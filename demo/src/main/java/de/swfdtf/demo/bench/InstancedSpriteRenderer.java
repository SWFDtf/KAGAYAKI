package de.swfdtf.demo.bench;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL31;
import org.lwjgl.opengl.GL33;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;

/**
 * Instanzierter OpenGL-3.3-Sprite-Batch-Renderer für {@link BenchSpriteInstancing}: statische Instanzdaten in einem
 * Vertexbuffer, Sinus-Bewegung und Animations-Frame im Vertex-Shader, additives Blending
 * ({@code GL_ONE, GL_ONE}) in ein {@code RGBA8}-Framebuffer-Objekt. Pro Frame genau ein
 * {@code glDrawArraysInstanced}-Aufruf (gezählt in {@link #drawCallsLastFrame()}).
 *
 * <p>Alle Methoden verlangen einen aktuellen GL-Kontext (macOS: Hauptthread).</p>
 */
public final class InstancedSpriteRenderer implements BenchSpriteInstancing.Backend {

    /** Vertex-Shader: Bewegung aus Instanzdaten, vier Eckpunkte per {@code gl_VertexID}. */
    public static final String VERTEX_SHADER = """
            #version 330 core
            layout(location = 0) in vec4 aBase;
            layout(location = 1) in vec4 aMotion;
            layout(location = 2) in vec4 aColor;
            uniform float uTime;
            uniform vec2 uViewport;
            out vec2 vUv;
            out vec3 vColor;
            flat out float vFrame;
            const vec2 CORNERS[4] = vec2[4](vec2(-1.0, -1.0), vec2(1.0, -1.0), vec2(-1.0, 1.0), vec2(1.0, 1.0));
            void main() {
                vec2 corner = CORNERS[gl_VertexID];
                vec2 centre = aBase.xy + aMotion.xy
                        * vec2(sin(aMotion.z * uTime + aBase.w), sin(aMotion.w * uTime + aBase.w * 1.7));
                vec2 pos = centre + corner * aBase.z;
                gl_Position = vec4(pos / uViewport * 2.0 - 1.0, 0.0, 1.0);
                vUv = corner;
                vColor = aColor.rgb;
                vFrame = floor(mod(uTime * aColor.a + aBase.w, 4.0));
            }
            """;

    /** Fragment-Shader: weicher Glow mit vier Animationsframes, additiv zu blenden. */
    public static final String FRAGMENT_SHADER = """
            #version 330 core
            in vec2 vUv;
            in vec3 vColor;
            flat in float vFrame;
            out vec4 oColor;
            void main() {
                float r = length(vUv);
                if (r > 1.0) {
                    discard;
                }
                float pulse = 0.55 + 0.15 * vFrame;
                float glow = (1.0 - r) * (1.0 - r) * pulse;
                oColor = vec4(vColor * glow * 4.0, glow);
            }
            """;

    private final int width;
    private final int height;
    private final int program;
    private final int vao;
    private final int vbo;
    private final int fbo;
    private final int colorTexture;
    private final int timeLocation;
    private int drawCalls;
    private long totalDrawCalls;
    private boolean waitForGpu;

    /**
     * Erzeugt Renderer und Ressourcen.
     *
     * @param scene  Szene, deren Instanzdaten hochgeladen werden
     * @param width  Framebuffer-Breite in Pixeln
     * @param height Framebuffer-Höhe in Pixeln
     */
    public InstancedSpriteRenderer(BenchSpriteInstancing scene, int width, int height) {
        this.width = width;
        this.height = height;
        this.program = GlSupport.program(VERTEX_SHADER, FRAGMENT_SHADER);
        GL20.glUseProgram(program);
        GL20.glUniform2f(GL20.glGetUniformLocation(program, "uViewport"), width, height);
        this.timeLocation = GL20.glGetUniformLocation(program, "uTime");

        float[] data = scene.instanceData();
        FloatBuffer buffer = BufferUtils.createFloatBuffer(data.length);
        buffer.put(data).flip();
        vao = GL30.glGenVertexArrays();
        GL30.glBindVertexArray(vao);
        vbo = GL15.glGenBuffers();
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, buffer, GL15.GL_STATIC_DRAW);
        int stride = BenchSpriteInstancing.FLOATS_PER_SPRITE * Float.BYTES;
        for (int attribute = 0; attribute < 3; attribute++) {
            GL20.glEnableVertexAttribArray(attribute);
            GL20.glVertexAttribPointer(attribute, 4, GL11.GL_FLOAT, false, stride, (long) attribute * 4 * Float.BYTES);
            GL33.glVertexAttribDivisor(attribute, 1);
        }

        colorTexture = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, colorTexture);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, width, height, 0, GL11.GL_RGBA,
                GL11.GL_UNSIGNED_BYTE, (ByteBuffer) null);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        fbo = GL30.glGenFramebuffers();
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D,
                colorTexture, 0);
        if (GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER) != GL30.GL_FRAMEBUFFER_COMPLETE) {
            throw new IllegalStateException("Framebuffer unvollständig");
        }
        GlSupport.checkError("InstancedSpriteRenderer.<init>");
    }

    /**
     * Legt fest, ob {@link #renderFrame(float)} am Ende per {@code glFinish} auf die GPU wartet (für Zeitmessungen).
     *
     * @param wait {@code true}, um jeden Frame bis zum Ende der GPU-Arbeit zu blockieren
     */
    public void setWaitForGpu(boolean wait) {
        this.waitForGpu = wait;
    }

    @Override
    public void renderFrame(float time) {
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
        GL11.glViewport(0, 0, width, height);
        GL11.glClearColor(0f, 0f, 0f, 0f);
        GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_ONE, GL11.GL_ONE);
        GL20.glUseProgram(program);
        GL20.glUniform1f(timeLocation, time);
        GL30.glBindVertexArray(vao);
        drawCalls = 0;
        GL31.glDrawArraysInstanced(GL11.GL_TRIANGLE_STRIP, 0, 4, BenchSpriteInstancing.SPRITE_COUNT);
        drawCalls++;
        totalDrawCalls++;
        GL11.glDisable(GL11.GL_BLEND);
        if (waitForGpu) {
            GL11.glFinish();
        }
    }

    @Override
    public int drawCallsLastFrame() {
        return drawCalls;
    }

    /**
     * Liefert die Summe aller abgesetzten Draw-Calls seit der Erzeugung.
     *
     * @return Draw-Calls gesamt
     */
    public long totalDrawCalls() {
        return totalDrawCalls;
    }

    /**
     * Liest den zuletzt gerenderten Frame zurück.
     *
     * @return {@code width * height * 4} Bytes RGBA, Zeile 0 = unten
     */
    public byte[] readPixels() {
        ByteBuffer pixels = BufferUtils.createByteBuffer(width * height * 4);
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
        GL11.glReadPixels(0, 0, width, height, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixels);
        byte[] out = new byte[pixels.remaining()];
        pixels.get(out);
        return out;
    }

    @Override
    public void close() {
        GL30.glDeleteFramebuffers(fbo);
        GL11.glDeleteTextures(colorTexture);
        GL15.glDeleteBuffers(vbo);
        GL30.glDeleteVertexArrays(vao);
        GL20.glDeleteProgram(program);
    }
}
