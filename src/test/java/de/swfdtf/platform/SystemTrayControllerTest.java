package de.swfdtf.platform;

import de.swfdtf.platform.SystemTrayController.QuickMenuItem;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt den Zustandsablauf von {@code #5573} mit einem aufzeichnenden Backend. Ein Nachweis auf Windows, Linux und
 * macOS ist damit nicht erbracht.
 */
class SystemTrayControllerTest {

    private static final class RecordingBackend implements SystemTrayController.Backend {
        final List<String> calls = new ArrayList<>();

        @Override
        public void showIcon(String tooltip) {
            calls.add("show:" + tooltip);
        }

        @Override
        public void hideIcon() {
            calls.add("hide");
        }
    }

    @Test
    void minimizeAndRestoreToggleIconOnce() {
        var backend = new RecordingBackend();
        var tray = new SystemTrayController(backend, List.of());

        tray.minimizeToTray("KAGAYAKI");
        tray.minimizeToTray("KAGAYAKI");
        assertTrue(tray.isInTray());

        tray.restore();
        tray.restore();
        assertFalse(tray.isInTray());
        assertEquals(List.of("show:KAGAYAKI", "hide"), backend.calls);
    }

    @Test
    void restoreWithoutMinimizeDoesNothing() {
        var backend = new RecordingBackend();
        new SystemTrayController(backend, List.of()).restore();
        assertTrue(backend.calls.isEmpty());
    }

    @Test
    void quickMenuRunsOnlyKnownEntries() {
        var counter = new AtomicInteger();
        var tray = new SystemTrayController(new RecordingBackend(),
                List.of(new QuickMenuItem("resume", "Fortsetzen", counter::incrementAndGet)));

        assertTrue(tray.activate("resume"));
        assertFalse(tray.activate("quit"));
        assertEquals(1, counter.get());
        assertEquals("Fortsetzen", tray.quickMenu().get(0).label());
    }
}
