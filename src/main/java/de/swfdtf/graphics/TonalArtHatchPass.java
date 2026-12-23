package de.swfdtf.graphics;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL30;

import java.nio.ByteBuffer;
import java.util.SplittableRandom;

/**
 * Schraffur-Filter für Rückblenden: sechs ineinander geschachtelte Tonal-Art-Maps, stufenlos nach Helligkeit
 * gemischt und nach der Flächennormale ausgerichtet ({@code #1738}).
 */
public final class TonalArtHatchPass implements AutoCloseable {

    /** Dichtestufen. */
    public static final int LEVELS = 6;
    /** Kantenlänge einer Map. */
    public static final int SIZE = 64;

    private static final String FRAGMENT = """
            #version 330 core
            uniform sampler2D uColor;
            uniform sampler2D uNormal;
            uniform sampler2DArray uMaps;
            out vec4 fragColor;
            float tone(vec2 uv, float level) {
                float low = floor(min(level, 5.0));
                float a = low < 0.5 ? 1.0 : texture(uMaps, vec3(uv, low - 1.0)).r;
                float b = texture(uMaps, vec3(uv, low)).r;
                return mix(a, b, level - low);
            }
            void main() {
                ivec2 p = ivec2(gl_FragCoord.xy);
                float lum = dot(texelFetch(uColor, p, 0).rgb, vec3(0.2126, 0.7152, 0.0722));
                float level = clamp(1.0 - lum, 0.0, 1.0) * 6.0;
                vec3 n = texelFetch(uNormal, p, 0).xyz;
                vec3 w = n * n;
                w /= max(w.x + w.y + w.z, 1e-4);
                vec2 uv = gl_FragCoord.xy / 64.0;
                mat2 r60 = mat2(0.5, 0.866025, -0.866025, 0.5);
                float v = w.z * tone(uv, level) + w.x * tone(r60 * uv, level) + w.y * tone(r60 * r60 * uv, level);
                fragColor = vec4(vec3(v), 1.0);
            }
            """;

    private final FullscreenProgram pass = new FullscreenProgram(FRAGMENT);
    private final int maps = GL11.glGenTextures();

    /** Erzeugt und lädt die Maps. */
    public TonalArtHatchPass() {
        byte[][] data = tonalArtMaps(5);
        ByteBuffer buffer = BufferUtils.createByteBuffer(SIZE * SIZE * LEVELS);
        for (byte[] level : data) {
            buffer.put(level);
        }
        buffer.flip();
        GL11.glBindTexture(GL30.GL_TEXTURE_2D_ARRAY, maps);
        GL12.glTexImage3D(GL30.GL_TEXTURE_2D_ARRAY, 0, GL30.GL_R8, SIZE, SIZE, LEVELS, 0, GL11.GL_RED,
                GL11.GL_UNSIGNED_BYTE, buffer);
        GL11.glTexParameteri(GL30.GL_TEXTURE_2D_ARRAY, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL30.GL_TEXTURE_2D_ARRAY, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
    }

    /**
     * Erzeugt kachelbare Maps (255 = Papier). Jede Stufe enthält alle Striche der vorigen.
     *
     * @param seed Startwert
     * @return {@value #LEVELS} Maps mit {@code SIZE*SIZE} Grauwerten
     */
    public static byte[][] tonalArtMaps(long seed) {
        SplittableRandom random = new SplittableRandom(seed);
        byte[][] out = new byte[LEVELS][];
        byte[] map = new byte[SIZE * SIZE];
        java.util.Arrays.fill(map, (byte) 255);
        for (int level = 0; level < LEVELS; level++) {
            boolean cross = level >= 3;
            for (int stroke = 0; stroke < 22; stroke++) {
                int x = random.nextInt(SIZE);
                int y = random.nextInt(SIZE);
                int length = 18 + random.nextInt(20);
                for (int i = 0; i < length; i++) {
                    int px = (x + i) % SIZE;
                    int py = Math.floorMod(y + (cross ? -i : i), SIZE);
                    map[py * SIZE + px] = 0;
                }
            }
            out[level] = map.clone();
        }
        return out;
    }

    /**
     * Wendet den Filter an.
     *
     * @param color beleuchtete Szene
     * @param normal Normalen (RGB, -1 bis 1)
     * @param targetFbo Ziel
     * @param width Breite
     * @param height Höhe
     */
    public void render(int color, int normal, int targetFbo, int width, int height) {
        ShaderProgram p = pass.begin(targetFbo, width, height);
        pass.texture(0, "uColor", color);
        pass.texture(1, "uNormal", normal);
        GL13.glActiveTexture(GL13.GL_TEXTURE2);
        GL11.glBindTexture(GL30.GL_TEXTURE_2D_ARRAY, maps);
        GL11.glTexParameteri(GL30.GL_TEXTURE_2D_ARRAY, GL11.GL_TEXTURE_WRAP_S, GL11.GL_REPEAT);
        GL11.glTexParameteri(GL30.GL_TEXTURE_2D_ARRAY, GL11.GL_TEXTURE_WRAP_T, GL11.GL_REPEAT);
        p.setUniformInt("uMaps", 2);
        pass.draw();
    }

    @Override
    public void close() {
        pass.close();
        GL11.glDeleteTextures(maps);
    }
}
