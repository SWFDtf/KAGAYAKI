package de.swfdtf.state;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanz {@code #2229}: Änderung eines einzelnen Grid-Werts kopiert maximal eine 4-KiB-Seite statt des
 * gesamten 4-MB-Arrays.
 */
class CowArenaTest {

    private static final int FLOATS_4MB = 1 << 20;

    @Test
    void singleGridWriteCopiesAtMostOneFourKibPageOfFourMbFloatArray() {
        CowArena arena = new CowArena();
        CowArena.Buffer grid = arena.allocateFloats(FLOATS_4MB);
        assertEquals(4L * 1024 * 1024, grid.byteLength());
        assertEquals(1024, grid.pageCount());
        for (int i = 0; i < FLOATS_4MB; i += 997) {
            grid.setFloat(i, i * 0.5f);
        }
        assertEquals(0, arena.copiedBytes(), "exklusive Seiten werden in-place beschrieben");
        CowArena.Buffer saved = grid.snapshot();
        assertEquals(1024, saved.sharedPages(grid));
        assertEquals(1024, arena.livePages(), "Snapshot kopiert keine Daten");

        grid.setFloat(500_000, 42.0f);

        assertTrue(arena.copiedBytes() <= CowArena.PAGE_SIZE, "kopiert: " + arena.copiedBytes());
        assertEquals(CowArena.PAGE_SIZE, arena.copiedBytes());
        assertEquals(1, arena.pageCopies());
        assertEquals(1023, saved.sharedPages(grid));
        assertEquals(1025, arena.livePages());
        assertEquals(42.0f, grid.getFloat(500_000));
        assertEquals(500_000 % 997 == 0 ? 250_000f : 0f, saved.getFloat(500_000), "Snapshot unverändert");
        grid.setFloat(500_001, 43.0f);
        assertEquals(1, arena.pageCopies(), "zweiter Schreibzugriff auf dieselbe Seite kopiert nicht erneut");

        saved.release();
        assertEquals(1024, arena.livePages());
        grid.release();
        assertEquals(0, arena.livePages());
    }

    @Test
    void singleByteWriteCopiesOnePageAndFreedPagesAreDetected() {
        CowArena arena = new CowArena();
        CowArena.Buffer bytes = arena.allocate(4L * 1024 * 1024);
        CowArena.Buffer snapshot = bytes.snapshot();
        bytes.setByte(4_000_000L, (byte) 7);
        assertEquals(CowArena.PAGE_SIZE, arena.copiedBytes());
        assertEquals((byte) 7, bytes.getByte(4_000_000L));
        assertEquals((byte) 0, snapshot.getByte(4_000_000L));
        snapshot.release();
        assertFalse(snapshot.isAlive());
        assertThrows(CowArena.UseAfterFreeException.class, () -> snapshot.getByte(0));
        assertThrows(CowArena.UseAfterFreeException.class, snapshot::release);
        assertThrows(IndexOutOfBoundsException.class, () -> bytes.getByte(4L * 1024 * 1024));
        assertTrue(bytes.isAlive());
    }
}
