package de.swfdtf.gpu;

import de.swfdtf.graphics.TilemapChunkMeshBaker;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * GPU-Nahttest des Tilemap-Chunk-Bakers ({@code #3831}): Bei Subpixel-Kamerabewegung und Zoom bleibt die
 * Rasterisierung des verschmolzenen Chunks frei von Nähten (keine Löcher) und frei von Texture-Bleeding (nur reine
 * Atlas-Tile-Farben, nie Mischfarben benachbarter Atlas-Tiles); sie stimmt pixelgleich mit dem unverschmolzenen
 * Referenz-Mesh überein. Eine Negativkontrolle ohne Half-Texel-Inset muss Bleeding zeigen.
 */
class TilemapChunkMeshBakerGpuTest {

    private static final int VIEW = 256;
    private static final int COLS = 8;
    private static final int ATLAS_TILE = 16;
    private static final int ATLAS_TILES = 4;
    private static final int ATLAS_SIZE = ATLAS_TILE * ATLAS_TILES;
    /** Farbe des Clear-Werts (Magenta): sichtbar, wenn ein Loch/eine Naht entsteht. */
    private static final int CLEAR_R = 255;
    private static final int CLEAR_G = 0;
    private static final int CLEAR_B = 255;

    /** 16 gut getrennte Volltonfarben (keine ist Magenta). */
    private static int[][] palette() {
        int[][] p = new int[16][3];
        for (int i = 0; i < 16; i++) {
            p[i] = new int[] {20 + (i % 4) * 70, 40 + (i / 4) * 60, 30 + ((i * 7) % 16) * 14};
        }
        return p;
    }

    private static int atlasTexture(int[][] palette) {
        ByteBuffer px = ByteBuffer.allocateDirect(ATLAS_SIZE * ATLAS_SIZE * 4).order(ByteOrder.nativeOrder());
        for (int y = 0; y < ATLAS_SIZE; y++) {
            for (int x = 0; x < ATLAS_SIZE; x++) {
                int[] c = palette[(y / ATLAS_TILE) * ATLAS_TILES + x / ATLAS_TILE];
                px.put((byte) c[0]).put((byte) c[1]).put((byte) c[2]).put((byte) 255);
            }
        }
        px.flip();
        int tex = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, ATLAS_SIZE, ATLAS_SIZE, 0, GL11.GL_RGBA,
                GL11.GL_UNSIGNED_BYTE, px);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL13.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL13.GL_CLAMP_TO_EDGE);
        return tex;
    }

    /** Karte mit homogenen Flächen und vielen Tile-Grenzen (Schachbrett-Anteil, Streifen, Einzeltiles). */
    private static int[] map() {
        int[] t = new int[COLS * COLS];
        Random rnd = new Random(3831);
        for (int y = 0; y < COLS; y++) {
            for (int x = 0; x < COLS; x++) {
                int id = (x / 4 + 2 * (y / 4)) * 3 % 16;
                if (y >= 6) {
                    id = (x + y) % 2 == 0 ? 5 : 9;
                }
                t[y * COLS + x] = id;
            }
        }
        for (int i = 0; i < 6; i++) {
            t[rnd.nextInt(COLS * COLS)] = 1 + rnd.nextInt(15);
        }
        return t;
    }

    private static final class Mesh implements AutoCloseable {
        final int vao;
        final int vbo;
        final int ebo;
        final int indexCount;

        Mesh(TilemapChunkMeshBaker.Mesh m) {
            vao = GL30.glGenVertexArrays();
            vbo = GL15.glGenBuffers();
            ebo = GL15.glGenBuffers();
            GL30.glBindVertexArray(vao);
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);
            GL15.glBufferData(GL15.GL_ARRAY_BUFFER, m.vertices(), GL15.GL_STATIC_DRAW);
            int stride = TilemapChunkMeshBaker.FLOATS_PER_VERTEX * 4;
            GL20.glEnableVertexAttribArray(0);
            GL20.glVertexAttribPointer(0, 2, GL11.GL_FLOAT, false, stride, 0L);
            GL20.glEnableVertexAttribArray(1);
            GL20.glVertexAttribPointer(1, 2, GL11.GL_FLOAT, false, stride, 8L);
            GL20.glEnableVertexAttribArray(2);
            GL20.glVertexAttribPointer(2, 4, GL11.GL_FLOAT, false, stride, 16L);
            GL15.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, ebo);
            GL15.glBufferData(GL15.GL_ELEMENT_ARRAY_BUFFER, m.indices(), GL15.GL_STATIC_DRAW);
            indexCount = m.indices().length;
        }

        @Override
        public void close() {
            GL30.glDeleteVertexArrays(vao);
            GL15.glDeleteBuffers(vbo);
            GL15.glDeleteBuffers(ebo);
        }
    }

    private static float[] ortho(float scale, float tx, float ty) {
        float[] m = new float[16];
        m[0] = 2f * scale / VIEW;
        m[5] = -2f * scale / VIEW;
        m[10] = 1f;
        m[12] = 2f * tx / VIEW - 1f;
        m[13] = 1f - 2f * ty / VIEW;
        m[15] = 1f;
        return m;
    }

    private static byte[] render(int program, Mesh mesh, float scale, float tx, float ty, float inset) {
        GL11.glClearColor(CLEAR_R / 255f, CLEAR_G / 255f, CLEAR_B / 255f, 1f);
        GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
        GL20.glUseProgram(program);
        GL20.glUniformMatrix4fv(GL20.glGetUniformLocation(program, "uViewProjection"), false,
                ortho(scale, tx, ty));
        GL20.glUniform2f(GL20.glGetUniformLocation(program, "uOrigin"), 0f, 0f);
        GL20.glUniform1i(GL20.glGetUniformLocation(program, "uAtlas"), 0);
        GL20.glUniform2f(GL20.glGetUniformLocation(program, "uTileUv"), 1f / ATLAS_TILES, 1f / ATLAS_TILES);
        GL20.glUniform2f(GL20.glGetUniformLocation(program, "uInsetUv"), inset / ATLAS_SIZE, inset / ATLAS_SIZE);
        GL30.glBindVertexArray(mesh.vao);
        GL11.glDrawElements(GL11.GL_TRIANGLES, mesh.indexCount, GL11.GL_UNSIGNED_INT, 0L);
        ByteBuffer out = ByteBuffer.allocateDirect(VIEW * VIEW * 4);
        GL11.glReadPixels(0, 0, VIEW, VIEW, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, out);
        byte[] bytes = new byte[VIEW * VIEW * 4];
        out.get(bytes);
        return bytes;
    }

    /** Klassifiziert jedes Pixel: Palettenindex, {@code -1} = Clear (Loch), {@code -2} = Mischfarbe (Bleeding). */
    private static int[] classify(byte[] px, int[][] palette) {
        int[] ids = new int[VIEW * VIEW];
        for (int i = 0; i < ids.length; i++) {
            int r = px[i * 4] & 0xFF;
            int g = px[i * 4 + 1] & 0xFF;
            int b = px[i * 4 + 2] & 0xFF;
            int id = -2;
            if (Math.abs(r - CLEAR_R) <= 1 && Math.abs(g - CLEAR_G) <= 1 && Math.abs(b - CLEAR_B) <= 1) {
                id = -1;
            } else {
                for (int p = 0; p < palette.length; p++) {
                    if (Math.abs(r - palette[p][0]) <= 1 && Math.abs(g - palette[p][1]) <= 1
                            && Math.abs(b - palette[p][2]) <= 1) {
                        id = p;
                        break;
                    }
                }
            }
            ids[i] = id;
        }
        return ids;
    }

    private static int count(int[] ids, int value) {
        int n = 0;
        for (int id : ids) {
            if (id == value) {
                n++;
            }
        }
        return n;
    }

    @Test
    void subpixelCameraMotionProducesNeitherSeamsNorBleedingAndMatchesUnmergedReference() {
        try (GlTestContext gl = GlTestContext.create(VIEW, VIEW)) {
            int[][] palette = palette();
            int[] tiles = map();
            var atlas = new TilemapChunkMeshBaker.Atlas(ATLAS_SIZE, ATLAS_SIZE, ATLAS_TILE, ATLAS_TILE);
            float tileSize = 36f;
            TilemapChunkMeshBaker.Mesh bakedMerged =
                    TilemapChunkMeshBaker.bake(tiles, COLS, COLS, atlas, tileSize, true, true);
            TilemapChunkMeshBaker.Mesh bakedNaive =
                    TilemapChunkMeshBaker.bake(tiles, COLS, COLS, atlas, tileSize, false, true);
            TilemapChunkMeshBaker.Mesh bakedNoInset =
                    TilemapChunkMeshBaker.bake(tiles, COLS, COLS, atlas, tileSize, true, false);
            int tex = atlasTexture(palette);
            int target = GlPassSupport.texture(GL11.GL_RGBA8, VIEW, VIEW, GL11.GL_RGBA, null);
            int fbo = GlPassSupport.framebuffer(target, VIEW, VIEW);
            int program = GlPassSupport.program(TilemapChunkMeshBaker.VERTEX_SHADER_GLSL,
                    TilemapChunkMeshBaker.FRAGMENT_SHADER_GLSL);
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex);
            int frames = 0;
            int holes = 0;
            int blended = 0;
            int noInsetBlended = 0;
            try (Mesh merged = new Mesh(bakedMerged); Mesh naive = new Mesh(bakedNaive);
                 Mesh noInset = new Mesh(bakedNoInset)) {
                // 40 Subpixel-Positionen (Schritt 0,0625 px) in zwei Zoomstufen; die Karte (256 px · Zoom) deckt die
                // Ansicht stets vollständig, jedes Pixel muss also eine reine Tile-Farbe tragen.
                for (float scale : new float[] {1.0f, 1.37f, 2.19f}) {
                    for (int k = 0; k < 40; k++) {
                        float tx = -(scale == 1.0f ? 0f : 9f) - k * 0.0625f;
                        float ty = -(scale == 1.0f ? 0f : 5f) - k * 0.0431f;
                        int[] a = classify(render(program, merged, scale, tx, ty, 0.5f), palette);
                        int[] b = classify(render(program, naive, scale, tx, ty, 0.5f), palette);
                        holes += count(a, -1);
                        blended += count(a, -2);
                        assertArrayEquals(b, a, "verschmolzen == Referenz bei Zoom " + scale + ", Schritt " + k);
                        int[] c = classify(render(program, noInset, scale, tx, ty, 0f), palette);
                        noInsetBlended += count(c, -2);
                        frames++;
                    }
                }
            }
            gl.assertNoGlError();
            System.out.println("[#3831] Frames=" + frames + " Löcher=" + holes + " Mischpixel=" + blended
                    + " (ohne Inset: " + noInsetBlended + "), Quads " + bakedMerged.quadCount() + "/"
                    + bakedNaive.quadCount() + ", Reduktion " + bakedMerged.quadReduction());
            assertTrue(frames >= 120);
            assertTrue(holes == 0, "Nahtlöcher: " + holes);
            assertTrue(blended == 0, "Bleeding-Pixel: " + blended);
            assertTrue(noInsetBlended > 0, "Negativkontrolle ohne Inset muss Bleeding zeigen");
            GL30.glDeleteFramebuffers(fbo);
            GL11.glDeleteTextures(new int[] {tex, target});
            GL20.glDeleteProgram(program);
        }
    }
}
