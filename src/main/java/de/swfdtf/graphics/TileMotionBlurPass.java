package de.swfdtf.graphics;

import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/**
 * Bewegungsunschärfe für Kamera und Objekte mit Velocity-Tile-Nachbarschaft ({@code #1691}).
 *
 * <p>Geschwindigkeit ist wie beim TAA-Velocity-Buffer {@code aktuell − vorher} in Pixeln (RG, Float).
 * Die Gewichtung folgt McGuire: Ein Vordergrundpixel trägt nur so weit bei, wie seine eigene Bewegung reicht,
 * daher blutet scharfer Vordergrund nicht in einen bewegten Hintergrund.</p>
 */
public final class TileMotionBlurPass implements AutoCloseable {

    /** Kachelgröße und größte Unschärfelänge in Pixeln. */
    public static final int TILE = 16;

    private static final String TILE_FRAGMENT = """
            #version 330 core
            uniform sampler2D uVelocity;
            out vec4 fragColor;
            void main() {
                ivec2 origin = ivec2(gl_FragCoord.xy) * 16;
                vec2 best = vec2(0.0);
                for (int y = 0; y < 16; y++) {
                    for (int x = 0; x < 16; x++) {
                        ivec2 q = min(origin + ivec2(x, y), textureSize(uVelocity, 0) - 1);
                        vec2 v = texelFetch(uVelocity, q, 0).rg;
                        if (dot(v, v) > dot(best, best)) best = v;
                    }
                }
                fragColor = vec4(best, 0.0, 0.0);
            }
            """;

    private static final String GATHER_FRAGMENT = """
            #version 330 core
            uniform sampler2D uColor;
            uniform sampler2D uVelocity;
            uniform sampler2D uLinearDepth;
            uniform sampler2D uTiles;
            out vec4 fragColor;
            float cone(float d, float v) { return clamp(1.0 - d / max(v, 1e-3), 0.0, 1.0); }
            float cylinder(float d, float v) { return 1.0 - smoothstep(0.95 * v, 1.05 * v + 1e-3, d); }
            float closer(float a, float b) { return clamp(1.0 - (a - b) / 0.1, 0.0, 1.0); }
            float speed(ivec2 q) { return clamp(length(texelFetch(uVelocity, q, 0).rg) * 0.5, 0.5, 16.0); }
            void main() {
                ivec2 p = ivec2(gl_FragCoord.xy);
                vec2 dominant = vec2(0.0);
                for (int y = -1; y <= 1; y++) {
                    for (int x = -1; x <= 1; x++) {
                        ivec2 t = clamp(p / 16 + ivec2(x, y), ivec2(0), textureSize(uTiles, 0) - 1);
                        vec2 v = texelFetch(uTiles, t, 0).rg;
                        if (dot(v, v) > dot(dominant, dominant)) dominant = v;
                    }
                }
                vec3 color = texelFetch(uColor, p, 0).rgb;
                if (length(dominant) < 1.0) { fragColor = vec4(color, 1.0); return; }
                vec2 step = dominant * 0.5 * min(1.0, 32.0 / length(dominant));
                float depth = texelFetch(uLinearDepth, p, 0).r;
                float own = speed(p);
                float weight = 1.0 / own;
                vec3 sum = color * weight;
                for (int i = -12; i <= 12; i++) {
                    if (i == 0) continue;
                    vec2 offset = step * (float(i) / 12.0);
                    ivec2 q = clamp(p + ivec2(round(offset)), ivec2(0), textureSize(uColor, 0) - 1);
                    float d = length(vec2(q - p));
                    float z = texelFetch(uLinearDepth, q, 0).r;
                    float v = speed(q);
                    float w = closer(z, depth) * cone(d, v) + closer(depth, z) * cone(d, own)
                            + cylinder(d, v) * cylinder(d, own) * 2.0;
                    sum += texelFetch(uColor, q, 0).rgb * w;
                    weight += w;
                }
                fragColor = vec4(sum / weight, 1.0);
            }
            """;

    private final FullscreenProgram tiles = new FullscreenProgram(TILE_FRAGMENT);
    private final FullscreenProgram gather = new FullscreenProgram(GATHER_FRAGMENT);
    private final int tileTexture;
    private final int tileFbo;
    private final int width;
    private final int height;

    /**
     * Legt die Kacheltextur an.
     *
     * @param width Bildbreite
     * @param height Bildhöhe
     */
    public TileMotionBlurPass(int width, int height) {
        this.width = width;
        this.height = height;
        this.tileTexture = FullscreenProgram.texture(GL30.GL_RGBA16F, (width + TILE - 1) / TILE,
                (height + TILE - 1) / TILE);
        this.tileFbo = FullscreenProgram.framebuffer(tileTexture);
    }

    /**
     * Kamerabedingte Geschwindigkeit eines ruhenden Weltpunkts in Pixeln ({@code aktuell − vorher}).
     *
     * @param previous Kameramatrix des Vorframes
     * @param current aktuelle Kameramatrix
     * @param x Welt X
     * @param y Welt Y
     * @param z Welt Z
     * @param width Bildbreite
     * @param height Bildhöhe
     * @return Geschwindigkeit
     */
    public static float[] cameraVelocity(Matrix4f previous, Matrix4f current, float x, float y, float z,
                                         int width, int height) {
        Vector4f a = previous.transform(new Vector4f(x, y, z, 1f));
        Vector4f b = current.transform(new Vector4f(x, y, z, 1f));
        return new float[] {(b.x / b.w - a.x / a.w) * 0.5f * width, (b.y / b.w - a.y / a.w) * 0.5f * height};
    }

    /**
     * Rendert die Bewegungsunschärfe.
     *
     * @param colorTexture Szene
     * @param velocityTexture Geschwindigkeit in Pixeln (RG, Float)
     * @param linearDepthTexture Distanz (R, Float)
     * @param targetFbo Ziel
     */
    public void render(int colorTexture, int velocityTexture, int linearDepthTexture, int targetFbo) {
        tiles.begin(tileFbo, (width + TILE - 1) / TILE, (height + TILE - 1) / TILE);
        tiles.texture(0, "uVelocity", velocityTexture);
        tiles.draw();
        gather.begin(targetFbo, width, height);
        gather.texture(0, "uColor", colorTexture);
        gather.texture(1, "uVelocity", velocityTexture);
        gather.texture(2, "uLinearDepth", linearDepthTexture);
        gather.texture(3, "uTiles", tileTexture);
        gather.draw();
    }

    @Override
    public void close() {
        tiles.close();
        gather.close();
        GL11.glDeleteTextures(tileTexture);
        GL30.glDeleteFramebuffers(tileFbo);
    }
}
