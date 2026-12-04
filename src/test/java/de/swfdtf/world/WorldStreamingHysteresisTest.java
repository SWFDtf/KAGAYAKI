package de.swfdtf.world;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Lade-/Entlade-Hysterese und vorausschauender Lade-Kegel des Streaming-Schedulers ({@code #3841}).
 */
class WorldStreamingHysteresisTest {

    private static final double CELL = 10.0;
    private static final long BUDGET = 1_000_000L;

    private final AtomicInteger unloaded = new AtomicInteger();

    private WorldStreamingScheduler<String> scheduler(WorldPartitionGrid grid, double load, double unload) {
        return new WorldStreamingScheduler<>(grid, key -> key, (cell, deps) -> "cell" + cell.index(),
                (cell, payload) -> () -> true, (cell, payload) -> unloaded.incrementAndGet(), load, unload, BUDGET,
                Runnable::run);
    }

    /** Pendelt 10 Sekunden (600 Frames bei 60 Hz) exakt auf der Zellgrenze x = 20 / Lade-Radiusgrenze. */
    private static void oscillate(WorldStreamingScheduler<String> s, boolean cone) {
        for (int frame = 0; frame < 600; frame++) {
            double dir = frame % 2 == 0 ? 1.0 : -1.0;
            double x = 20.0 + 0.5 * dir;
            if (cone) {
                s.update(x, 0.0, 5.0, dir * 3.0, 0.0, 0.0);
            } else {
                s.update(x, 0.0, 5.0);
            }
        }
    }

    @Test
    void oscillatingOnTheCellBoundaryCausesZeroRepeatedLoadUnloadCyclesWithin10Seconds() {
        WorldPartitionGrid grid = WorldPartitionGrid.planar(12, 3, CELL);
        try (WorldStreamingScheduler<String> s = scheduler(grid, 25.0, 35.0)) {
            s.enableLookAhead(30.0, Math.toRadians(45.0));
            oscillate(s, true);
            assertEquals(0, unloaded.get(), "Entladungen");
            assertEquals(0L, s.unloadCount());
            // jede Zelle genau einmal geladen: keine wiederholten Zyklen
            assertEquals(s.cellLoadCount(), s.activeCellCount());
            assertTrue(s.cellLoadCount() > 0);
        }
    }

    @Test
    void withoutHysteresisTheSameMotionThrashes() {
        WorldPartitionGrid grid = WorldPartitionGrid.planar(12, 3, CELL);
        try (WorldStreamingScheduler<String> s = scheduler(grid, 25.0, 25.0)) {
            oscillate(s, false);
            assertTrue(s.unloadCount() > 100, "Kontrolle: Thrashing ohne Hysterese, Entladungen=" + s.unloadCount());
            assertTrue(s.cellLoadCount() > s.activeCellCount() + 100);
        }
    }

    @Test
    void lookAheadConeLoadsCellsAlongVelocityOnly() {
        WorldPartitionGrid grid = WorldPartitionGrid.planar(20, 20, CELL);
        try (WorldStreamingScheduler<String> s = scheduler(grid, 15.0, 45.0)) {
            s.enableLookAhead(40.0, Math.toRadians(30.0));
            s.update(50.0, 0.0, 55.0, 20.0, 0.0, 0.0);
            s.update(50.0, 0.0, 55.0, 20.0, 0.0, 0.0);
            assertEquals(WorldGridCell.State.ACTIVE, grid.cell(8, 0, 5).state(), "voraus (85, 55)");
            assertEquals(WorldGridCell.State.UNLOADED, grid.cell(1, 0, 5).state(), "hinter dem Spieler");
            assertEquals(WorldGridCell.State.UNLOADED, grid.cell(5, 0, 8).state(), "seitlich außerhalb des Kegels");
            assertEquals(WorldGridCell.State.ACTIVE, grid.cell(5, 0, 5).state(), "innerhalb des Laderadius");
        }
    }

    @Test
    void reversingDirectionAfterConeLoadDoesNotUnloadConeCells() {
        WorldPartitionGrid grid = WorldPartitionGrid.planar(20, 20, CELL);
        try (WorldStreamingScheduler<String> s = scheduler(grid, 15.0, 45.0)) {
            s.enableLookAhead(40.0, Math.toRadians(30.0));
            s.update(50.0, 0.0, 55.0, 20.0, 0.0, 0.0);
            long loads = s.cellLoadCount();
            s.update(50.0, 0.0, 55.0, -20.0, 0.0, 0.0);
            assertEquals(0L, s.unloadCount());
            assertFalse(s.cellLoadCount() < loads);
        }
    }

    @Test
    void lookAheadRequiresStrictHysteresis() {
        WorldPartitionGrid grid = WorldPartitionGrid.planar(4, 4, CELL);
        try (WorldStreamingScheduler<String> s = scheduler(grid, 20.0, 20.0)) {
            assertThrows(IllegalStateException.class, () -> s.enableLookAhead(10.0, 0.5));
        }
    }
}
