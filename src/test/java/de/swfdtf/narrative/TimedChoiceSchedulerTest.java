package de.swfdtf.narrative;

import de.swfdtf.parser.VJavaParser;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4226}: Der Ablauf des Antworttimers löst die konfigurierte Fallback-Kante reproduzierbar
 * exakt im Ziel-Tick aus — auch mit Pause, Slow-Mo und Interrupts.
 */
class TimedChoiceSchedulerTest {

    private static final String SCRIPT = """
            label verhoer:
                menu:
                    "Die Wahrheit sagen" -> jump wahrheit
                    "Lügen" -> jump luege
                    timeout 1.5 -> jump schweigen
            label wahrheit:
                return
            label luege:
                return
            label schweigen:
                return
            """;

    @Test
    void timeoutFiresFallbackEdgeExactlyAtTargetTick() {
        ChoiceEdge fallback = timeoutEdge();
        assertEquals(1500L, fallback.timeoutMillis());

        // 60 Hz: 1500 ms Echtzeit = 90 Ticks.
        TimedChoiceScheduler plain = new TimedChoiceScheduler(60);
        plain.open(TimedChoice.fromTimeoutEdge("verhoer", fallback));
        assertEquals(90, plain.predictTimeoutTick());
        TimedChoiceScheduler.Resolution r = runUntilResolved(plain);
        assertEquals(90, r.tick());
        assertEquals(TimedChoiceScheduler.Cause.TIMEOUT, r.cause());
        assertEquals(fallback, r.edge());

        // Pause, Slow-Mo und eine unterbrechende NPC-Replik; Ziel-Tick analytisch:
        // Ticks 1..10 Echtzeit (10 000), 11..30 Pause, 31..50 Slow-Mo 50 % (10 000), Interrupt in Tick 51 hält
        // den Timer 12 Ticks an (51..62), ab Tick 63 Slow-Mo 25 %: noch 70 000 / 250 = 280 Ticks → Tick 342.
        List<Long> runs = new ArrayList<>();
        List<String> logs = new ArrayList<>();
        for (int run = 0; run < 3; run++) {
            TimedChoiceScheduler s = new TimedChoiceScheduler(60);
            List<String> log = new ArrayList<>();
            s.onInterrupt((tick, line, active) -> {
                log.add(tick + ":" + line.speaker() + ":" + (active == null ? "-" : active.choiceId()));
                return TimedChoiceScheduler.InterruptDecision.SUSPEND_TIMER;
            });
            s.onInterrupt((tick, line, active) -> TimedChoiceScheduler.InterruptDecision.IGNORE);
            s.open(TimedChoice.fromTimeoutEdge("verhoer", fallback));
            s.schedulePause(11, true);
            s.schedulePause(31, false);
            s.scheduleTimeScale(31, 500);
            s.scheduleInterrupt(51, new TimedChoiceScheduler.Interjection("koenigin", "Antworte!", 12));
            s.scheduleTimeScale(63, 250);
            TimedChoiceScheduler.Resolution res = null;
            while (res == null) {
                Optional<TimedChoiceScheduler.Resolution> out = s.tick();
                if (s.currentTick() == 341) {
                    assertTrue(out.isEmpty(), "darf nicht einen Tick zu früh feuern");
                    assertEquals(342, s.predictTimeoutTick());
                }
                res = out.orElse(null);
            }
            assertEquals(fallback, res.edge());
            runs.add(res.tick());
            logs.add(String.join(",", log));
        }
        assertEquals(List.of(342L, 342L, 342L), runs);
        assertEquals("51:koenigin:verhoer", logs.get(0));
        assertEquals(logs.get(0), logs.get(2));
    }

    @Test
    void playerSelectionAndCancellingInterruptPreemptTimeout() {
        ChoiceEdge fallback = timeoutEdge();
        TimedChoiceScheduler s = new TimedChoiceScheduler(30);
        s.open(TimedChoice.fromTimeoutEdge("a", fallback));
        for (int i = 0; i < 10; i++) {
            assertTrue(s.tick().isEmpty());
        }
        assertEquals(1166, s.remainingMillis(), "35 000 Promille-Ticks / 30 Hz");
        TimedChoiceScheduler.Resolution picked = s.select(fallback);
        assertEquals(TimedChoiceScheduler.Cause.PLAYER, picked.cause());
        assertEquals(10, picked.tick());

        s.onInterrupt((tick, line, active) -> TimedChoiceScheduler.InterruptDecision.CANCEL_CHOICE);
        s.open(TimedChoice.fromTimeoutEdge("b", fallback));
        s.scheduleInterrupt(15, new TimedChoiceScheduler.Interjection("zwerg_1", "Halt!", 5));
        TimedChoiceScheduler.Resolution cancelled = runUntilResolved(s);
        assertEquals(TimedChoiceScheduler.Cause.INTERRUPTED, cancelled.cause());
        assertEquals(15, cancelled.tick());
        assertNull(cancelled.edge());
        assertEquals(2, s.resolutions().size());
    }

    private static TimedChoiceScheduler.Resolution runUntilResolved(TimedChoiceScheduler s) {
        for (int i = 0; i < 100_000; i++) {
            Optional<TimedChoiceScheduler.Resolution> r = s.tick();
            if (r.isPresent()) {
                return r.get();
            }
        }
        throw new AssertionError("keine Auflösung");
    }

    private static ChoiceEdge timeoutEdge() {
        StoryGraph graph = StoryFlowchartExtractor.fromScripts(
                List.of(VJavaParser.parse(Path.of("verhoer.vjava"), SCRIPT)));
        return graph.edges().stream().filter(e -> e.kind() == ChoiceEdge.Kind.TIMEOUT).findFirst().orElseThrow();
    }
}
