package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL33;

/**
 * Subpixel-LCD-Text (RGB-Streifen) auf dem MSDF-Pfad ({@code #1522}). Je Pixel werden sieben Stützstellen im
 * Drittelpixel-Abstand abgetastet und mit dem 5-Tap-Filter {@code [8, 77, 86, 77, 8] / 256} (FreeType-Standard)
 * gegen Farbsäume geglättet; die kanalweise Deckung wird per Dual-Source-Blending über jeden Hintergrund gemischt.
 */
public final class SubpixelFontPass implements AutoCloseable {

    /** Fragment-Shader; Uniforms wie {@link MsdfGlyphGenerator#FRAGMENT_SHADER_GLSL}. */
    public static final String FRAGMENT_GLSL = """
            #version 330 core
            uniform sampler2D u_msdf;
            uniform float u_pxRange;
            uniform vec4 u_textColor;
            uniform float u_subpixel;
            in vec2 v_uv;
            layout(location = 0, index = 0) out vec4 fragColor;
            layout(location = 0, index = 1) out vec4 fragMask;

            float dist(vec2 uv) {
                vec3 s = texture(u_msdf, uv).rgb;
                return max(min(s.r, s.g), min(max(s.r, s.g), s.b)) - 0.5;
            }

            void main() {
                vec2 unit = vec2(u_pxRange) / vec2(textureSize(u_msdf, 0));
                vec2 dx = dFdx(v_uv);
                vec2 dy = dFdy(v_uv);
                float spr = max(0.5 * dot(unit, vec2(1.0) / fwidth(v_uv)), 1.0);
                float d0 = dist(v_uv);
                vec3 cov;
                if (u_subpixel > 0.5) {
                    // Steigung des Distanzfelds je Pixel, horizontal auf Subpixelbreite verengt.
                    vec2 grad = spr * vec2(dist(v_uv + dx * 0.5) - dist(v_uv - dx * 0.5),
                            dist(v_uv + dy * 0.5) - dist(v_uv - dy * 0.5));
                    float ramp = max(length(grad * vec2(1.0 / 3.0, 1.0)), 1e-3);
                    float c[7];
                    for (int i = 0; i < 7; i++) {
                        float d = dist(v_uv + dx * (float(i - 3) / 3.0));
                        c[i] = clamp(spr * d / ramp + 0.5, 0.0, 1.0);
                    }
                    for (int ch = 0; ch < 3; ch++) {
                        int m = ch + 2;
                        cov[ch] = (8.0 * c[m - 2] + 77.0 * c[m - 1] + 86.0 * c[m] + 77.0 * c[m + 1]
                                + 8.0 * c[m + 2]) / 256.0;
                    }
                } else {
                    cov = vec3(clamp(spr * d0 + 0.5, 0.0, 1.0));
                }
                cov *= u_textColor.a;
                fragColor = vec4(u_textColor.rgb, 1.0);
                fragMask = vec4(cov, max(cov.r, max(cov.g, cov.b)));
            }
            """;

    private final MsdfTextGlRenderer renderer;
    private boolean subpixel = true;

    /**
     * Erzeugt den Pass (GL-Kontext erforderlich).
     *
     * @param maxGlyphs Glyphen je Draw-Call
     */
    public SubpixelFontPass(int maxGlyphs) {
        this.renderer = new MsdfTextGlRenderer(maxGlyphs, FRAGMENT_GLSL);
    }

    /**
     * Schaltet zwischen Subpixel- und Graustufen-Glättung.
     *
     * @param enabled {@code true} für Subpixel
     */
    public void setSubpixel(boolean enabled) {
        this.subpixel = enabled;
    }

    /**
     * Zeichnet Glyphen in den aktuellen Framebuffer.
     *
     * @param texture   MSDF-Atlas
     * @param pxRange   Distanzbereich in Texeln
     * @param color     Textfarbe RGBA
     * @param instances Instanzdaten wie bei {@link MsdfTextGlRenderer}
     * @param count     Glyphenzahl
     * @param viewportW Zielbreite
     * @param viewportH Zielhöhe
     */
    public void draw(int texture, float pxRange, float[] color, float[] instances, int count, int viewportW,
                     int viewportH) {
        ShaderProgram shader = renderer.shader();
        shader.bind();
        shader.setUniformInt("u_msdf", 0);
        shader.setUniformFloat("u_pxRange", pxRange);
        shader.setUniformVec4("u_textColor", color[0], color[1], color[2], color[3]);
        shader.setUniformFloat("u_subpixel", subpixel ? 1 : 0);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL33.GL_SRC1_COLOR, GL33.GL_ONE_MINUS_SRC1_COLOR);
        renderer.drawGlyphs(texture, instances, count, viewportW, viewportH);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
    }

    @Override
    public void close() {
        renderer.close();
    }
}
