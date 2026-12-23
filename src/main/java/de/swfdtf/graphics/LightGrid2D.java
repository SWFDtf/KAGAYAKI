package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL31;

import java.util.Arrays;

/**
 * Gekacheltes 2D-Light-Clustering ({@code #1457}): bis zu {@value #MAX_LIGHTS} Lichter in {@value #TILE}²-Kacheln.
 *
 * <p>Die Zuordnung läuft auf der CPU (Compute-Shader gibt es erst ab GL 4.3); der Light-Pass liest Lichter, Kacheln
 * und Indizes aus Texture-Buffern (GL 4.1). Ein Licht sind {@value #STRIDE} Floats
 * {@code x, y, radius, r, g, b} in Framebuffer-Pixeln (Ursprung unten links), Abfall {@code (1 − (d/r)²)²}.</p>
 */
public final class LightGrid2D {

    /** Kachelkante in Pixeln. */
    public static final int TILE = 16;
    /** Größte Lichterzahl. */
    public static final int MAX_LIGHTS = 1024;
    /** Floats je Licht. */
    public static final int STRIDE = 6;

    private static final String VERTEX_GLSL = """
            #version 330 core
            void main() {
                vec2 p = vec2(float((gl_VertexID << 1) & 2), float(gl_VertexID & 2));
                gl_Position = vec4(p * 2.0 - 1.0, 0.0, 1.0);
            }
            """;

    private static final String FRAGMENT_GLSL = """
            #version 330 core
            uniform samplerBuffer uLights;
            uniform usamplerBuffer uTiles;
            uniform usamplerBuffer uIndices;
            uniform int uTilesX;
            out vec4 fragColor;
            void main() {
                ivec2 t = ivec2(gl_FragCoord.xy) / 16;
                uvec2 range = texelFetch(uTiles, t.y * uTilesX + t.x).rg;
                vec3 sum = vec3(0.0);
                for (uint k = 0u; k < range.y; k++) {
                    int i = int(texelFetch(uIndices, int(range.x + k)).r);
                    vec4 a = texelFetch(uLights, i * 2);
                    vec2 d = gl_FragCoord.xy - a.xy;
                    float q = 1.0 - dot(d, d) / (a.z * a.z);
                    if (q > 0.0) {
                        vec4 b = texelFetch(uLights, i * 2 + 1);
                        sum += b.rgb * (q * q);
                    }
                }
                fragColor = vec4(sum, 1.0);
            }
            """;

    private final int width;
    private final int height;
    private final int tilesX;
    private final int tilesY;
    private final int[] tiles;
    private int[] indices = new int[4096];
    private float[] lights = new float[0];
    private int indexCount;

    /**
     * Erzeugt ein Gitter für ein Zielbild.
     *
     * @param width  Breite in Pixeln
     * @param height Höhe in Pixeln
     * @throws IllegalArgumentException bei nicht positiver Größe
     */
    public LightGrid2D(int width, int height) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Größe muss positiv sein");
        }
        this.width = width;
        this.height = height;
        this.tilesX = (width + TILE - 1) / TILE;
        this.tilesY = (height + TILE - 1) / TILE;
        this.tiles = new int[tilesX * tilesY * 2];
    }

    /**
     * Ordnet die Lichter den Kacheln zu (Kreis gegen Kachelrechteck).
     *
     * @param data  Lichtdaten, {@value #STRIDE} Floats je Licht
     * @param count Zahl der Lichter
     * @throws IllegalArgumentException bei mehr als {@value #MAX_LIGHTS} Lichtern oder zu kurzem Array
     */
    public void bin(float[] data, int count) {
        if (count < 0 || count > MAX_LIGHTS || data.length < count * STRIDE) {
            throw new IllegalArgumentException("Ungültige Lichterzahl: " + count);
        }
        lights = Arrays.copyOf(data, count * STRIDE);
        indexCount = 0;
        int[] counts = new int[tilesX * tilesY];
        for (int i = 0; i < count; i++) {
            forEachTile(i, t -> counts[t]++);
        }
        for (int t = 0; t < counts.length; t++) {
            tiles[2 * t] = indexCount;
            tiles[2 * t + 1] = 0;
            indexCount += counts[t];
        }
        if (indexCount > indices.length) {
            indices = new int[Math.max(indexCount, indices.length * 2)];
        }
        for (int i = 0; i < count; i++) {
            int light = i;
            forEachTile(i, t -> indices[tiles[2 * t] + tiles[2 * t + 1]++] = light);
        }
    }

    private void forEachTile(int i, java.util.function.IntConsumer action) {
        float x = lights[i * STRIDE];
        float y = lights[i * STRIDE + 1];
        float r = lights[i * STRIDE + 2];
        int x0 = Math.max(0, (int) Math.floor((x - r) / TILE));
        int x1 = Math.min(tilesX - 1, (int) Math.floor((x + r) / TILE));
        int y0 = Math.max(0, (int) Math.floor((y - r) / TILE));
        int y1 = Math.min(tilesY - 1, (int) Math.floor((y + r) / TILE));
        for (int ty = y0; ty <= y1; ty++) {
            for (int tx = x0; tx <= x1; tx++) {
                float dx = x - Math.clamp(x, tx * TILE, (tx + 1) * TILE);
                float dy = y - Math.clamp(y, ty * TILE, (ty + 1) * TILE);
                if (dx * dx + dy * dy < r * r) {
                    action.accept(ty * tilesX + tx);
                }
            }
        }
    }

    /**
     * Lichter einer Kachel.
     *
     * @param tileX Kachelspalte
     * @param tileY Kachelzeile
     * @return Lichtindizes
     */
    public int[] lightsInTile(int tileX, int tileY) {
        int t = tileY * tilesX + tileX;
        return Arrays.copyOfRange(indices, tiles[2 * t], tiles[2 * t] + tiles[2 * t + 1]);
    }

    /**
     * CPU-Referenz des Light-Pass für ein Pixel.
     *
     * @param x Spalte
     * @param y Zeile (0 = unten)
     * @return lineare RGB-Summe
     */
    public float[] shade(int x, int y) {
        float[] sum = new float[3];
        for (int i : lightsInTile(x / TILE, y / TILE)) {
            float dx = x + 0.5f - lights[i * STRIDE];
            float dy = y + 0.5f - lights[i * STRIDE + 1];
            float r = lights[i * STRIDE + 2];
            float q = 1.0f - (dx * dx + dy * dy) / (r * r);
            if (q > 0.0f) {
                for (int c = 0; c < 3; c++) {
                    sum[c] += lights[i * STRIDE + 3 + c] * q * q;
                }
            }
        }
        return sum;
    }

    /** GL-4.1-Light-Pass; benötigt einen aktiven Kontext und zeichnet in das gebundene Framebuffer-Objekt. */
    public static final class GlPass implements AutoCloseable {

        private final int program;
        private final int vao;
        private final int[] buffers = new int[3];
        private final int[] textures = new int[3];

        /** Kompiliert Shader und legt die Texture-Buffer an. */
        public GlPass() {
            program = VfxGlSupport.program(VERTEX_GLSL, FRAGMENT_GLSL);
            vao = GL30.glGenVertexArrays();
            int[] formats = {GL30.GL_RGBA32F, GL30.GL_RG32UI, GL30.GL_R32UI};
            for (int i = 0; i < 3; i++) {
                buffers[i] = GL15.glGenBuffers();
                GL15.glBindBuffer(GL31.GL_TEXTURE_BUFFER, buffers[i]);
                GL15.glBufferData(GL31.GL_TEXTURE_BUFFER, 16, GL15.GL_STREAM_DRAW);
                textures[i] = GL11.glGenTextures();
                GL11.glBindTexture(GL31.GL_TEXTURE_BUFFER, textures[i]);
                GL31.glTexBuffer(GL31.GL_TEXTURE_BUFFER, formats[i], buffers[i]);
            }
        }

        /**
         * Lädt die Zuordnung hoch und zeichnet den Light-Pass.
         *
         * @param grid zuvor mit {@link LightGrid2D#bin} gefülltes Gitter
         */
        public void render(LightGrid2D grid) {
            int count = grid.lights.length / STRIDE;
            float[] texels = new float[Math.max(1, count) * 8];
            for (int i = 0; i < count; i++) {
                System.arraycopy(grid.lights, i * STRIDE, texels, i * 8, 3);
                System.arraycopy(grid.lights, i * STRIDE + 3, texels, i * 8 + 4, 3);
            }
            GL15.glBindBuffer(GL31.GL_TEXTURE_BUFFER, buffers[0]);
            GL15.glBufferData(GL31.GL_TEXTURE_BUFFER, texels, GL15.GL_STREAM_DRAW);
            GL15.glBindBuffer(GL31.GL_TEXTURE_BUFFER, buffers[1]);
            GL15.glBufferData(GL31.GL_TEXTURE_BUFFER, grid.tiles, GL15.GL_STREAM_DRAW);
            GL15.glBindBuffer(GL31.GL_TEXTURE_BUFFER, buffers[2]);
            GL15.glBufferData(GL31.GL_TEXTURE_BUFFER,
                    Arrays.copyOf(grid.indices, Math.max(1, grid.indexCount)), GL15.GL_STREAM_DRAW);
            GL20.glUseProgram(program);
            String[] names = {"uLights", "uTiles", "uIndices"};
            for (int i = 0; i < 3; i++) {
                GL13.glActiveTexture(GL13.GL_TEXTURE0 + i);
                GL11.glBindTexture(GL31.GL_TEXTURE_BUFFER, textures[i]);
                GL20.glUniform1i(GL20.glGetUniformLocation(program, names[i]), i);
            }
            GL20.glUniform1i(GL20.glGetUniformLocation(program, "uTilesX"), grid.tilesX);
            GL11.glViewport(0, 0, grid.width, grid.height);
            GL30.glBindVertexArray(vao);
            GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
            GL30.glBindVertexArray(0);
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            GL20.glUseProgram(0);
        }

        @Override
        public void close() {
            for (int i = 0; i < 3; i++) {
                GL11.glDeleteTextures(textures[i]);
                GL15.glDeleteBuffers(buffers[i]);
            }
            GL30.glDeleteVertexArrays(vao);
            GL20.glDeleteProgram(program);
        }
    }
}
