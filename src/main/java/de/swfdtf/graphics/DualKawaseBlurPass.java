package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

/**
 * Dual-Filter-Kawase-Weichzeichner für Bloom und Tiefenunschärfe ({@code #1494}): Downsample auf 1/4, 1/8 und
 * 1/16, Upsample zurück auf 1/4 und bilineare Ausgabe in voller Auflösung. Die Reichweite beträgt rund 32 px.
 */
public final class DualKawaseBlurPass implements AutoCloseable {

    static final String DOWN = """
            #version 330 core
            uniform sampler2D uSource;
            uniform vec2 uSize;
            uniform vec2 uStep;
            out vec4 fragColor;
            void main() {
                vec2 uv = gl_FragCoord.xy / uSize;
                fragColor = (texture(uSource, uv + uStep * vec2(-1, -1)) + texture(uSource, uv + uStep * vec2(1, -1))
                        + texture(uSource, uv + uStep * vec2(-1, 1)) + texture(uSource, uv + uStep)) * 0.25;
            }
            """;

    static final String UP = """
            #version 330 core
            uniform sampler2D uSource;
            uniform vec2 uSize;
            uniform vec2 uStep;
            out vec4 fragColor;
            void main() {
                vec2 uv = gl_FragCoord.xy / uSize;
                vec4 sum = texture(uSource, uv + vec2(-2.0 * uStep.x, 0))
                        + texture(uSource, uv + vec2(2.0 * uStep.x, 0))
                        + texture(uSource, uv + vec2(0, -2.0 * uStep.y)) + texture(uSource, uv + vec2(0, 2.0 * uStep.y))
                        + 2.0 * (texture(uSource, uv - uStep) + texture(uSource, uv + uStep)
                        + texture(uSource, uv + vec2(uStep.x, -uStep.y))
                        + texture(uSource, uv + vec2(-uStep.x, uStep.y)));
                fragColor = sum / 12.0;
            }
            """;

    private static final String OUTPUT = """
            #version 330 core
            uniform sampler2D uSource;
            uniform sampler2D uSharp;
            uniform sampler2D uDepth;
            uniform vec2 uSize;
            uniform vec2 uFocus;
                        out vec4 fragColor;
            void main() {
                vec2 uv = gl_FragCoord.xy / uSize;
                vec4 blurred = texture(uSource, uv);
                float coc = clamp(abs(texture(uDepth, uv).r - uFocus.x) / uFocus.y, 0.0, 1.0);
                fragColor = mix(texture(uSharp, uv), blurred, coc);
            }
            """;

    private static final int LEVELS = 3;

    private final int width;
    private final int height;
    private final int down = VfxGlSupport.program(VfxGlSupport.FULLSCREEN_VERTEX, DOWN);
    private final int up = VfxGlSupport.program(VfxGlSupport.FULLSCREEN_VERTEX, UP);
    private final int output = VfxGlSupport.program(VfxGlSupport.FULLSCREEN_VERTEX, OUTPUT);
    private final int vao = GL30.glGenVertexArrays();
    private final int[] textures = new int[LEVELS];
    private final int[] fbos = new int[LEVELS];

    /**
     * Legt die Stufen an.
     *
     * @param width  Breite der Quelle (mindestens 16)
     * @param height Höhe der Quelle (mindestens 16)
     */
    public DualKawaseBlurPass(int width, int height) {
        if (width < 16 || height < 16) {
            throw new IllegalArgumentException("Mindestens 16x16: " + width + "x" + height);
        }
        this.width = width;
        this.height = height;
        for (int i = 0; i < LEVELS; i++) {
            textures[i] = VfxGlSupport.floatTexture(GL30.GL_R11F_G11F_B10F, width >> (i + 2), height >> (i + 2),
                    GL11.GL_RGB);
            linear(textures[i]);
            fbos[i] = GL30.glGenFramebuffers();
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbos[i]);
            GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D,
                    textures[i], 0);
        }
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
    }

    private static void linear(int texture) {
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
    }

    /**
     * Weichzeichnet die ganze Quelle.
     *
     * @param sourceTexture Quelle mit {@code LINEAR}-Filter
     * @param targetFbo     Ziel in voller Größe
     */
    public void render(int sourceTexture, int targetFbo) {
        RenderPipeline2D.flushPendingQuads();
        render(sourceTexture, targetFbo, 0, 0f, 1f);
    }

    /**
     * Tiefenunschärfe: mischt je Pixel nach Abstand der Tiefe zur Fokusebene.
     *
     * @param sourceTexture Quelle mit {@code LINEAR}-Filter
     * @param targetFbo     Ziel in voller Größe
     * @param depthTexture  Tiefe im Rotkanal; {@code 0} = alles weichzeichnen
     * @param focusDepth    Fokustiefe
     * @param focusRange    Tiefenabstand bis zur vollen Unschärfe
     */
    public void render(int sourceTexture, int targetFbo, int depthTexture, float focusDepth, float focusRange) {
        RenderPipeline2D.flushPendingQuads();
        GL11.glDisable(GL11.GL_BLEND);
        GL30.glBindVertexArray(vao);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL20.glUseProgram(down);
        GL20.glUniform1i(GL20.glGetUniformLocation(down, "uSource"), 0);
        for (int i = 0; i < LEVELS; i++) {
            int shift = i == 0 ? 0 : i + 1;
            float texels = i == 0 ? 1f : 0.5f;
            draw(down, fbos[i], width >> (i + 2), height >> (i + 2), i == 0 ? sourceTexture : textures[i - 1],
                    texels / (width >> shift), texels / (height >> shift));
        }
        GL20.glUseProgram(up);
        GL20.glUniform1i(GL20.glGetUniformLocation(up, "uSource"), 0);
        for (int i = LEVELS - 2; i >= 0; i--) {
            draw(up, fbos[i], width >> (i + 2), height >> (i + 2), textures[i + 1],
                    0.5f / (width >> (i + 3)), 0.5f / (height >> (i + 3)));
        }
        if (depthTexture == 0) {
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, fbos[0]);
            GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, targetFbo);
            GL30.glBlitFramebuffer(0, 0, width >> 2, height >> 2, 0, 0, width, height, GL11.GL_COLOR_BUFFER_BIT,
                    GL11.GL_LINEAR);
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, targetFbo);
        } else {
            composite(sourceTexture, targetFbo, depthTexture, focusDepth, focusRange);
        }
        GL30.glBindVertexArray(0);
        GL20.glUseProgram(0);
    }

    private void composite(int sourceTexture, int targetFbo, int depthTexture, float focusDepth, float focusRange) {
        GL20.glUseProgram(output);
        GL20.glUniform1i(GL20.glGetUniformLocation(output, "uSource"), 0);
        GL20.glUniform1i(GL20.glGetUniformLocation(output, "uSharp"), 1);
        GL20.glUniform1i(GL20.glGetUniformLocation(output, "uDepth"), 2);
        GL20.glUniform2f(GL20.glGetUniformLocation(output, "uFocus"), focusDepth, focusRange);
        GL13.glActiveTexture(GL13.GL_TEXTURE1);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, sourceTexture);
        GL13.glActiveTexture(GL13.GL_TEXTURE2);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, depthTexture);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        draw(output, targetFbo, width, height, textures[0], 0f, 0f);
    }

    private static void draw(int program, int fbo, int w, int h, int source, float stepX, float stepY) {
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
        GL11.glViewport(0, 0, w, h);
        GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
        GL20.glUniform2f(GL20.glGetUniformLocation(program, "uSize"), w, h);
        GL20.glUniform2f(GL20.glGetUniformLocation(program, "uStep"), stepX, stepY);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, source);
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
    }

    @Override
    public void close() {
        GL20.glDeleteProgram(down);
        GL20.glDeleteProgram(up);
        GL20.glDeleteProgram(output);
        GL30.glDeleteVertexArrays(vao);
        GL11.glDeleteTextures(textures);
        GL30.glDeleteFramebuffers(fbos);
    }
}
