package de.swfdtf.platform;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft {@link TaskbarProgress} ({@code #5457}) headless mit einer aufzeichnenden Senke. */
class TaskbarProgressTest {

    private static final class RecordingSink implements TaskbarProgress.ProgressSink {
        final List<String> events = new ArrayList<>();

        @Override
        public void show(double fraction) {
            events.add("show " + fraction);
        }

        @Override
        public void clear() {
            events.add("clear");
        }
    }

    @Test
    void progressIsMonotonicAndClampedToFullBar() {
        RecordingSink sink = new RecordingSink();
        TaskbarProgress progress = new TaskbarProgress(sink);

        progress.begin();
        progress.update(0.5);
        progress.update(0.3);
        progress.update(1.7);
        progress.update(Double.NaN);

        assertEquals(List.of("show 0.0", "show 0.5", "show 1.0"), sink.events);
        assertEquals(1.0, progress.lastFraction());
    }

    @Test
    void finishAndFailClearTheDisplayOnce() {
        RecordingSink sink = new RecordingSink();
        TaskbarProgress progress = new TaskbarProgress(sink);

        progress.begin();
        progress.update(0.4);
        progress.finish();
        progress.fail();
        progress.update(0.9);

        assertEquals(List.of("show 0.0", "show 0.4", "clear"), sink.events);
        assertEquals(0.0, progress.lastFraction());
    }

    @Test
    void updatesBeforeBeginAreIgnored() {
        RecordingSink sink = new RecordingSink();
        TaskbarProgress progress = new TaskbarProgress(sink);

        progress.update(0.5);
        progress.finish();

        assertTrue(sink.events.isEmpty());
    }

    @Test
    void beginRestartsTheMonotonicRange() {
        RecordingSink sink = new RecordingSink();
        TaskbarProgress progress = new TaskbarProgress(sink);

        progress.begin();
        progress.update(0.8);
        progress.begin();
        progress.update(0.2);

        assertEquals(List.of("show 0.0", "show 0.8", "show 0.0", "show 0.2"), sink.events);
        assertFalse(sink.events.contains("clear"));
    }
}
