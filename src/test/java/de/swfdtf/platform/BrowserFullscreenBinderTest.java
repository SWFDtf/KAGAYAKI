package de.swfdtf.platform;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft {@link BrowserFullscreenBinder} ({@code #5463}) mit Fake-Backend und simulierten Browser-Callbacks.
 * Ein echter Browser (Fullscreen-API, Pointer-Lock, Gesture-Zwang) ist für die Abnahme nötig und hier nicht vorhanden.
 */
class BrowserFullscreenBinderTest {

    /** Fake-Fenster ohne Native-Aufrufe. */
    private static final class FakeBackend implements DisplayBackend {
        final List<String> calls = new ArrayList<>();
        int[] bounds = {100, 80, 1280, 720};

        @Override
        public List<Monitor> monitors() {
            return List.of(new Monitor(0, "main", 0, 0, 1920, 1080, 60));
        }

        @Override
        public List<VideoMode> videoModes(int monitorIndex) {
            return List.of(new VideoMode(1920, 1080, 60));
        }

        @Override
        public void applyWindowed(int x, int y, int width, int height) {
            calls.add("windowed");
            bounds = new int[] {x, y, width, height};
        }

        @Override
        public void applyBorderless(Monitor monitor) {
            calls.add("borderless");
            bounds = new int[] {monitor.x(), monitor.y(), monitor.width(), monitor.height()};
        }

        @Override
        public void applyExclusive(Monitor monitor, VideoMode mode) {
            calls.add("exclusive");
        }

        @Override
        public int[] windowBounds() {
            return bounds.clone();
        }

        @Override
        public long contextHandle() {
            return 7L;
        }
    }

    @Test
    void fullscreenWithoutUserGestureIsRefused() {
        FakeBackend backend = new FakeBackend();
        DisplayModeController controller = new DisplayModeController(backend, true);
        BrowserFullscreenBinder binder = new BrowserFullscreenBinder(controller, 0);

        assertFalse(binder.requestFullscreen(false));

        assertEquals(DisplayModeController.Mode.WINDOWED, controller.mode());
        assertTrue(backend.calls.isEmpty());
    }

    @Test
    void userGestureEntersBorderlessFullscreenAndEscRestoresWindow() {
        FakeBackend backend = new FakeBackend();
        DisplayModeController controller = new DisplayModeController(backend, true);
        BrowserFullscreenBinder binder = new BrowserFullscreenBinder(controller, 0);

        assertTrue(binder.requestFullscreen(true));
        assertEquals(DisplayModeController.Mode.BORDERLESS, controller.mode());

        binder.onFullscreenChanged(false);

        assertEquals(DisplayModeController.Mode.WINDOWED, controller.mode());
        assertEquals(List.of("borderless", "windowed"), backend.calls);
        assertEquals(100, backend.bounds[0]);
        assertEquals(80, backend.bounds[1]);
        assertEquals(1280, backend.bounds[2]);
        assertEquals(720, backend.bounds[3]);
    }

    @Test
    void fullscreenExitWhileWindowedDoesNothing() {
        FakeBackend backend = new FakeBackend();
        DisplayModeController controller = new DisplayModeController(backend, true);
        BrowserFullscreenBinder binder = new BrowserFullscreenBinder(controller, 0);

        binder.onFullscreenChanged(false);

        assertTrue(backend.calls.isEmpty());
    }

    @Test
    void pointerLockNeedsUserGestureAndTracksBrowserState() {
        DisplayModeController controller = new DisplayModeController(new FakeBackend(), true);
        BrowserFullscreenBinder binder = new BrowserFullscreenBinder(controller, 0);

        assertFalse(binder.requestPointerLock(false));
        assertFalse(binder.pointerLocked());

        assertTrue(binder.requestPointerLock(true));
        assertTrue(binder.pointerLocked());

        binder.onPointerLockChanged(false);
        assertFalse(binder.pointerLocked());
    }
}
