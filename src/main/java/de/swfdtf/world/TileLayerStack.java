package de.swfdtf.world;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Geordneter Stapel gleich großer {@link TileLayer}-Ebenen ({@code #3824}); Index {@code 0} liegt ganz unten.
 */
public final class TileLayerStack {

    /**
     * Rückruf für den inkrementellen Neuaufbau eines geänderten Chunks einer Ebene.
     */
    @FunctionalInterface
    public interface LayerChunkRebuilder {
        /**
         * Baut einen Chunk neu auf.
         *
         * @param layerIndex Ebenenindex
         * @param chunkX     Chunk X
         * @param chunkY     Chunk Y
         * @param chunk      Chunk
         */
        void rebuild(int layerIndex, int chunkX, int chunkY, TileChunk16x16 chunk);
    }

    private final int width;
    private final int height;
    private final List<TileLayer> layers = new ArrayList<>();

    /**
     * Erzeugt einen leeren Stapel.
     *
     * @param width  Breite in Tiles
     * @param height Höhe in Tiles
     * @throws IllegalArgumentException bei ungültigen Maßen
     */
    public TileLayerStack(int width, int height) {
        if (width < 1 || height < 1) {
            throw new IllegalArgumentException("ungültige Kartengröße");
        }
        this.width = width;
        this.height = height;
    }

    /**
     * Fügt oben eine leere Ebene hinzu.
     *
     * @param name eindeutiger Name
     * @return neue Ebene
     * @throws IllegalArgumentException bei doppeltem Namen
     */
    public TileLayer addLayer(String name) {
        Objects.requireNonNull(name, "name");
        for (TileLayer l : layers) {
            if (l.name().equals(name)) {
                throw new IllegalArgumentException("Ebene existiert bereits: " + name);
            }
        }
        TileLayer layer = new TileLayer(name, width, height);
        layers.add(layer);
        return layer;
    }

    /**
     * Ebene über ihren Index.
     *
     * @param index Index ({@code 0} = unten)
     * @return Ebene
     */
    public TileLayer layer(int index) {
        return layers.get(index);
    }

    /**
     * Ebene über ihren Namen.
     *
     * @param name Name
     * @return Ebene
     * @throws IllegalArgumentException wenn unbekannt
     */
    public TileLayer layer(String name) {
        for (TileLayer l : layers) {
            if (l.name().equals(name)) {
                return l;
            }
        }
        throw new IllegalArgumentException("unbekannte Ebene: " + name);
    }

    /**
     * Alle Ebenen von unten nach oben.
     *
     * @return unveränderliche Sicht
     */
    public List<TileLayer> layers() {
        return Collections.unmodifiableList(layers);
    }

    /**
     * Anzahl der Ebenen.
     *
     * @return Anzahl
     */
    public int layerCount() {
        return layers.size();
    }

    /**
     * Breite in Tiles.
     *
     * @return Breite
     */
    public int width() {
        return width;
    }

    /**
     * Höhe in Tiles.
     *
     * @return Höhe
     */
    public int height() {
        return height;
    }

    /**
     * Index der obersten Ebene mit belegtem Tile an einer Position.
     *
     * @param x Tile X
     * @param y Tile Y
     * @return Ebenenindex oder {@code -1}, wenn überall leer
     */
    public int topLayerAt(int x, int y) {
        for (int i = layers.size() - 1; i >= 0; i--) {
            if (layers.get(i).tileId(x, y) != 0) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Summe der dirty Chunks über alle Ebenen.
     *
     * @return Anzahl
     */
    public int dirtyChunkCount() {
        int n = 0;
        for (TileLayer l : layers) {
            n += l.dirtyChunkCount();
        }
        return n;
    }

    /**
     * Baut alle dirty Chunks aller Ebenen neu auf.
     *
     * @param rebuilder Rückruf
     * @return Anzahl neu aufgebauter Chunks
     */
    public int rebuildDirty(LayerChunkRebuilder rebuilder) {
        Objects.requireNonNull(rebuilder, "rebuilder");
        int n = 0;
        for (int i = 0; i < layers.size(); i++) {
            int layerIndex = i;
            n += layers.get(i).rebuildDirty((cx, cy, c) -> rebuilder.rebuild(layerIndex, cx, cy, c));
        }
        return n;
    }

    /**
     * Geschätzte Heap-Belegung aller Ebenen.
     *
     * @return Bytes
     */
    public long estimatedBytes() {
        long bytes = 64;
        for (TileLayer l : layers) {
            bytes += l.estimatedBytes();
        }
        return bytes;
    }

    /**
     * Inhalts-Hash über alle Ebenen (Namen und Inhalte).
     *
     * @return Hash
     */
    public long contentHash() {
        long h = 0xCBF29CE484222325L;
        for (TileLayer l : layers) {
            h = (h ^ l.name().hashCode()) * 0x100000001B3L;
            h = (h ^ l.contentHash()) * 0x100000001B3L;
        }
        return h;
    }
}
