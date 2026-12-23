package de.swfdtf.graphics;

import de.swfdtf.core.GameClock;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

/** Ziel {@code #1463}. */
class AnimatedLightCookieTest {

    @Test
    void pausedGameClockFreezesCookieBitExactly() {
        AnimatedLightCookie cookie = new AnimatedLightCookie(0.7, 0.13, -0.05, 1.0, 0.3, 11.0, 42L);
        GameClock clock = new GameClock();
        for (int i = 0; i < 37; i++) {
            clock.advanceFrame(1.0 / 60.0);
        }
        AnimatedLightCookie.State frozen = cookie.state(clock);
        clock.setPaused(true);
        for (int i = 0; i < 600; i++) {
            clock.advanceFrame(1.0 / 60.0);
            assertEquals(frozen, cookie.state(clock));
        }
        clock.setPaused(false);
        for (int i = 0; i < 10; i++) {
            clock.advanceFrame(1.0 / 60.0);
        }
        assertNotEquals(frozen, cookie.state(clock));
        assertEquals(cookie.stateAt(3.25), cookie.stateAt(3.25));
    }
}
