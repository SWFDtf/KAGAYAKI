package de.swfdtf.state;

import de.swfdtf.state.WorldClock.CalendarDate;
import de.swfdtf.state.WorldClock.ClockEvent;
import de.swfdtf.state.WorldClock.DayPart;
import de.swfdtf.state.WorldClock.EventKind;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanz {@code #4050}: 24 Ingame-Stunden vorspulen feuert alle Tageswechsel-Events chronologisch. */
class WorldClockTest {

    private static final int HOUR = 60;

    private static List<String> names(List<ClockEvent> events) {
        return events.stream().map(e -> e.kind() + ":" + e.name()).toList();
    }

    /** #4050: Vorspulen um 24 h feuert alle Tageswechsel chronologisch und aktualisiert den Kalendertag. */
    @Test
    void advancingTwentyFourHoursFiresAllEventsChronologicallyAndUpdatesCalendarDay() {
        WorldClock clock = new WorldClock(WorldClock.Config.standard(), 6 * HOUR); // Tag 1, 06:00, Dawn
        List<ClockEvent> events = new ArrayList<>();
        List<Long> clockAtCallback = new ArrayList<>();
        clock.addListener(e -> {
            events.add(e);
            clockAtCallback.add(clock.totalMinutes());
        });
        List<String> windowLog = new ArrayList<>();
        clock.registerWindow("market", 9 * HOUR, 17 * HOUR,
                e -> windowLog.add("in@" + e.minute()), e -> windowLog.add("out@" + e.minute()));
        clock.registerWindow("curfew", 22 * HOUR, 4 * HOUR,
                e -> windowLog.add("curfew-in@" + e.minute()), e -> windowLog.add("curfew-out@" + e.minute()));
        assertEquals(DayPart.DAWN, clock.dayPart());
        assertEquals(1, clock.date().dayOfMonth());

        clock.advanceHours(24);

        assertEquals(List.of(
                "DAY_PART_CHANGED:DAY",     // 07:00
                "WINDOW_ENTERED:market",    // 09:00
                "WINDOW_EXITED:market",     // 17:00
                "DAY_PART_CHANGED:DUSK",    // 18:00
                "DAY_PART_CHANGED:NIGHT",   // 20:00
                "WINDOW_ENTERED:curfew",    // 22:00
                "DAY_CHANGED:",             // 00:00
                "WINDOW_EXITED:curfew",     // 04:00
                "DAY_PART_CHANGED:DAWN"     // 05:00 am Folgetag
        ), names(events));
        // chronologisch streng nicht fallend, Callback sah jeweils die Minute des Ereignisses
        for (int i = 1; i < events.size(); i++) {
            assertTrue(events.get(i - 1).minute() <= events.get(i).minute());
        }
        for (int i = 0; i < events.size(); i++) {
            assertEquals(events.get(i).minute(), clockAtCallback.get(i));
        }
        assertEquals(List.of("in@" + (9 * HOUR), "out@" + (17 * HOUR), "curfew-in@" + (22 * HOUR),
                "curfew-out@" + (28 * HOUR)), windowLog);
        // Kalendertag nach 24 h aktualisiert, Endzeit exakt 06:00 des Folgetags (das Folge-Dawn 05:00 liegt davor)
        CalendarDate date = clock.date();
        assertEquals(2, date.dayOfMonth());
        assertEquals("Tuesday", date.weekdayName());
        assertEquals(6, date.hour());
        assertEquals(6 * HOUR + 24 * HOUR, clock.totalMinutes());
        assertEquals(DayPart.DAWN, clock.dayPart());
    }

    /** Wochen- und Monatswechsel, Jahreswechsel und Wochentage laufen über die Kalenderdefinition. */
    @Test
    void calendarRollsOverWeeksMonthsAndYearsInConfiguredOrder() {
        WorldClock clock = new WorldClock(WorldClock.Config.standard());
        List<ClockEvent> events = new ArrayList<>();
        clock.addListener(events::add);

        clock.advanceHours(24L * 31); // 31 Tage: Januar vorbei

        CalendarDate date = clock.date();
        assertEquals(2, date.month());
        assertEquals("February", date.monthName());
        assertEquals(1, date.dayOfMonth());
        assertEquals(1, date.year());
        assertEquals(1L, events.stream().filter(e -> e.kind() == EventKind.MONTH_CHANGED).count());
        assertEquals(31L, events.stream().filter(e -> e.kind() == EventKind.DAY_CHANGED).count());
        assertEquals(4L, events.stream().filter(e -> e.kind() == EventKind.WEEK_CHANGED).count());
        // Am Monatswechsel kommt DAY_CHANGED vor MONTH_CHANGED (Ereignisart-Reihenfolge)
        ClockEvent monthChange = events.stream().filter(e -> e.kind() == EventKind.MONTH_CHANGED).findFirst()
                .orElseThrow();
        int monthIndex = events.indexOf(monthChange);
        assertEquals(EventKind.DAY_CHANGED, events.get(monthIndex - 1).kind());
        assertEquals(monthChange.minute(), events.get(monthIndex - 1).minute());

        clock.advanceHours(24L * (365 - 31));
        assertEquals(2, clock.date().year());
        assertEquals(1, clock.date().month());
    }

    /** Die konfigurierbare Zeit-Skala rechnet reale Sekunden in Ingame-Zeit um und behält Reste. */
    @Test
    void timeScaleConvertsRealSecondsAndKeepsRemainder() {
        WorldClock clock = new WorldClock(new WorldClock.Config(120.0, 5, 7, 18, 20,
                WorldClock.Calendar.standard()));
        clock.advanceReal(0.25); // 30 Ingame-Sekunden
        assertEquals(0, clock.totalMinutes());
        clock.advanceReal(0.25); // zusammen 60 Ingame-Sekunden
        assertEquals(1, clock.totalMinutes());
        clock.advanceReal(30.0); // 3600 Ingame-Sekunden = 60 min
        assertEquals(61, clock.totalMinutes());
    }

    /** Ungültige Konfigurationen und Re-Entranz werden abgelehnt. */
    @Test
    void rejectsInvalidConfigurationAndReentrantAdvance() {
        WorldClock.Calendar calendar = WorldClock.Calendar.standard();
        assertThrows(IllegalArgumentException.class, () -> new WorldClock.Config(0, 5, 7, 18, 20, calendar));
        assertThrows(IllegalArgumentException.class, () -> new WorldClock.Config(1, 7, 5, 18, 20, calendar));
        WorldClock clock = new WorldClock(WorldClock.Config.standard());
        assertThrows(IllegalArgumentException.class, () -> clock.registerWindow("x", 10, 10, null, null));
        clock.addListener(e -> clock.advanceMinutes(1));
        assertThrows(IllegalStateException.class, () -> clock.advanceHours(24));
        assertEquals(24 * HOUR, clock.totalMinutes());
    }

    /** Tagesabschnitte folgen den konfigurierten Grenzstunden, die Nacht reicht über Mitternacht. */
    @Test
    void dayPartsFollowConfiguredBoundaries() {
        assertEquals(DayPart.NIGHT, new WorldClock(WorldClock.Config.standard(), 2 * HOUR).dayPart());
        assertEquals(DayPart.DAWN, new WorldClock(WorldClock.Config.standard(), 5 * HOUR).dayPart());
        assertEquals(DayPart.DAY, new WorldClock(WorldClock.Config.standard(), 12 * HOUR).dayPart());
        assertEquals(DayPart.DUSK, new WorldClock(WorldClock.Config.standard(), 19 * HOUR).dayPart());
        assertEquals(DayPart.NIGHT, new WorldClock(WorldClock.Config.standard(), 23 * HOUR).dayPart());
    }
}
