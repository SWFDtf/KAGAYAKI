package de.swfdtf.graphics;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.util.ArrayList;
import java.util.List;

/**
 * Konturerhaltende Pixel-Art-Drehung per Shader ({@code #1493}).
 *
 * <p>Die 1-px-Kontur wird nicht Texel für Texel abgetastet, sondern als Streckenzug zwischen benachbarten
 * Kontur-Texeln gedreht: Ein Zielpixel gehört zur Kontur, wenn sein zurückgedrehter Mittelpunkt höchstens
 * {@value #BAND} Texel von einer Strecke entfernt ist. Die Füllung wird nächstgelegen abgetastet.</p>
 */
public final class CleanPixelRotate implements AutoCloseable {

    /** Halbe Konturbreite in Texeln. */
    public static final float BAND = 0.5f;

    private static final int MAX_SEGMENTS = 512;

    private static final String FRAGMENT = """
            #version 330 core
            uniform sampler2D uSprite;
            uniform sampler2D uSegments;
            uniform int uCount;
            uniform vec4 uOutline;
            uniform vec2 uCentre;
            uniform vec2 uRotation;
            uniform float uBand;
            out vec4 fragColor;

            bool isOutline(vec4 c) {
                return all(lessThan(abs(c - uOutline), vec4(0.002)));
            }

            vec4 fetch(ivec2 t) {
                ivec2 size = textureSize(uSprite, 0);
                if (any(lessThan(t, ivec2(0))) || any(greaterThanEqual(t, size))) {
                    return vec4(0.0);
                }
                return texelFetch(uSprite, t, 0);
            }

            void main() {
                vec2 d = gl_FragCoord.xy - uCentre;
                vec2 q = vec2(uRotation.x * d.x + uRotation.y * d.y, -uRotation.y * d.x + uRotation.x * d.y)
                        + vec2(textureSize(uSprite, 0)) * 0.5;
                for (int i = 0; i < uCount; i++) {
                    vec4 s = texelFetch(uSegments, ivec2(i, 0), 0);
                    vec2 v = s.zw - s.xy;
                    float t = clamp(dot(q - s.xy, v) / dot(v, v), 0.0, 1.0);
                    if (distance(q, s.xy + t * v) <= uBand) {
                        fragColor = uOutline;
                        return;
                    }
                }
                ivec2 texel = ivec2(floor(q));
                vec4 color = fetch(texel);
                if (isOutline(color)) {
                    float best = 1.0e9;
                    for (int y = -2; y <= 2; y++) {
                        for (int x = -2; x <= 2; x++) {
                            vec4 other = fetch(texel + ivec2(x, y));
                            float e = distance(q, vec2(texel + ivec2(x, y)) + 0.5);
                            if (!isOutline(other) && e < best) {
                                best = e;
                                color = other;
                            }
                        }
                    }
                }
                fragColor = color;
            }
            """;

    private final int width;
    private final int height;
    private final int outline;
    private final int program;
    private final int vao;
    private final int spriteTexture;
    private final int segmentTexture;
    private final int segmentCount;

    /**
     * Lädt das Sprite.
     *
     * @param rgba         Pixel {@code 0xRRGGBBAA}, erste Zeile unten
     * @param width        Breite
     * @param height       Höhe
     * @param outlineColor Konturfarbe {@code 0xRRGGBBAA}
     */
    public CleanPixelRotate(int[] rgba, int width, int height, int outlineColor) {
        this.width = width;
        this.height = height;
        this.outline = outlineColor;
        List<float[]> segments = segments(rgba, width, height, outlineColor);
        if (segments.size() > MAX_SEGMENTS) {
            throw new IllegalArgumentException("Zu viele Kontursegmente: " + segments.size());
        }
        segmentCount = segments.size();
        program = VfxGlSupport.program(VfxGlSupport.FULLSCREEN_VERTEX, FRAGMENT);
        vao = GL30.glGenVertexArrays();
        spriteTexture = VfxGlSupport.floatTexture(GL11.GL_RGBA8, width, height, GL11.GL_RGBA);
        float[] pixels = new float[width * height * 4];
        for (int i = 0; i < rgba.length; i++) {
            for (int c = 0; c < 4; c++) {
                pixels[i * 4 + c] = (rgba[i] >>> (24 - c * 8) & 255) / 255f;
            }
        }
        upload(width, height, pixels);
        segmentTexture = VfxGlSupport.floatTexture(GL30.GL_RGBA32F, MAX_SEGMENTS, 1, GL11.GL_RGBA);
        float[] data = new float[MAX_SEGMENTS * 4];
        for (int i = 0; i < segmentCount; i++) {
            System.arraycopy(segments.get(i), 0, data, i * 4, 4);
        }
        upload(MAX_SEGMENTS, 1, data);
    }

    private static void upload(int w, int h, float[] data) {
        GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, w, h, GL11.GL_RGBA, GL11.GL_FLOAT,
                BufferUtils.createFloatBuffer(data.length).put(data).flip());
    }

    /**
     * Strecken zwischen 8-benachbarten Kontur-Texeln; Diagonalen entfallen, wenn eine Ecke sie bereits verbindet.
     *
     * @param rgba    Pixel
     * @param width   Breite
     * @param height  Höhe
     * @param outline Konturfarbe
     * @return je {@code x0, y0, x1, y1} in Texelkoordinaten
     */
    static List<float[]> segments(int[] rgba, int width, int height, int outline) {
        List<float[]> out = new ArrayList<>();
        int[][] steps = {{1, 0}, {0, 1}, {1, 1}, {-1, 1}};
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (rgba[y * width + x] != outline) {
                    continue;
                }
                boolean alone = true;
                for (int j = -1; j <= 1; j++) {
                    for (int i = -1; i <= 1; i++) {
                        int ax = x + i;
                        int ay = y + j;
                        alone &= (i == 0 && j == 0) || ax < 0 || ax >= width || ay < 0 || ay >= height
                                || rgba[ay * width + ax] != outline;
                    }
                }
                if (alone) {
                    out.add(new float[] {x + 0.5f, y + 0.5f, x + 0.501f, y + 0.5f});
                }
                for (int[] s : steps) {
                    int nx = x + s[0];
                    int ny = y + s[1];
                    if (nx < 0 || nx >= width || ny >= height || rgba[ny * width + nx] != outline) {
                        continue;
                    }
                    boolean diagonal = s[0] != 0 && s[1] != 0;
                    if (diagonal && (rgba[y * width + nx] == outline || rgba[ny * width + x] == outline)) {
                        continue;
                    }
                    out.add(new float[] {x + 0.5f, y + 0.5f, nx + 0.5f, ny + 0.5f});
                }
            }
        }
        return out;
    }

    /**
     * Zeichnet das um die Sprite-Mitte gedrehte Sprite in den gebundenen Framebuffer (1 Texel = 1 Pixel).
     *
     * @param centreX Mitte X in Pixeln
     * @param centreY Mitte Y in Pixeln
     * @param radians Drehwinkel gegen den Uhrzeigersinn
     */
    public void render(float centreX, float centreY, double radians) {
        GL11.glDisable(GL11.GL_BLEND);
        GL20.glUseProgram(program);
        GL20.glUniform1i(GL20.glGetUniformLocation(program, "uSprite"), 0);
        GL20.glUniform1i(GL20.glGetUniformLocation(program, "uSegments"), 1);
        GL20.glUniform1i(GL20.glGetUniformLocation(program, "uCount"), segmentCount);
        int c = outline;
        GL20.glUniform4f(GL20.glGetUniformLocation(program, "uOutline"), (c >>> 24) / 255f, (c >> 16 & 255) / 255f,
                (c >> 8 & 255) / 255f, (c & 255) / 255f);
        GL20.glUniform2f(GL20.glGetUniformLocation(program, "uCentre"), centreX, centreY);
        GL20.glUniform2f(GL20.glGetUniformLocation(program, "uRotation"), (float) Math.cos(radians),
                (float) Math.sin(radians));
        GL20.glUniform1f(GL20.glGetUniformLocation(program, "uBand"), BAND);
        GL13.glActiveTexture(GL13.GL_TEXTURE1);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, segmentTexture);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, spriteTexture);
        GL30.glBindVertexArray(vao);
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
        GL30.glBindVertexArray(0);
        GL20.glUseProgram(0);
    }

    @Override
    public void close() {
        GL20.glDeleteProgram(program);
        GL11.glDeleteTextures(spriteTexture);
        GL11.glDeleteTextures(segmentTexture);
        GL30.glDeleteVertexArrays(vao);
    }
}
