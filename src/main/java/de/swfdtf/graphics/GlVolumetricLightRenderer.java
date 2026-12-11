package de.swfdtf.graphics;

import de.swfdtf.vfx.VolumetricLight2D;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.nio.FloatBuffer;
import java.util.Locale;
import java.util.Objects;

/**
 * OpenGL-3.3-Fassung der God-Rays von {@link VolumetricLight2D} ({@code #1448}).
 */
public final class GlVolumetricLightRenderer implements AutoCloseable {

    private static final String FRAGMENT = String.format(Locale.ROOT, """
            #version 330 core
            uniform sampler2D uOccluder;
            uniform vec2 uLight;
            uniform vec3 uColor;
            uniform float uRange;
            out vec4 color;
            void main() {
                ivec2 size = textureSize(uOccluder, 0);
                vec2 from = gl_FragCoord.xy;
                vec2 d = uLight - from;
                float dist = length(d);
                float falloff = max(0.0, 1.0 - dist / uRange);
                vec3 t = vec3(1.0);
                vec4 previous = vec4(0.0);
                int steps = int(ceil(dist / %f));
                for (int i = 0; i <= steps && falloff > 0.0; i++) {
                    ivec2 p = ivec2(floor(from + d * (float(i) / float(max(steps, 1)))));
                    bool inside = all(greaterThanEqual(p, ivec2(0))) && all(lessThan(p, size));
                    vec4 texel = inside ? texelFetch(uOccluder, p, 0) : vec4(0.0);
                    if (texel != previous) {
                        t *= vec3(1.0 - texel.a) + texel.a * texel.rgb;
                        previous = texel;
                    }
                }
                color = vec4(uColor * falloff * t, 1.0);
            }
            """, VolumetricLight2D.STEP);

    private final VolumetricLight2D light;
    private int program;
    private int texture;
    private int vao;
    private FloatBuffer upload;

    /**
     * Erstellt den Renderer (GL-Objekte entstehen beim ersten Zeichnen).
     *
     * @param light Simulationsdaten
     */
    public GlVolumetricLightRenderer(VolumetricLight2D light) {
        this.light = Objects.requireNonNull(light, "light");
    }

    /**
     * Zeichnet in das Ziel-Framebuffer (GL-Kontext nötig).
     *
     * @param framebuffer Ziel in Gittergröße
     */
    public void render(int framebuffer) {
        if (program == 0) {
            program = VfxGlSupport.program(VfxGlSupport.FULLSCREEN_VERTEX, FRAGMENT);
            texture = VfxGlSupport.floatTexture(GL30.GL_RGBA32F, light.width(), light.height(), GL11.GL_RGBA);
            vao = GL30.glGenVertexArrays();
            upload = BufferUtils.createFloatBuffer(4 * light.width() * light.height());
        }
        upload.clear();
        light.copyOccluder(upload);
        upload.flip();
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, light.width(), light.height(), GL11.GL_RGBA,
                GL11.GL_FLOAT, upload);
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, framebuffer);
        GL11.glViewport(0, 0, light.width(), light.height());
        GL20.glUseProgram(program);
        GL20.glUniform1i(GL20.glGetUniformLocation(program, "uOccluder"), 0);
        GL20.glUniform2f(GL20.glGetUniformLocation(program, "uLight"), light.lightX(), light.lightY());
        GL20.glUniform3f(GL20.glGetUniformLocation(program, "uColor"), light.red(), light.green(), light.blue());
        GL20.glUniform1f(GL20.glGetUniformLocation(program, "uRange"), light.range());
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
