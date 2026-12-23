package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/**
 * Separabler Screen-Space-Subsurface-Scattering-Pass ({@code #1696}) für Haut und Wachs.
 *
 * <p>Zwei orthogonale Gauß-Pässe mit je Farbkanal verschiedener Breite (Rot streut am weitesten). Nur Pixel mit der
 * Streu-Material-ID werden gefiltert, und nur Nachbarn mit derselben ID gehen ein (Gewichte werden neu normiert);
 * alle anderen Pixel werden bitgleich durchgereicht. Verlangt einen aktuellen GL-Kontext.</p>
 */
public final class SubsurfaceBlurPass implements AutoCloseable {

    private static final String FRAGMENT = """
            #version 330 core
            uniform sampler2D uColor;
            uniform sampler2D uMaterial;
            uniform int uScatterId;
            uniform int uRadius;
            uniform int uUseMask;
            uniform vec2 uDirection;
            out vec4 fragColor;
            int id(ivec2 p) { return int(texelFetch(uMaterial, p, 0).r * 255.0 + 0.5); }
            void main() {
                ivec2 p = ivec2(gl_FragCoord.xy);
                vec4 center = texelFetch(uColor, p, 0);
                if (id(p) != uScatterId) { fragColor = center; return; }
                ivec2 size = textureSize(uColor, 0);
                vec3 sigma = vec3(0.5, 0.25, 0.125) * float(uRadius);
                vec3 sum = vec3(0.0);
                vec3 norm = vec3(0.0);
                for (int i = -uRadius; i <= uRadius; i++) {
                    ivec2 q = p + ivec2(uDirection) * i;
                    if (any(lessThan(q, ivec2(0))) || any(greaterThanEqual(q, size))) continue;
                    if (uUseMask == 1 && id(q) != uScatterId) continue;
                    vec3 w = exp(-float(i * i) / (2.0 * sigma * sigma));
                    sum += w * texelFetch(uColor, q, 0).rgb;
                    norm += w;
                }
                fragColor = vec4(sum / norm, center.a);
            }
            """;

    private final int width;
    private final int height;
    private final FullscreenProgram program;
    private final int temp;
    private final int tempFbo;

    /**
     * Erzeugt den Pass.
     *
     * @param width  Breite
     * @param height Höhe
     */
    public SubsurfaceBlurPass(int width, int height) {
        this.width = width;
        this.height = height;
        this.program = new FullscreenProgram(FRAGMENT);
        this.temp = FullscreenProgram.texture(GL30.GL_RGBA32F, width, height);
        this.tempFbo = FullscreenProgram.framebuffer(temp);
    }

    /**
     * Führt beide Filterpässe aus.
     *
     * @param color      Diffuslicht-Textur
     * @param material   Material-ID im Rotkanal ({@code ID/255})
     * @param scatterId  Streu-Material-ID
     * @param radius     Radius in Pixeln, {@code >= 1}
     * @param targetFbo  Ziel
     */
    public void render(int color, int material, int scatterId, int radius, int targetFbo) {
        render(color, material, scatterId, radius, targetFbo, true);
    }

    /**
     * Wie {@link #render(int, int, int, int, int)}, Maskierung der Nachbarn abschaltbar (nur zum Vergleich).
     *
     * @param color     Diffuslicht-Textur
     * @param material  Material-ID
     * @param scatterId Streu-Material-ID
     * @param radius    Radius
     * @param targetFbo Ziel
     * @param maskNeighbors {@code true}, um fremde Materialien auszuschließen
     */
    public void render(int color, int material, int scatterId, int radius, int targetFbo, boolean maskNeighbors) {
        pass(color, material, scatterId, radius, tempFbo, maskNeighbors, 1, 0);
        pass(temp, material, scatterId, radius, targetFbo, maskNeighbors, 0, 1);
    }

    private void pass(int color, int material, int scatterId, int radius, int fbo, boolean mask, int dx, int dy) {
        ShaderProgram p = program.begin(fbo, width, height);
        program.texture(0, "uColor", color);
        program.texture(1, "uMaterial", material);
        p.setUniformInt("uScatterId", scatterId);
        p.setUniformInt("uRadius", radius);
        p.setUniformInt("uUseMask", mask ? 1 : 0);
        p.setUniformVec2("uDirection", dx, dy);
        program.draw();
    }

    @Override
    public void close() {
        program.close();
        GL30.glDeleteFramebuffers(tempFbo);
        GL11.glDeleteTextures(temp);
    }
}
