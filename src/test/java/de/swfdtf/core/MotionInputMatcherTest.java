package de.swfdtf.core;

import de.swfdtf.core.MotionInputMatcher.Match;
import de.swfdtf.core.MotionInputMatcher.MotionSpec;
import de.swfdtf.core.MotionInputMatcher.ToleranceProfile;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztests für {@link MotionInputMatcher} ({@code #2433}).
 */
class MotionInputMatcherTest {

    private static final long MS = 1_000_000L;

    @Test
    void trace22336PlusPunchWithin180MsTriggersFireballAndStrictRejectsMissing3() {
        MotionInputMatcher strict = new MotionInputMatcher(ToleranceProfile.STRICT)
                .register(MotionSpec.quarterCircleForward("FIREBALL", "Punch"));

        // Akzeptanz-Trace: 2 - 23 - 3 - 6+Punch innerhalb von 180 ms
        assertTrue(strict.record(2, List.of(), 0L).isEmpty());
        assertTrue(strict.recordTransition(2, 3, List.of(), 40 * MS).isEmpty());
        assertTrue(strict.record(3, List.of(), 90 * MS).isEmpty());
        Optional<Match> fireball = strict.record(6, "Punch", 150 * MS);
        assertTrue(fireball.isPresent(), "2-23-3-6+Punch innerhalb 180 ms muss FIREBALL triggern");
        assertEquals("FIREBALL", fireball.get().motionName());
        assertTrue(fireball.get().elapsedNanos() <= 180 * MS);

        // Fehlendes 3 (2 - 2 - 6+Punch) wird bei striktem Profil verworfen
        strict.reset();
        assertTrue(strict.record(2, List.of(), 0L).isEmpty());
        assertTrue(strict.record(2, List.of(), 40 * MS).isEmpty());
        assertFalse(strict.record(6, "Punch", 90 * MS).isPresent(),
                "Fehlendes 3 muss bei ToleranceProfile.STRICT verworfen werden");

        // Im großzügigen Profil wird fehlendes 3 toleriert
        MotionInputMatcher lenient = new MotionInputMatcher(ToleranceProfile.LENIENT)
                .register(MotionSpec.quarterCircleForward("FIREBALL", "Punch"));
        assertTrue(lenient.record(2, List.of(), 0L).isEmpty());
        assertTrue(lenient.record(2, List.of(), 40 * MS).isEmpty());
        Optional<Match> lenientMatch = lenient.record(6, "Punch", 90 * MS);
        assertTrue(lenientMatch.isPresent());
        assertEquals("FIREBALL", lenientMatch.get().motionName());
    }

    @Test
    void sequenceExceeding180MsWindowIsRejected() {
        MotionInputMatcher matcher = new MotionInputMatcher(ToleranceProfile.STRICT)
                .register(MotionSpec.quarterCircleForward("FIREBALL", "Punch"));

        matcher.record(2, List.of(), 0L);
        matcher.record(3, List.of(), 90 * MS);
        assertFalse(matcher.record(6, "Punch", 185 * MS).isPresent(),
                "Sequenz > 180 ms muss verworfen werden");
    }

    @Test
    void supportsDragonPunchHalfCircleChargeAndFacingMirroring() {
        MotionInputMatcher matcher = new MotionInputMatcher(ToleranceProfile.STRICT)
                .register(MotionSpec.quarterCircleForward("FIREBALL", "Punch"))
                .register(MotionSpec.dragonPunch("SHORYUKEN", "Punch"))
                .register(MotionSpec.halfCircleForward("TYPHOON", "Punch"))
                .register(MotionSpec.charge("SONIC_BOOM", 4, 6, 500 * MS, "Punch", 180 * MS));

        // 623 Dragon Punch gewinnt über 236
        matcher.record(6, List.of(), 0L);
        matcher.record(2, List.of(), 40 * MS);
        assertEquals("SHORYUKEN", matcher.record(3, "Punch", 80 * MS).orElseThrow().motionName());

        // 41236 Half-Circle gewinnt über 236
        matcher.reset();
        matcher.record(4, List.of(), 200 * MS);
        matcher.record(1, List.of(), 230 * MS);
        matcher.record(2, List.of(), 260 * MS);
        matcher.record(3, List.of(), 290 * MS);
        assertEquals("TYPHOON", matcher.record(6, "Punch", 320 * MS).orElseThrow().motionName());

        // 4~6 Charge über > 64 Ticks (auch mit Diagonale 1 gehalten)
        matcher.reset();
        long t = 500 * MS;
        for (int i = 0; i < 70; i++) {
            int dir = (i % 2 == 0) ? 4 : 1;
            matcher.record(dir, List.of(), t);
            t += 10 * MS;
        }
        assertEquals(64, matcher.bufferedTicks());
        assertEquals("SONIC_BOOM", matcher.record(6, "Punch", t).orElseThrow().motionName());

        // Zu kurzer Charge (< 500 ms) schlägt fehl
        matcher.reset();
        matcher.record(4, List.of(), 2000 * MS);
        matcher.record(4, List.of(), 2300 * MS);
        assertFalse(matcher.record(6, "Punch", 2320 * MS).isPresent());

        // Blickrichtung Links spiegelt 2-1-4+Punch auf FIREBALL (236)
        matcher.reset();
        matcher.setFacingRight(false);
        matcher.record(2, List.of(), 3000 * MS);
        matcher.record(1, List.of(), 3030 * MS);
        assertEquals("FIREBALL", matcher.record(4, "Punch", 3060 * MS).orElseThrow().motionName());
    }
}
