package de.swfdtf.tools;

import de.swfdtf.graphics.TerrainHeightmap;
import de.swfdtf.world.TileChunk16x16;
import de.swfdtf.world.TileLayer;
import de.swfdtf.world.TileLayerStack;
import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * World-Editor-Viewport und transaktionaler Delta-Command-Stack ({@code #3827}).
 */
class WorldEditorHistoryTest {

    private static final long SIXTY_FOUR_MB = 64L * 1024 * 1024;

    /** Vollständige Kopie des Szeneninhalts für den bitgenauen Vergleich. */
    private record Snapshot(List<short[]> ids, List<byte[]> flags, float[] heights,
                            List<WorldEditorScene.EditorEntity> entities) {

        static Snapshot of(WorldEditorScene scene) {
            List<short[]> ids = new ArrayList<>();
            List<byte[]> flags = new ArrayList<>();
            for (TileLayer l : scene.tiles().layers()) {
                short[] i = new short[l.width() * l.height()];
                byte[] f = new byte[i.length];
                l.readRegion(0, 0, l.width(), l.height(), i, f);
                ids.add(i);
                flags.add(f);
            }
            return new Snapshot(ids, flags, scene.heightmap().toArray(), List.copyOf(scene.entities()));
        }

        void assertSame(Snapshot o, String message) {
            for (int i = 0; i < ids.size(); i++) {
                assertArrayEquals(ids.get(i), o.ids.get(i), message + " (Tile-IDs Ebene " + i + ")");
                assertArrayEquals(flags.get(i), o.flags.get(i), message + " (Flags Ebene " + i + ")");
            }
            int[] a = new int[heights.length];
            int[] b = new int[o.heights.length];
            for (int i = 0; i < a.length; i++) {
                a[i] = Float.floatToRawIntBits(heights[i]);
                b[i] = Float.floatToRawIntBits(o.heights[i]);
            }
            assertArrayEquals(a, b, message + " (Höhen bitgenau)");
            assertEquals(entities, o.entities, message + " (Entities)");
        }
    }

    private static WorldEditorScene scene() {
        TileLayerStack tiles = new TileLayerStack(512, 512);
        tiles.addLayer("ground");
        tiles.addLayer("decor");
        TerrainHeightmap hm = new TerrainHeightmap(257, 257, 2.0);
        for (int z = 0; z < 257; z++) {
            for (int x = 0; x < 257; x++) {
                hm.setHeight(x, z, (float) (Math.sin(x * 0.1) * 3.0 + z * 0.01));
            }
        }
        WorldEditorScene scene = new WorldEditorScene(tiles, hm);
        for (int x = 0; x < 512; x += 3) {
            tiles.layer(0).setTile(x, 100, 5);
        }
        scene.putEntity(new WorldEditorScene.EditorEntity(1, "Baum", 10.0, 0.0, 12.0, 0f));
        return scene;
    }

    @Test
    void hundredBrushAndEntityOperationsUndoAndRedoBitIdenticallyBelowSixtyFourMegabytes() {
        WorldEditorScene scene = scene();
        WorldEditCommandStack history = new WorldEditCommandStack(scene);
        WorldEditorViewport viewport = new WorldEditorViewport(history, 1280, 720);
        viewport.setCamera(256.0, 256.0, 4.0);
        Snapshot initial = Snapshot.of(scene);
        List<Long> hashes = new ArrayList<>();
        hashes.add(scene.contentHash());

        java.lang.management.ThreadMXBean bean = ManagementFactory.getThreadMXBean();
        com.sun.management.ThreadMXBean hotspot = bean instanceof com.sun.management.ThreadMXBean h ? h : null;
        long thread = Thread.currentThread().threadId();
        if (hotspot != null) {
            hotspot.setThreadAllocatedMemoryEnabled(true);
        }
        long allocBefore = hotspot == null ? 0 : hotspot.getThreadAllocatedBytes(thread);

        long s = 0x3827L;
        List<Long> entityIds = new ArrayList<>(List.of(1L));
        int[] kinds = new int[6];
        while (history.undoSize() < 100) {
            s = s * 6364136223846793005L + 1442695040888963407L;
            int kind = (int) ((s >>> 33) % 6);
            double sx = (s >>> 13) % 1280;
            double sy = (s >>> 23) % 720;
            int before = history.undoSize();
            switch (kind) {
                case 0 -> viewport.paintTiles((int) (s >>> 60) & 1, sx, sy, (int) ((s >>> 40) % 7),
                        1 + (int) ((s >>> 44) % 300), (int) ((s >>> 52) % 8));
                case 1 -> {
                    viewport.beginStroke("Strich");
                    for (int d = 0; d < 4; d++) {
                        viewport.paintTiles(0, sx + d * 6.0, sy + d * 3.0, 3, 40 + d, 0);
                    }
                    viewport.endStroke();
                }
                case 2 -> viewport.sculpt(sx, sy, 4.0 + (s >>> 40) % 30, ((s >>> 45) % 2 == 0 ? 1.5f : -2.25f));
                case 3 -> entityIds.add(viewport.placeEntity(sx, sy, "Prefab" + ((s >>> 40) % 5)));
                case 4 -> viewport.moveEntity(entityIds.get((int) ((s >>> 40) % entityIds.size())), sx, sy);
                default -> {
                    long id = entityIds.get((int) ((s >>> 40) % entityIds.size()));
                    if ((s >>> 50) % 2 == 0) {
                        viewport.rotateEntity(id, (float) ((s >>> 41) % 360));
                    } else {
                        viewport.deleteEntity(id);
                    }
                }
            }
            if (history.undoSize() > before) {
                kinds[kind]++;
                hashes.add(scene.contentHash());
            }
        }
        long allocated = hotspot == null ? -1 : hotspot.getThreadAllocatedBytes(thread) - allocBefore;
        System.out.println("World-Editor: 100 Operationen " + Arrays.toString(kinds) + ", History "
                + history.historyBytes() + " B (Schätzung), allokiert gesamt " + allocated + " B");
        for (int k : kinds) {
            assertTrue(k > 5, "alle Operationsarten vertreten: " + Arrays.toString(kinds));
        }
        Snapshot finalState = Snapshot.of(scene);
        assertTrue(history.historyBytes() < SIXTY_FOUR_MB, "History " + history.historyBytes());
        if (hotspot != null) {
            assertTrue(allocated < SIXTY_FOUR_MB, "obere Schranke der History (gesamte Allokation) " + allocated);
        }
        assertEquals(100, history.undoSize(), "keine Transaktion wegen Byte-Grenze verworfen");

        for (int i = 99; i >= 0; i--) {
            assertTrue(history.undo());
            assertEquals(hashes.get(i), scene.contentHash(), "Undo-Schritt auf Stand " + i);
        }
        assertFalse(history.undo());
        initial.assertSame(Snapshot.of(scene), "nach 100× Undo bitidentisch zum Ausgangszustand");
        for (int i = 1; i <= 100; i++) {
            assertTrue(history.redo());
            assertEquals(hashes.get(i), scene.contentHash(), "Redo-Schritt auf Stand " + i);
        }
        assertFalse(history.redo());
        finalState.assertSame(Snapshot.of(scene), "nach 100× Redo bitidentisch zum Endzustand");
    }

    @Test
    void deltasStoreOnlyTheAffectedRegion() {
        WorldEditorScene scene = scene();
        WorldEditCommandStack history = new WorldEditCommandStack(scene);
        WorldEditorViewport viewport = new WorldEditorViewport(history, 800, 600);
        viewport.setCamera(100.0, 100.0, 10.0);
        int changed = viewport.paintTiles(1, 400.0, 300.0, 2, 77, TileChunk16x16.FLIP_Y);
        assertEquals(13, changed, "Kreis mit Radius 2");
        assertEquals(77, scene.tiles().layer(1).tileId(100, 100));
        long tileBytes = history.historyBytes();
        assertTrue(tileBytes < 400, "nur 5×5-Region gespeichert: " + tileBytes);
        viewport.sculpt(400.0, 300.0, 6.0, 2.0f);
        assertTrue(history.historyBytes() - tileBytes < 600, "nur betroffenes 7×7-Höhenrechteck");
        assertEquals(2, history.undoSize());
        assertEquals("Terrain-Pinsel", history.nextUndoLabel().orElseThrow());
        assertEquals(0, viewport.paintTiles(1, 400.0, 300.0, 2, 77, TileChunk16x16.FLIP_Y), "keine Änderung");
        assertEquals(2, history.undoSize(), "leere Transaktion verworfen");
    }

    @Test
    void rollbackRevertsOpenTransactionAndByteLimitTrimsOldestEntries() {
        WorldEditorScene scene = scene();
        long start = scene.contentHash();
        WorldEditCommandStack history = new WorldEditCommandStack(scene, 2_000);
        WorldEditorViewport viewport = new WorldEditorViewport(history, 800, 600);
        viewport.setCamera(100.0, 100.0, 10.0);
        viewport.beginStroke("abgebrochen");
        viewport.paintTiles(0, 400.0, 300.0, 3, 9, 0);
        viewport.placeEntity(410.0, 300.0, "X");
        assertNotEquals(start, scene.contentHash());
        viewport.cancelStroke();
        assertEquals(start, scene.contentHash(), "Rollback stellt alles wieder her");
        assertThrows(IllegalStateException.class, history::commit);
        for (int i = 0; i < 20; i++) {
            viewport.paintTiles(0, 100.0 + i * 20.0, 300.0, 4, 10 + i, 0);
        }
        assertTrue(history.historyBytes() <= 2_000, "Byte-Grenze eingehalten: " + history.historyBytes());
        assertTrue(history.undoSize() < 20);
        assertNull(scene.entity(2L));
    }

    @Test
    void viewportZoomKeepsCursorAnchoredAndPanMovesTheView() {
        WorldEditCommandStack history = new WorldEditCommandStack(scene());
        WorldEditorViewport viewport = new WorldEditorViewport(history, 800, 600);
        viewport.setCamera(50.0, 60.0, 8.0);
        assertEquals(50.0, viewport.worldX(400.0));
        assertEquals(60.0, viewport.worldZ(300.0));
        double wx = viewport.worldX(123.0);
        double wz = viewport.worldZ(456.0);
        viewport.zoomAt(123.0, 456.0, 2.5);
        assertEquals(20.0, viewport.pixelsPerUnit());
        assertEquals(wx, viewport.worldX(123.0), 1e-9);
        assertEquals(wz, viewport.worldZ(456.0), 1e-9);
        assertEquals(123.0, viewport.screenX(wx), 1e-9);
        viewport.pan(40.0, -20.0);
        assertEquals(wx - 2.0, viewport.worldX(123.0), 1e-9);
        assertEquals(wz + 1.0, viewport.worldZ(456.0), 1e-9);
    }
}
