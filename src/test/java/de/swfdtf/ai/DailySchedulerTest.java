package de.swfdtf.ai;

import de.swfdtf.ai.DailySchedule.Entry;
import de.swfdtf.ai.DailyScheduler.Interrupt;
import de.swfdtf.ai.DailyScheduler.Npc;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Belegt das Akzeptanzkriterium von {@code #4441}: 72-Stunden-Zeitraffer ohne Lücken oder steckengebliebene NPCs. */
final class DailySchedulerTest {

    private static final int MINUTES_TOTAL = 72 * 60;
    private static final double ARRIVAL_RADIUS = 1.5;
    private static final double SPEED_PER_MIN = 90.0;
    private static final int TRANSITION_TOLERANCE_MIN = 30;
    private static final int MAX_STALLED_TICKS = 30;

    private static final double[][] LAYOUT = {{0.0, 0.0}, {400.0, 0.0}, {150.0, 260.0}};
    private static final List<Entry> PLAN = List.of(
            new Entry(0, Anchor.HOME), new Entry(480, Anchor.WORK), new Entry(720, Anchor.TAVERN),
            new Entry(780, Anchor.WORK), new Entry(1080, Anchor.TAVERN), new Entry(1260, Anchor.HOME));

    private static final int ALARM_START = 2040;
    private static final int ALARM_END = 2070;
    private static final int STORM_START = 3780;
    private static final int STORM_END = 3840;

    private record Sample(int minute, DayPhase phase, Anchor target, double x, double y) {
    }

    private static double distanceTo(Sample s, Anchor anchor) {
        double[] p = LAYOUT[anchor.ordinal()];
        return Math.hypot(s.x() - p[0], s.y() - p[1]);
    }

    private static boolean overlapsInterrupt(int from, int to) {
        return (from < ALARM_END && to >= ALARM_START) || (from < STORM_END && to >= STORM_START);
    }

    @Test
    void seventyTwoHourRunHasGaplessDayNightTransitionsAndNoStuckNpcs() {
        DailyScheduler scheduler = new DailyScheduler(new DailySchedule(PLAN), LAYOUT, SPEED_PER_MIN,
                ARRIVAL_RADIUS);
        int npcCount = 4;
        for (int i = 0; i < npcCount; i++) {
            scheduler.addNpc(i * 0.5, -i * 0.5);
        }
        List<List<Sample>> log = new ArrayList<>();
        for (int i = 0; i < npcCount; i++) {
            log.add(new ArrayList<>());
        }

        for (int m = 0; m < MINUTES_TOTAL; m++) {
            int minuteOfDay = m % DailySchedule.MINUTES_PER_DAY;
            scheduler.setInterrupt(Interrupt.ALARM, m >= ALARM_START && m < ALARM_END);
            scheduler.setInterrupt(Interrupt.STORM, m >= STORM_START && m < STORM_END);
            scheduler.step(minuteOfDay, 1.0);
            List<Npc> npcs = scheduler.npcs();
            for (int i = 0; i < npcCount; i++) {
                Npc npc = npcs.get(i);
                log.get(i).add(new Sample(m, DayPhase.at(minuteOfDay), npc.target(), npc.x(), npc.y()));
            }
        }

        // Lückenlos: jede Minute genau einmal protokolliert.
        for (List<Sample> samples : log) {
            assertEquals(MINUTES_TOTAL, samples.size());
            for (int m = 0; m < MINUTES_TOTAL; m++) {
                assertEquals(m, samples.get(m).minute(), "Protokoll-Lücke bei Minute " + m);
            }
        }

        // Tag-Nacht-Übergänge: 3 Nacht→Tag (06:00) und 3 Tag→Nacht (18:00) in 72 Stunden, ohne Lücke.
        List<Integer> toDay = new ArrayList<>();
        List<Integer> toNight = new ArrayList<>();
        List<Sample> first = log.get(0);
        for (int m = 1; m < MINUTES_TOTAL; m++) {
            DayPhase before = first.get(m - 1).phase();
            DayPhase now = first.get(m).phase();
            if (before != now) {
                (now == DayPhase.DAY ? toDay : toNight).add(m);
            }
        }
        assertEquals(List.of(360, 1800, 3240), toDay, "Nacht→Tag um 06:00 an jedem Tag");
        assertEquals(List.of(1080, 2520, 3960), toNight, "Tag→Nacht um 18:00 an jedem Tag");

        // Jeder Plananker wird innerhalb der Übergangstoleranz erreicht, außer während Interrupts.
        for (int day = 0; day < 3; day++) {
            for (int k = 0; k < PLAN.size(); k++) {
                int start = day * DailySchedule.MINUTES_PER_DAY + PLAN.get(k).startMinute();
                int end = k + 1 < PLAN.size()
                        ? day * DailySchedule.MINUTES_PER_DAY + PLAN.get(k + 1).startMinute()
                        : (day + 1) * DailySchedule.MINUTES_PER_DAY;
                int check = Math.min(start + TRANSITION_TOLERANCE_MIN, end - 1);
                if (overlapsInterrupt(start, check)) {
                    continue;
                }
                for (List<Sample> samples : log) {
                    Sample s = samples.get(check);
                    assertEquals(PLAN.get(k).anchor(), s.target(), "Ziel bei Minute " + check);
                    assertTrue(distanceTo(s, PLAN.get(k).anchor()) <= ARRIVAL_RADIUS,
                            "Anker " + PLAN.get(k).anchor() + " nicht erreicht bei Minute " + check);
                }
            }
        }

        // Alarm und Sturm überschreiben den Plan; nach Ende kehrt jeder NPC zum Plan zurück.
        for (List<Sample> samples : log) {
            assertTrue(distanceTo(samples.get(ALARM_START + 10), Anchor.HOME) <= ARRIVAL_RADIUS,
                    "Alarm: NPC muss das Wohnhaus erreichen");
            assertTrue(distanceTo(samples.get(ALARM_END + TRANSITION_TOLERANCE_MIN), Anchor.WORK)
                    <= ARRIVAL_RADIUS, "Nach Alarm zurück zur Arbeit");
            assertTrue(distanceTo(samples.get(STORM_START + 10), Anchor.TAVERN) <= ARRIVAL_RADIUS,
                    "Sturm: NPC muss das Wirtshaus erreichen");
            assertTrue(distanceTo(samples.get(STORM_END + TRANSITION_TOLERANCE_MIN), Anchor.WORK)
                    <= ARRIVAL_RADIUS, "Nach Sturm zurück zur Arbeit");
            assertTrue(distanceTo(samples.get(MINUTES_TOTAL - 1), Anchor.HOME) <= ARRIVAL_RADIUS,
                    "Am Ende des Laufs zu Hause");
        }

        // Kein NPC bleibt länger als MAX_STALLED_TICKS ohne Fortschritt.
        for (Npc npc : scheduler.npcs()) {
            assertTrue(npc.peakStalledTicks() <= MAX_STALLED_TICKS,
                    "NPC " + npc.id() + " stand " + npc.peakStalledTicks() + " Schritte still");
        }
    }

    @Test
    void alarmOverridesStormUntilItIsCleared() {
        DailyScheduler scheduler = new DailyScheduler(new DailySchedule(PLAN), LAYOUT, SPEED_PER_MIN,
                ARRIVAL_RADIUS);
        Npc npc = scheduler.addNpc(150.0, 260.0);
        scheduler.setInterrupt(Interrupt.STORM, true);
        scheduler.setInterrupt(Interrupt.ALARM, true);
        scheduler.step(600, 1.0);
        assertEquals(Anchor.HOME, npc.target(), "ALARM hat Vorrang vor STORM");

        scheduler.setInterrupt(Interrupt.ALARM, false);
        scheduler.step(600, 1.0);
        assertEquals(Anchor.TAVERN, npc.target(), "nach Ende des Alarms gilt weiter der Sturm");
    }
}
