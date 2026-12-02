package de.swfdtf.platform;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft {@link IndexedDbSaveStore} ({@code #5438}) gegen das Referenz-Backend; die echte Browser-IndexedDB
 * (Chromium über Playwright) prüft {@code IndexedDbSaveStoreBrowserTest} im Source-Set {@code nativeIntegration}.
 */
class IndexedDbSaveStoreTest {

    private static byte[] payload(int slot, int size) {
        byte[] data = new byte[size];
        for (int i = 0; i < size; i++) {
            data[i] = (byte) (slot * 31 + i);
        }
        return data;
    }

    @Test
    void reloadRestoresAllTwentySavesCompletely() throws IOException {
        InMemoryIndexedDbBackend backend = new InMemoryIndexedDbBackend(10_000_000L);
        List<String> messages = new ArrayList<>();
        IndexedDbSaveStore before = new IndexedDbSaveStore(backend, messages::add);
        Map<String, byte[]> expected = new HashMap<>();
        for (int slot = 1; slot <= 20; slot++) {
            byte[] data = payload(slot, 1000 + slot);
            expected.put("slot-" + slot, data);
            assertEquals(IndexedDbSaveStore.Result.SAVED, before.save("slot-" + slot, data));
        }
        before.saveSettings("{\"volume\":7}".getBytes(StandardCharsets.UTF_8));

        // "Seite neu laden": neuer Store über demselben persistenten Backend.
        IndexedDbSaveStore after = new IndexedDbSaveStore(backend, messages::add);
        assertEquals(20, after.slotIds().size());
        for (Map.Entry<String, byte[]> e : expected.entrySet()) {
            assertArrayEquals(e.getValue(), after.load(e.getKey()).orElseThrow(), e.getKey());
        }
        assertEquals("{\"volume\":7}", new String(after.loadSettings().orElseThrow(), StandardCharsets.UTF_8));
        assertTrue(messages.isEmpty());
    }

    @Test
    void quotaOverrunIsDetectedBeforeWritingAndShownAsGameMessage() throws IOException {
        InMemoryIndexedDbBackend backend = new InMemoryIndexedDbBackend(5_000L);
        List<String> messages = new ArrayList<>();
        IndexedDbSaveStore store = new IndexedDbSaveStore(backend, messages::add);
        assertEquals(IndexedDbSaveStore.Result.SAVED, store.save("a", payload(1, 1_000)));

        assertEquals(IndexedDbSaveStore.Result.QUOTA_EXCEEDED, store.save("b", payload(2, 6_000)));

        assertEquals(1, messages.size());
        assertTrue(messages.get(0).contains("Browser-Speicher voll"), messages.get(0));
        assertEquals(Optional.empty(), store.load("b"));
        assertArrayEquals(payload(1, 1_000), store.load("a").orElseThrow());
    }

    @Test
    void failedMultiSlotWriteIsAtomic() throws IOException {
        InMemoryIndexedDbBackend backend = new InMemoryIndexedDbBackend(3_000L);
        IndexedDbSaveStore store = new IndexedDbSaveStore(backend, m -> { });
        Map<String, byte[]> batch = new HashMap<>();
        batch.put("x", payload(1, 2_000));
        batch.put("y", payload(2, 2_000));
        assertEquals(IndexedDbSaveStore.Result.QUOTA_EXCEEDED, store.saveAll(batch));
        assertEquals(List.of(), store.slotIds());
    }

    @Test
    void commitTimeQuotaErrorIsAlsoReportedAndRollsBack() throws IOException {
        InMemoryIndexedDbBackend real = new InMemoryIndexedDbBackend(1_000L);
        // Schätzung lügt (zu optimistisch), wie im Browser möglich; der Commit schlägt trotzdem fehl.
        IndexedDbBackend optimistic = new IndexedDbBackend() {
            @Override
            public Transaction begin() throws IOException {
                return real.begin();
            }

            @Override
            public StorageEstimate estimate() {
                return new StorageEstimate(0, Long.MAX_VALUE / 200);
            }
        };
        List<String> messages = new ArrayList<>();
        IndexedDbSaveStore store = new IndexedDbSaveStore(optimistic, messages::add);
        assertEquals(IndexedDbSaveStore.Result.QUOTA_EXCEEDED, store.save("big", payload(3, 5_000)));
        assertEquals(1, messages.size());
        assertEquals(List.of(), store.slotIds());
    }

    @Test
    void lowSpaceWarningIsRaisedButSaveSucceeds() throws IOException {
        InMemoryIndexedDbBackend backend = new InMemoryIndexedDbBackend(10_000L);
        List<String> messages = new ArrayList<>();
        IndexedDbSaveStore store = new IndexedDbSaveStore(backend, messages::add);
        assertEquals(IndexedDbSaveStore.Result.SAVED_LOW_SPACE, store.save("a", payload(1, 9_500)));
        assertEquals(1, messages.size());
        assertTrue(messages.get(0).contains("fast voll"));
        assertTrue(store.load("a").isPresent());
    }

    @Test
    void deleteRemovesSlot() throws IOException {
        IndexedDbSaveStore store = new IndexedDbSaveStore(new InMemoryIndexedDbBackend(10_000L), m -> { });
        store.save("a", payload(1, 10));
        store.delete("a");
        assertEquals(Optional.empty(), store.load("a"));
    }
}
