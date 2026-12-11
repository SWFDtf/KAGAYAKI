package de.swfdtf.graphics;

import de.swfdtf.vfx.WaterCausticsPass;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.nio.FloatBuffer;
import java.util.Locale;
import java.util.Objects;

/**
 * OpenGL-3.3-Fassung der Kaustik-Berechnung von {@link WaterCausticsPass} ({@code #1443}).
 */
public final class GlWaterCausticsRenderer implements AutoCloseable {

    private static final String FRAGMENT = String.format(Locale.ROOT, """
            #version 330 core
            uniform sampler2D uHeight;
            uniform float uStrength;
            out vec4 color;
            float h(ivec2 p) {
                return texelFetch(uHeight, clamp(p, ivec2(0), textureSize(uHeight, 0) - 1), 0).r;
            }
            void main() {
                ivec2 p = ivec2(gl_FragCoord.xy);
                float c = h(p);
                float hxx = h(p + ivec2(1, 0)) - 2.0 * c + h(p - ivec2(1, 0));
                float hyy = h(p + ivec2(0, 1)) - 2.0 * c + h(p - ivec2(0, 1));
                float hxy = 0.25 * (h(p + ivec2(1, 1)) - h(p + ivec2(-1, 1))
                        - h(p + ivec2(1, -1)) + h(p + ivec2(-1, -1)));
                float det = (1.0 + uStrength * hxx) * (1.0 + uStrength * hyy)
                        - uStrength * uStrength * hxy * hxy;
                color = vec4(vec3(1.0 / max(abs(det), 1.0 / %f)), 1.0);
            }
            """, WaterCausticsPass.MAX_GAIN);

    private final WaterCausticsPass water;
    private int program;
    private int texture;
    private int vao;
    private FloatBuffer upload;

    /**
     * Erstellt den Renderer (GL-Objekte entstehen beim ersten Zeichnen).
     *
     * @param water Simulationsdaten
     */
    public GlWaterCausticsRenderer(WaterCausticsPass water) {
        this.water = Objects.requireNonNull(water, "water");
    }

    /**
     * Zeichnet in das Ziel-Framebuffer (GL-Kontext nötig).
     *
     * @param framebuffer Ziel in Gittergröße
     */
    public void render(int framebuffer) {
        if (program == 0) {
            program = VfxGlSupport.program(VfxGlSupport.FULLSCREEN_VERTEX, FRAGMENT);
            texture = VfxGlSupport.floatTexture(GL30.GL_R32F, water.width(), water.height(), GL11.GL_RED);
            vao = GL30.glGenVertexArrays();
            upload = BufferUtils.createFloatBuffer(water.width() * water.height());
        }
        upload.clear();
        water.copyHeights(upload);
        upload.flip();
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, water.width(), water.height(), GL11.GL_RED,
                GL11.GL_FLOAT, upload);
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, framebuffer);
        GL11.glViewport(0, 0, water.width(), water.height());
        GL20.glUseProgram(program);
        GL20.glUniform1i(GL20.glGetUniformLocation(program, "uHeight"), 0);
        GL20.glUniform1f(GL20.glGetUniformLocation(program, "uStrength"), water.strength());
        GL30.glBindVertexArray(vao);
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
        GL30.glBindVertexArray(0);
        GL20.glUseProgram(0);
    }

    @Override
    public void close() {
        if (program != 0) {
            GL20.glDeleteProgram(program);
            GL11.glDeleteTextures(texture);
            GL30.glDeleteVertexArrays(vao);
            program = 0;
        }
    }
}
