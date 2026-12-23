package de.swfdtf.state;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanz {@code #2421} (JVM-Mock): 50-MB-Stände chunked auf einem Arbeitsthread schreiben und laden. */
class EphemeralBrowserWasmSaveBridgeTest {

    private static final int CHUNK = 1 << 20;

    private static final class MemoryStore implements EphemeralBrowserWasmSaveBridge.ChunkStore {
        private final Map<String, byte[]> blocks = new HashMap<>();
        private int largest;
        private String failOn;

        @Override
        public void put(String key, byte[] data) throws IOException {
            if (key.equals(failOn)) {
                throw new IOException("voll");
            }
            largest = Math.max(largest, data.length);
            blocks.put(key, data.clone());
        }

        @Override
        public byte[] get(String key) {
            return blocks.get(key);
        }

        @Override
        public void delete(String key) {
            blocks.remove(key);
        }
    }

    @Test
    void fiftyMegabytesRoundTripInChunksOffTheCallingThread()
            throws InterruptedException, ExecutionException, TimeoutException {
        byte[] blob = new byte[50 * CHUNK + 12_345];
        new Random(2421).nextBytes(blob);
        Map<String, Object> state = Map.of("blob", blob, "name", "Schnee", "hp", 7, "done", true);
        MemoryStore store = new MemoryStore();
        AtomicInteger pauses = new AtomicInteger();
        var bridge = new EphemeralBrowserWasmSaveBridge(store, CHUNK, pauses::incrementAndGet);
        try (var worker = Executors.newSingleThreadExecutor()) {
            CompletableFuture<Map<String, Object>> result = CompletableFuture.supplyAsync(() -> {
                try {
                    bridge.save("auto", state);
                    return bridge.load("auto");
                } catch (IOException ex) {
                    throw new IllegalStateException(ex);
                }
            }, worker);
            Map<String, Object> loaded = result.get(60, TimeUnit.SECONDS);
            assertArrayEquals(blob, (byte[]) loaded.get("blob"));
            assertEquals("Schnee", loaded.get("name"));
            assertEquals(7, loaded.get("hp"));
            assertEquals(true, loaded.get("done"));
        }
        assertTrue(store.largest <= CHUNK + 1024, "Segment zu groß: " + store.largest);
        assertTrue(pauses.get() >= 100, "Pausen: " + pauses.get());
    }

    @Test
    void failedSaveKeepsThePreviousStateAndSuccessRemovesOldSegments() throws IOException {
        MemoryStore store = new MemoryStore();
        var bridge = new EphemeralBrowserWasmSaveBridge(store, 1024, () -> {
        });
        assertNull(bridge.load("a"));
        byte[] first = new byte[5000];
        first[4999] = 1;
        bridge.save("a", Map.of("b", first));
        store.failOn = "a/1/2";
        assertThrows(IOException.class, () -> bridge.save("a", Map.of("b", new byte[5000])));
        assertArrayEquals(first, (byte[]) bridge.load("a").get("b"));
        store.failOn = null;
        bridge.save("a", Map.of("x", 1));
        assertEquals(Map.of("x", 1), bridge.load("a"));
        assertTrue(store.blocks.keySet().stream().noneMatch(k -> k.startsWith("a/0/")),
                store.blocks.keySet()::toString);
    }
}
