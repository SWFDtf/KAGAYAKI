package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Grenzfälle von {@link FrameClock} und {@link FrameLinearArena}, die das Mutation-Gate ({@code #3227}) als
 * ungetestet gemeldet hat (Argumentgrenzen, Interpolationsfaktor, Hochwassermarke).
 */
class FrameClockAndArenaEdgeTest {

    @Test
    void frameClockRejectsNonPositiveRatesButAcceptsOne() {
        assertThrows(IllegalArgumentException.class, () -> new FrameClock(0, 1));
        assertThrows(IllegalArgumentException.class, () -> new FrameClock(60, 0));
        assertThrows(IllegalArgumentException.class, () -> new FrameClock(-1, 5));
        assertDoesNotThrow(() -> new FrameClock(1, 1));
    }

    @Test
    void frameClockAlphaAndTickSecondsAreExactFractions() {
        FrameClock clock = new FrameClock(4, 8);
        assertEquals(0.25, clock.tickSeconds(), 0.0);
        assertEquals(0, clock.advance(125_000_000L));
        assertEquals(0.5, clock.alpha(), 1e-12);
        assertEquals(1, clock.advance(150_000_000L));
        assertEquals(0.1, clock.alpha(), 1e-12);
    }

    @Test
    void arenaValidatesCapacityBytesAndAlignmentBoundaries() {
        assertThrows(IllegalArgumentException.class, () -> FrameLinearArena.ofConfined(0));
        try (FrameLinearArena arena = FrameLinearArena.ofConfined(1)) {
            assertEquals(1, arena.capacityBytes());
        }
        try (FrameLinearArena arena = FrameLinearArena.ofConfined(256)) {
            assertEquals(0, arena.allocate(0, 1), "0 Bytes sind erlaubt");
            assertThrows(IllegalArgumentException.class, () -> arena.allocate(-1, 1));
            assertThrows(IllegalArgumentException.class, () -> arena.allocate(4, 0));
            assertThrows(IllegalArgumentException.class, () -> arena.allocate(4, 3));
            assertThrows(IllegalArgumentException.class, () -> arena.allocate(4, FrameLinearArena.BASE_ALIGNMENT * 2));
            assertDoesNotThrow(() -> arena.allocate(4, FrameLinearArena.BASE_ALIGNMENT));
        }
    }

    @Test
    void highWaterMarkOnlyGrowsAcrossFrames() {
        for (FrameLinearArena arena : new FrameLinearArena[]{FrameLinearArena.ofConfined(1024),
                FrameLinearArena.ofShared(1024)}) {
            try (arena) {
                arena.allocate(100, 1);
                assertEquals(100, arena.highWaterMark());
                arena.endFrame();
                assertEquals(100, arena.highWaterMark());
                arena.allocate(40, 1);
                arena.endFrame();
                assertEquals(100, arena.highWaterMark(), "kleinere Frames senken die Marke nicht");
                arena.allocate(300, 1);
                arena.endFrame();
                assertEquals(300, arena.highWaterMark());
            }
        }
    }
}
