package de.swfdtf.tools;

import de.swfdtf.graphics.TerrainHeightmap;
import de.swfdtf.world.TileLayer;

import java.util.Objects;

/**
 * Headless Logik des Studio-World-Editor-Viewports ({@code #3827}): Draufsicht-Kamera (Verschieben, Zoom um den
 * Mauszeiger, Bildschirm↔Welt), Tile-Pinsel und Radierer für 2D-Tilemaps, Terrain-Sculpt-Pinsel für die Höhenkarte
 * sowie Platzieren, Verschieben und Löschen von Entities. Jede Operation erzeugt nur Deltas des tatsächlich
 * betroffenen Ausschnitts im {@link WorldEditCommandStack}; mehrere Tupfer zwischen {@link #beginStroke(String)} und
 * {@link #endStroke()} bilden eine Transaktion. Ein Tile ist eine Welteinheit groß; Bildschirm-Y wächst nach unten
 * und entspricht Welt-Z.
 */
public final class WorldEditorViewport {

    private final WorldEditorScene scene;
    private final WorldEditCommandStack history;
    private final int widthPx;
    private final int heightPx;
    private double centerX;
    private double centerZ;
    private double pixelsPerUnit = 16.0;
    private boolean strokeOpen;

    /**
     * Erzeugt einen Viewport.
     *
     * @param history  Command-Stack (bestimmt die Szene)
     * @param widthPx  Breite in Pixeln
     * @param heightPx Höhe in Pixeln
     */
    public WorldEditorViewport(WorldEditCommandStack history, int widthPx, int heightPx) {
        this.history = Objects.requireNonNull(history, "history");
        this.scene = history.scene();
        if (widthPx < 1 || heightPx < 1) {
            throw new IllegalArgumentException("ungültige Viewport-Größe");
        }
        this.widthPx = widthPx;
        this.heightPx = heightPx;
    }

    /**
     * Setzt die Kamera.
     *
     * @param worldCenterX  Welt-X in der Bildmitte
     * @param worldCenterZ  Welt-Z in der Bildmitte
     * @param pixelsPerUnit Zoom ({@code > 0})
     */
    public void setCamera(double worldCenterX, double worldCenterZ, double pixelsPerUnit) {
        if (!(pixelsPerUnit > 0.0)) {
            throw new IllegalArgumentException("pixelsPerUnit > 0 erwartet");
        }
        this.centerX = worldCenterX;
        this.centerZ = worldCenterZ;
        this.pixelsPerUnit = pixelsPerUnit;
    }

    /**
     * Verschiebt die Ansicht um Pixel (Ziehen mit der mittleren Maustaste).
     *
     * @param dxPx Pixel X
     * @param dyPx Pixel Y
     */
    public void pan(double dxPx, double dyPx) {
        centerX -= dxPx / pixelsPerUnit;
        centerZ -= dyPx / pixelsPerUnit;
    }

    /**
     * Zoomt so, dass der Weltpunkt unter dem Mauszeiger fest bleibt.
     *
     * @param sx     Bildschirm X
     * @param sy     Bildschirm Y
     * @param factor Zoomfaktor ({@code > 0})
     */
    public void zoomAt(double sx, double sy, double factor) {
        if (!(factor > 0.0)) {
            throw new IllegalArgumentException("factor > 0 erwartet");
        }
        double wx = worldX(sx);
        double wz = worldZ(sy);
        pixelsPerUnit *= factor;
        centerX = wx - (sx - widthPx * 0.5) / pixelsPerUnit;
        centerZ = wz - (sy - heightPx * 0.5) / pixelsPerUnit;
    }

    /**
     * Welt-X unter einer Bildschirmposition.
     *
     * @param sx Bildschirm X
     * @return Welt X
     */
    public double worldX(double sx) {
        return centerX + (sx - widthPx * 0.5) / pixelsPerUnit;
    }

    /**
     * Welt-Z unter einer Bildschirmposition.
     *
     * @param sy Bildschirm Y
     * @return Welt Z
     */
    public double worldZ(double sy) {
        return centerZ + (sy - heightPx * 0.5) / pixelsPerUnit;
    }

    /**
     * Bildschirm-X einer Weltposition.
     *
     * @param wx Welt X
     * @return Bildschirm X
     */
    public double screenX(double wx) {
        return (wx - centerX) * pixelsPerUnit + widthPx * 0.5;
    }

    /**
     * Bildschirm-Y einer Weltposition.
     *
     * @param wz Welt Z
     * @return Bildschirm Y
     */
    public double screenY(double wz) {
        return (wz - centerZ) * pixelsPerUnit + heightPx * 0.5;
    }

    /**
     * Aktueller Zoom.
     *
     * @return Pixel pro Welteinheit
     */
    public double pixelsPerUnit() {
        return pixelsPerUnit;
    }

    /**
     * Beginnt einen Pinselstrich (alle folgenden Operationen bis {@link #endStroke()} sind eine Transaktion).
     *
     * @param label Beschreibung
     */
    public void beginStroke(String label) {
        history.begin(label);
        strokeOpen = true;
    }

    /**
     * Beendet den Pinselstrich.
     *
     * @return {@code true}, wenn etwas geändert wurde
     */
    public boolean endStroke() {
        strokeOpen = false;
        return history.commit();
    }

    /**
     * Bricht den Pinselstrich ab und macht alle seine Änderungen rückgängig.
     */
    public void cancelStroke() {
        strokeOpen = false;
        history.rollback();
    }

    private void open(String label) {
        if (strokeOpen && !history.isOpen()) {
            strokeOpen = false;
        }
        if (!strokeOpen) {
            history.begin(label);
        }
    }

    private void close() {
        if (!strokeOpen) {
            history.commit();
        }
    }

    /**
     * Malt einen kreisförmigen Tile-Tupfer (ID {@code 0} radiert).
     *
     * @param layerIndex  Ebene
     * @param sx          Bildschirm X
     * @param sy          Bildschirm Y
     * @param radiusTiles Radius in Tiles ({@code >= 0})
     * @param tileId      Tile-ID
     * @param tileFlags   Transformationsflags
     * @return Anzahl geänderter Tiles
     */
    public int paintTiles(int layerIndex, double sx, double sy, int radiusTiles, int tileId, int tileFlags) {
        TileLayer layer = scene.tiles().layer(layerIndex);
        int cx = (int) Math.floor(worldX(sx));
        int cy = (int) Math.floor(worldZ(sy));
        int x0 = Math.max(0, cx - radiusTiles);
        int y0 = Math.max(0, cy - radiusTiles);
        int x1 = Math.min(layer.width() - 1, cx + radiusTiles);
        int y1 = Math.min(layer.height() - 1, cy + radiusTiles);
        if (x0 > x1 || y0 > y1) {
            return 0;
        }
        int w = x1 - x0 + 1;
        int h = y1 - y0 + 1;
        short[] beforeIds = new short[w * h];
        byte[] beforeFlags = new byte[w * h];
        layer.readRegion(x0, y0, w, h, beforeIds, beforeFlags);
        open("Tile-Pinsel");
        int changed = 0;
        long r2 = (long) radiusTiles * radiusTiles;
        for (int y = y0; y <= y1; y++) {
            for (int x = x0; x <= x1; x++) {
                long dx = x - cx;
                long dy = y - cy;
                if (dx * dx + dy * dy <= r2 && layer.setTile(x, y, tileId, tileFlags)) {
                    changed++;
                }
            }
        }
        if (changed > 0) {
            short[] afterIds = new short[w * h];
            byte[] afterFlags = new byte[w * h];
            layer.readRegion(x0, y0, w, h, afterIds, afterFlags);
            history.record(new WorldEditDelta.TileRegion(layerIndex, x0, y0, w, h, beforeIds, beforeFlags,
                    afterIds, afterFlags));
        }
        close();
        return changed;
    }

    /**
     * Hebt oder senkt das Terrain kreisförmig mit linearem Abfall zum Rand.
     *
     * @param sx          Bildschirm X
     * @param sy          Bildschirm Y
     * @param radiusUnits Radius in Welteinheiten ({@code > 0})
     * @param amount      Höhenänderung in der Mitte
     * @return Anzahl geänderter Samples
     */
    public int sculpt(double sx, double sy, double radiusUnits, float amount) {
        if (!(radiusUnits > 0.0)) {
            throw new IllegalArgumentException("radiusUnits > 0 erwartet");
        }
        TerrainHeightmap hm = scene.heightmap();
        double wx = worldX(sx);
        double wz = worldZ(sy);
        double sp = hm.spacing();
        int x0 = Math.max(0, (int) Math.ceil((wx - radiusUnits) / sp));
        int z0 = Math.max(0, (int) Math.ceil((wz - radiusUnits) / sp));
        int x1 = Math.min(hm.samplesX() - 1, (int) Math.floor((wx + radiusUnits) / sp));
        int z1 = Math.min(hm.samplesZ() - 1, (int) Math.floor((wz + radiusUnits) / sp));
        if (x0 > x1 || z0 > z1) {
            return 0;
        }
        int w = x1 - x0 + 1;
        int h = z1 - z0 + 1;
        float[] before = new float[w * h];
        hm.readRect(x0, z0, w, h, before);
        float[] after = before.clone();
        int changed = 0;
        for (int j = 0; j < h; j++) {
            for (int i = 0; i < w; i++) {
                double dx = (x0 + i) * sp - wx;
                double dz = (z0 + j) * sp - wz;
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d <= radiusUnits) {
                    float v = (float) (before[j * w + i] + amount * (1.0 - d / radiusUnits));
                    if (v != before[j * w + i]) {
                        after[j * w + i] = v;
                        changed++;
                    }
                }
            }
        }
        if (changed == 0) {
            return 0;
        }
        open("Terrain-Pinsel");
        hm.writeRect(x0, z0, w, h, after);
        history.record(new WorldEditDelta.HeightRect(x0, z0, w, h, before, after));
        close();
        return changed;
    }

    /**
     * Platziert eine Entity unter dem Mauszeiger (Höhe = Terrainhöhe).
     *
     * @param sx   Bildschirm X
     * @param sy   Bildschirm Y
     * @param name Name/Prefab
     * @return neue Entity-ID
     */
    public long placeEntity(double sx, double sy, String name) {
        double wx = worldX(sx);
        double wz = worldZ(sy);
        WorldEditorScene.EditorEntity e = new WorldEditorScene.EditorEntity(scene.allocateEntityId(), name, wx,
                scene.heightmap().sample(wx, wz), wz, 0.0f);
        applyEntity(new WorldEditDelta.EntityChange(e.id(), null, e), "Entity platzieren");
        return e.id();
    }

    /**
     * Verschiebt eine Entity unter den Mauszeiger (Höhe = Terrainhöhe).
     *
     * @param id Entity-ID
     * @param sx Bildschirm X
     * @param sy Bildschirm Y
     * @return {@code false}, wenn die Entity nicht existiert
     */
    public boolean moveEntity(long id, double sx, double sy) {
        WorldEditorScene.EditorEntity old = scene.entity(id);
        if (old == null) {
            return false;
        }
        double wx = worldX(sx);
        double wz = worldZ(sy);
        WorldEditorScene.EditorEntity moved = new WorldEditorScene.EditorEntity(id, old.name(), wx,
                scene.heightmap().sample(wx, wz), wz, old.yaw());
        applyEntity(new WorldEditDelta.EntityChange(id, old, moved), "Entity verschieben");
        return true;
    }

    /**
     * Dreht eine Entity um die Y-Achse.
     *
     * @param id         Entity-ID
     * @param yawDegrees neue Drehung
     * @return {@code false}, wenn die Entity nicht existiert
     */
    public boolean rotateEntity(long id, float yawDegrees) {
        WorldEditorScene.EditorEntity old = scene.entity(id);
        if (old == null) {
            return false;
        }
        WorldEditorScene.EditorEntity rotated = new WorldEditorScene.EditorEntity(id, old.name(), old.x(), old.y(),
                old.z(), yawDegrees);
        applyEntity(new WorldEditDelta.EntityChange(id, old, rotated), "Entity drehen");
        return true;
    }

    /**
     * Löscht eine Entity.
     *
     * @param id Entity-ID
     * @return {@code false}, wenn die Entity nicht existiert
     */
    public boolean deleteEntity(long id) {
        WorldEditorScene.EditorEntity old = scene.entity(id);
        if (old == null) {
            return false;
        }
        applyEntity(new WorldEditDelta.EntityChange(id, old, null), "Entity löschen");
        return true;
    }

    private void applyEntity(WorldEditDelta.EntityChange change, String label) {
        open(label);
        change.apply(scene);
        history.record(change);
        close();
    }
}
