package de.swfdtf.liveops;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LiveEventScheduleTest {

    private final AtomicLong nanos = new AtomicLong(1_000);
    private final VerifiedClock clock = new VerifiedClock(nanos::get);
    private final LiveEventSchedule schedule = new LiveEventSchedule(clock, List.of(new LiveEventSchedule.Event(
            "sakura", LocalDateTime.of(2027, 4, 1, 9, 0), LocalDateTime.of(2027, 4, 1, 18, 0),
            ZoneId.of("Asia/Tokyo"))));

    @Test
    void eventAppearsExactlyAtStartAndVanishesExactlyAtEnd() {
        Instant start = Instant.parse("2027-04-01T00:00:00Z");
        Instant end = Instant.parse("2027-04-01T09:00:00Z");
        clock.anchor(start.minusNanos(1));
        assertFalse(schedule.isActive("sakura"));
        nanos.incrementAndGet();
        assertTrue(schedule.isActive("sakura"));
        nanos.addAndGet(Duration.between(start, end).toNanos() - 1);
        assertTrue(schedule.isActive("sakura"));
        nanos.incrementAndGet();
        assertFalse(schedule.isActive("sakura"));
    }

    @Test
    void nothingIsUnlockedWithoutVerifiedTime() {
        assertTrue(schedule.activeEvents().isEmpty());
    }
}
