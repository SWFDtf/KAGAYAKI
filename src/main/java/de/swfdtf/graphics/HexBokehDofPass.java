package de.swfdtf.graphics;

import org.lwjgl.opengl.GL30;

/**
 * Tiefenunschärfe aus Blende, Brennweite und Fokusdistanz mit CoC-Tile-Max und sechseckigem Gather
 * ({@code #1690}).
 *
 * <p>Ein Tile-Pass sammelt den größten Vordergrund-CoC je Kachel; der Gather weitet ihn auf die Nachbarkacheln
 * aus, damit unscharfer Vordergrund weich über scharfe Flächen ausläuft.</p>
 */
public final class HexBokehDofPass implements AutoCloseable {

    /** Kachelgröße und zugleich größter CoC-Radius in Pixeln. */
    public static final int TILE = 16;

    private static final String COC = """
            uniform sampler2D uLinearDepth;
            uniform vec2 uCoc;
            float coc(ivec2 p) {
                float d = max(texelFetch(uLinearDepth, clamp(p, ivec2(0), textureSize(uLinearDepth, 0) - 1), 0).r,
                        1e-3);
                return clamp(uCoc.x * (d - uCoc.y) / d, -16.0, 16.0);
            }
            """;

    private static final String TILE_FRAGMENT = "#version 330 core\n" + COC + """
            out vec4 fragColor;
            void main() {
                ivec2 origin = ivec2(gl_FragCoord.xy) * 16;
                float near = 0.0;
                for (int y = 0; y < 16; y++) {
                    for (int x = 0; x < 16; x++) near = max(near, -coc(origin + ivec2(x, y)));
                }
                fragColor = vec4(near);
            }
            """;

    private static final String GATHER_FRAGMENT = "#version 330 core\n" + COC + """
            uniform sampler2D uColor;
            uniform sampler2D uTiles;
            out vec4 fragColor;
            const int RINGS = 10;
            void main() {
                ivec2 p = ivec2(gl_FragCoord.xy);
                float own = coc(p);
                float near = 0.0;
                for (int y = -1; y <= 1; y++) {
                    for (int x = -1; x <= 1; x++) {
                        ivec2 t = clamp(p / 16 + ivec2(x, y), ivec2(0), textureSize(uTiles, 0) - 1);
                        near = max(near, texelFetch(uTiles, t, 0).r);
                    }
                }
                float radius = max(abs(own), near);
                vec3 center = texelFetch(uColor, p, 0).rgb;
                if (radius < 0.5) { fragColor = vec4(center, 1.0); return; }
                // Vordergrundpixel rekonstruieren den verdeckten Hintergrund aus den Nachbarn
                bool front = own < -0.5;
                vec3 fg = vec3(0.0), bg = front ? vec3(0.0) : center;
                float fgSum = 0.0, bgSum = front ? 0.0 : 1.0, total = 0.0;
                for (int ring = 0; ring <= RINGS; ring++) {
                    int count = max(ring * 6, 1);
                    for (int i = 0; i < count; i++) {
                        int side = ring == 0 ? 0 : i / ring;
                        float t = ring == 0 ? 0.0 : float(i % ring) / float(ring);
                        vec2 a = vec2(cos(float(side) * 1.0471976), sin(float(side) * 1.0471976));
                        vec2 b = vec2(cos(float(side + 1) * 1.0471976), sin(float(side + 1) * 1.0471976));
                        vec2 o = mix(a, b, t) * radius * float(ring) / float(RINGS);
                        ivec2 q = p + ivec2(round(o));
                        float c = coc(q);
                        vec3 color = texelFetch(uColor, clamp(q, ivec2(0), textureSize(uColor, 0) - 1), 0).rgb;
                        total += 1.0;
                        if (c < -0.5) {
                            float w = clamp(-c - length(o) + 1.0, 0.0, 1.0);
                            float area = radius * radius / max(c * c, 1.0);
                            fg += color * w * area;
                            fgSum += w * area;
                        } else if (front) {
                            bg += color;
                            bgSum += 1.0;
                        } else if (own > 0.5 && length(o) <= own) {
                            float w = clamp(abs(c), 0.0, 1.0);
                            bg += color * w;
                            bgSum += w;
                        }
                    }
                }
                float alpha = clamp(fgSum / total, 0.0, 1.0);
                vec3 near3 = fgSum > 0.0 ? fg / fgSum : center;
                fragColor = vec4(mix(bgSum > 0.0 ? bg / bgSum : center, near3, alpha), 1.0);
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
    public HexBokehDofPass(int width, int height) {
        this.width = width;
        this.height = height;
        this.tileTexture = FullscreenProgram.texture(GL30.GL_RGBA16F, (width + TILE - 1) / TILE,
                (height + TILE - 1) / TILE);
        this.tileFbo = FullscreenProgram.framebuffer(tileTexture);
    }

    /**
     * CoC-Radius in Pixeln nach der Dünnlinsen-Formel (negativ = vor der Fokusebene).
     *
     * @param focalMm Brennweite
     * @param fStop Blendenzahl
     * @param focusM Fokusdistanz in Metern
     * @param depthM Objektdistanz in Metern
     * @param imageHeight Bildhöhe in Pixeln (24 mm Sensorhöhe)
     * @return Radius, auf {@link #TILE} begrenzt
     */
    public static double cocRadius(double focalMm, double fStop, double focusM, double depthM, int imageHeight) {
        double value = cocScale(focalMm, fStop, focusM, imageHeight) * (depthM - focusM) / depthM;
        return Math.clamp(value, -TILE, TILE);
    }

    private static double cocScale(double focalMm, double fStop, double focusM, int imageHeight) {
        double focus = focusM * 1000;
        if (!(fStop > 0) || focus <= focalMm) {
            throw new IllegalArgumentException("Blende > 0 und Fokus jenseits der Brennweite erwartet");
        }
        return focalMm * focalMm / (fStop * (focus - focalMm)) * 0.5 * imageHeight / 24.0;
    }

    /**
     * Rendert die Tiefenunschärfe.
     *
     * @param colorTexture Szene
     * @param linearDepthTexture Distanz in Metern (R-Kanal, Float)
     * @param targetFbo Ziel
     * @param focalMm Brennweite
     * @param fStop Blendenzahl
     * @param focusM Fokusdistanz in Metern
     */
    public void render(int colorTexture, int linearDepthTexture, int targetFbo, double focalMm, double fStop,
                       double focusM) {
        float scale = (float) cocScale(focalMm, fStop, focusM, height);
        ShaderProgram shader = tiles.begin(tileFbo, (width + TILE - 1) / TILE, (height + TILE - 1) / TILE);
        tiles.texture(0, "uLinearDepth", linearDepthTexture);
        shader.setUniformVec2("uCoc", scale, (float) focusM);
        tiles.draw();
        shader = gather.begin(targetFbo, width, height);
        gather.texture(0, "uLinearDepth", linearDepthTexture);
        gather.texture(1, "uColor", colorTexture);
        gather.texture(2, "uTiles", tileTexture);
        shader.setUniformVec2("uCoc", scale, (float) focusM);
        gather.draw();
    }

    @Override
    public void close() {
        tiles.close();
        gather.close();
        org.lwjgl.opengl.GL11.glDeleteTextures(tileTexture);
        GL30.glDeleteFramebuffers(tileFbo);
    }
}
