package de.swfdtf.platform;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Prüft {@link DisplayModeController} ({@code #5451}) headless mit einem Fake-{@link DisplayBackend}; die echte
 * GLFW-/GL-Kontext-Prüfung liegt in {@code DisplayModeGpuTest} (Source-Set {@code gpuTest}).
 */
class DisplayModeControllerTest {

    private static final DisplayBackend.VideoMode HD = new DisplayBackend.VideoMode(1280, 720, 60);
    private static final DisplayBackend.VideoMode FHD = new DisplayBackend.VideoMode(1920, 1080, 60);

    /** Fake-Fenster: merkt Aufrufe und hält ein festes Kontext-Handle. */
    private static class FakeBackend implements DisplayBackend {
        final List<String> calls = new ArrayList<>();
        int[] bounds = {100, 80, 1280, 720};
        long context = 42L;

        @Override
        public List<Monitor> monitors() {
            return List.of(new Monitor(0, "main", 0, 0, 1920, 1080, 60),
                    new Monitor(1, "side", 1920, 0, 2560, 1440, 144));
        }

        @Override
        public List<VideoMode> videoModes(int monitorIndex) {
            return monitorIndex == 0 ? List.of(HD, FHD) : List.of(new VideoMode(2560, 1440, 144));
        }

        @Override
        public void applyWindowed(int x, int y, int width, int height) {
            calls.add("windowed " + x + "," + y + " " + width + "x" + height);
            bounds = new int[] {x, y, width, height};
        }

        @Override
        public void applyBorderless(Monitor monitor) {
            calls.add("borderless " + monitor.name());
            bounds = new int[] {monitor.x(), monitor.y(), monitor.width(), monitor.height()};
        }

        @Override
        public void applyExclusive(Monitor monitor, VideoMode mode) {
            calls.add("exclusive " + monitor.name() + " " + mode.width() + "x" + mode.height());
            bounds = new int[] {monitor.x(), monitor.y(), mode.width(), mode.height()};
        }

        @Override
        public int[] windowBounds() {
            return bounds.clone();
        }

        @Override
        public long contextHandle() {
            return context;
        }
    }

    @Test
    void cyclesThroughAllModesAndRestoresWindowGeometry() {
        FakeBackend backend = new FakeBackend();
        DisplayModeController controller = new DisplayModeController(backend, true);
        assertEquals(DisplayModeController.Mode.WINDOWED, controller.mode());

        assertEquals(DisplayModeController.Mode.BORDERLESS, controller.setBorderless(0));
        assertEquals(DisplayModeController.Mode.EXCLUSIVE, controller.setExclusive(0, FHD));
        assertEquals(DisplayModeController.Mode.WINDOWED, controller.setWindowed());

        assertArrayEquals(new int[] {100, 80, 1280, 720}, backend.bounds);
        assertEquals(List.of("borderless main", "exclusive main 1920x1080", "windowed 100,80 1280x720"),
                backend.calls);
    }

    @Test
    void secondMonitorIsSelectable() {
        FakeBackend backend = new FakeBackend();
        DisplayModeController controller = new DisplayModeController(backend, true);
        controller.setExclusive(1, new DisplayBackend.VideoMode(2560, 1440, 144));
        assertEquals(1, controller.monitorIndex());
        assertEquals("exclusive side 2560x1440", backend.calls.get(0));
    }

    @Test
    void resolutionCanChangeWhileStayingExclusive() {
        FakeBackend backend = new FakeBackend();
        DisplayModeController controller = new DisplayModeController(backend, true);
        controller.setExclusive(0, HD);
        controller.setExclusive(0, FHD);
        assertEquals(List.of("exclusive main 1280x720", "exclusive main 1920x1080"), backend.calls);
        // Rückkehr nutzt die ursprüngliche Fenstergeometrie, nicht die Vollbildgröße.
        controller.setWindowed();
        assertArrayEquals(new int[] {100, 80, 1280, 720}, backend.bounds);
    }

    @Test
    void windowedResizeKeepsPositionAndChangesSize() {
        FakeBackend backend = new FakeBackend();
        DisplayModeController controller = new DisplayModeController(backend, true);
        controller.setWindowed(800, 600);
        assertArrayEquals(new int[] {100, 80, 800, 600}, backend.bounds);
        assertThrows(IllegalArgumentException.class, () -> controller.setWindowed(0, 600));
    }

    @Test
    void unsupportedExclusiveDegradesToBorderless() {
        FakeBackend backend = new FakeBackend();
        DisplayModeController controller = new DisplayModeController(backend, false);
        assertEquals(DisplayModeController.Mode.BORDERLESS, controller.setExclusive(0, FHD));
        assertEquals(List.of("borderless main"), backend.calls);
    }

    @Test
    void invalidMonitorOrVideoModeIsRejectedBeforeAnyChange() {
        FakeBackend backend = new FakeBackend();
        DisplayModeController controller = new DisplayModeController(backend, true);
        assertThrows(IllegalArgumentException.class, () -> controller.setBorderless(5));
        assertThrows(IllegalArgumentException.class,
                () -> controller.setExclusive(0, new DisplayBackend.VideoMode(640, 480, 60)));
        assertEquals(List.of(), backend.calls);
        assertEquals(DisplayModeController.Mode.WINDOWED, controller.mode());
    }

    @Test
    void lostGlContextIsDetectedAfterSwitch() {
        FakeBackend backend = new FakeBackend() {
            @Override
            public void applyBorderless(Monitor monitor) {
                super.applyBorderless(monitor);
                context = 0L;
            }
        };
        DisplayModeController controller = new DisplayModeController(backend, true);
        assertThrows(IllegalStateException.class, () -> controller.setBorderless(0));
    }

    @Test
    void contextHandleStaysIdenticalAcrossRepeatedSwitches() {
        FakeBackend backend = new FakeBackend();
        DisplayModeController controller = new DisplayModeController(backend, true);
        for (int i = 0; i < 20; i++) {
            controller.setBorderless(0);
            controller.setExclusive(0, FHD);
            controller.setWindowed();
        }
        assertEquals(42L, controller.contextHandle());
        assertEquals(42L, backend.contextHandle());
    }
}
