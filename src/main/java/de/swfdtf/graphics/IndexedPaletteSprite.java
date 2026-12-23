package de.swfdtf.graphics;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.nio.ByteBuffer;

/**
 * Palette-Swap-Sprite ({@code #1500}): eine R8-Indextextur plus eine Palettentextur mit einer Zeile je Outfit,
 * Teamfarbe oder Tageszeit. Ein Sprite wird mit genau einem Draw-Call gezeichnet.
 */
public final class IndexedPaletteSprite implements AutoCloseable {

    private static final String VERTEX = """
            #version 330 core
            uniform vec4 uRect;
            out vec2 vUv;
            void main() {
                vec2 p = vec2(float(gl_VertexID & 1), float(gl_VertexID >> 1));
                vUv = p;
                gl_Position = vec4(uRect.xy + p * uRect.zw, 0.0, 1.0);
            }
            """;

    private static final String FRAGMENT = """
            #version 330 core
            uniform sampler2D uIndex;
            uniform sampler2D uPalette;
            uniform int uRow;
            in vec2 vUv;
            out vec4 fragColor;
            void main() {
                int index = int(texture(uIndex, vUv).r * 255.0 + 0.5);
                vec4 color = texelFetch(uPalette, ivec2(index, uRow), 0);
                if (color.a == 0.0) {
                    discard;
                }
                fragColor = color;
            }
            """;

    private final int program;
    private final int indexTexture;
    private final int paletteTexture;
    private final int vao;
    private final int rows;
    private int drawCalls;

    /**
     * Lädt Indexbild und Paletten.
     *
     * @param width    Sprite-Breite
     * @param height   Sprite-Höhe
     * @param indices  Palettenindex je Pixel, erste Zeile unten
     * @param palettes je Zeile bis zu 256 Farben {@code 0xAARRGGBB}
     * @throws IllegalArgumentException bei falschen Größen
     */
    public IndexedPaletteSprite(int width, int height, byte[] indices, int[][] palettes) {
        if (indices.length != width * height || palettes.length == 0) {
            throw new IllegalArgumentException("Indexbild oder Palette hat die falsche Größe");
        }
        rows = palettes.length;
        ByteBuffer lut = BufferUtils.createByteBuffer(256 * 4 * rows);
        for (int[] row : palettes) {
            if (row.length > 256) {
                throw new IllegalArgumentException("Höchstens 256 Farben je Zeile");
            }
            for (int i = 0; i < 256; i++) {
                int c = i < row.length ? row[i] : 0;
                lut.put((byte) (c >> 16)).put((byte) (c >> 8)).put((byte) c).put((byte) (c >>> 24));
            }
        }
        lut.flip();
        ByteBuffer pixels = BufferUtils.createByteBuffer(indices.length).put(indices).flip();
        program = VfxGlSupport.program(VERTEX, FRAGMENT);
        GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 1);
        indexTexture = texture(GL30.GL_R8, width, height, GL11.GL_RED, pixels);
        paletteTexture = texture(GL11.GL_RGBA8, 256, rows, GL11.GL_RGBA, lut);
        GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 4);
        vao = GL30.glGenVertexArrays();
    }

    private static int texture(int internal, int width, int height, int format, ByteBuffer data) {
        int tex = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, internal, width, height, 0, format, GL11.GL_UNSIGNED_BYTE, data);
        return tex;
    }

    /**
     * Zeichnet das Sprite in den gebundenen Framebuffer.
     *
     * @param paletteRow Palettenzeile
     * @param x          linke Kante in NDC
     * @param y          untere Kante in NDC
     * @param w          Breite in NDC
     * @param h          Höhe in NDC
     */
    public void render(int paletteRow, float x, float y, float w, float h) {
        if (paletteRow < 0 || paletteRow >= rows) {
            throw new IllegalArgumentException("Palettenzeile außerhalb: " + paletteRow);
        }
        GL20.glUseProgram(program);
        GL20.glUniform4f(GL20.glGetUniformLocation(program, "uRect"), x, y, w, h);
        GL20.glUniform1i(GL20.glGetUniformLocation(program, "uIndex"), 0);
        GL20.glUniform1i(GL20.glGetUniformLocation(program, "uPalette"), 1);
        GL20.glUniform1i(GL20.glGetUniformLocation(program, "uRow"), paletteRow);
        GL13.glActiveTexture(GL13.GL_TEXTURE1);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, paletteTexture);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, indexTexture);
        GL30.glBindVertexArray(vao);
        GL11.glDrawArrays(GL11.GL_TRIANGLE_STRIP, 0, 4);
        drawCalls++;
        GL30.glBindVertexArray(0);
        GL20.glUseProgram(0);
    }

    /**
     * Anzahl der bisher abgesetzten Draw-Calls.
     *
     * @return Zähler
     */
    public int drawCalls() {
        return drawCalls;
    }

    @Override
    public void close() {
        GL20.glDeleteProgram(program);
        GL11.glDeleteTextures(indexTexture);
        GL11.glDeleteTextures(paletteTexture);
        GL30.glDeleteVertexArrays(vao);
    }
}
