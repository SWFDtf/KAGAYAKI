package de.swfdtf.world;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #3832}: Ein 16×16-Tile-Block wird zu einem einzigen 4-Vertex-Polygon vereinfacht, die
 * Konturabweichung bleibt unter 0,01 Tile-Einheiten.
 */
class CollisionContourExtractorTest {

    @Test
    void solid16x16ChunkBecomesOneFourVertexPolygon() {
        TileLayer layer = new TileLayer("collision", 16, 16);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                layer.setTile(x, y, 1);
            }
        }
        List<CollisionContourExtractor.Polygon> polygons =
                CollisionContourExtractor.extractChunk(layer, 0, 0, id -> id != 0, 0.005);
        assertEquals(1, polygons.size());
        CollisionContourExtractor.Polygon p = polygons.get(0);
        assertEquals(4, p.vertexCount());
        assertFalse(p.hole());
        assertTrue(p.maxDeviation() < 0.01, "Abweichung " + p.maxDeviation());
        assertEquals(256.0, Math.abs(p.signedArea()), 1e-9);
        double minX = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE;
        for (int i = 0; i < 4; i++) {
            minX = Math.min(minX, p.xy()[2 * i]);
            maxX = Math.max(maxX, p.xy()[2 * i]);
        }
        assertEquals(0.0, minX, 1e-12);
        assertEquals(16.0, maxX, 1e-12);
    }

    @Test
    void solidBlockEmbeddedInEmptySpaceKeepsExactCorners() {
        List<CollisionContourExtractor.Polygon> polygons = CollisionContourExtractor.extract(-2, -2, 20, 20,
                (x, y) -> x >= 0 && x < 16 && y >= 0 && y < 16, 0.0);
        assertEquals(1, polygons.size());
        assertEquals(4, polygons.get(0).vertexCount());
        assertEquals(0.0, polygons.get(0).maxDeviation(), 0.0);
    }

    @Test
    void holesAndDiagonalContactsStaySeparate() {
        // Ring mit Loch: außen 6x6, innen 2x2 leer.
        List<CollisionContourExtractor.Polygon> ring = CollisionContourExtractor.extract(0, 0, 6, 6,
                (x, y) -> !(x >= 2 && x < 4 && y >= 2 && y < 4), 0.0);
        assertEquals(2, ring.size());
        long holes = ring.stream().filter(CollisionContourExtractor.Polygon::hole).count();
        assertEquals(1, holes);
        assertEquals(36.0 - 4.0, ring.stream().mapToDouble(CollisionContourExtractor.Polygon::signedArea).sum(), 1e-9);
        // Zwei Blöcke, die sich nur diagonal berühren, sind zwei Polygone.
        List<CollisionContourExtractor.Polygon> diagonal = CollisionContourExtractor.extract(0, 0, 2, 2,
                (x, y) -> x == y, 0.0);
        assertEquals(2, diagonal.size());
        assertTrue(diagonal.stream().noneMatch(CollisionContourExtractor.Polygon::hole));
    }

    @Test
    void lShapeKeepsSixCornersAndDouglasPeuckerDropsStaircaseNoise() {
        List<CollisionContourExtractor.Polygon> l = CollisionContourExtractor.extract(0, 0, 8, 8,
                (x, y) -> x < 3 || y >= 5, 0.0);
        assertEquals(1, l.size());
        assertEquals(6, l.get(0).vertexCount());
        // Feine Treppe mit Toleranz 1.0 wird zu einer Diagonalen (weniger Eckpunkte, Abweichung <= Toleranz).
        List<CollisionContourExtractor.Polygon> stairs = CollisionContourExtractor.extract(0, 0, 12, 12,
                (x, y) -> y >= x, 1.0);
        assertEquals(1, stairs.size());
        assertTrue(stairs.get(0).vertexCount() < 8, "Eckpunkte: " + stairs.get(0).vertexCount());
        assertTrue(stairs.get(0).maxDeviation() <= 1.0 + 1e-9);
    }

    @Test
    void emptyAreaYieldsNoPolygons() {
        assertTrue(CollisionContourExtractor.extract(0, 0, 16, 16, (x, y) -> false, 0.01).isEmpty());
    }
}
