package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;

import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.Arrays;
import java.util.function.IntUnaryOperator;

/**
 * Baut aus 47-Tile-Blob-Masken ein einziges indiziertes Dreiecksnetz mit abgeschrägten Außenecken ({@code #1523}).
 * Eingabe sind kanonische 8-Nachbar-Masken (Bits N=1, NE=2, E=4, SE=8, S=16, SW=32, W=64, NW=128, wie
 * {@code world.BlobAutoTiler}); {@code -1} bedeutet leere Zelle. Eine Ecke wird abgeschrägt, wenn beide
 * angrenzenden Kanten-Nachbarn fehlen. Vertex: {@code x, y, u, v} (y nach unten).
 */
public final class AutoTileMeshBuilder {

    /** Floats je Vertex. */
    public static final int VERTEX_FLOATS = 4;

    private static final int NORTH = 1;
    private static final int EAST = 4;
    private static final int SOUTH = 16;
    private static final int WEST = 64;

    /**
     * Fertiges Netz.
     *
     * @param vertices Vertexdaten
     * @param indices  Dreiecksindizes
     * @param tiles    Zahl der belegten Zellen
     */
    public record Mesh(float[] vertices, int[] indices, int tiles) {
    }

    private AutoTileMeshBuilder() {
    }

    /**
     * Trianguliert ein Raster.
     *
     * @param masks      Masken zeilenweise ({@code width * height}), {@code -1} = leer
     * @param width      Spalten
     * @param height     Zeilen
     * @param tileSize   Kachelgröße in Welteinheiten
     * @param bevel      Abschrägung als Anteil der Kachel ({@code 0..0.5})
     * @param maskToTile kanonische Maske → Kachelindex im Atlas
     * @param atlasCols  Atlas-Spalten
     * @param atlasRows  Atlas-Zeilen
     * @return Netz
     */
    public static Mesh build(int[] masks, int width, int height, float tileSize, float bevel,
                             IntUnaryOperator maskToTile, int atlasCols, int atlasRows) {
        if (masks.length != width * height || bevel < 0 || bevel > 0.5f) {
            throw new IllegalArgumentException("Rastergröße oder bevel ungültig");
        }
        float[] vertices = new float[masks.length * 8 * VERTEX_FLOATS];
        int[] indices = new int[masks.length * 18];
        float[] px = new float[8];
        float[] py = new float[8];
        int v = 0;
        int n = 0;
        int tiles = 0;
        for (int cell = 0; cell < masks.length; cell++) {
            int mask = masks[cell];
            if (mask < 0) {
                continue;
            }
            tiles++;
            int corners = 0;
            boolean nw = (mask & (NORTH | WEST)) == 0 && bevel > 0;
            boolean ne = (mask & (NORTH | EAST)) == 0 && bevel > 0;
            boolean se = (mask & (SOUTH | EAST)) == 0 && bevel > 0;
            boolean sw = (mask & (SOUTH | WEST)) == 0 && bevel > 0;
            corners = corner(px, py, corners, nw, 0, bevel, bevel, 0, 0, 0);
            corners = corner(px, py, corners, ne, 1 - bevel, 0, 1, bevel, 1, 0);
            corners = corner(px, py, corners, se, 1, 1 - bevel, 1 - bevel, 1, 1, 1);
            corners = corner(px, py, corners, sw, bevel, 1, 0, 1 - bevel, 0, 1);
            int tile = maskToTile.applyAsInt(mask);
            int col = cell % width;
            int row = cell / width;
            int first = v / VERTEX_FLOATS;
            for (int i = 0; i < corners; i++) {
                vertices[v++] = (col + px[i]) * tileSize;
                vertices[v++] = (row + py[i]) * tileSize;
                vertices[v++] = (tile % atlasCols + px[i]) / atlasCols;
                vertices[v++] = (tile / atlasCols + py[i]) / atlasRows;
            }
            for (int i = 1; i + 1 < corners; i++) {
                indices[n++] = first;
                indices[n++] = first + i;
                indices[n++] = first + i + 1;
            }
        }
        return new Mesh(Arrays.copyOf(vertices, v), Arrays.copyOf(indices, n), tiles);
    }

    private static int corner(float[] px, float[] py, int count, boolean cut, float ax, float ay, float bx,
                              float by, float cx, float cy) {
        int c = count;
        if (cut) {
            px[c] = ax;
            py[c++] = ay;
            px[c] = bx;
            py[c++] = by;
        } else {
            px[c] = cx;
            py[c++] = cy;
        }
        return c;
    }

    /** Statische GPU-Puffer eines Netzes; Attribut 0 = Position, Attribut 1 = UV. */
    public static final class GpuBuffer implements AutoCloseable {

        private final int vao;
        private final int vbo;
        private final int ibo;
        private final int indexCount;

        /**
         * Lädt ein Netz als {@code GL_STATIC_DRAW} hoch.
         *
         * @param mesh Netz
         */
        public GpuBuffer(Mesh mesh) {
            vao = GL30.glGenVertexArrays();
            vbo = GL15.glGenBuffers();
            ibo = GL15.glGenBuffers();
            indexCount = mesh.indices().length;
            GL30.glBindVertexArray(vao);
            FloatBuffer fb = MemoryUtil.memAllocFloat(mesh.vertices().length);
            IntBuffer ib = MemoryUtil.memAllocInt(indexCount);
            try {
                fb.put(mesh.vertices()).flip();
                ib.put(mesh.indices()).flip();
                GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);
                GL15.glBufferData(GL15.GL_ARRAY_BUFFER, fb, GL15.GL_STATIC_DRAW);
                GL15.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, ibo);
                GL15.glBufferData(GL15.GL_ELEMENT_ARRAY_BUFFER, ib, GL15.GL_STATIC_DRAW);
            } finally {
                MemoryUtil.memFree(fb);
                MemoryUtil.memFree(ib);
            }
            GL20.glEnableVertexAttribArray(0);
            GL20.glVertexAttribPointer(0, 2, GL11.GL_FLOAT, false, VERTEX_FLOATS * 4, 0L);
            GL20.glEnableVertexAttribArray(1);
            GL20.glVertexAttribPointer(1, 2, GL11.GL_FLOAT, false, VERTEX_FLOATS * 4, 8L);
            GL30.glBindVertexArray(0);
        }

        /** Zeichnet das gesamte Netz mit genau einem Draw-Call. */
        public void draw() {
            GL30.glBindVertexArray(vao);
            GL11.glDrawElements(GL11.GL_TRIANGLES, indexCount, GL11.GL_UNSIGNED_INT, 0L);
            GL30.glBindVertexArray(0);
        }

        @Override
        public void close() {
            GL30.glDeleteVertexArrays(vao);
            GL15.glDeleteBuffers(vbo);
            GL15.glDeleteBuffers(ibo);
        }
    }
}
