package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;

import java.util.Objects;

/**
 * Multi-Channel-Signed-Distance-Field-Schriftrenderer ({@code #1847}).
 *
 * <p>Rendert die Glyphen eines {@link MsdfFontAtlas} mit einem einzigen instanzierten Draw-Call, inklusive
 * auflösungsunabhängiger Kontur, Schlagschatten und Leuchteffekt. Alle Stilgrößen sind in Em angegeben; der
 * Fragment-Shader rechnet sie über die Bildschirm-Pixelreichweite ({@code fwidth}) in Pixel um, sodass die
 * Kanten bei jeder Vergrößerung (Minifizierung ab {@code 0,4x} bis Vergrößerung auf {@code 6,0x} und darüber)
 * und während UI-Animationen scharf bleiben und Kontur, Schatten und Glühen proportional mitwachsen.</p>
 *
 * <p>Benötigt einen aktuellen OpenGL-3.3-Kontext. Koordinaten sind Framebuffer-Pixel (y nach oben);
 * Premultiplied-Alpha-Blending ({@code GL_ONE, GL_ONE_MINUS_SRC_ALPHA}) wird vom Aufrufer eingestellt.</p>
 */
public final class MsdfFontRenderer implements AutoCloseable {

    /** GLSL-3.30-Fragment-Shader: {@link MsdfGlyphGenerator#FRAGMENT_SHADER_GLSL} plus Leuchteffekt. */
    public static final String FRAGMENT_SHADER_GLSL = """
            #version 330 core
            in vec2 v_uv;
            out vec4 fragColor;
            uniform sampler2D u_msdf;
            uniform float u_pxRange;
            uniform vec4 u_textColor;
            uniform vec4 u_outlineColor;
            uniform float u_outlineWidth;
            uniform vec4 u_shadowColor;
            uniform vec2 u_shadowOffset;
            uniform float u_shadowSoftness;
            uniform vec4 u_glowColor;
            uniform float u_glowWidth;
            float median(float r, float g, float b) { return max(min(r, g), min(max(r, g), b)); }
            float screenPxRange() {
                vec2 unitRange = vec2(u_pxRange) / vec2(textureSize(u_msdf, 0));
                vec2 screenTexSize = vec2(1.0) / fwidth(v_uv);
                return max(0.5 * dot(unitRange, screenTexSize), 1.0);
            }
            void main() {
                vec4 s = texture(u_msdf, v_uv);
                float spr = screenPxRange();
                float d = median(s.r, s.g, s.b) - 0.5;
                float fill = clamp(spr * d + 0.5, 0.0, 1.0);
                float outline = clamp(spr * (d + u_outlineWidth) + 0.5, 0.0, 1.0);
                float sd = texture(u_msdf, v_uv - u_shadowOffset).a - 0.5;
                float shadow = smoothstep(-u_shadowSoftness, u_shadowSoftness, sd);
                float glow = 0.0;
                if (u_glowWidth > 0.0) {
                    float g = clamp(1.0 + (d + u_outlineWidth) / u_glowWidth, 0.0, 1.0);
                    glow = u_glowColor.a * g * g;
                }
                vec4 glowLayer = vec4(u_glowColor.rgb * glow, glow);
                vec4 base = glowLayer + (u_shadowColor * shadow) * (1.0 - glow);
                base = mix(base, u_outlineColor, outline);
                fragColor = mix(base, u_textColor, fill);
            }
            """;

    /**
     * Stil eines Texts; alle Längen in Em.
     *
     * @param fillColor       Füllfarbe RGBA
     * @param outlineColor    Konturfarbe RGBA
     * @param outlineWidthEm  Konturbreite in Em ({@code 0} = keine)
     * @param shadowColor     Schattenfarbe RGBA
     * @param shadowOffsetXEm Schattenversatz in Em nach rechts
     * @param shadowOffsetYEm Schattenversatz in Em nach oben (Framebuffer-Richtung)
     * @param shadowSoftnessEm Schattenweichheit in Em
     * @param glowColor       Leuchtfarbe RGBA
     * @param glowWidthEm     Leuchtbreite in Em jenseits der Kontur ({@code 0} = kein Leuchten)
     */
    public record Style(float[] fillColor, float[] outlineColor, float outlineWidthEm, float[] shadowColor,
                        float shadowOffsetXEm, float shadowOffsetYEm, float shadowSoftnessEm, float[] glowColor,
                        float glowWidthEm) {

        /**
         * Einfacher Stil: nur Füllung.
         *
         * @param r Rot
         * @param g Grün
         * @param b Blau
         * @param a Alpha
         * @return Stil ohne Kontur, Schatten und Leuchten
         */
        public static Style fill(float r, float g, float b, float a) {
            float[] none = {0, 0, 0, 0};
            return new Style(new float[] {r, g, b, a}, none, 0.0f, none, 0.0f, 0.0f, 0.0f, none, 0.0f);
        }
    }

    private final MsdfFontAtlas atlas;
    private final MsdfTextGlRenderer renderer;
    private final int texture;

    /**
     * Lädt den Atlas auf die GPU und erzeugt den Renderer.
     *
     * @param atlas     MSDF-Atlas
     * @param maxGlyphs maximale Glyphen je Draw-Call
     */
    public MsdfFontRenderer(MsdfFontAtlas atlas, int maxGlyphs) {
        this.atlas = Objects.requireNonNull(atlas, "atlas");
        this.renderer = new MsdfTextGlRenderer(maxGlyphs, FRAGMENT_SHADER_GLSL);
        this.texture = MsdfTextGlRenderer.uploadRgba16f(atlas.bitmap());
    }

    /**
     * Zeichnet einen Text mit einem Draw-Call.
     *
     * @param text      Text
     * @param x         x der Grundlinie am Textanfang (Pixel)
     * @param y         y der Grundlinie (Pixel, nach oben)
     * @param scale     Vergrößerung relativ zur Atlasgröße ({@code 1,0} = {@link MsdfFontAtlas#atlasEmPx()} Pixel
     *                  je Em; {@code 0,4}…{@code 6,0} und darüber)
     * @param style     Stil in Em
     * @param viewportW Zielbreite in Pixeln
     * @param viewportH Zielhöhe in Pixeln
     * @return Anzahl gezeichneter Glyphen
     * @throws IllegalArgumentException bei {@code scale <= 0} oder Effekten jenseits von
     *                                  {@link MsdfFontAtlas#maxEffectEm()}
     */
    public int draw(String text, float x, float y, float scale, Style style, int viewportW, int viewportH) {
        if (!(scale > 0.0f)) {
            throw new IllegalArgumentException("scale muss positiv sein");
        }
        double maxEm = atlas.maxEffectEm();
        double reach = style.outlineWidthEm() + style.glowWidthEm();
        if (style.outlineWidthEm() < 0 || style.glowWidthEm() < 0 || reach > maxEm
                || Math.abs(style.shadowOffsetXEm()) + style.shadowSoftnessEm() > maxEm
                || Math.abs(style.shadowOffsetYEm()) + style.shadowSoftnessEm() > maxEm) {
            throw new IllegalArgumentException("Effekt außerhalb der Atlas-Reichweite von " + maxEm + " Em");
        }
        float emPx = atlas.atlasEmPx() * scale;
        MsdfFontAtlas.TextLayout layout = atlas.layout(text, x, y, emPx);
        if (layout.count() == 0) {
            return 0;
        }
        double toNorm = atlas.atlasEmPx() / atlas.pxRange();
        float atlasW = atlas.bitmap().width();
        float atlasH = atlas.bitmap().height();
        float uPerEm = atlas.atlasEmPx() / atlasW;
        float vPerEm = atlas.atlasEmPx() / atlasH;
        renderer.setStyle((float) atlas.pxRange(), style.fillColor(), style.outlineColor(),
                (float) (style.outlineWidthEm() * toNorm), style.shadowColor(),
                style.shadowOffsetXEm() * uPerEm, style.shadowOffsetYEm() * vPerEm,
                (float) (style.shadowSoftnessEm() * toNorm));
        ShaderProgram program = renderer.shader();
        program.bind();
        float[] glow = style.glowColor();
        program.setUniformVec4("u_glowColor", glow[0], glow[1], glow[2], glow[3]);
        program.setUniformFloat("u_glowWidth", (float) (style.glowWidthEm() * toNorm));
        program.unbind();
        renderer.drawGlyphs(texture, layout.instances(), layout.count(), viewportW, viewportH);
        return layout.count();
    }

    @Override
    public void close() {
        GL11.glDeleteTextures(texture);
        renderer.close();
    }
}
