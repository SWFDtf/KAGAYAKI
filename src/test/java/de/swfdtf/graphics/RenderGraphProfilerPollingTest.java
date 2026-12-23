package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * Prüft die nicht blockierende Auswertung des {@link RenderGraphProfiler} ({@code #1707}) mit einem Test-Double,
 * das Ergebnisse verzögert verfügbar macht. Ein Ergebnis darf nur gelesen werden, nachdem {@code available} es
 * gemeldet hat; andernfalls wirft das Double.
 */
class RenderGraphProfilerPollingTest {

    private static final String[] PASSES = {"Shadow", "Depth", "Clustered", "Volumetric", "PostFX"};
    private static final int LATENCY_POLLS = 2;

    /** Fake-Queries mit verzögerter Verfügbarkeit; jede Query liefert {@code 1000 + handle} Nanosekunden. */
    private static final class DelayedQueries implements RenderGraphProfiler.Queries {
        private int next = 1;
        private final Map<Integer, Integer> polls = new HashMap<>();
        private final Set<Integer> reportedAvailable = new HashSet<>();
        final List<String> violations = new ArrayList<>();

        private int create() {
            return next++;
        }

        @Override
        public int beginTime() {
            return create();
        }

        @Override
        public void endTime() {
            // Intervallende ist im Fake ohne Wirkung; die Dauer ergibt sich aus dem Handle.
        }

        @Override
        public int beginSamples() {
            return create();
        }

        @Override
        public void endSamples() {
            // siehe endTime
        }

        @Override
        public boolean available(int handle) {
            int count = polls.merge(handle, 1, Integer::sum);
            boolean ready = count >= LATENCY_POLLS;
            if (ready) {
                reportedAvailable.add(handle);
            }
            return ready;
        }

        @Override
        public long result(int handle) {
            if (!reportedAvailable.contains(handle)) {
                violations.add("result(" + handle + ") ohne vorheriges available()=true");
                throw new IllegalStateException("query read before available");
            }
            return 1000L + handle;
        }
    }

    @Test
    void namedPassesAreReportedWithoutReadingUnavailableResults() {
        DelayedQueries queries = new DelayedQueries();
        RenderGraphProfiler profiler = new RenderGraphProfiler(queries);
        assertEquals(0, profiler.timeline().passes().size());

        for (int frame = 0; frame < 12; frame++) {
            profiler.beginFrame();
            for (String name : PASSES) {
                profiler.pass(name, 1920L * 1080L, 8L * 1024 * 1024, 4, () -> {
                    // GL-Arbeit entfällt im Test-Double.
                });
            }
            profiler.endFrame();
        }
        // Der Profiler prüft Handles nacheinander und bricht beim ersten unfertigen ab;
        // viele Nachläufe leeren deshalb die Schlange.
        for (int extra = 0; extra < 400; extra++) {
            profiler.collect();
        }

        assertTrue(queries.violations.isEmpty(), () -> "verletzt: " + queries.violations);
        Set<String> names = new HashSet<>();
        for (RenderGraphProfiler.PassStats stats : profiler.timeline().passes()) {
            names.add(stats.name());
            assertTrue(stats.nanos() > 0, stats.name());
        }
        for (String name : PASSES) {
            assertTrue(names.contains(name), "Pass fehlt: " + name);
        }
    }

    @Test
    void collectWithoutFinishedFramesIsANoOp() {
        DelayedQueries queries = new DelayedQueries();
        RenderGraphProfiler profiler = new RenderGraphProfiler(queries);

        profiler.collect();

        assertEquals(0L, profiler.timeline().frameNanos());
        if (!queries.violations.isEmpty()) {
            fail(queries.violations.toString());
        }
    }
}
