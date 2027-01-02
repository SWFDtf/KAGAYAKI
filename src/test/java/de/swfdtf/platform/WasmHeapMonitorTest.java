package de.swfdtf.platform;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft {@link WasmHeapMonitor} ({@code #5468}) mit simuliertem linearem Speicher; kein echter WASM-Build. */
class WasmHeapMonitorTest {

    private static final long MIB = 1L << 20;

    /** Cache mit steuerbarer Größe. */
    private static final class FakeCache implements WasmHeapMonitor.EvictableCache {
        private final String name;
        private long size;

        FakeCache(String name) {
            this.name = name;
        }

        @Override
        public String name() {
            return name;
        }

        @Override
        public long sizeBytes() {
            return size;
        }

        @Override
        public long evict(long bytes) {
            long freed = Math.min(bytes, size);
            size -= freed;
            return freed;
        }
    }

    @Test
    void twoGigabyteAssetStressEvictsCachesAndReportsWithoutExceedingLimit() {
        long limit = 1024 * MIB;
        long base = 256 * MIB;
        List<String> messages = new ArrayList<>();
        WasmHeapMonitor monitor = new WasmHeapMonitor(limit, 0.85, 0.60, messages::add);
        FakeCache textures = new FakeCache("textures");
        FakeCache audio = new FakeCache("audio");
        monitor.register(textures);
        monitor.register(audio);
        long maxHeap = 0;
        long streamed = 0;
        for (int i = 0; streamed < 2048 * MIB; i++) {
            FakeCache target = i % 2 == 0 ? textures : audio;
            target.size += 32 * MIB;
            streamed += 32 * MIB;
            long heap = base + textures.size + audio.size;
            WasmHeapMonitor.Report report = monitor.onHeapSize(heap);
            assertFalse(report.stillAbove());
            maxHeap = Math.max(maxHeap, heap - report.freedBytes());
        }
        assertEquals(2048 * MIB, streamed);
        assertTrue(maxHeap <= limit * 0.85 + 32 * MIB, "Heap blieb unter dem Limit: " + maxHeap);
        assertFalse(messages.isEmpty());
        assertTrue(messages.get(0).contains("geraeumt"));
    }

    @Test
    void belowHighWaterDoesNothing() {
        WasmHeapMonitor monitor = new WasmHeapMonitor(100 * MIB, 0.9, 0.5, m -> {
            throw new AssertionError(m);
        });
        assertFalse(monitor.onHeapSize(80 * MIB).evicted());
    }

    @Test
    void stillAboveHighWaterAfterEvictionEmitsWarningAndInvalidThresholdsFail() {
        List<String> messages = new ArrayList<>();
        WasmHeapMonitor monitor = new WasmHeapMonitor(100 * MIB, 0.8, 0.5, messages::add);
        FakeCache cache = new FakeCache("textures");
        cache.size = 5 * MIB;
        monitor.register(cache);

        WasmHeapMonitor.Report report = monitor.onHeapSize(95 * MIB);

        assertTrue(report.evicted());
        assertTrue(report.stillAbove());
        assertEquals(5 * MIB, report.freedBytes());
        assertTrue(messages.stream().anyMatch(m -> m.contains("weiterhin ueber Schwellwert")));
        assertThrows(IllegalArgumentException.class, () -> new WasmHeapMonitor(0, 0.8, 0.5, messages::add));
        assertThrows(IllegalArgumentException.class, () -> new WasmHeapMonitor(100, 0.5, 0.8, messages::add));
    }
}
