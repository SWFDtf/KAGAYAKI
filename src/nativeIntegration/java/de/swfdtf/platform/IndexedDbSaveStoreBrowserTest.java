package de.swfdtf.platform;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.PlaywrightException;
import com.microsoft.playwright.Playwright;
import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanz {@code #5438} gegen die echte IndexedDB von Chromium (Playwright): Die Spiellogik von
 * {@link IndexedDbSaveStore} läuft auf der JVM, die Persistenz übernimmt die Browser-IndexedDB über
 * {@link ChromiumIndexedDbBackend}. Neuladen der Seite stellt 20 Spielstände vollständig wieder her; ein
 * zu kleines Kontingent erscheint als Spielmeldung.
 */
class IndexedDbSaveStoreBrowserTest {

    /** {@link IndexedDbBackend} über die IndexedDB und {@code navigator.storage} einer Chromium-Seite. */
    private static final class ChromiumIndexedDbBackend implements IndexedDbBackend {

        private static final String OPEN = """
                () => new Promise((resolve, reject) => {
                  const request = indexedDB.open('kagayaki-saves', 1);
                  request.onupgradeneeded = () => {
                    request.result.createObjectStore('saves');
                    request.result.createObjectStore('settings');
                  };
                  request.onsuccess = () => { window.kdb = request.result; resolve(true); };
                  request.onerror = () => reject(request.error.name);
                })""";
        private static final String GET = """
                ([store, key]) => new Promise((resolve, reject) => {
                  const request = window.kdb.transaction(store, 'readonly').objectStore(store).get(key);
                  request.onsuccess = () => resolve(request.result ? Array.from(request.result) : null);
                  request.onerror = () => reject(request.error.name);
                })""";
        private static final String KEYS = """
                (store) => new Promise((resolve, reject) => {
                  const request = window.kdb.transaction(store, 'readonly').objectStore(store).getAllKeys();
                  request.onsuccess = () => resolve(request.result);
                  request.onerror = () => reject(request.error.name);
                })""";
        private static final String COMMIT = """
                (ops) => new Promise((resolve, reject) => {
                  const tx = window.kdb.transaction(['saves', 'settings'], 'readwrite');
                  for (const [kind, store, key, bytes] of ops) {
                    if (kind === 'put') { tx.objectStore(store).put(new Uint8Array(bytes), key); }
                    else { tx.objectStore(store).delete(key); }
                  }
                  tx.oncomplete = () => resolve('ok');
                  tx.onabort = () => reject(tx.error ? tx.error.name : 'AbortError');
                })""";
        private static final String ESTIMATE = """
                async () => { const e = await navigator.storage.estimate(); return [e.usage, e.quota]; }""";

        private final Page page;
        private final long quotaOverride;

        ChromiumIndexedDbBackend(Page page, long quotaOverride) {
            this.page = page;
            this.quotaOverride = quotaOverride;
            page.evaluate(OPEN);
        }

        @Override
        public Transaction begin() {
            return new Transaction() {
                private final List<List<Object>> ops = new ArrayList<>();
                private final Map<String, byte[]> pending = new HashMap<>();
                private final Set<String> deleted = new HashSet<>();

                @Override
                public byte[] get(String store, String key) {
                    String id = store + "/" + key;
                    if (deleted.contains(id)) {
                        return null;
                    }
                    if (pending.containsKey(id)) {
                        return pending.get(id);
                    }
                    @SuppressWarnings("unchecked")
                    List<Number> raw = (List<Number>) page.evaluate(GET, List.of(store, key));
                    return raw == null ? null : toBytes(raw);
                }

                @Override
                public void put(String store, String key, byte[] value) {
                    List<Integer> bytes = new ArrayList<>(value.length);
                    for (byte b : value) {
                        bytes.add(b & 0xFF);
                    }
                    ops.add(List.of("put", store, key, bytes));
                    pending.put(store + "/" + key, value);
                    deleted.remove(store + "/" + key);
                }

                @Override
                public void delete(String store, String key) {
                    ops.add(List.of("delete", store, key, List.of()));
                    pending.remove(store + "/" + key);
                    deleted.add(store + "/" + key);
                }

                @Override
                @SuppressWarnings("unchecked")
                public List<String> keys(String store) {
                    return new ArrayList<>((List<String>) page.evaluate(KEYS, store));
                }

                @Override
                public void commit() throws IOException {
                    try {
                        page.evaluate(COMMIT, ops);
                    } catch (PlaywrightException ex) {
                        if (String.valueOf(ex.getMessage()).contains("QuotaExceededError")) {
                            throw new QuotaExceededException("QuotaExceededError");
                        }
                        throw new IOException(ex);
                    }
                    ops.clear();
                }

                @Override
                public void close() {
                    ops.clear();
                }
            };
        }

        @Override
        public StorageEstimate estimate() {
            @SuppressWarnings("unchecked")
            List<Number> e = (List<Number>) page.evaluate(ESTIMATE);
            long usage = e.get(0).longValue();
            return new StorageEstimate(usage, quotaOverride > 0 ? usage + quotaOverride : e.get(1).longValue());
        }

        private static byte[] toBytes(List<Number> raw) {
            byte[] out = new byte[raw.size()];
            for (int i = 0; i < out.length; i++) {
                out[i] = (byte) raw.get(i).intValue();
            }
            return out;
        }
    }

    private static HttpServer startPageServer() throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/", exchange -> {
            byte[] html = "<!doctype html><html><body>kagayaki</body></html>".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "text/html");
            exchange.sendResponseHeaders(200, html.length);
            try (exchange; OutputStream out = exchange.getResponseBody()) {
                out.write(html);
            }
        });
        server.start();
        return server;
    }

    @Test
    void reloadingThePageRestoresTwentySavesAndQuotaErrorBecomesGameMessage() throws IOException {
        HttpServer server = startPageServer();
        try (Playwright playwright = Playwright.create();
             Browser browser = playwright.chromium().launch(new BrowserType.LaunchOptions().setHeadless(true))) {
            Page page = browser.newPage();
            page.navigate("http://localhost:" + server.getAddress().getPort() + "/");
            List<String> messages = new ArrayList<>();

            IndexedDbSaveStore before = new IndexedDbSaveStore(new ChromiumIndexedDbBackend(page, 0), messages::add);
            Map<String, byte[]> expected = new HashMap<>();
            for (int slot = 1; slot <= 20; slot++) {
                byte[] data = new byte[2_000 + slot];
                for (int i = 0; i < data.length; i++) {
                    data[i] = (byte) (slot * 17 + i * 5);
                }
                expected.put("slot-" + slot, data);
            }
            assertEquals(IndexedDbSaveStore.Result.SAVED, before.saveAll(expected));
            before.saveSettings("{\"lang\":\"de\"}".getBytes(StandardCharsets.UTF_8));

            page.reload();
            // Nach dem Neuladen ist der JS-Zustand leer; ein neuer Store öffnet dieselbe Datenbank.
            IndexedDbSaveStore after = new IndexedDbSaveStore(new ChromiumIndexedDbBackend(page, 0), messages::add);
            assertEquals(20, after.slotIds().size());
            for (Map.Entry<String, byte[]> e : expected.entrySet()) {
                assertArrayEquals(e.getValue(), after.load(e.getKey()).orElseThrow(), e.getKey());
            }
            assertEquals("{\"lang\":\"de\"}", new String(after.loadSettings().orElseThrow(), StandardCharsets.UTF_8));

            // Quota: echte Nutzung aus navigator.storage.estimate(), Kontingent künstlich auf 1 KB Luft gesetzt.
            IndexedDbSaveStore tight = new IndexedDbSaveStore(new ChromiumIndexedDbBackend(page, 1_000), messages::add);
            assertEquals(IndexedDbSaveStore.Result.QUOTA_EXCEEDED, tight.save("slot-21", new byte[50_000]));
            assertEquals(1, messages.size());
            assertTrue(messages.get(0).contains("Browser-Speicher voll"), messages.get(0));
            assertEquals(20, tight.slotIds().size(), "kein halb geschriebener Spielstand");
            System.out.println("#5438 Chromium-IndexedDB: 20 Spielstände nach reload() vollständig, Meldung: "
                    + messages.get(0));
        } finally {
            server.stop(0);
        }
    }
}
