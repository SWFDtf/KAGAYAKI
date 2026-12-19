package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft {@link JumpSafeClock} gegen das Akzeptanzkriterium von {@code #5500}.
 */
class JumpSafeClockTest {

    @Test
    void systemClockJumpBackwardsDoesNotAffectAnimationDeltas() {
        AtomicLong source = new AtomicLong(1_000_000_000L);
        JumpSafeClock clock = new JumpSafeClock(source::get);
        long start = clock.nanoTime();

        source.set(1_016_000_000L);
        long afterFrame1 = clock.nanoTime();

        // Systemzeit wird um eine Stunde zurückgestellt.
        source.set(1_016_000_000L - 3_600_000_000_000L);
        long afterJump = clock.nanoTime();

        source.set(1_032_000_000L);
        long afterFrame2 = clock.nanoTime();

        assertTrue(afterJump >= afterFrame1, "Rückwärtssprung darf die Uhr nicht zurücksetzen");
        assertTrue(afterFrame2 >= afterJump);
        // Delta der Animation bleibt nicht-negativ und entspricht dem tatsächlichen Fortschritt.
        assertEquals(16_000_000L, afterFrame1 - start);
        assertEquals(0L, afterJump - afterFrame1);
        assertEquals(16_000_000L, afterFrame2 - afterJump);
    }

    @Test
    void forwardProgressIsPassedThroughUnchanged() {
        AtomicLong source = new AtomicLong(10L);
        JumpSafeClock clock = new JumpSafeClock(source::get);

        assertEquals(10L, clock.nanoTime());
        source.set(25L);
        assertEquals(25L, clock.nanoTime());
    }
}
