package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

/**
 * Blenden-Bokeh ({@code #1496}): sammelt je Zielpixel <em>alle</em> Texel der Blendenöffnung (Sechseck oder
 * Kreis), sodass Spitzlichter als gefüllte Scheiben ohne Lücken oder Blöcke erscheinen. Energieerhaltend.
 */
public final class HexagonBokehPass implements AutoCloseable {

    /** Größter Blendenradius in Pixeln. */
    public static final int MAX_RADIUS = 32;

    /** Blendenform. */
    public enum Aperture {
        /** Sechseck mit Ecken auf der Waagerechten. */
        HEXAGON,
        /** Kreisscheibe. */
        CIRCLE
    }

    private static final String FRAGMENT = """
            #version 330 core
            uniform sampler2D uSource;
            uniform float uRadius;
            uniform int uShape;
            out vec4 fragColor;
            void main() {
                ivec2 p = ivec2(gl_FragCoord.xy);
                ivec2 last = textureSize(uSource, 0) - 1;
                int r = int(ceil(uRadius));
                vec4 sum = vec4(0.0);
                float count = 0.0;
                for (int y = -r; y <= r; y++) {
                    for (int x = -r; x <= r; x++) {
                        float ax = abs(float(x));
                        float ay = abs(float(y));
                        bool inside = uShape == 0
                                ? ay <= uRadius * 0.8660254 && 1.7320508 * ax + ay <= 1.7320508 * uRadius
                                : ax * ax + ay * ay <= uRadius * uRadius;
                        if (inside) {
                            sum += texelFetch(uSource, clamp(p + ivec2(x, y), ivec2(0), last), 0);
                            count += 1.0;
                        }
                    }
                }
                fragColor = sum / count;
            }
            """;

    private final int program = VfxGlSupport.program(VfxGlSupport.FULLSCREEN_VERTEX, FRAGMENT);
    private final int vao = GL30.glGenVertexArrays();

    /** Kompiliert den Shader. */
    public HexagonBokehPass() {
    }

    /**
     * Zeichnet die Unschärfe.
     *
     * @param sourceTexture HDR-Quelle
     * @param targetFbo     Ziel-Framebuffer
     * @param width         Breite
     * @param height        Höhe
     * @param radius        Zerstreuungskreis in Pixeln, {@code 0..}{@value #MAX_RADIUS}
     * @param aperture      Blendenform
     */
    public void render(int sourceTexture, int targetFbo, int width, int height, float radius, Aperture aperture) {
        if (!(radius >= 0f && radius <= MAX_RADIUS)) {
            throw new IllegalArgumentException("Radius außerhalb: " + radius);
        }
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, targetFbo);
        GL11.glViewport(0, 0, width, height);
        GL11.glDisable(GL11.GL_BLEND);
        GL20.glUseProgram(program);
        GL20.glUniform1i(GL20.glGetUniformLocation(program, "uSource"), 0);
        GL20.glUniform1f(GL20.glGetUniformLocation(program, "uRadius"), radius);
        GL20.glUniform1i(GL20.glGetUniformLocation(program, "uShape"), aperture.ordinal());
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, sourceTexture);
        GL30.glBindVertexArray(vao);
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
        GL30.glBindVertexArray(0);
        GL20.glUseProgram(0);
    }

    @Override
    public void close() {
        GL20.glDeleteProgram(program);
        GL30.glDeleteVertexArrays(vao);
    }
}
