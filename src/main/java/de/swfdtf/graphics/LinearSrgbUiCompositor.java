package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/**
 * UI-Farbmischung im linearen Farbraum ({@code #1934}): Verläufe, Transparenz und Kantenglättung entstehen in einer
 * linearen {@code RGBA16F}-Ebene; erst {@link #resolve(int)} wandelt nach sRGB. Werte außerhalb des Gamuts werden
 * zur eigenen Helligkeit hin entsättigt statt kanalweise abgeschnitten.
 */
public final class LinearSrgbUiCompositor implements AutoCloseable {

    private static final String DECODE = """
            #version 330 core
            vec3 linear(vec3 c) {
                return mix(c / 12.92, pow((c + 0.055) / 1.055, vec3(2.4)), step(0.04045, c));
            }
            """;

    private static final String FILL = DECODE + """
            uniform vec4 uRect;
            uniform float uRadius;
            uniform vec4 uFrom;
            uniform vec4 uTo;
            out vec4 fragColor;
            void main() {
                vec2 local = gl_FragCoord.xy - uRect.xy;
                vec2 q = abs(local - uRect.zw * 0.5) - uRect.zw * 0.5 + uRadius;
                float d = length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - uRadius;
                float t = clamp(local.x / uRect.z, 0.0, 1.0);
                vec4 from = vec4(linear(uFrom.rgb) * uFrom.a, uFrom.a);
                vec4 to = vec4(linear(uTo.rgb) * uTo.a, uTo.a);
                fragColor = mix(from, to, t) * clamp(0.5 - d, 0.0, 1.0);
            }
            """;

    private static final String ENCODE = """
            #version 330 core
            uniform sampler2D uSource;
            out vec4 fragColor;
            void main() {
                vec4 c = texelFetch(uSource, ivec2(gl_FragCoord.xy), 0);
                float peak = max(c.r, max(c.g, c.b));
                float luma = dot(c.rgb, vec3(0.2126, 0.7152, 0.0722));
                if (peak > 1.0) {
                    c.rgb = luma >= 1.0 ? vec3(1.0) : mix(vec3(luma), c.rgb, (1.0 - luma) / (peak - luma));
                }
                vec3 v = max(c.rgb, 0.0);
                v = mix(v * 12.92, 1.055 * pow(v, vec3(1.0 / 2.4)) - 0.055, step(0.0031308, v));
                fragColor = vec4(v, c.a);
            }
            """;

    private final int width;
    private final int height;
    private final FullscreenProgram fill = new FullscreenProgram(FILL);
    private final FullscreenProgram encode = new FullscreenProgram(ENCODE);
    private final int texture;
    private final int fbo;

    /**
     * Legt die lineare Ebene an.
     *
     * @param width  Breite des Ziels
     * @param height Höhe des Ziels
     */
    public LinearSrgbUiCompositor(int width, int height) {
        this.width = width;
        this.height = height;
        this.texture = FullscreenProgram.texture(GL30.GL_RGBA16F, width, height);
        this.fbo = FullscreenProgram.framebuffer(texture);
    }

    /**
     * Füllt die Ebene deckend mit dem Hintergrund.
     *
     * @param r Rot (sRGB)
     * @param g Grün (sRGB)
     * @param b Blau (sRGB)
     */
    public void begin(float r, float g, float b) {
        fill(0, 0, width, height, 0, new float[] {r, g, b, 1}, new float[] {r, g, b, 1});
    }

    /**
     * Mischt ein abgerundetes Rechteck mit waagrechtem Verlauf in die Ebene.
     *
     * @param x      linke Kante in Pixeln
     * @param y      obere Kante in Pixeln (von oben gezählt)
     * @param w      Breite
     * @param h      Höhe
     * @param radius Eckenradius
     * @param from   linke Farbe, sRGB {@code r,g,b,a}
     * @param to     rechte Farbe, sRGB {@code r,g,b,a}
     */
    public void fill(float x, float y, float w, float h, float radius, float[] from, float[] to) {
        ShaderProgram program = fill.begin(fbo, width, height);
        program.setUniformVec4("uRect", x, height - y - h, w, h);
        program.setUniformFloat("uRadius", radius);
        program.setUniformVec4("uFrom", from[0], from[1], from[2], from[3]);
        program.setUniformVec4("uTo", to[0], to[1], to[2], to[3]);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
        fill.draw();
        GL11.glDisable(GL11.GL_BLEND);
    }

    /**
     * Schreibt die Ebene sRGB-kodiert in das Ziel.
     *
     * @param targetFbo Ziel in der Größe der Ebene
     */
    public void resolve(int targetFbo) {
        encode.begin(targetFbo, width, height);
        encode.texture(0, "uSource", texture);
        encode.draw();
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, targetFbo);
    }

    @Override
    public void close() {
        fill.close();
        encode.close();
        GL11.glDeleteTextures(texture);
        GL30.glDeleteFramebuffers(fbo);
    }
}
