package de.swfdtf.tools;

import de.swfdtf.graphics.TerrainHeightmap;
import de.swfdtf.world.TileLayerStack;

import java.util.Collection;
import java.util.Collections;
import java.util.Objects;
import java.util.TreeMap;

/**
 * Bearbeitungsdokument des World-Editors ({@code #3827}): 2D-Tilemap ({@link TileLayerStack}), Terrain-Höhenkarte
 * ({@link TerrainHeightmap}) und platzierte Entities. Änderungen sollen über {@link WorldEditDelta}s in einem
 * {@link WorldEditCommandStack} laufen, damit sie rückgängig gemacht werden können.
 */
public final class WorldEditorScene {

    /**
     * Platzierte Entity (unveränderlich; Änderungen ersetzen den Eintrag).
     *
     * @param id   stabile ID
     * @param name Name/Prefab
     * @param x    Welt X
     * @param y    Welt Y
     * @param z    Welt Z
     * @param yaw  Drehung um Y in Grad
     */
    public record EditorEntity(long id, String name, double x, double y, double z, float yaw) {

        /**
         * Prüft den Namen.
         *
         * @param id   ID
         * @param name Name
         * @param x    X
         * @param y    Y
         * @param z    Z
         * @param yaw  Drehung
         */
        public EditorEntity {
            Objects.requireNonNull(name, "name");
        }
    }

    private final TileLayerStack tiles;
    private final TerrainHeightmap heightmap;
    private final TreeMap<Long, EditorEntity> entities = new TreeMap<>();
    private long nextId = 1;

    /**
     * Erzeugt eine Szene.
     *
     * @param tiles     Tilemap
     * @param heightmap Höhenkarte
     */
    public WorldEditorScene(TileLayerStack tiles, TerrainHeightmap heightmap) {
        this.tiles = Objects.requireNonNull(tiles, "tiles");
        this.heightmap = Objects.requireNonNull(heightmap, "heightmap");
    }

    /**
     * Tilemap.
     *
     * @return Ebenenstapel
     */
    public TileLayerStack tiles() {
        return tiles;
    }

    /**
     * Höhenkarte.
     *
     * @return Höhenkarte
     */
    public TerrainHeightmap heightmap() {
        return heightmap;
    }

    /**
     * Entity über ihre ID.
     *
     * @param id ID
     * @return Entity oder {@code null}
     */
    public EditorEntity entity(long id) {
        return entities.get(id);
    }

    /**
     * Alle Entities in ID-Reihenfolge.
     *
     * @return unveränderliche Sicht
     */
    public Collection<EditorEntity> entities() {
        return Collections.unmodifiableCollection(entities.values());
    }

    /**
     * Reserviert die nächste freie Entity-ID.
     *
     * @return neue ID
     */
    public long allocateEntityId() {
        return nextId++;
    }

    /**
     * Setzt oder ersetzt eine Entity direkt (ohne History).
     *
     * @param entity Entity
     */
    public void putEntity(EditorEntity entity) {
        entities.put(entity.id(), entity);
        if (entity.id() >= nextId) {
            nextId = entity.id() + 1;
        }
    }

    /**
     * Entfernt eine Entity direkt (ohne History).
     *
     * @param id ID
     * @return entfernte Entity oder {@code null}
     */
    public EditorEntity removeEntity(long id) {
        return entities.remove(id);
    }

    /**
     * Inhalts-Hash über Tilemap, Höhenkarte und Entities (Bitmuster aller Werte).
     *
     * @return Hash
     */
    public long contentHash() {
        long h = 0xCBF29CE484222325L;
        h = (h ^ tiles.contentHash()) * 0x100000001B3L;
        h = (h ^ heightmap.contentHash()) * 0x100000001B3L;
        for (EditorEntity e : entities.values()) {
            h = (h ^ e.id()) * 0x100000001B3L;
            h = (h ^ e.name().hashCode()) * 0x100000001B3L;
            h = (h ^ Double.doubleToRawLongBits(e.x())) * 0x100000001B3L;
            h = (h ^ Double.doubleToRawLongBits(e.y())) * 0x100000001B3L;
            h = (h ^ Double.doubleToRawLongBits(e.z())) * 0x100000001B3L;
            h = (h ^ Float.floatToRawIntBits(e.yaw())) * 0x100000001B3L;
        }
        return h;
    }
}
