package de.swfdtf.audio;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für die variable Tempo-Map mit Taktart-Wechseln ({@code #2029}).
 */
class TempoMapTest {

    private static final int RATE = 48_000;
    private static final TempoMap.TimeSignature FOUR_FOUR = new TempoMap.TimeSignature(4, 4);
    private static final TempoMap.TimeSignature SEVEN_EIGHT = new TempoMap.TimeSignature(7, 8);

    /**
     * Akzeptanz {@code #2029}: Bei einem Taktartwechsel von 4/4 auf 7/8 bei 132 BPM treffen die
     * {@code on_bar}-Events (blockweise wie vom Audio-Thread ausgeliefert) mit &lt; 0,5 ms Abweichung.
     */
    @Test
    void onBarEventsAfterFourFourToSevenEightChangeAtMost0Point5Ms() {
        TempoMap map = TempoMap.builder()
                .segment(4, FOUR_FOUR, 132.0)
                .segment(8, SEVEN_EIGHT, 132.0)
                .build();
        int block = 256;
        long total = (long) (map.definedDurationSeconds() * RATE) + 1;
        List<TempoMap.GridEvent> events = new ArrayList<>();
        for (long start = 0; start < total; start += block) {
            events.addAll(map.barEvents(start, start + block, RATE));
        }
        long counted = events.stream().filter(e -> e.index() < 12).count();
        assertEquals(12, counted, "every bar delivered exactly once");
        double barFour = 4.0 * 60.0 / 132.0;
        double barSeven = 3.5 * 60.0 / 132.0;
        double maxDeviationMs = 0.0;
        for (TempoMap.GridEvent e : events) {
            if (e.index() >= 12) {
                continue;
            }
            double expected = e.index() < 4 ? e.index() * barFour : 4 * barFour + (e.index() - 4) * barSeven;
            maxDeviationMs = Math.max(maxDeviationMs, Math.abs(e.frame() / (double) RATE - expected) * 1000.0);
            assertEquals(e.index() < 4 ? FOUR_FOUR : SEVEN_EIGHT, e.signature());
        }
        assertTrue(maxDeviationMs < 0.5, "max deviation " + maxDeviationMs + " ms");
        // Rundung auf ganze Samples ergibt höchstens ein halbes Sample (~0,0104 ms)
        assertTrue(maxDeviationMs <= 0.5 / RATE * 1000.0 + 1e-9, "deviation " + maxDeviationMs);
    }

    @Test
    void beatsFollowDenominatorUnit() {
        TempoMap map = TempoMap.builder()
                .segment(1, SEVEN_EIGHT, 132.0)
                .build();
        // 7/8: sieben Achtelschläge je 0,5 Viertel => 60/132/2 s pro Schlag
        double beat = 60.0 / 132.0 / 2.0;
        assertEquals(beat, map.beatSeconds(1), 1e-12);
        assertEquals(7 * beat, map.barSeconds(1), 1e-12);
        TempoMap sixEight = TempoMap.constant(new TempoMap.TimeSignature(6, 8), 120.0);
        assertEquals(1.5, sixEight.barSeconds(1), 1e-12);
    }

    @Test
    void accelerandoMatchesNumericalIntegral() {
        TempoMap map = TempoMap.builder()
                .segment(8, FOUR_FOUR, 100.0, 140.0)
                .segment(2, new TempoMap.TimeSignature(3, 4), 140.0, 90.0)
                .segment(2, new TempoMap.TimeSignature(5, 4), 90.0)
                .build();
        double quarters = 8 * 4.0 + 2 * 3.0 + 2 * 5.0;
        // Referenz: Simpson-Integration von 60 / bpm(q) mit sehr feiner Teilung
        for (double q : new double[] {4.0, 16.0, 32.0, 36.0, 38.0, 42.0, quarters}) {
            assertEquals(simpson(q), map.secondsAtQuarter(q), 1e-7, "q=" + q);
            assertEquals(q, map.quarterAtSeconds(map.secondsAtQuarter(q)), 1e-9, "roundtrip q=" + q);
        }
        assertEquals(100.0, map.bpmAtSeconds(0.0), 1e-9);
        assertTrue(map.bpmAtSeconds(map.barSeconds(4)) > 100.0 && map.bpmAtSeconds(map.barSeconds(4)) < 140.0);
        // Takte werden im Accelerando kürzer
        assertTrue(map.barSeconds(1) - map.barSeconds(0) > map.barSeconds(8) - map.barSeconds(7));
    }

    @Test
    void mapContinuesWithLastSignatureAndTempoAfterDefinedRange() {
        TempoMap map = TempoMap.builder().segment(2, FOUR_FOUR, 120.0).build();
        assertEquals(10 * 2.0, map.barSeconds(10), 1e-9);
        assertEquals(FOUR_FOUR, map.signatureAtBar(99));
        assertEquals(501, map.firstBarAtOrAfter(map.barFrame(500, RATE) + 1, RATE));
        assertEquals(500, map.firstBarAtOrAfter(map.barFrame(500, RATE), RATE));
    }

    private static double simpson(double upTo) {
        int n = 200_000;
        double h = upTo / n;
        double sum = f(0.0) + f(upTo);
        for (int i = 1; i < n; i++) {
            sum += (i % 2 == 0 ? 2.0 : 4.0) * f(i * h);
        }
        return sum * h / 3.0;
    }

    /** 60 / bpm(q) für die Test-Map aus {@link #accelerandoMatchesNumericalIntegral()}. */
    private static double f(double q) {
        double bpm;
        if (q <= 32.0) {
            bpm = 100.0 + 40.0 * q / 32.0;
        } else if (q <= 38.0) {
            bpm = 140.0 - 50.0 * (q - 32.0) / 6.0;
        } else {
            bpm = 90.0;
        }
        return 60.0 / bpm;
    }
}
