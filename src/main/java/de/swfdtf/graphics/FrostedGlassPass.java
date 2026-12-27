package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/**
 * Milchglas hinter Modals und HUD-Karten ({@code #1912}): vier Dual-Kawase-Pässe (zweimal hinab, zweimal hinauf),
 * der letzte zeichnet nur das abgerundete, getönte Rechteck in das Ziel.
 */
public final class FrostedGlassPass implements AutoCloseable {

    private static final String PANEL = DualKawaseBlurPass.UP
            .replace("out vec4 fragColor;", """
                    uniform vec4 uRect;
                    uniform float uRadius;
                    uniform vec4 uTint;
                    out vec4 fragColor;""")
            .replace("fragColor = sum / 12.0;", """
                    vec2 q = abs(gl_FragCoord.xy - uRect.xy - uRect.zw * 0.5) - uRect.zw * 0.5 + uRadius;
                        float d = length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - uRadius;
                        vec3 glass = mix(sum.rgb / 12.0, uTint.rgb, uTint.a);
                        float a = clamp(0.5 - d, 0.0, 1.0);
                        fragColor = vec4(glass * a, a);""");

    private final int width;
    private final int height;
    private final FullscreenProgram down = new FullscreenProgram(DualKawaseBlurPass.DOWN);
    private final FullscreenProgram up = new FullscreenProgram(DualKawaseBlurPass.UP);
    private final FullscreenProgram panel = new FullscreenProgram(PANEL);
    private final int[] textures = new int[2];
    private final int[] fbos = new int[2];

    /**
     * Legt die halbe und viertel Stufe an.
     *
     * @param width  Breite von Bühnentextur und Ziel
     * @param height Höhe von Bühnentextur und Ziel
     */
    public FrostedGlassPass(int width, int height) {
        this.width = width;
        this.height = height;
        for (int i = 0; i < 2; i++) {
            textures[i] = PassGl.texture(GL11.GL_RGBA8, width >> (i + 1), height >> (i + 1), GL11.GL_LINEAR);
            fbos[i] = PassGl.framebuffer(textures[i]);
        }
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
    }

    /**
     * Zeichnet eine Glasfläche über die Bühne. Blending ist danach aus.
     *
     * @param stageTexture Bühne mit {@code LINEAR}-Filter
     * @param targetFbo    Ziel in voller Größe (nicht die Bühnentextur selbst)
     * @param x            linke Kante in Pixeln
     * @param y            obere Kante in Pixeln (von oben gezählt)
     * @param w            Breite der Fläche
     * @param h            Höhe der Fläche
     * @param radius       Eckenradius
     * @param tint         Tönung {@code r,g,b,a}; {@code a} ist ihr Anteil
     */
    public void render(int stageTexture, int targetFbo, float x, float y, float w, float h, float radius,
            float[] tint) {
        blur(down, fbos[0], 1, stageTexture, 1f / width, 1f / height);
        blur(down, fbos[1], 2, textures[0], 2f / width, 2f / height);
        blur(up, fbos[0], 1, textures[1], 2f / width, 2f / height);
        ShaderProgram program = panel.begin(targetFbo, width, height);
        panel.texture(0, "uSource", textures[0]);
        program.setUniformVec2("uSize", width, height);
        program.setUniformVec2("uStep", 1f / width, 1f / height);
        program.setUniformVec4("uRect", x, height - y - h, w, h);
        program.setUniformFloat("uRadius", radius);
        program.setUniformVec4("uTint", tint[0], tint[1], tint[2], tint[3]);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
        panel.draw();
        GL11.glDisable(GL11.GL_BLEND);
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, targetFbo);
    }

    private void blur(FullscreenProgram pass, int fbo, int shift, int source, float stepX, float stepY) {
        ShaderProgram program = pass.begin(fbo, width >> shift, height >> shift);
        pass.texture(0, "uSource", source);
        program.setUniformVec2("uSize", width >> shift, height >> shift);
        program.setUniformVec2("uStep", stepX, stepY);
        pass.draw();
    }

    @Override
    public void close() {
        down.close();
        up.close();
        panel.close();
        GL11.glDeleteTextures(textures);
        GL30.glDeleteFramebuffers(fbos);
    }
}
