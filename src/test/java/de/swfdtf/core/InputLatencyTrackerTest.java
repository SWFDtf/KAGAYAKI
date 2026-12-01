package de.swfdtf.core;

import de.swfdtf.tools.StudioWindowController;
import de.swfdtf.ui.Screen;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztests für den End-to-End-Input-Latenz-Profiler und das Studio-Overlay ({@code #2446}).
 */
class InputLatencyTrackerTest {

    @Test
    void computesExactP50P95P99AndRollingHistogramAcrossPhases() {
        AtomicLong clock = new AtomicLong(0L);
        InputLatencyTracker tracker = new InputLatencyTracker(100, clock::get);

        // 100 Samples mit exakt 1..100 ms Gesamtlatenz (aufgeteilt in Poll->Tick, Tick->Sim, Sim->Swap)
        for (int ms = 1; ms <= 100; ms++) {
            long base = clock.get();
            tracker.beginPoll();
            clock.set(base + ms * 200_000L);
            tracker.markTickStart();
            clock.set(base + ms * 700_000L);
            tracker.markSimulationEnd();
            clock.set(base + ms * 1_000_000L);
            tracker.markSwapBuffers();
            clock.addAndGet(1_000_000L);
        }

        assertEquals(100, tracker.sampleCount());
        InputLatencyTracker.LatencySnapshot snap = tracker.snapshot();
        assertEquals(50.0, snap.p50Ms(), 1e-6);
        assertEquals(95.0, snap.p95Ms(), 1e-6);
        assertEquals(99.0, snap.p99Ms(), 1e-6);
        assertEquals(1.0, snap.minMs(), 1e-6);
        assertEquals(100.0, snap.maxMs(), 1e-6);
        assertEquals(50.5, snap.meanMs(), 1e-6);
        assertEquals(50.5 * 0.2, snap.pollToTickMeanMs(), 1e-4);
        assertEquals(50.5 * 0.5, snap.tickToSimMeanMs(), 1e-4);
        assertEquals(50.5 * 0.3, snap.simToSwapMeanMs(), 1e-4);

        int[] buckets = tracker.histogramBuckets(25.0, 5);
        assertEquals(24, buckets[0]); // [0, 25) ms -> 1..24
        assertEquals(25, buckets[1]); // [25, 50) ms -> 25..49
        assertEquals(25, buckets[2]); // [50, 75) ms -> 50..74
        assertEquals(25, buckets[3]); // [75, 100) ms -> 75..99
        assertEquals(1, buckets[4]);  // >= 100 ms -> 100
    }

    @Test
    void rollingWindowEvictsOldSamplesAndEngineApplicationRecordsFrames(@TempDir Path tempDir) {
        InputLatencyTracker tracker = new InputLatencyTracker(4);
        for (int i = 1; i <= 6; i++) {
            tracker.recordEndToEndNanos(i * 1_000_000L);
        }
        assertEquals(4, tracker.sampleCount());
        InputLatencyTracker.LatencySnapshot snap = tracker.snapshot();
        assertEquals(3.0, snap.minMs(), 1e-6);
        assertEquals(6.0, snap.maxMs(), 1e-6);

        EngineConfig cfg = EngineConfig.builder()
                .engineMode(EngineMode.STANDALONE_GAME)
                .projectDir(tempDir)
                .headless(true)
                .build();
        try (EngineApplication app = new EngineApplication(cfg)) {
            app.initialize();
            app.stepOnce(1.0 / 60.0);
            app.stepOnce(1.0 / 60.0);
            InputLatencyTracker appTracker = app.getApi().getService(InputLatencyTracker.class);
            assertNotNull(appTracker);
            assertEquals(2, appTracker.sampleCount());
            assertTrue(appTracker.snapshot().p99Ms() >= 0.0);
        }
    }

    @Test
    void studioOverlayDisplaysLiveP50P95P99InMilliseconds(@TempDir Path tempDir) {
        EngineConfig cfg = EngineConfig.builder()
                .engineMode(EngineMode.STUDIO_DUAL_WINDOW)
                .projectDir(tempDir)
                .headless(true)
                .build();
        EngineAPI api = new EngineAPI(cfg);
        InputLatencyTracker tracker = new InputLatencyTracker(128);
        for (int ms = 1; ms <= 100; ms++) {
            tracker.recordSample(0L, ms * 100_000L, ms * 600_000L, ms * 1_000_000L);
        }
        api.registerService(InputLatencyTracker.class, tracker);

        StudioWindowController controller = new StudioWindowController();
        controller.init(api, 0L, 0L);

        Screen overlayScreen = controller.getStudioScreenManager()
                .getScreen(StudioWindowController.LATENCY_OVERLAY_SCREEN_NAME);
        assertNotNull(overlayScreen, "Latenz-Overlay-Screen muss registriert sein");
        assertFalse(overlayScreen.isModal(), "Latenz-Overlay darf nicht modal blockieren");
        assertTrue(controller.isInputLatencyOverlayVisible());

        controller.update(0.016);
        String overlayText = controller.getInputLatencyOverlayText();
        assertTrue(overlayText.contains("P50 50.00 ms"), "P50 fehlt: " + overlayText);
        assertTrue(overlayText.contains("P95 95.00 ms"), "P95 fehlt: " + overlayText);
        assertTrue(overlayText.contains("P99 99.00 ms"), "P99 fehlt: " + overlayText);
        assertEquals(50.0, controller.getLastInputLatencySnapshot().p50Ms(), 1e-6);
        assertEquals(95.0, controller.getLastInputLatencySnapshot().p95Ms(), 1e-6);
        assertEquals(99.0, controller.getLastInputLatencySnapshot().p99Ms(), 1e-6);

        // Live-Aktualisierung prüfen: höhere Werte einspeisen und nächsten Tick abwarten
        tracker.reset();
        for (int ms = 10; ms <= 20; ms++) {
            tracker.recordEndToEndNanos(ms * 1_000_000L);
        }
        controller.update(0.016);
        String updated = controller.getInputLatencyOverlayText();
        assertTrue(updated.contains("P50 15.00 ms"), "Live-Update P50 fehlt: " + updated);
        assertTrue(updated.contains("P99 20.00 ms"), "Live-Update P99 fehlt: " + updated);
    }
}
