package de.swfdtf.platform;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Belegt den pure-Java-Anteil von {@code #5528}: Ziel-Frametime und Ist-Arbeitszeit gehen an die Schnittstelle.
 * Die Varianz-Abnahme auf einem Android-Gerät ist nicht Teil dieses Tests.
 */
class PerformanceHintReporterTest {

    /** Aufzeichnung der Aufrufe an die Schnittstelle. */
    private static final class RecordingSink implements PerformanceHintReporter.PerformanceHintSink {
        private final List<Long> targets = new ArrayList<>();
        private final List<Long> actuals = new ArrayList<>();

        @Override
        public void updateTarget(long targetNanos) {
            targets.add(targetNanos);
        }

        @Override
        public void reportActual(long actualNanos) {
            actuals.add(actualNanos);
        }
    }

    @Test
    void targetFollowsFrameRateInNanoseconds() {
        RecordingSink sink = new RecordingSink();
        PerformanceHintReporter reporter = new PerformanceHintReporter(sink, 60);

        assertEquals(16_666_666L, reporter.targetNanos());
        assertEquals(List.of(16_666_666L), sink.targets);
    }

    @Test
    void actualWorkIsForwardedPerFrame() {
        RecordingSink sink = new RecordingSink();
        PerformanceHintReporter reporter = new PerformanceHintReporter(sink, 30);

        reporter.frameFinished(9_000_000L);
        reporter.frameFinished(12_500_000L);

        assertEquals(List.of(9_000_000L, 12_500_000L), sink.actuals);
        assertEquals(2L, reporter.frames());
    }

    @Test
    void changingFrameRateUpdatesTarget() {
        RecordingSink sink = new RecordingSink();
        PerformanceHintReporter reporter = new PerformanceHintReporter(sink, 60);

        reporter.setTargetFps(120);

        assertEquals(8_333_333L, reporter.targetNanos());
        assertEquals(2, sink.targets.size());
    }

    @Test
    void invalidInputsAreRejected() {
        RecordingSink sink = new RecordingSink();
        assertThrows(IllegalArgumentException.class, () -> new PerformanceHintReporter(sink, 0));
        PerformanceHintReporter reporter = new PerformanceHintReporter(sink, 60);
        assertThrows(IllegalArgumentException.class, () -> reporter.frameFinished(-1L));
    }
}
