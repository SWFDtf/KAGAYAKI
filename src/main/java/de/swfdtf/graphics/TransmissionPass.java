package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL30;

/**
 * PBR-Transmission mit Screen-Space-Refraktion für dickes Glas, Eis und Edelsteine ({@code #1717}), nach dem Modell
 * von {@code KHR_materials_transmission} mit {@code KHR_materials_volume}.
 *
 * <p>Der Sehstrahl wird mit {@code 1/IOR} gebrochen, um die Dicke verlängert und auf die halb aufgelöste Mip-Kette
 * der opaken Szene projiziert. Die Unschärfe folgt {@code log2(Breite)·roughness·clamp(2·IOR−2, 0, 1)}, abzüglich
 * einer Stufe für die Halbauflösung. Transmittiertes Licht wird mit {@code (1−F)·transmission·baseColor}
 * gewichtet. Verlangt einen aktuellen GL-Kontext.</p>
 */
public final class TransmissionPass implements AutoCloseable {

    /**
     * Glasmaterial.
     *
     * @param ior          Brechungsindex
     * @param roughness    Rauheit
     * @param transmission {@code transmissionFactor}
     * @param r            Grundfarbe Rot
     * @param g            Grundfarbe Grün
     * @param b            Grundfarbe Blau
     */
    public record Glass(float ior, float roughness, float transmission, float r, float g, float b) {
    }

    private static final String FRAGMENT = """
            #version 330 core
            uniform sampler2D uScene;
            uniform sampler2D uHalf;
            uniform sampler2D uSurface;
            uniform float uDistance;
            uniform float uTanHalfFov;
            uniform float uIor;
            uniform float uRough;
            uniform float uTransmission;
            uniform vec3 uBase;
            out vec4 fragColor;
            void main() {
                ivec2 px = ivec2(gl_FragCoord.xy);
                vec2 size = vec2(textureSize(uScene, 0));
                vec4 s = texelFetch(uSurface, px, 0);
                if (s.a <= 0.0) { fragColor = texelFetch(uScene, px, 0); return; }
                vec2 t = vec2(uTanHalfFov * size.x / size.y, uTanHalfFov);
                vec3 p = vec3((gl_FragCoord.xy / size * 2.0 - 1.0) * t, -1.0) * uDistance;
                vec3 n = normalize(s.xyz);
                vec3 v = normalize(-p);
                vec3 exitPoint = p + normalize(refract(-v, n, 1.0 / uIor)) * s.a;
                vec2 uv = exitPoint.xy / -exitPoint.z / t * 0.5 + 0.5;
                float lod = max(0.0, log2(size.x) * uRough * clamp(uIor * 2.0 - 2.0, 0.0, 1.0) - 1.0);
                vec3 bg = uRough > 0.0 ? textureLod(uHalf, uv, lod).rgb : textureLod(uScene, uv, 0.0).rgb;
                float f0 = pow((uIor - 1.0) / (uIor + 1.0), 2.0);
                float f = f0 + (1.0 - f0) * pow(1.0 - clamp(dot(n, v), 0.0, 1.0), 5.0);
                fragColor = vec4((1.0 - f) * uTransmission * uBase * bg, 1.0);
            }
            """;

    private final int width;
    private final int height;
    private final FullscreenProgram program = new FullscreenProgram(FRAGMENT);
    private final int half;
    private final int halfFbo;

    /**
     * Erzeugt den Pass.
     *
     * @param width  Breite
     * @param height Höhe
     */
    public TransmissionPass(int width, int height) {
        this.width = width;
        this.height = height;
        this.half = FullscreenProgram.texture(GL30.GL_RGBA16F, width / 2, height / 2);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR_MIPMAP_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL30.glGenerateMipmap(GL11.GL_TEXTURE_2D);
        this.halfFbo = FullscreenProgram.framebuffer(half);
    }

    /**
     * Zeichnet das Glas über die opake Szene.
     *
     * @param sceneFbo    FBO der opaken Szene
     * @param scene       dessen Farbtextur (linear gefiltert)
     * @param surface     je Pixel View-Normale und Dicke ({@code a = 0}: kein Glas)
     * @param distance    View-Abstand der Glasfläche
     * @param tanHalfFov  {@code tan(fov/2)} vertikal
     * @param glass       Material
     * @param targetFbo   Ziel (nicht {@code sceneFbo})
     */
    public void render(int sceneFbo, int scene, int surface, float distance, float tanHalfFov, Glass glass,
            int targetFbo) {
        GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, sceneFbo);
        GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, halfFbo);
        GL30.glBlitFramebuffer(0, 0, width, height, 0, 0, width / 2, height / 2, GL11.GL_COLOR_BUFFER_BIT,
                GL11.GL_LINEAR);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, half);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL12.GL_TEXTURE_MAX_LEVEL, 16);
        GL30.glGenerateMipmap(GL11.GL_TEXTURE_2D);
        ShaderProgram p = program.begin(targetFbo, width, height);
        program.texture(0, "uScene", scene);
        program.texture(1, "uHalf", half);
        program.texture(2, "uSurface", surface);
        p.setUniformFloat("uDistance", distance);
        p.setUniformFloat("uTanHalfFov", tanHalfFov);
        p.setUniformFloat("uIor", glass.ior());
        p.setUniformFloat("uRough", glass.roughness());
        p.setUniformFloat("uTransmission", glass.transmission());
        PassGl.uniform(p.getProgramId(), "uBase", glass.r(), glass.g(), glass.b());
        program.draw();
    }

    @Override
    public void close() {
        program.close();
        GL30.glDeleteFramebuffers(halfFbo);
        GL11.glDeleteTextures(half);
    }
}
