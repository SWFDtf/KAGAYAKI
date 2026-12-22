package de.swfdtf.platform;

import de.swfdtf.core.EngineApplication;
import de.swfdtf.core.EngineConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Host-Brücke ({@code #5556}) und Iframe-Sandbox ({@code #5557}), ohne Browser. */
class WebHostAndSandboxTest {

    private static final String HOST = "https://host.example";

    @Test
    void hostReceivesChapterStartedAndPausesTheGameClock(@TempDir Path dir) {
        EngineConfig config = EngineConfig.builder().projectDir(dir).headless(true).build();
        try (EngineApplication app = new EngineApplication(config)) {
            app.initialize();
            List<Map<String, String>> received = new ArrayList<>();
            WebHostBridge bridge = new WebHostBridge(Set.of(HOST),
                    (message, origin) -> received.add(message), app.getApi().getClock()::setPaused);

            assertTrue(bridge.receive(HOST, command("subscribe")));
            bridge.chapterStarted("ch02");
            assertTrue(bridge.receive(HOST, command("pause")));

            assertTrue(app.getApi().getClock().isPaused());
            assertEquals("chapterStarted", received.get(0).get("event"));
            assertEquals("ch02", received.get(0).get("chapter"));
            assertEquals("paused", received.get(1).get("event"));
        }
    }

    @Test
    void foreignOriginsAndWildcardAreRejected() {
        List<Map<String, String>> received = new ArrayList<>();
        WebHostBridge bridge = new WebHostBridge(Set.of(HOST), (message, origin) -> received.add(message),
                paused -> {
                    throw new AssertionError("Fremder Ursprung darf nicht steuern");
                });

        assertFalse(bridge.receive("https://evil.example", command("subscribe")));
        assertFalse(bridge.receive("https://evil.example", command("pause")));
        bridge.chapterStarted("ch01");

        assertTrue(received.isEmpty());
        assertThrows(IllegalArgumentException.class,
                () -> new WebHostBridge(Set.of("*"), (message, origin) -> { }, paused -> { }));
    }

    @Test
    void blockedStorageFallsBackToMemorySavesWithNotice() throws IOException {
        IframeSandboxMode mode = IframeSandboxMode.open(() -> {
            throw new SecurityException("IndexedDB ohne allow-same-origin");
        }, false);
        IndexedDbSaveStore store = new IndexedDbSaveStore(mode.storage(), message -> { });

        store.save("slot1", new byte[] {1, 2, 3});

        assertArrayEquals(new byte[] {1, 2, 3}, store.load("slot1").orElseThrow());
        assertFalse(mode.persistent());
        assertTrue(mode.fillWindowInsteadOfFullscreen());
        assertEquals(List.of(IframeSandboxMode.STORAGE_NOTICE, IframeSandboxMode.FULLSCREEN_NOTICE), mode.notices());
    }

    @Test
    void usablePersistentStorageIsKept() {
        InMemoryIndexedDbBackend backend = new InMemoryIndexedDbBackend(1024);

        IframeSandboxMode mode = IframeSandboxMode.open(() -> backend, true);

        assertSame(backend, mode.storage());
        assertTrue(mode.persistent());
        assertTrue(mode.notices().isEmpty());
    }

    private static Map<String, String> command(String name) {
        return Map.of("type", WebHostBridge.COMMAND_TYPE, "command", name);
    }
}
