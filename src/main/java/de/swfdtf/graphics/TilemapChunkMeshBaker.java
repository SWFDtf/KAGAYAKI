package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Tilemap-Chunk-Mesh-Baker mit Greedy-Quad-Merging ({@code #3831}).
 *
 * <p>Wandelt einen statischen Tile-Chunk ({@code columns × rows} Tile-IDs, {@link #EMPTY} = leer) in einen
 * optimierten Vertex-/Index-Puffer um. {@link #greedyMerge} fasst benachbarte Tiles mit identischer ID zu möglichst
 * wenigen Rechtecken zusammen (zeilenweise Läufe, dann nach unten erweitert); jedes Rechteck wird zu genau einem
 * Quad. Weil ein verschmolzenes Quad mehrere Atlas-Tiles überdeckt, trägt jeder Vertex lokale Wiederholungs-
 * koordinaten ({@code 0..w}, {@code 0..h}); der Fragment-Shader ({@link #FRAGMENT_SHADER_GLSL}) bildet
 * {@code fract(local)} auf das Atlas-Tile ab.</p>
 *
 * <p><b>Texture-Bleeding:</b> Die gebackene UV-Box jedes Quads ist an allen Seiten um ein halbes Texel nach innen
 * versetzt (Half-Texel-Inset); der Shader klemmt die Abtastposition darauf, sodass auch bei bilinearer Filterung und
 * Subpixel-Kamerabewegung nie Texel des Nachbar-Tiles im Atlas gemischt werden. Alle Quad-Ecken liegen auf
 * ganzzahligen Tile-Koordinaten; gemeinsame Kanten (auch T-Verbindungen zwischen unterschiedlich großen Quads) sind
 * achsparallel und bitgleich, daher entstehen bei der Rasterisierung keine Nähte.</p>
 *
 * <p>Vertex-Layout ({@link #FLOATS_PER_VERTEX} Floats): {@code x, y} (Chunk-Raum, Tile-Einheiten mal
 * {@code tileSize}), {@code localU, localV} (Wiederholungen), {@code u0, v0, u1, v1} (UV-Box des Tiles mit Inset).
 * Die {@code v}-Achse läuft wie die Zeilen der hochgeladenen Atlas-Daten.</p>
 */
public final class TilemapChunkMeshBaker {

    /** Tile-ID eines leeren Feldes. */
    public static final int EMPTY = -1;

    /** Floats je Vertex: {@code x, y, localU, localV, u0, v0, u1, v1}. */
    public static final int FLOATS_PER_VERTEX = 8;

    /**
     * GLSL-330-Vertex-Shader: Attribut 0 = {@code (x, y)}, 1 = {@code (localU, localV)}, 2 = UV-Box.
     */
    public static final String VERTEX_SHADER_GLSL = """
            #version 330 core
            layout(location = 0) in vec2 aPos;
            layout(location = 1) in vec2 aLocal;
            layout(location = 2) in vec4 aRect;
            uniform mat4 uViewProjection;
            uniform vec2 uOrigin;
            out vec2 vLocal;
            flat out vec4 vRect;
            void main() {
                vLocal = aLocal;
                vRect = aRect;
                gl_Position = uViewProjection * vec4(aPos + uOrigin, 0.0, 1.0);
            }
            """;

    /**
     * GLSL-330-Fragment-Shader: wiederholt das Tile per {@code fract} und klemmt auf die gebackene Inset-UV-Box.
     * {@code uTileUv} ist die Tile-Größe im UV-Raum, {@code uInsetUv} das beim Backen verwendete Inset
     * (ein halbes Texel, bzw. {@code 0} ohne Inset).
     */
    public static final String FRAGMENT_SHADER_GLSL = """
            #version 330 core
            in vec2 vLocal;
            flat in vec4 vRect;
            uniform sampler2D uAtlas;
            uniform vec2 uTileUv;
            uniform vec2 uInsetUv;
            out vec4 fragColor;
            void main() {
                vec2 origin = vRect.xy - uInsetUv;
                vec2 uv = clamp(origin + fract(vLocal) * uTileUv, vRect.xy, vRect.zw);
                fragColor = texture(uAtlas, uv);
            }
            """;

    private TilemapChunkMeshBaker() {
    }

    /**
     * Atlas-Aufteilung: gleich große Tiles zeilenweise ohne Rand.
     *
     * @param width      Atlasbreite in Texeln
     * @param height     Atlashöhe in Texeln
     * @param tileWidth  Tilebreite in Texeln
     * @param tileHeight Tilehöhe in Texeln
     */
    public record Atlas(int width, int height, int tileWidth, int tileHeight) {

        /**
         * Prüft die Maße.
         *
         * @throws IllegalArgumentException wenn ein Maß nicht positiv ist oder der Atlas kein Tile fasst
         */
        public Atlas {
            if (width <= 0 || height <= 0 || tileWidth <= 0 || tileHeight <= 0 || tileWidth > width
                    || tileHeight > height) {
                throw new IllegalArgumentException("ungültiger Atlas");
            }
        }

        /**
         * Tiles je Atlaszeile.
         *
         * @return Spaltenzahl
         */
        public int columns() {
            return width / tileWidth;
        }

        /**
         * Tiles je Atlasspalte.
         *
         * @return Zeilenzahl
         */
        public int rows() {
            return height / tileHeight;
        }

        /**
         * UV-Box eines Tiles.
         *
         * @param tile        Tile-ID (zeilenweise im Atlas)
         * @param halfTexelIn {@code true} = an allen Seiten ein halbes Texel nach innen versetzt
         * @return {@code {u0, v0, u1, v1}}
         * @throws IllegalArgumentException wenn die ID außerhalb des Atlas liegt
         */
        public float[] uvBox(int tile, boolean halfTexelIn) {
            if (tile < 0 || tile >= columns() * rows()) {
                throw new IllegalArgumentException("Tile-ID außerhalb des Atlas: " + tile);
            }
            double inset = halfTexelIn ? 0.5 : 0.0;
            double px = (double) (tile % columns()) * tileWidth;
            double py = (double) (tile / columns()) * tileHeight;
            float u0 = (float) ((px + inset) / width);
            float v0 = (float) ((py + inset) / height);
            float u1 = (float) ((px + tileWidth - inset) / width);
            float v1 = (float) ((py + tileHeight - inset) / height);
            return new float[] {u0, v0, u1, v1};
        }
    }

    /**
     * Ein verschmolzenes Rechteck gleicher Tiles.
     *
     * @param x      linke Spalte
     * @param y      obere Zeile
     * @param width  Breite in Tiles
     * @param height Höhe in Tiles
     * @param tile   Tile-ID
     */
    public record Quad(int x, int y, int width, int height, int tile) {
    }

    /**
     * Gebackenes Chunk-Mesh.
     *
     * @param vertices        Vertexdaten ({@link #FLOATS_PER_VERTEX} Floats je Vertex, 4 Vertices je Quad)
     * @param indices         Dreiecksindizes (6 je Quad)
     * @param quadCount       Anzahl der Quads
     * @param sourceTileCount Anzahl der nicht leeren Tiles der Quelle (= Quads ohne Merging)
     */
    public record Mesh(float[] vertices, int[] indices, int quadCount, int sourceTileCount) {

        /**
         * Anteil eingesparter Quads gegenüber einem Quad je Tile.
         *
         * @return Wert in {@code [0, 1]}; {@code 0} bei leerem Chunk
         */
        public double quadReduction() {
            return sourceTileCount == 0 ? 0.0 : 1.0 - (double) quadCount / sourceTileCount;
        }
    }

    /**
     * Greedy-Merging: zerlegt alle nicht leeren Felder überlappungsfrei in Rechtecke gleicher ID.
     *
     * @param tiles   Tile-IDs zeilenweise ({@code y * columns + x}), {@link #EMPTY} für leer
     * @param columns Spalten
     * @param rows    Zeilen
     * @return Rechtecke in Zeilen-Reihenfolge der linken oberen Ecke
     * @throws IllegalArgumentException bei falscher Feldgröße
     */
    public static List<Quad> greedyMerge(int[] tiles, int columns, int rows) {
        checkGrid(tiles, columns, rows);
        boolean[] used = new boolean[tiles.length];
        List<Quad> quads = new ArrayList<>();
        for (int y = 0; y < rows; y++) {
            for (int x = 0; x < columns; x++) {
                int i = y * columns + x;
                int t = tiles[i];
                if (t == EMPTY || used[i]) {
                    continue;
                }
                int w = 1;
                while (x + w < columns && !used[i + w] && tiles[i + w] == t) {
                    w++;
                }
                int h = 1;
                boolean grow = true;
                while (grow && y + h < rows) {
                    int row = (y + h) * columns + x;
                    for (int k = 0; k < w; k++) {
                        if (used[row + k] || tiles[row + k] != t) {
                            grow = false;
                            break;
                        }
                    }
                    if (grow) {
                        h++;
                    }
                }
                for (int dy = 0; dy < h; dy++) {
                    for (int dx = 0; dx < w; dx++) {
                        used[(y + dy) * columns + x + dx] = true;
                    }
                }
                quads.add(new Quad(x, y, w, h, t));
            }
        }
        return quads;
    }

    /**
     * Backt einen Chunk zu einem Mesh.
     *
     * @param tiles          Tile-IDs zeilenweise, {@link #EMPTY} für leer
     * @param columns        Spalten
     * @param rows           Zeilen
     * @param atlas          Atlas-Aufteilung
     * @param tileSize       Kantenlänge eines Tiles im Chunk-Raum
     * @param merge          {@code true} = Greedy-Merging, {@code false} = ein Quad je Tile (Referenz)
     * @param halfTexelInset {@code true} = UV-Box um ein halbes Texel einziehen
     * @return Mesh
     * @throws IllegalArgumentException bei falscher Feldgröße, ungültiger Tile-ID oder {@code tileSize <= 0}
     */
    public static Mesh bake(int[] tiles, int columns, int rows, Atlas atlas, float tileSize, boolean merge,
                            boolean halfTexelInset) {
        Objects.requireNonNull(atlas, "atlas");
        checkGrid(tiles, columns, rows);
        if (!(tileSize > 0.0f)) {
            throw new IllegalArgumentException("tileSize muss positiv sein");
        }
        int source = 0;
        for (int t : tiles) {
            if (t != EMPTY) {
                source++;
            }
        }
        List<Quad> quads;
        if (merge) {
            quads = greedyMerge(tiles, columns, rows);
        } else {
            quads = new ArrayList<>(source);
            for (int i = 0; i < tiles.length; i++) {
                if (tiles[i] != EMPTY) {
                    quads.add(new Quad(i % columns, i / columns, 1, 1, tiles[i]));
                }
            }
        }
        float[] vertices = new float[quads.size() * 4 * FLOATS_PER_VERTEX];
        int[] indices = new int[quads.size() * 6];
        int v = 0;
        int ix = 0;
        for (int q = 0; q < quads.size(); q++) {
            Quad quad = quads.get(q);
            float[] box = atlas.uvBox(quad.tile(), halfTexelInset);
            int base = q * 4;
            for (int c = 0; c < 4; c++) {
                int cx = (c & 1) * quad.width();
                int cy = (c >> 1) * quad.height();
                vertices[v++] = (quad.x() + cx) * tileSize;
                vertices[v++] = (quad.y() + cy) * tileSize;
                vertices[v++] = cx;
                vertices[v++] = cy;
                vertices[v++] = box[0];
                vertices[v++] = box[1];
                vertices[v++] = box[2];
                vertices[v++] = box[3];
            }
            indices[ix++] = base;
            indices[ix++] = base + 1;
            indices[ix++] = base + 2;
            indices[ix++] = base + 1;
            indices[ix++] = base + 3;
            indices[ix++] = base + 2;
        }
        return new Mesh(vertices, indices, quads.size(), source);
    }

    private static void checkGrid(int[] tiles, int columns, int rows) {
        Objects.requireNonNull(tiles, "tiles");
        if (columns <= 0 || rows <= 0 || tiles.length != Math.multiplyExact(columns, rows)) {
            throw new IllegalArgumentException("Feldgröße passt nicht zu columns × rows");
        }
    }
}
