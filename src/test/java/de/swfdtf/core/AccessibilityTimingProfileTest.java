package de.swfdtf.core;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Akzeptanztest {@code #2451}: Bei Faktor {@code 2.0x} löst ein 220 ms vor der Landung gedrückter Sprung im
 * Arena-Test noch deterministisch aus (Standardprofil: 120-ms-Buffer, verfällt).
 */
class AccessibilityTimingProfileTest {

    /** 60-Hz-Tick in ns (gerundet). */
    private static final long TICK_NANOS = 16_666_667L;

    /** Starthöhe in Mikro-Pixeln. */
    private static final long START_HEIGHT = 3_000_000L;

    /** Schwerkraft in Mikro-Pixeln pro Tick². */
    private static final long GRAVITY = 2_000L;

    @AfterEach
    void resetGlobal() {
        AccessibilityTimingProfile.setGlobal(AccessibilityTimingProfile.STANDARD);
    }

    /**
     * Deterministische Mini-Arena: Ein Körper fällt aus Höhe {@code startHeight} (ganzzahlige Physik, Mikro-Pixel)
     * auf den Boden. Der Sprung wird mit Eingabe-Zeitstempel {@code pressBeforeLandingNanos} vor dem Landetick
     * gedrückt; Eingaben werden im ersten Tick mit {@code tickTime >= pressTime} zugestellt.
     *
     * @return Tick, in dem der Sprung auslöst, oder {@code -1}
     */
    private static int runArena(JumpAssistTimer timer, long pressBeforeLandingNanos) {
        int landingTick = landingTick();
        long pressNanos = landingTick * TICK_NANOS - pressBeforeLandingNanos;
        long height = START_HEIGHT;
        long velocity = 0;
        boolean delivered = false;
        for (int tick = 1; tick <= landingTick + 30; tick++) {
            long now = tick * TICK_NANOS;
            if (!delivered && now >= pressNanos) {
                timer.pressJump(pressNanos);
                delivered = true;
            }
            velocity += GRAVITY;
            height = Math.max(0, height - velocity);
            if (timer.update(now, height == 0)) {
                return tick;
            }
        }
        return -1;
    }

    private static int landingTick() {
        long h = START_HEIGHT;
        long v = 0;
        for (int tick = 1; ; tick++) {
            v += GRAVITY;
            h = Math.max(0, h - v);
            if (h == 0) {
                return tick;
            }
        }
    }

    @Test
    void jumpPressed220MsBeforeLandingFiresDeterministicallyAtFactorTwo() {
        int landing = landingTick();
        AccessibilityTimingProfile.setGlobal(new AccessibilityTimingProfile(2.0));
        assertEquals(240_000_000L, AccessibilityTimingProfile.global().actionBufferNanos());
        for (int run = 0; run < 100; run++) {
            assertEquals(landing, runArena(new JumpAssistTimer(), 220_000_000L),
                    "Sprung löst exakt im Landetick aus (Lauf " + run + ")");
        }
        // Standardprofil (120 ms): derselbe Druck ist bei der Landung verfallen.
        AccessibilityTimingProfile.setGlobal(AccessibilityTimingProfile.STANDARD);
        assertEquals(-1, runArena(new JumpAssistTimer(), 220_000_000L));
        assertEquals(landing, runArena(new JumpAssistTimer(), 100_000_000L));
    }

    @Test
    void coyoteTimeAndQteWindowsScaleGloballyWithinBounds() {
        AccessibilityTimingProfile standard = AccessibilityTimingProfile.STANDARD;
        assertEquals(120_000_000L, standard.actionBufferNanos());
        assertEquals(80_000_000L, standard.coyoteNanos());
        assertEquals(600_000_000L, standard.scaleQteWindowNanos(600_000_000L), "Skriptwert unverändert");

        AccessibilityTimingProfile doubled = new AccessibilityTimingProfile(2.0);
        assertEquals(160_000_000L, doubled.coyoteNanos());
        assertEquals(1_200_000_000L, doubled.scaleQteWindowNanos(600_000_000L));

        AccessibilityTimingProfile four = new AccessibilityTimingProfile(4.0);
        assertEquals(480_000_000L, four.actionBufferNanos());
        assertEquals(320_000_000L, four.coyoteNanos());
        AccessibilityTimingProfile max = new AccessibilityTimingProfile(AccessibilityTimingProfile.MAX_FACTOR);
        assertEquals(500_000_000L, max.actionBufferNanos(), "Buffer-Obergrenze 500 ms");
        assertEquals(350_000_000L, max.coyoteNanos(), "Coyote-Obergrenze 350 ms");
        assertThrows(IllegalArgumentException.class, () -> new AccessibilityTimingProfile(0.5));
        assertThrows(IllegalArgumentException.class, () -> new AccessibilityTimingProfile(Double.NaN));

        // Coyote: 150 ms nach Verlassen der Kante gedrückt → nur mit 2.0x (160 ms) noch ein Sprung.
        AccessibilityTimingProfile.setGlobal(doubled);
        assertEquals(true, coyoteJump(150_000_000L));
        AccessibilityTimingProfile.setGlobal(standard);
        assertEquals(false, coyoteJump(150_000_000L));
        assertEquals(true, coyoteJump(50_000_000L));
    }

    private static boolean coyoteJump(long pressAfterLeavingNanos) {
        JumpAssistTimer timer = new JumpAssistTimer();
        long leftAt = 10 * TICK_NANOS;
        for (int tick = 0; tick <= 10; tick++) {
            timer.update(tick * TICK_NANOS, true);
        }
        long press = leftAt + pressAfterLeavingNanos;
        boolean pressed = false;
        for (int tick = 11; tick < 60; tick++) {
            long now = tick * TICK_NANOS;
            if (!pressed && now >= press) {
                timer.pressJump(press);
                pressed = true;
            }
            if (timer.update(now, false)) {
                return true;
            }
        }
        return false;
    }
}
