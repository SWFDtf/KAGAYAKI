package de.swfdtf.core;

import de.swfdtf.graphics.ParticleSystem;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.SceneGraph;
import de.swfdtf.graphics.SpriteNode;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt {@code #3253}: {@link FrameTimePercentileTracker} erfasst Frame-Dauern in einem HDR-Histogramm
 * und hält in der Referenzszene {@code P99.9 < 16,6 ms} bei 60 FPS Zielrate ein.
 */
class FrameTimePercentileTrackerTest {

    @Test
    void hdrHistogramBucketsAreAccurateAcrossOrdersOfMagnitude() {
        FrameTimePercentileTracker tracker = new FrameTimePercentileTracker();
        long[] values = {0L, 42L, 255L, 256L, 511L, 512L, 10_000L, 1_500_000L, 16_500_000L, 200_000_000L};
        for (long v : values) {
            int idx = FrameTimePercentileTracker.bucketIndexFor(v);
            assertTrue(idx >= 0 && idx < tracker.bucketCount(), "ungültiger Index " + idx + " für " + v);
            long high = FrameTimePercentileTracker.bucketHighValue(idx);
            assertTrue(high >= v, "Bucket-Obergrenze unter Messwert: " + high + " < " + v);
            if (v <= 255L) {
                assertEquals(v, high);
            } else {
                double relError = (high - v) / (double) v;
                assertTrue(relError < 0.01, "Relativer Fehler zu hoch für " + v + ": " + relError);
            }
        }
    }

    @Test
    void computesPercentilesOverflowMergeAndReset() {
        FrameTimePercentileTracker tracker = new FrameTimePercentileTracker();
        assertEquals(FrameTimePercentileTracker.Stats.EMPTY, tracker.snapshot());
        assertFalse(tracker.snapshot().meetsBudget(FrameTimePercentileTracker.TARGET_60FPS_FRAME_MS));
        assertThrows(IllegalArgumentException.class, () -> tracker.percentileNanos(-0.1));
        assertThrows(IllegalArgumentException.class, () -> tracker.percentileNanos(100.1));

        for (int i = 1; i <= 999; i++) {
            tracker.record(2_000_000L);
        }
        tracker.record(20_000_000L);
        FrameTimePercentileTracker.Stats stats = tracker.snapshot();
        assertEquals(1_000L, stats.sampleCount());
        assertEquals(2.0, stats.minMs(), 0.001);
        assertEquals(20.0, stats.maxMs(), 0.001);
        assertTrue(stats.p95Ms() < 2.1, stats.formatLine());
        assertTrue(stats.p99Ms() < 2.1, stats.formatLine());
        assertTrue(stats.p999Ms() >= 19.9 || stats.maxMs() == 20.0, stats.formatLine());

        FrameTimePercentileTracker other = new FrameTimePercentileTracker();
        other.record(FrameTimePercentileTracker.MAX_TRACKABLE_NANOS + 1_000L);
        tracker.merge(other);
        assertEquals(1_001L, tracker.sampleCount());
        assertEquals(1L, tracker.overflowCount());

        tracker.reset();
        assertEquals(0L, tracker.sampleCount());
        assertEquals(0L, tracker.overflowCount());
    }

    @Test
    void engineApplicationRecordsEveryFrameAndReferenceSceneStaysUnder16Point6MsP999() {
        EngineConfig config = EngineConfig.builder()
                .engineMode(EngineMode.STANDALONE_GAME)
                .headless(true)
                .build();
        try (EngineApplication app = new EngineApplication(config)) {
            app.getApi().getLogger().setConsoleOutputEnabled(false);
            app.initialize();
            FrameTimePercentileTracker tracker = app.getApi().getService(FrameTimePercentileTracker.class);
            assertNotNull(tracker, "EngineApplication muss FrameTimePercentileTracker registrieren");

            SceneGraph graph = app.getSceneGraph();
            ParticleSystem particles = new ParticleSystem();
            particles.addEmitter(ParticleSystem.snowBlossom(64, 90.0f, 12.0f, new Random(3253L)));
            particles.attachToForeground(graph);
            for (int i = 0; i < 24; i++) {
                SpriteNode node = new SpriteNode("ref_" + i, "tag_" + i);
                node.setWidth(128.0f).setHeight(256.0f);
                node.getTransform().setXpos(i * 60.0f).setYpos(280.0f);
                graph.addNode(SceneGraph.LAYER_MASTER, node);
            }
            RenderPipeline2D batch = new RenderPipeline2D();
            app.addUpdatable(dt -> {
                particles.update(dt);
                batch.prepareZeroAllocationBatch(128);
            });

            for (int i = 0; i < 200; i++) {
                app.stepOnce(1.0 / 60.0);
            }
            tracker.reset();

            for (int i = 0; i < 1_000; i++) {
                app.stepOnce(1.0 / 60.0);
            }

            FrameTimePercentileTracker.Stats stats = tracker.snapshot();
            assertEquals(1_000L, stats.sampleCount(), stats.formatLine());
            assertTrue(stats.meetsBudget(FrameTimePercentileTracker.TARGET_60FPS_FRAME_MS),
                    "P99.9 überschreitet 16,6 ms: " + stats.formatLine());
        }
    }
}
