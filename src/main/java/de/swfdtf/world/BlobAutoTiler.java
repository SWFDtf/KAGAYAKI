package de.swfdtf.world;

import java.util.Arrays;

/**
 * Regelbasierte 8-Nachbarn-Bitmasken-Auflösung für das 47-Tile-Blob-Set ({@code #3828}).
 *
 * <p>Jede Zelle bildet aus ihren acht Nachbarn eine Bitmaske ({@link #N}, {@link #NE}, {@link #E}, {@link #SE},
 * {@link #S}, {@link #SW}, {@link #W}, {@link #NW}). Eck-Validierung: Ein Eck-Bit zählt nur, wenn beide angrenzenden
 * Kanten-Nachbarn ebenfalls gesetzt sind – andernfalls ist die Ecke durch die Kante verdeckt und das Bit wird
 * verworfen. Dadurch kollabieren die 256 möglichen Nachbarschaften auf genau 47 kanonische Masken; deren Index
 * (aufsteigend nach Maskenwert, {@code 0..46}) ist der Tile-Index im Blob-Set.</p>
 *
 * <p>Die Klasse ist zustandslos und thread-sicher.</p>
 */
public final class BlobAutoTiler {

    /** Nachbar-Bit Nord (Zelle darüber, {@code y - 1}). */
    public static final int N = 1;

    /** Nachbar-Bit Nordost. */
    public static final int NE = 2;

    /** Nachbar-Bit Ost ({@code x + 1}). */
    public static final int E = 4;

    /** Nachbar-Bit Südost. */
    public static final int SE = 8;

    /** Nachbar-Bit Süd (Zelle darunter, {@code y + 1}). */
    public static final int S = 16;

    /** Nachbar-Bit Südwest. */
    public static final int SW = 32;

    /** Nachbar-Bit West ({@code x - 1}). */
    public static final int W = 64;

    /** Nachbar-Bit Nordwest. */
    public static final int NW = 128;

    /** Anzahl der Tiles im Blob-Set. */
    public static final int TILE_COUNT = 47;

    /** Abfrage, ob eine Zelle zum aufzulösenden Terrain-Typ gehört. */
    @FunctionalInterface
    public interface CellTest {
        /**
         * Prüft eine Zelle.
         *
         * @param x Spalte (kann außerhalb des Rasters liegen)
         * @param y Zeile (kann außerhalb des Rasters liegen)
         * @return {@code true}, wenn die Zelle zum Terrain gehört
         */
        boolean test(int x, int y);
    }

    private static final int[] CANONICAL = new int[TILE_COUNT];
    private static final int[] INDEX_OF_MASK = new int[256];

    static {
        Arrays.fill(INDEX_OF_MASK, -1);
        int count = 0;
        for (int mask = 0; mask < 256; mask++) {
            if (canonicalMask(mask) == mask) {
                CANONICAL[count] = mask;
                INDEX_OF_MASK[mask] = count;
                count++;
            }
        }
        if (count != TILE_COUNT) {
            throw new IllegalStateException("Blob-Set muss 47 Masken enthalten, gefunden: " + count);
        }
    }

    private BlobAutoTiler() {
    }

    /**
     * Wendet die Eck-Validierung an: Eck-Bits ohne beide angrenzenden Kanten-Bits werden gelöscht.
     *
     * @param mask rohe 8-Bit-Nachbarmaske
     * @return kanonische Maske (eine von 47)
     * @throws IllegalArgumentException wenn {@code mask} nicht in {@code 0..255} liegt
     */
    public static int canonicalMask(int mask) {
        if (mask < 0 || mask > 255) {
            throw new IllegalArgumentException("Maske außerhalb 0..255: " + mask);
        }
        int result = mask & (N | E | S | W);
        if ((mask & NE) != 0 && (mask & N) != 0 && (mask & E) != 0) {
            result |= NE;
        }
        if ((mask & SE) != 0 && (mask & S) != 0 && (mask & E) != 0) {
            result |= SE;
        }
        if ((mask & SW) != 0 && (mask & S) != 0 && (mask & W) != 0) {
            result |= SW;
        }
        if ((mask & NW) != 0 && (mask & N) != 0 && (mask & W) != 0) {
            result |= NW;
        }
        return result;
    }

    /**
     * Liefert den Tile-Index {@code 0..46} einer rohen Nachbarmaske (inklusive Eck-Validierung).
     *
     * @param mask rohe 8-Bit-Nachbarmaske
     * @return Tile-Index im Blob-Set
     * @throws IllegalArgumentException wenn {@code mask} nicht in {@code 0..255} liegt
     */
    public static int tileIndex(int mask) {
        return INDEX_OF_MASK[canonicalMask(mask)];
    }

    /**
     * Die kanonische Maske zu einem Tile-Index.
     *
     * @param tileIndex Index {@code 0..46}
     * @return kanonische Maske
     * @throws IndexOutOfBoundsException bei ungültigem Index
     */
    public static int maskOf(int tileIndex) {
        return CANONICAL[tileIndex];
    }

    /**
     * Berechnet die rohe Nachbarmaske einer Zelle.
     *
     * @param terrain Terrain-Test (Zellen außerhalb des Rasters liefert der Aufrufer selbst)
     * @param x       Spalte
     * @param y       Zeile
     * @return Nachbarmaske {@code 0..255}
     */
    public static int neighborMask(CellTest terrain, int x, int y) {
        int mask = 0;
        mask |= terrain.test(x, y - 1) ? N : 0;
        mask |= terrain.test(x + 1, y - 1) ? NE : 0;
        mask |= terrain.test(x + 1, y) ? E : 0;
        mask |= terrain.test(x + 1, y + 1) ? SE : 0;
        mask |= terrain.test(x, y + 1) ? S : 0;
        mask |= terrain.test(x - 1, y + 1) ? SW : 0;
        mask |= terrain.test(x - 1, y) ? W : 0;
        mask |= terrain.test(x - 1, y - 1) ? NW : 0;
        return mask;
    }

    /**
     * Löst ein Raster auf: Jede Zelle des gewählten Terrain-Typs erhält ihren Blob-Tile-Index, alle anderen
     * {@code -1}. Nachbarn außerhalb des Rasters zählen als {@code outsideIsTerrain}.
     *
     * @param terrainIds       Terrain-Typ je Zelle, Zeile für Zeile ({@code width * height})
     * @param width            Rasterbreite
     * @param height           Rasterhöhe
     * @param terrainId        aufzulösender Terrain-Typ; andere Typen gelten als „nicht verbunden“ (Übergang)
     * @param outsideIsTerrain Verhalten am Rasterrand
     * @return Tile-Index je Zelle ({@code -1} = kein Tile dieses Terrains)
     * @throws IllegalArgumentException bei inkonsistenter Rastergröße
     */
    public static int[] resolve(int[] terrainIds, int width, int height, int terrainId, boolean outsideIsTerrain) {
        if (width < 0 || height < 0 || terrainIds.length != width * height) {
            throw new IllegalArgumentException("Rastergröße passt nicht zu terrainIds");
        }
        CellTest test = (x, y) -> x < 0 || y < 0 || x >= width || y >= height
                ? outsideIsTerrain : terrainIds[y * width + x] == terrainId;
        int[] result = new int[terrainIds.length];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                result[y * width + x] = terrainIds[y * width + x] == terrainId
                        ? tileIndex(neighborMask(test, x, y)) : -1;
            }
        }
        return result;
    }

    /**
     * Löst eine {@link TileLayer}-Ebene auf: Zellen mit der Tile-ID {@code terrainTileId} werden zu Blob-Indizes.
     *
     * @param layer         Tilemap-Ebene
     * @param terrainTileId ID des Terrains im Rohlayer
     * @param outsideIsTerrain Verhalten am Rand der Ebene
     * @return Tile-Index je Zelle (Zeile für Zeile, {@code -1} = nicht dieses Terrain)
     */
    public static int[] resolve(TileLayer layer, int terrainTileId, boolean outsideIsTerrain) {
        int w = layer.width();
        int h = layer.height();
        int[] ids = new int[w * h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                ids[y * w + x] = layer.tileId(x, y);
            }
        }
        return resolve(ids, w, h, terrainTileId, outsideIsTerrain);
    }
}
