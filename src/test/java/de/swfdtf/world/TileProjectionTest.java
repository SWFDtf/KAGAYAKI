package de.swfdtf.world;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Akzeptanztest für {@code #3830}: {@code worldToTile(tileToWorld(tx, ty)) == (tx, ty)} für alle Projektionsmodi
 * über negative und positive Koordinaten.
 */
class TileProjectionTest {

    private static TileProjection[] allProjections() {
        return new TileProjection[] {
            new TileProjection(TileProjection.Mode.ORTHOGONAL, 32, 32),
            new TileProjection(TileProjection.Mode.ISOMETRIC, 64, 32),
            new TileProjection(TileProjection.Mode.STAGGERED_ISOMETRIC, 64, 32),
            new TileProjection(TileProjection.Mode.HEX_POINTY, 52, 60),
            new TileProjection(TileProjection.Mode.HEX_FLAT, 60, 52),
            new TileProjection(TileProjection.Mode.HEX_POINTY, 40, 70),
            new TileProjection(TileProjection.Mode.ORTHOGONAL, 16.5, 9.25),
        };
    }

    @Test
    void roundTripHoldsForAllModesOverNegativeAndPositiveCoordinates() {
        int checked = 0;
        for (TileProjection projection : allProjections()) {
            for (int ty = -60; ty <= 60; ty++) {
                for (int tx = -60; tx <= 60; tx++) {
                    TileProjection.WorldPos center = projection.tileToWorld(tx, ty);
                    TileProjection.TilePos back = projection.worldToTile(center.x(), center.y());
                    assertEquals(new TileProjection.TilePos(tx, ty), back,
                            projection.mode() + " (" + tx + "," + ty + ")");
                    checked++;
                }
            }
        }
        assertEquals(allProjections().length * 121 * 121, checked);
    }

    @Test
    void pickingInsideTheTileReturnsThatTile() {
        for (TileProjection projection : allProjections()) {
            // Offsets innerhalb des Inkreises (0.4 * halbe Kleinstabmessung) liegen in jedem Modus in derselben Kachel.
            double r = 0.4 * Math.min(projection.tileWidth(), projection.tileHeight()) * 0.5;
            for (int ty = -9; ty <= 9; ty++) {
                for (int tx = -9; tx <= 9; tx++) {
                    TileProjection.WorldPos c = projection.tileToWorld(tx, ty);
                    for (int k = 0; k < 8; k++) {
                        double angle = k * Math.PI / 4.0;
                        TileProjection.TilePos picked = projection.worldToTile(c.x() + r * Math.cos(angle),
                                c.y() + r * Math.sin(angle));
                        assertEquals(new TileProjection.TilePos(tx, ty), picked, projection.mode() + " k=" + k);
                    }
                }
            }
        }
    }

    @Test
    void knownLayoutValues() {
        TileProjection iso = new TileProjection(TileProjection.Mode.ISOMETRIC, 64, 32);
        assertEquals(new TileProjection.WorldPos(32, 16), iso.tileToWorld(1, 0));
        assertEquals(new TileProjection.WorldPos(-32, 16), iso.tileToWorld(0, 1));
        TileProjection stag = new TileProjection(TileProjection.Mode.STAGGERED_ISOMETRIC, 64, 32);
        assertEquals(new TileProjection.WorldPos(32, 16), stag.tileToWorld(0, 1));
        assertEquals(new TileProjection.WorldPos(64, 32), stag.tileToWorld(1, 2));
        TileProjection hex = new TileProjection(TileProjection.Mode.HEX_POINTY, 52, 60);
        assertEquals(26.0, hex.tileToWorld(0, 1).x(), 1e-9);
        assertEquals(45.0, hex.tileToWorld(0, 1).y(), 1e-9);
    }

    @Test
    void invalidSizeIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new TileProjection(TileProjection.Mode.ORTHOGONAL, 0, 8));
        assertThrows(IllegalArgumentException.class,
                () -> new TileProjection(TileProjection.Mode.HEX_FLAT, 8, Double.NaN));
    }
}
