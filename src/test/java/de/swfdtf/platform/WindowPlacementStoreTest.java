package de.swfdtf.platform;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft {@link WindowPlacementStore} ({@code #5460}) mit simulierten Monitoren; ein echtes Abziehen ist nicht prüfbar.
 */
class WindowPlacementStoreTest {

    private static final DisplayBackend.Monitor MAIN = new DisplayBackend.Monitor(0, "main", 0, 0, 1920, 1080, 60);
    private static final DisplayBackend.Monitor SIDE = new DisplayBackend.Monitor(1, "side", 1920, 0, 2560, 1440, 144);

    @TempDir
    Path tmp;

    @Test
    void saveAndLoadRoundTripsBothStudioWindows() throws IOException {
        WindowPlacementStore store = new WindowPlacementStore(tmp.resolve("sub/window-placement.json"));
        Map<String, WindowPlacement> placements = Map.of(
                "studio", new WindowPlacement("studio", "main", 10, 20, 1280, 720),
                "game", new WindowPlacement("game", "side", 1930, 40, 1920, 1080));

        store.save(placements);

        assertEquals(placements, store.load());
    }

    @Test
    void missingOrCorruptFileLoadsAsEmpty() throws IOException {
        Path file = tmp.resolve("placement.json");
        WindowPlacementStore store = new WindowPlacementStore(file);
        assertTrue(store.load().isEmpty());

        Files.writeString(file, "{ kaputt");
        assertTrue(store.load().isEmpty());
    }

    @Test
    void visiblePlacementStaysUnchanged() {
        WindowPlacement stored = new WindowPlacement("studio", "side", 2000, 100, 1280, 720);
        assertEquals(stored, WindowPlacementStore.resolve(stored, List.of(MAIN, SIDE)));
    }

    @Test
    void placementOnRemovedSecondMonitorMovesToCenteredPrimary() {
        WindowPlacement stored = new WindowPlacement("game", "side", 2000, 100, 1280, 720);

        WindowPlacement resolved = WindowPlacementStore.resolve(stored, List.of(MAIN));

        assertEquals("main", resolved.monitorName());
        assertEquals(320, resolved.x());
        assertEquals(180, resolved.y());
        assertEquals(1280, resolved.width());
        assertEquals(720, resolved.height());
    }

    @Test
    void oversizedWindowIsClampedToMonitor() {
        WindowPlacement stored = new WindowPlacement("studio", "main", 1900, 1000, 3000, 2000);

        WindowPlacement resolved = WindowPlacementStore.resolve(stored, List.of(MAIN));

        assertEquals(1920, resolved.width());
        assertEquals(1080, resolved.height());
        assertEquals(0, resolved.x());
        assertEquals(0, resolved.y());
    }

    @Test
    void partlyVisibleWindowIsPulledBackOntoItsMonitor() {
        WindowPlacement stored = new WindowPlacement("studio", "main", 1800, 1000, 400, 300);

        WindowPlacement resolved = WindowPlacementStore.resolve(stored, List.of(MAIN));

        assertEquals(1520, resolved.x());
        assertEquals(780, resolved.y());
    }

    @Test
    void resolveRequiresAtLeastOneMonitor() {
        WindowPlacement stored = new WindowPlacement("studio", "main", 0, 0, 100, 100);
        assertThrows(IllegalArgumentException.class, () -> WindowPlacementStore.resolve(stored, List.of()));
    }

    @Test
    void placementRejectsNonPositiveSize() {
        assertThrows(IllegalArgumentException.class, () -> new WindowPlacement("studio", "main", 0, 0, 0, 100));
    }

    @Test
    void bothStudioAndGameWindowsOpenVisiblyOnPrimaryAfterSecondMonitorIsRemoved() throws IOException {
        WindowPlacementStore store = new WindowPlacementStore(tmp.resolve("dual-placement.json"));
        Map<String, WindowPlacement> saved = Map.of(
                "studio", new WindowPlacement("studio", "main", 100, 80, 1280, 720),
                "game", new WindowPlacement("game", "side", 2100, 200, 1600, 900));
        store.save(saved);

        Map<String, WindowPlacement> loaded = store.load();
        Map<String, WindowPlacement> resolved = WindowPlacementStore.resolveAll(loaded, List.of(MAIN));

        assertEquals(2, resolved.size());
        for (WindowPlacement placement : resolved.values()) {
            assertEquals("main", placement.monitorName());
            assertTrue(placement.x() >= MAIN.x());
            assertTrue(placement.y() >= MAIN.y());
            assertTrue(placement.x() + placement.width() <= MAIN.x() + MAIN.width());
            assertTrue(placement.y() + placement.height() <= MAIN.y() + MAIN.height());
        }
    }

    @Test
    void resolveAllRequiresAtLeastOneMonitor() {
        Map<String, WindowPlacement> saved = Map.of(
                "studio", new WindowPlacement("studio", "main", 0, 0, 100, 100));
        assertThrows(IllegalArgumentException.class, () -> WindowPlacementStore.resolveAll(saved, List.of()));
    }
}
