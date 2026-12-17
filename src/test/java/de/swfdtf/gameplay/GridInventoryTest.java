package de.swfdtf.gameplay;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link GridInventory} ({@code #4028}). */
class GridInventoryTest {

    private static final int COLUMNS = 10;
    private static final int ROWS = 6;

    /** Prüft die Invariante: Jede Zelle hält höchstens einen Gegenstand, belegte Zellen = Summe der Flächen. */
    private static void assertInvariant(GridInventory grid) {
        int area = 0;
        for (GridInventory.Placement p : grid.placements()) {
            area += p.width() * p.height();
            for (int y = p.y(); y < p.y() + p.height(); y++) {
                for (int x = p.x(); x < p.x() + p.width(); x++) {
                    assertEquals(p.id(), grid.at(x, y).orElseThrow(),
                            "Zelle " + x + "," + y + " gehört nicht zu " + p);
                }
            }
        }
        assertEquals(area, grid.occupiedCells(), "belegte Zellen weichen von der Summe der Flächen ab");
    }

    @Test
    void placesRotatesAndMovesItemsOfDifferentSizesWithoutOverlap() {
        GridInventory grid = new GridInventory(COLUMNS, ROWS);
        UUID single = UUID.randomUUID();
        UUID domino = UUID.randomUUID();
        UUID block = UUID.randomUUID();

        assertTrue(grid.place(single, 0, 0, 1, 1));
        assertTrue(grid.place(domino, 2, 0, 1, 2));
        assertTrue(grid.place(block, 4, 0, 2, 3));
        assertInvariant(grid);

        assertFalse(grid.place(UUID.randomUUID(), 5, 1, 2, 2), "überlappt den 2x3-Block");
        assertInvariant(grid);

        // 2x3 -> 3x2, obere linke Ecke bleibt bei (4,0): Zellen x 4..6, y 0..1 sind frei.
        assertTrue(grid.rotate(block));
        assertEquals(3, grid.placement(block).orElseThrow().width());
        assertEquals(2, grid.placement(block).orElseThrow().height());
        assertInvariant(grid);

        // 1x2 -> 2x1, neben dem Block, ohne Kollision.
        assertTrue(grid.rotate(domino));
        assertEquals(2, grid.placement(domino).orElseThrow().width());
        assertEquals(1, grid.placement(domino).orElseThrow().height());
        assertInvariant(grid);

        assertTrue(grid.move(block, 7, 4));
        assertTrue(grid.move(single, 0, 5));
        assertTrue(grid.move(domino, 0, 3));
        assertInvariant(grid);

        // Ziel (0,3) ist durch das verschobene Domino belegt, daher bleibt single unverändert.
        assertFalse(grid.move(single, 0, 3));
        assertEquals(0, grid.placement(single).orElseThrow().x());
        assertEquals(5, grid.placement(single).orElseThrow().y());
        assertInvariant(grid);

        // Verschieben über den Rand hinaus scheitert ebenfalls.
        assertFalse(grid.move(single, COLUMNS, 0));
        assertFalse(grid.move(block, 9, 5));
        assertEquals(7, grid.placement(block).orElseThrow().x());
        assertInvariant(grid);
    }

    @Test
    void returnsFalseForOccupiedTargetDuplicateIdAndOutOfBounds() {
        GridInventory grid = new GridInventory(COLUMNS, ROWS);
        UUID first = UUID.randomUUID();
        assertTrue(grid.place(first, 0, 0, 1, 1));

        assertFalse(grid.place(UUID.randomUUID(), 0, 0, 1, 1), "Zielzelle belegt");
        assertFalse(grid.place(first, 3, 3, 1, 1), "doppelte ID");
        assertFalse(grid.place(UUID.randomUUID(), 9, 0, 2, 1), "rechts aus dem Grid");
        assertFalse(grid.place(UUID.randomUUID(), -1, 0, 1, 1), "links aus dem Grid");
        assertFalse(grid.place(UUID.randomUUID(), 0, ROWS, 1, 1), "unterhalb des Grids");
        assertInvariant(grid);
    }

    @Test
    void returnsFalseWhenGridIsFullAndWhenFreeCellsAreNotContiguous() {
        GridInventory full = new GridInventory(COLUMNS, ROWS);
        for (int i = 0; i < COLUMNS * ROWS; i++) {
            assertTrue(full.tryAutoPlace(UUID.randomUUID(), 1, 1));
        }
        assertFalse(full.tryAutoPlace(UUID.randomUUID(), 1, 1), "volles Grid");
        assertTrue(full.findFirstFit(1, 1).isEmpty());
        assertInvariant(full);

        // Spalte 5 ist vollständig blockiert: 54 Zellen sind frei, aber keine 6 zusammenhängenden in einer Zeile.
        GridInventory blocked = new GridInventory(COLUMNS, ROWS);
        for (int y = 0; y < ROWS; y++) {
            assertTrue(blocked.place(UUID.randomUUID(), 5, y, 1, 1));
        }
        assertEquals(COLUMNS * ROWS - ROWS, COLUMNS * ROWS - blocked.occupiedCells(), "54 Zellen sind frei");
        assertFalse(blocked.tryAutoPlace(UUID.randomUUID(), 6, 1), "kein zusammenhängender Platz von 6 Zellen");
        assertTrue(blocked.findFirstFit(6, 1).isEmpty());
        assertTrue(blocked.tryAutoPlace(UUID.randomUUID(), 5, 6), "5x6 links der Sperre passt");
        assertInvariant(blocked);
    }

    @Test
    void rotationIntoCollisionLeavesItemUnchanged() {
        GridInventory grid = new GridInventory(COLUMNS, ROWS);
        UUID block = UUID.randomUUID();
        UUID blocker = UUID.randomUUID();
        assertTrue(grid.place(block, 0, 0, 2, 3));
        assertTrue(grid.place(blocker, 2, 0, 1, 1));

        assertFalse(grid.rotate(block), "3x2 würde auf die Zelle (2,0) ragen");
        assertEquals(2, grid.placement(block).orElseThrow().width());
        assertEquals(3, grid.placement(block).orElseThrow().height());
        assertFalse(grid.rotate(UUID.randomUUID()), "unbekannte ID");
        assertInvariant(grid);
    }

    @Test
    void autoPlaceUsesFirstFreePositionInRowMajorOrder() {
        GridInventory grid = new GridInventory(COLUMNS, ROWS);
        assertTrue(grid.place(UUID.randomUUID(), 0, 0, 3, 1));

        GridInventory.Cell cell = grid.findFirstFit(2, 1).orElseThrow();

        assertEquals(new GridInventory.Cell(3, 0), cell);
    }
}
