package de.swfdtf.narrative;

import de.swfdtf.ui.Bar;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanztest für {@code #4242}: Phasenübergänge des Countdown-Protokolls (headless). */
@Timeout(10)
class CountdownBindingTest {

    private final TimedChoiceScheduler scheduler = new TimedChoiceScheduler(20);
    private final CountdownBinding binding = new CountdownBinding(scheduler);
    private final List<CountdownState> states = new ArrayList<>();
    private final Bar bar = new Bar(0.0f, 1.0f);
    private int dismissed;

    private final ChoiceEdge fallback =
            new ChoiceEdge(0, 0, 1, ChoiceEdge.Kind.TIMEOUT, "timeout(1000)", null, 1);

    private void open() {
        binding.bind(new CountdownBinding.Renderer() {
            @Override
            public void render(CountdownState state) {
                states.add(state);
                bar.setValue((float) state.remainingRatio());
            }

            @Override
            public void dismiss() {
                dismissed++;
            }
        });
        binding.open(TimedChoice.fromTimeoutEdge("flucht", fallback), "bleiben");
    }

    @Test
    void phasesGoCalmWarningCriticalExpired() {
        open();
        for (int i = 0; i < 30; i++) {
            scheduler.tick();
            binding.publish();
        }
        List<CountdownState.UrgencyPhase> phases = new ArrayList<>();
        double previous = 1.0;
        for (CountdownState s : states) {
            assertTrue(s.remainingRatio() <= previous);
            previous = s.remainingRatio();
            assertEquals("bleiben", s.defaultChoiceId());
            if (phases.isEmpty() || phases.get(phases.size() - 1) != s.urgencyPhase()) {
                phases.add(s.urgencyPhase());
            }
        }
        assertEquals(List.of(CountdownState.UrgencyPhase.CALM, CountdownState.UrgencyPhase.WARNING,
                CountdownState.UrgencyPhase.CRITICAL, CountdownState.UrgencyPhase.EXPIRED), phases);
        assertEquals(21, states.size(), "Start + 19 laufende Ticks + genau ein EXPIRED");
        assertEquals(0.5, states.get(10).remainingRatio());
        assertEquals(CountdownState.UrgencyPhase.WARNING, states.get(10).urgencyPhase());
        assertEquals(CountdownState.UrgencyPhase.CRITICAL, states.get(15).urgencyPhase());
        assertEquals(0.0f, bar.getValue());
        assertEquals(0, dismissed);
    }

    @Test
    void playerSelectionDismissesWithoutExpiredAndPauseFreezesRatio() {
        open();
        scheduler.tick();
        binding.publish();
        scheduler.pause();
        scheduler.tick();
        binding.publish();
        assertEquals(2, states.size());
        scheduler.select(fallback);
        assertTrue(binding.publish().isEmpty());
        assertTrue(binding.publish().isEmpty());
        assertEquals(1, dismissed);
        assertEquals(0.95f, bar.getValue(), 1e-6f);
    }
}
