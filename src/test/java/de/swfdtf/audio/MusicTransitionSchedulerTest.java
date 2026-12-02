package de.swfdtf.audio;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für den Takt- und Beat-quantisierten Transition-Scheduler ({@code #2028}).
 */
class MusicTransitionSchedulerTest {

    private static final int RATE = 48_000;
    private static final TempoMap.TimeSignature FOUR_FOUR = new TempoMap.TimeSignature(4, 4);
    /** 120 BPM in 4/4: Schlag = 24000 Frames, Takt = 96000 Frames (ganzzahlig). */
    private static final TempoMap GRID_120 = TempoMap.constant(FOUR_FOUR, 120.0);

    private static MusicTransitionScheduler.MusicSegment segment(String id, TempoMap map) {
        return MusicTransitionScheduler.MusicSegment.simple(id, map);
    }

    /**
     * Akzeptanz {@code #2028}: Die Umschaltung liegt für {@code next_beat} und {@code next_bar} exakt (Toleranz
     * 0 Samples) auf der Nulllinie des Raster-Phasensignals; geprüft gegen eine unabhängige Phasenfunktion.
     */
    @Test
    void switchFrameIsExactlyOnGridZeroCrossingWithZeroSampleTolerance() {
        MusicTransitionScheduler s = new MusicTransitionScheduler(RATE);
        s.start(segment("A", GRID_120), 5_000);
        long[] requests = {5_001, 12_345, 29_000, 29_000 + 1, 100_000, 101_000, 250_000};
        for (long request : requests) {
            long beat = s.resolveGridFrame(MusicTransitionScheduler.Quantize.NEXT_BEAT, request, 0);
            long bar = s.resolveGridFrame(MusicTransitionScheduler.Quantize.NEXT_BAR, request, 0);
            assertEquals(firstPhaseZero(request - 5_000, 24_000) + 5_000, beat, "beat for " + request);
            assertEquals(firstPhaseZero(request - 5_000, 96_000) + 5_000, bar, "bar for " + request);
        }
        // Anforderung exakt auf der Linie schaltet sofort auf dieser Linie
        assertEquals(5_000 + 96_000,
                s.resolveGridFrame(MusicTransitionScheduler.Quantize.NEXT_BAR, 5_000 + 96_000, 0));
    }

    /** Erster Frame {@code >= from}, an dem die Phase {@code n mod period} auf 0 zurückläuft. */
    private static long firstPhaseZero(long from, long period) {
        long n = from;
        while (n % period != 0) {
            n++;
        }
        return n;
    }

    @Test
    void switchFrameMatchesIndependentGridAfterTimeSignatureChangeAndRamp() {
        TempoMap map = TempoMap.builder()
                .segment(4, FOUR_FOUR, 132.0)
                .segment(8, new TempoMap.TimeSignature(7, 8), 132.0)
                .build();
        MusicTransitionScheduler s = new MusicTransitionScheduler(RATE);
        s.start(segment("A", map), 0);
        double barFour = 240.0 / 132.0;
        double barSeven = 210.0 / 132.0;
        MusicTransitionScheduler.ScheduledTransition t = s.schedule(segment("B", map),
                MusicTransitionScheduler.Quantize.NEXT_BAR, (long) (4 * barFour * RATE) + 10, 0);
        assertEquals(Math.round((4 * barFour + barSeven) * RATE), t.switchFrame());
        assertEquals(t.switchFrame(), t.incomingStartFrame());
        MusicTransitionScheduler.ScheduledTransition beat = s.schedule(segment("B", map),
                MusicTransitionScheduler.Quantize.NEXT_BEAT, (long) (4 * barFour * RATE) + 10, 0);
        assertEquals(Math.round((4 * barFour + barSeven / 7.0) * RATE), beat.switchFrame());
    }

    @Test
    void blockDrivenAdvanceExecutesTransitionInTheBlockContainingTheSwitchFrame() {
        MusicTransitionScheduler s = new MusicTransitionScheduler(RATE);
        s.start(segment("A", GRID_120), 0);
        MusicTransitionScheduler.MusicSegment b = segment("B", GRID_120);
        MusicTransitionScheduler.ScheduledTransition t =
                s.schedule(b, MusicTransitionScheduler.Quantize.NEXT_BAR, 10_000, 0);
        assertEquals(96_000, t.switchFrame());
        assertTrue(s.pending().isPresent());
        Optional<MusicTransitionScheduler.ScheduledTransition> done = Optional.empty();
        long executedBlock = -1;
        for (long start = 0; start < 200_000 && done.isEmpty(); start += 512) {
            done = s.advance(start, start + 512);
            executedBlock = start;
        }
        assertTrue(done.isPresent());
        assertTrue(executedBlock <= 96_000 && 96_000 < executedBlock + 512);
        assertEquals("B", s.current().id());
        assertEquals(96_000, s.gridOriginFrame());
        assertFalse(s.pending().isPresent());
    }

    @Test
    void entryCueMovesSwitchToFirstLineWhosePreRollIsNotInThePast() {
        MusicTransitionScheduler s = new MusicTransitionScheduler(RATE);
        s.start(segment("A", GRID_120), 0);
        MusicTransitionScheduler.MusicSegment withPickup =
                new MusicTransitionScheduler.MusicSegment("B", GRID_120, 5_000, List.of(), List.of());
        // Beat bei 48000 hätte Start 43000 < 47000 -> nächste Linie 72000, Start 67000
        MusicTransitionScheduler.ScheduledTransition t =
                s.schedule(withPickup, MusicTransitionScheduler.Quantize.NEXT_BEAT, 47_000, 0);
        assertEquals(72_000, t.switchFrame());
        assertEquals(67_000, t.incomingStartFrame());
        // Reicht der Vorlauf, bleibt es bei der nächsten Linie
        MusicTransitionScheduler.ScheduledTransition t2 =
                s.schedule(withPickup, MusicTransitionScheduler.Quantize.NEXT_BEAT, 40_000, 0);
        assertEquals(48_000, t2.switchFrame());
        assertEquals(43_000, t2.incomingStartFrame());
    }

    @Test
    void markersAndExitWindowsRestrictTheSwitch() {
        MusicTransitionScheduler.MusicSegment a = new MusicTransitionScheduler.MusicSegment("A", GRID_120, 0,
                List.of(70_000L, 30_000L, 150_000L),
                List.of(new MusicTransitionScheduler.ExitWindow(90_000, 200_000)));
        MusicTransitionScheduler s = new MusicTransitionScheduler(RATE);
        s.start(a, 0);
        assertEquals(150_000,
                s.resolveGridFrame(MusicTransitionScheduler.Quantize.NEXT_MARKER, 10_000, 0));
        // Beat 24000 liegt außerhalb des Fensters; erster erlaubter Schlag ab 90000 ist 96000
        assertEquals(96_000, s.resolveGridFrame(MusicTransitionScheduler.Quantize.NEXT_BEAT, 10_000, 0));
        assertThrows(IllegalStateException.class,
                () -> s.resolveGridFrame(MusicTransitionScheduler.Quantize.NEXT_MARKER, 160_000, 0));
    }

    @Test
    void immediateCrossfadeStartsAtTheRequestFrame() {
        MusicTransitionScheduler s = new MusicTransitionScheduler(RATE);
        s.start(segment("A", GRID_120), 0);
        MusicTransitionScheduler.MusicSegment b =
                new MusicTransitionScheduler.MusicSegment("B", GRID_120, 5_000, List.of(), List.of());
        MusicTransitionScheduler.ScheduledTransition t =
                s.schedule(b, MusicTransitionScheduler.Quantize.IMMEDIATE_CROSSFADE, 33_333, 4_800);
        assertEquals(33_333, t.switchFrame());
        assertEquals(33_333, t.incomingStartFrame());
        assertEquals(4_800, t.crossfadeFrames());
    }
}
