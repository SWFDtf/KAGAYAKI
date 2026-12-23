package de.swfdtf.platform;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests zu {@code #5520}: Reihenfolge, Prefetch, Verwerfen und Fehlerfall des {@link ChapterStreamLoader}. */
class ChapterStreamLoaderTest {

    private final Map<String, Consumer<byte[]>> open = new LinkedHashMap<>();
    private final Map<String, Consumer<String>> errors = new LinkedHashMap<>();
    private final List<String> requested = new ArrayList<>();
    private final ChapterStreamLoader loader = new ChapterStreamLoader(
            List.of(List.of("a", "b"), List.of("c", "d"), List.of("e")), (url, data, error) -> {
                requested.add(url);
                open.put(url, data);
                errors.put(url, error);
            });

    private void deliver(String url) {
        open.remove(url).accept(new byte[10]);
    }

    @Test
    void loadsCurrentThenPrefetchesOnlyTheNextChapterFileByFile() {
        int[] ready = new int[1];
        loader.enter(0, () -> ready[0]++, message -> { });
        assertEquals(List.of("a", "b"), requested);
        deliver("a");
        assertEquals(0, ready[0]);
        deliver("b");
        assertEquals(1, ready[0]);
        assertEquals(List.of("a", "b", "c"), requested);
        deliver("c");
        deliver("d");
        assertEquals(List.of("a", "b", "c", "d"), requested);
        assertTrue(loader.isLoaded(1));
        assertFalse(loader.isLoaded(2));

        loader.enter(1, () -> ready[0]++, message -> { });
        assertEquals(2, ready[0], "vorgeladenes Kapitel ist sofort bereit");
        assertNull(loader.data("a"));
        deliver("e");
        assertEquals(30, loader.residentBytes());
    }

    @Test
    void jumpDuringPrefetchReportsOnlyTheNewChapterAndDropsStaleData() {
        List<String> events = new ArrayList<>();
        loader.enter(0, () -> events.add("0"), events::add);
        loader.enter(2, () -> events.add("2"), events::add);
        deliver("a");
        deliver("b");
        assertTrue(events.isEmpty());
        assertNull(loader.data("a"));
        deliver("e");
        assertEquals(List.of("2"), events);
    }

    @Test
    void failedAssetIsReportedOnceAndRequestedAgainOnRetry() {
        List<String> events = new ArrayList<>();
        loader.enter(2, () -> events.add("ready"), events::add);
        errors.remove("e").accept("HTTP 500");
        assertEquals(List.of("e: HTTP 500"), events);
        loader.enter(2, () -> events.add("ready"), events::add);
        assertEquals(List.of("e", "e"), requested);
        deliver("e");
        assertEquals(List.of("e: HTTP 500", "ready"), events);
    }
}
