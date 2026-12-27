package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/**
 * Zwischenebene für UI-Teilbäume ({@code #1922}, {@code #1949}): zwischen {@link #begin} und {@link #end} landet das
 * Gezeichnete in einer eigenen Textur, die dann mit Effekt oder Alpha-Maske in das vorige Ziel gemischt wird.
 */
public final class UiLayerPass implements AutoCloseable {

    /** Effekt beim Zurückmischen. */
    public enum Effect {
        /** Lochmaske und Zeilen einer Röhre. */
        CRT,
        /** Wandernde Scanlines mit Blaustich. */
        HOLOGRAM,
        /** Farbsäume durch waagrecht versetzte Kanäle. */
        CHROMATIC_ABERRATION,
        /** Wellenförmige Verzerrung. */
        WATER,
        /** Alpha-Maske: der Rotkanal der Maskentextur, auf die Fläche gestreckt. */
        MASK
    }

    private static final String FRAGMENT = """
            #version 330 core
            uniform sampler2D uSource;
            uniform sampler2D uMask;
            uniform vec4 uRect;
            uniform int uMode;
            uniform float uTime;
            out vec4 fragColor;
            vec4 at(vec2 p) {
                vec2 inside = clamp(p, uRect.xy + 0.5, uRect.xy + uRect.zw - 0.5);
                return texelFetch(uSource, ivec2(inside), 0);
            }
            void main() {
                vec2 p = gl_FragCoord.xy;
                vec2 uv = (p - uRect.xy) / uRect.zw;
                if (any(lessThan(uv, vec2(0.0))) || any(greaterThan(uv, vec2(1.0)))) {
                    discard;
                }
                vec4 c = at(p);
                if (uMode == 0) {
                    vec3 stripe = vec3(0.75);
                    stripe[int(p.x) % 3] = 1.0;
                    c.rgb *= stripe * (int(p.y) % 3 == 0 ? 0.6 : 1.0);
                } else if (uMode == 1) {
                    float line = 0.65 + 0.35 * step(0.5, fract((p.y + uTime * 30.0) / 4.0));
                    c *= line;
                    c.rgb *= vec3(0.6, 0.9, 1.0);
                } else if (uMode == 2) {
                    vec4 left = at(p - vec2(3.0, 0.0));
                    vec4 right = at(p + vec2(3.0, 0.0));
                    c = vec4(left.r, c.g, right.b, max(c.a, max(left.a, right.a)));
                } else if (uMode == 3) {
                    c = at(p + vec2(sin(p.y / 9.0 + uTime * 4.0) * 4.0, 0.0));
                } else {
                    c *= texture(uMask, vec2(uv.x, 1.0 - uv.y)).r;
                }
                fragColor = c;
            }
            """;

    private final int width;
    private final int height;
    private final FullscreenProgram pass = new FullscreenProgram(FRAGMENT);
    private final int texture;
    private final int fbo;

    /**
     * Legt die Ebene in der Größe des Zeichenziels an.
     *
     * @param width  Breite in Pixeln
     * @param height Höhe in Pixeln
     */
    public UiLayerPass(int width, int height) {
        this.width = width;
        this.height = height;
        this.texture = FullscreenProgram.texture(GL11.GL_RGBA8, width, height);
        int previous = GL11.glGetInteger(GL30.GL_FRAMEBUFFER_BINDING);
        this.fbo = FullscreenProgram.framebuffer(texture);
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, previous);
    }

    /**
     * Passt die Ebene zur Zielgröße?
     *
     * @param w Breite
     * @param h Höhe
     * @return {@code true} bei gleicher Größe
     */
    public boolean fits(int w, int h) {
        return w == width && h == height;
    }

    /**
     * Leitet das Zeichnen in die geleerte Ebene um.
     *
     * @return bisher gebundenes Ziel für {@link #end}
     */
    public int begin() {
        RenderPipeline2D.flushPendingQuads();
        int previous = GL11.glGetInteger(GL30.GL_FRAMEBUFFER_BINDING);
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
        GL30.glClearBufferfv(GL11.GL_COLOR, 0, new float[4]);
        return previous;
    }

    /**
     * Mischt die Fläche der Ebene (Premultiplied Alpha) in das vorige Ziel.
     *
     * @param target      Rückgabe von {@link #begin}
     * @param x           linke Kante in Pixeln
     * @param y           obere Kante in Pixeln (von oben gezählt)
     * @param w           Breite
     * @param h           Höhe
     * @param effect      Effekt
     * @param maskTexture Graustufentextur für {@link Effect#MASK}, sonst {@code 0}
     * @param seconds     Uhr für bewegte Effekte
     */
    public void end(int target, float x, float y, float w, float h, Effect effect, int maskTexture, double seconds) {
        RenderPipeline2D.flushPendingQuads();
        ShaderProgram program = pass.begin(target, width, height);
        pass.texture(1, "uMask", maskTexture);
        pass.texture(0, "uSource", texture);
        program.setUniformVec4("uRect", x, height - y - h, w, h);
        program.setUniformInt("uMode", effect.ordinal());
        program.setUniformFloat("uTime", (float) seconds);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
        pass.draw();
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, target);
    }

    @Override
    public void close() {
        pass.close();
        GL11.glDeleteTextures(texture);
        GL30.glDeleteFramebuffers(fbo);
    }
}
