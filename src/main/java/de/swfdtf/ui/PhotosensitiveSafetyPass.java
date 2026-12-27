package de.swfdtf.ui;

import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.ShaderProgram;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryStack;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;

/**
 * GPU-Luminanzlimiter ({@code #1882}): je Pixel werden Helligkeitswechsel (Sprung über 10 % seit dem letzten
 * Extremwert) gezählt. Ab mehr als etwa 3 Blitzen pro Sekunde wird das Pixel durch sein gleitendes Mittel ersetzt.
 * Einzelne Schnitte und langsame Überblendungen bleiben unverändert. Die Erkennung braucht rund vier Wechsel
 * Vorlauf.
 */
public final class PhotosensitiveSafetyPass {

    private static final double TAU = 0.5;

    private static final String VERTEX = """
            #version 330 core
            out vec2 uv;
            void main() {
                uv = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2);
                gl_Position = vec4(uv * 2.0 - 1.0, 0.0, 1.0);
            }
            """;

    private static final String FRAGMENT = """
            #version 330 core
            in vec2 uv;
            uniform sampler2D frame;
            uniform sampler2D state;
            uniform sampler2D mean;
            uniform float decay;
            uniform float blend;
            uniform int first;
            layout(location = 0) out vec4 outColor;
            layout(location = 1) out vec4 outState;
            layout(location = 2) out vec4 outMean;
            void main() {
                vec4 c = texture(frame, uv);
                float l = dot(c.rgb, vec3(0.2126, 0.7152, 0.0722));
                vec4 s = texture(state, uv);
                float extreme = first == 1 ? l : s.r;
                float dir = first == 1 ? 0.0 : s.g;
                float activity = first == 1 ? 0.0 : s.b * decay;
                float delta = l - extreme;
                if (delta > 0.1 && dir <= 0.0) { activity += 1.0; dir = 1.0; extreme = l; }
                else if (delta < -0.1 && dir >= 0.0) { activity += 1.0; dir = -1.0; extreme = l; }
                else if (dir * delta > 0.0) { extreme = l; }
                vec3 m = first == 1 ? c.rgb : mix(texture(mean, uv).rgb, c.rgb, blend);
                float k = smoothstep(3.55, 4.0, activity);
                outColor = vec4(mix(c.rgb, m, k), c.a);
                outState = vec4(extreme, dir, activity, 1.0);
                outMean = vec4(m, 1.0);
            }
            """;

    private ShaderProgram program;
    private int vao;
    private int width;
    private int height;
    private int sourceFbo;
    private int sourceTex;
    private final int[] fbo = new int[2];
    private final int[] out = new int[2];
    private final int[] state = new int[2];
    private final int[] mean = new int[2];
    private int current;
    private boolean first = true;

    /** Erzeugt den Pass; GL-Objekte entstehen beim ersten {@link #apply}. */
    public PhotosensitiveSafetyPass() {
    }

    /**
     * Filtert den linken unteren Bereich des gebundenen Framebuffers in-place; als letzter Post-Process aufrufen.
     *
     * @param w Breite in Pixeln
     * @param h Höhe in Pixeln
     * @param dt Frame-Dauer in Sekunden
     */
    public void apply(int w, int h, double dt) {
        RenderPipeline2D.flushPendingQuads();
        int target = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        int read = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
        int previousProgram = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        int previousVao = GL11.glGetInteger(GL30.GL_VERTEX_ARRAY_BINDING);
        int unit = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        boolean blend = GL11.glIsEnabled(GL11.GL_BLEND);
        boolean scissor = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer vp = stack.mallocInt(4);
            GL11.glGetIntegerv(GL11.GL_VIEWPORT, vp);
            ensure(w, h);
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
            blit(target, sourceFbo);
            int next = 1 - current;
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo[next]);
            GL11.glViewport(0, 0, w, h);
            program.bind();
            int[] inputs = {sourceTex, state[current], mean[current]};
            for (int i = 0; i < inputs.length; i++) {
                GL13.glActiveTexture(GL13.GL_TEXTURE0 + i);
                GL11.glBindTexture(GL11.GL_TEXTURE_2D, inputs[i]);
            }
            program.setUniformInt("frame", 0);
            program.setUniformInt("state", 1);
            program.setUniformInt("mean", 2);
            program.setUniformFloat("decay", (float) Math.exp(-dt / TAU));
            program.setUniformFloat("blend", (float) (1.0 - Math.exp(-dt / TAU)));
            program.setUniformInt("first", first ? 1 : 0);
            GL30.glBindVertexArray(vao);
            GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
            for (int i = inputs.length - 1; i >= 0; i--) {
                GL13.glActiveTexture(GL13.GL_TEXTURE0 + i);
                GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
            }
            current = next;
            first = false;
            blit(fbo[next], target);
            GL11.glViewport(vp.get(0), vp.get(1), vp.get(2), vp.get(3));
        }
        GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, target);
        GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, read);
        GL30.glBindVertexArray(previousVao);
        GL20.glUseProgram(previousProgram);
        GL13.glActiveTexture(unit);
        if (blend) {
            GL11.glEnable(GL11.GL_BLEND);
        }
        if (scissor) {
            GL11.glEnable(GL11.GL_SCISSOR_TEST);
        }
    }

    private void blit(int from, int to) {
        GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, from);
        GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, to);
        GL30.glBlitFramebuffer(0, 0, width, height, 0, 0, width, height, GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
    }

    private void ensure(int w, int h) {
        if (program != null && w == width && h == height) {
            return;
        }
        dispose();
        width = w;
        height = h;
        program = new ShaderProgram(VERTEX, FRAGMENT);
        vao = GL30.glGenVertexArrays();
        int bound = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        sourceTex = texture(GL11.GL_RGBA8);
        sourceFbo = framebuffer(sourceTex);
        for (int i = 0; i < 2; i++) {
            out[i] = texture(GL11.GL_RGBA8);
            state[i] = texture(GL30.GL_RGBA16F);
            mean[i] = texture(GL30.GL_RGBA16F);
            fbo[i] = framebuffer(out[i], state[i], mean[i]);
        }
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, bound);
        first = true;
    }

    private int texture(int format) {
        int id = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, id);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, format, width, height, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE,
                (ByteBuffer) null);
        return id;
    }

    private static int framebuffer(int... textures) {
        int id = GL30.glGenFramebuffers();
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, id);
        int[] buffers = new int[textures.length];
        for (int i = 0; i < textures.length; i++) {
            buffers[i] = GL30.GL_COLOR_ATTACHMENT0 + i;
            GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, buffers[i], GL11.GL_TEXTURE_2D, textures[i], 0);
        }
        GL20.glDrawBuffers(buffers);
        if (GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER) != GL30.GL_FRAMEBUFFER_COMPLETE) {
            throw new IllegalStateException("Framebuffer unvollständig");
        }
        return id;
    }

    /** Gibt alle GL-Objekte frei und vergisst den Verlauf. */
    public void dispose() {
        if (program == null) {
            return;
        }
        program.dispose();
        program = null;
        GL30.glDeleteVertexArrays(vao);
        GL30.glDeleteFramebuffers(sourceFbo);
        GL11.glDeleteTextures(sourceTex);
        for (int i = 0; i < 2; i++) {
            GL30.glDeleteFramebuffers(fbo[i]);
            GL11.glDeleteTextures(out[i]);
            GL11.glDeleteTextures(state[i]);
            GL11.glDeleteTextures(mean[i]);
        }
    }
}
