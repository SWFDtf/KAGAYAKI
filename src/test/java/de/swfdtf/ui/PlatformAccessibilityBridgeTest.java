package de.swfdtf.ui;

import de.swfdtf.core.AccessibilityInputBus;
import de.swfdtf.core.InputManager;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code #1827}: Plattform-Integrationstests der Accessibility-Brücke gegen die headless Referenz-Backends für
 * macOS (NSAccessibility), Windows (UI Automation) und Linux (AT-SPI2). Geprüft werden Rolle ({@code AXRole} bzw.
 * Äquivalent), Wert ({@code AXValue}), Fokus-Ereignisse und Live-Region-Ansagen im jeweiligen Plattform-Vokabular.
 * Native Aufrufe der Betriebssystem-APIs sind nicht Teil des Tests.
 */
class PlatformAccessibilityBridgeTest {

    private record Platform(
            String name,
            Function<NativeAccessibilityBackends.NativeSink, NativeAccessibilityBackends.MappedBackend> factory,
            String buttonRole,
            String sliderRole,
            String checkboxRole,
            String textRole,
            String windowRole,
            String politeValue,
            String assertiveValue
    ) {
        @Override
        public String toString() {
            return name;
        }
    }

    static Stream<Arguments> platforms() {
        return Stream.of(
                Arguments.of(new Platform("macOS/NSAccessibility", NativeAccessibilityBackends.MacOsBackend::new,
                        "AXButton", "AXSlider", "AXCheckBox", "AXStaticText", "AXWindow", "50", "90")),
                Arguments.of(new Platform("Windows/UIA", NativeAccessibilityBackends.WindowsUiaBackend::new,
                        "50000", "50015", "50002", "50020", "50032", "1", "2")),
                Arguments.of(new Platform("Linux/AT-SPI2", NativeAccessibilityBackends.LinuxAtSpiBackend::new,
                        "push button", "slider", "check box", "label", "frame", "polite", "assertive"))
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("platforms")
    void rolesValuesFocusAndLiveRegionsReachThePlatform(Platform platform) {
        NativeAccessibilityBackends.RecordingSink sink = new NativeAccessibilityBackends.RecordingSink();
        NativeAccessibilityBackends.MappedBackend backend = platform.factory().apply(sink);
        AtomicInteger clicks = new AtomicInteger();
        TextButton start = new TextButton("Start", clicks::incrementAndGet);
        Slider volume = new Slider(0.5f, 0.0f, 1.0f, null);
        volume.setId("Lautstärke");
        Checkbox subtitles = new Checkbox("Untertitel");
        TextWidget status = new TextWidget("Bereit");
        VBox root = new VBox();
        root.addChild(start);
        root.addChild(volume);
        root.addChild(subtitles);
        root.addChild(status);
        Screen screen = new Screen("options", 400, true);
        screen.setRoot(root);
        ScreenManager manager = new ScreenManager();
        manager.showScreen(screen);
        screen.layout(1920, 1080);

        PlatformAccessibilityBridge bridge = new PlatformAccessibilityBridge(manager, backend);
        bridge.setLiveRegion(status, PlatformAccessibilityBridge.Politeness.POLITE);
        bridge.sync();

        String role = backend.roleAttribute();
        String value = backend.valueAttribute();
        int startId = bridge.idOf(start);
        int volumeId = bridge.idOf(volume);
        int statusId = bridge.idOf(status);
        assertEquals(5, backend.nodeCount(), "Fenster + 4 Widgets, Layout-Container flachgeklopft");
        assertEquals(platform.buttonRole(), backend.attribute(startId, role));
        assertEquals("Start", backend.attribute(startId, backend.nameAttribute()));
        assertEquals(platform.sliderRole(), backend.attribute(volumeId, role));
        assertEquals("0.5", backend.attribute(volumeId, value));
        assertEquals(platform.checkboxRole(), backend.attribute(bridge.idOf(subtitles), role));
        assertEquals("0", backend.attribute(bridge.idOf(subtitles), value));
        assertEquals(platform.textRole(), backend.attribute(statusId, role));
        int windowId = bridge.tree().get(startId).parentId();
        assertEquals(platform.windowRole(), backend.attribute(windowId, role));
        assertEquals(List.of(startId, volumeId, bridge.idOf(subtitles), statusId),
                bridge.tree().get(windowId).childIds());

        // Fokus-Ereignisse.
        manager.cycleFocus(screen, false);
        bridge.sync();
        List<NativeAccessibilityBackends.PlatformEvent> focus = sink.events(backend.focusEvent());
        assertEquals(1, focus.size());
        assertEquals(startId, focus.get(0).nodeId());
        assertEquals(platform.buttonRole(), focus.get(0).attributes().get(role));

        // Plattform-Aktion "Erhöhen" fokussiert den Slider und ändert den Wert.
        assertTrue(bridge.performAction(volumeId, PlatformAccessibilityBridge.PlatformAction.INCREMENT));
        bridge.sync();
        focus = sink.events(backend.focusEvent());
        assertEquals(2, focus.size());
        assertEquals(volumeId, focus.get(1).nodeId());
        List<NativeAccessibilityBackends.PlatformEvent> changed = sink.events(backend.valueChangedEvent());
        assertEquals(1, changed.size());
        assertEquals("0.55", changed.get(0).attributes().get(value));
        assertEquals("0.55", backend.attribute(volumeId, value));

        // Live-Region und explizite Ansage.
        status.setText("Spielstand gespeichert");
        bridge.sync();
        List<NativeAccessibilityBackends.PlatformEvent> live = sink.events(backend.liveRegionEvent()).stream()
                .filter(e -> e.nodeId() == statusId).toList();
        assertEquals(1, live.size());
        assertEquals("Spielstand gespeichert", live.get(0).attributes().get("text"));
        assertEquals(platform.politeValue(), live.get(0).attributes().get(backend.politenessAttribute()));
        bridge.announce("Kapitel 2", PlatformAccessibilityBridge.Politeness.ASSERTIVE);
        NativeAccessibilityBackends.PlatformEvent announcement = sink.events(backend.announcementEvent()).stream()
                .filter(e -> e.nodeId() == -1).findFirst().orElseThrow();
        assertEquals("Kapitel 2", announcement.attributes().get("text"));
        assertEquals(platform.assertiveValue(), announcement.attributes().get(backend.politenessAttribute()));

        // Unveränderter Baum erzeugt keine Ereignisse.
        int eventsBefore = sink.events().size();
        bridge.sync();
        assertEquals(eventsBefore, sink.events().size());

        // Drücken über den AccessibilityInputBus (Welle 8): Fokus auf "Start", CONFIRM als Tap.
        AccessibilityInputBus bus = new AccessibilityInputBus();
        bridge.setInputBus(bus);
        assertTrue(bridge.performAction(startId, PlatformAccessibilityBridge.PlatformAction.PRESS));
        assertEquals(start, manager.getFocusedNode());
        InputManager input = new InputManager();
        input.beginFrame();
        bus.pump(input);
        assertEquals(AccessibilityInputBus.VirtualAction.CONFIRM, bus.history().get(0).action());
        assertTrue(bus.isHeld(AccessibilityInputBus.VirtualAction.CONFIRM));
        manager.update(1.0 / 60.0, input);
        assertEquals(1, clicks.get(), "CONFIRM aktiviert den fokussierten Button");

        // Entfernen meldet nodeRemoved und leert den Plattform-Baum.
        manager.hideScreenImmediate("options");
        bridge.sync();
        assertEquals(0, backend.nodeCount());
        assertNull(backend.attribute(startId, role));
        assertFalse(bridge.performAction(startId, PlatformAccessibilityBridge.PlatformAction.FOCUS));
    }
}
