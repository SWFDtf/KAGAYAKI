package de.swfdtf.state;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für den Event-sourced Bewegungslog ({@code #1109}).
 */
class MoveCommandLogTest {

    @Test
    void fiftyUndosRestoreExactInitialStateOfBlocksAndPlayer() {
        int[] xs = {1, 2, 3, 4, 5, 6};
        int[] ys = {1, 1, 2, 2, 3, 3};
        int[] initialXs = xs.clone();
        int[] initialYs = ys.clone();
        MoveCommandLog log = new MoveCommandLog(xs, ys);
        Random random = new Random(42);

        for (int turn = 0; turn < 50; turn++) {
            int moves = 1 + random.nextInt(3);
            for (int m = 0; m < moves; m++) {
                int entity = random.nextInt(xs.length);
                int dx = random.nextInt(3) - 1;
                int dy = random.nextInt(3) - 1;
                log.move(entity, dx, dy);
            }
            log.endTurn();
        }
        assertEquals(50, log.turnCount());
        assertFalse(Arrays.equals(initialXs, xs) && Arrays.equals(initialYs, ys));

        for (int i = 0; i < 50; i++) {
            assertTrue(log.undo());
        }
        assertFalse(log.undo());
        assertArrayEquals(initialXs, xs);
        assertArrayEquals(initialYs, ys);
    }

    @Test
    void pushedBlocksAreTrackedPerTurnAndEmptyTurnsAreIgnored() {
        int[] xs = {0, 1};
        int[] ys = {0, 0};
        MoveCommandLog log = new MoveCommandLog(xs, ys);
        log.endTurn();
        log.move(1, 1, 0);
        log.move(0, 1, 0);
        log.endTurn();
        assertEquals(1, log.turnCount());
        assertEquals(1, log.x(0));
        assertEquals(2, log.x(1));
        assertTrue(log.undo());
        assertEquals(0, log.x(0));
        assertEquals(1, log.x(1));
    }
}
