package de.swfdtf.platform;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft {@link KioskMode} mit einer simulierten Uhr: nach zwei Minuten ohne Eingabe Rückkehr zum Titel ({@code #5596}).
 */
class KioskModeTest {

    /** Uhr, die nur über {@link #advance(Duration)} weiterläuft. */
    private static final class ManualClock implements MonotonicClock {
        private long now;

        @Override
        public long nanoTime() {
            return now;
        }

        void advance(Duration d) {
            now += d.toNanos();
        }
    }

    @Test
    void resetsToTitleAfterTwoMinutesWithoutInput() {
        ManualClock clock = new ManualClock();
        AtomicInteger resets = new AtomicInteger();
        KioskMode kiosk = new KioskMode(clock, KioskMode.DEFAULT_IDLE_TIMEOUT, resets::incrementAndGet);

        clock.advance(Duration.ofMinutes(2).minusMillis(1));
        assertFalse(kiosk.poll(), "vor Ablauf der zwei Minuten kein Zurücksetzen");
        assertEquals(0, resets.get());

        clock.advance(Duration.ofMillis(1));
        assertTrue(kiosk.poll(), "nach genau zwei Minuten ohne Eingabe Zurücksetzen");
        assertEquals(1, resets.get());
    }

    @Test
    void inputRestartsTheIdleCountdown() {
        ManualClock clock = new ManualClock();
        AtomicInteger resets = new AtomicInteger();
        KioskMode kiosk = new KioskMode(clock, KioskMode.DEFAULT_IDLE_TIMEOUT, resets::incrementAndGet);

        clock.advance(Duration.ofMinutes(1).plusSeconds(59));
        kiosk.onInput();
        clock.advance(Duration.ofMinutes(1).plusSeconds(59));
        assertFalse(kiosk.poll(), "Eingabe startet die Frist neu");
        assertEquals(0, resets.get());
    }

    @Test
    void resetFiresOncePerIdlePeriod() {
        ManualClock clock = new ManualClock();
        AtomicInteger resets = new AtomicInteger();
        KioskMode kiosk = new KioskMode(clock, KioskMode.DEFAULT_IDLE_TIMEOUT, resets::incrementAndGet);

        clock.advance(Duration.ofMinutes(2));
        assertTrue(kiosk.poll());
        assertFalse(kiosk.poll(), "unmittelbar danach keine zweite Auslösung");
        clock.advance(Duration.ofMinutes(2));
        assertTrue(kiosk.poll(), "nach einer weiteren Leerlaufperiode erneut");
        assertEquals(2, resets.get());
    }

    @Test
    void rejectsNonPositiveTimeout() {
        ManualClock clock = new ManualClock();
        assertThrows(IllegalArgumentException.class, () -> new KioskMode(clock, Duration.ZERO, () -> { }));
        assertThrows(IllegalArgumentException.class,
                () -> new KioskMode(clock, Duration.ofSeconds(-1), () -> { }));
    }
}
