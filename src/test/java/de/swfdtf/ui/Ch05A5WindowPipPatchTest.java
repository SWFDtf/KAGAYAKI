package de.swfdtf.ui;

import de.swfdtf.graphics.VideoPlayer;
import de.swfdtf.math.Rect2f;
import org.junit.jupiter.api.Test;

import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Ch05A5WindowPipPatchTest {

    @Test
    void closingDetachedWindowDocksPanelBackWithoutResidue() {
        SimulatedGlWindowBackend backend = new SimulatedGlWindowBackend(List.of(
                new NativeWindowBackend.MonitorDescriptor(0, "a", 0, 0, 1920, 1080, 1, 1),
                new NativeWindowBackend.MonitorDescriptor(1, "b", 1920, 0, 1920, 1080, 1, 1)));
        DockLayoutEngine dock = new DockLayoutEngine(new TabWellNode("well", List.of("inspector", "codex"), 0));
        MultiMonitorWindowManager windows = new MultiMonitorWindowManager(backend, "Studio", 1280, 720);
        DetachedWindowManager manager = new DetachedWindowManager(backend, windows, dock);
        int before = backend.openWindows().size();
        assertFalse(manager.dragOut("codex", 100, 100, 0, 0, 1280, 720));
        assertTrue(manager.dragOut("codex", 2500, 300, 0, 0, 1280, 720));
        assertEquals(1, windows.undockedWindows().get(0).monitorIndex());
        assertTrue(dock.wellOf("codex").isEmpty());
        assertEquals(List.of(), manager.poll());
        backend.requestClose(windows.undockedWindows().get(0).window());
        assertEquals(List.of("codex"), manager.poll());
        assertEquals("well", dock.wellOf("codex").orElseThrow().id());
        assertTrue(windows.undockedWindows().isEmpty());
        assertEquals(before, backend.openWindows().size());
        windows.dispose();
    }

    private static SignLanguagePipWidget.Clip clip(double offset) {
        return SignLanguagePipWidget.Clip.decode(new VideoPlayer.ProceduralTestFrameSource(32, 40, 10.0, 100), 100,
                Map.of("l1", new SignLanguagePipWidget.Cue(offset, offset + 2),
                        "l2", new SignLanguagePipWidget.Cue(offset + 3, offset + 5)));
    }

    @Test
    void skipAndLanguageChangeJumpToTheMatchingTimestamp() {
        SignLanguagePipWidget pip = new SignLanguagePipWidget(new Rect2f(0, 0, 1280, 720));
        pip.addClip("dgs", clip(0));
        pip.addClip("asl", clip(4));
        pip.showLine("l1");
        assertEquals(0, pip.frameIndex());
        pip.update(1.0);
        assertEquals(10, pip.frameIndex());
        pip.showLine("l2");
        assertEquals(30, pip.frameIndex());
        pip.update(1.0);
        pip.setLanguage("asl");
        assertEquals(80, pip.frameIndex());
        pip.showLine("l1");
        assertEquals(40, pip.frameIndex());
        pip.update(30);
        assertEquals(59, pip.frameIndex());
        for (int i = 0; i < 600; i++) {
            pip.showLine("l2");
        }
        assertEquals(70, pip.frameIndex());
    }

    @Test
    void pipDragsScalesAndSpringsBackIntoTheScreen() {
        SignLanguagePipWidget pip = new SignLanguagePipWidget(new Rect2f(0, 0, 1280, 720));
        pip.addClip("dgs", clip(0));
        Rect2f start = pip.getBounds();
        pip.dispatchMouseDown(start.x() + 10, start.y() + 10, 0);
        pip.dispatchMouseMove(-200, 10);
        assertTrue(pip.getBounds().x() < 0 && pip.getBounds().x() > -210, "Gummiband");
        pip.dispatchMouseUp(-200, 10, 0);
        for (int i = 0; i < 120; i++) {
            pip.update(1.0 / 60.0);
        }
        assertEquals(0, pip.getBounds().x(), 0.01);
        Rect2f b = pip.getBounds();
        pip.dispatchMouseDown(b.right() - 4, b.bottom() - 4, 0);
        pip.dispatchMouseMove(b.right() + 96, b.bottom());
        pip.dispatchMouseUp(0, 0, 0);
        assertEquals(b.width() + 100, pip.getBounds().width(), 0.5);
    }

    @Test
    void patchesArriveWithinSixteenMillisecondsWithoutRebuild() throws Exception {
        VBox root = new VBox();
        TextWidget child = new TextWidget("x");
        child.setId("title");
        root.addChild(child);
        root.setId("root");
        root.setThemeStyle(Map.of("background", "var(--bg)"));
        UiThemeTokenSheet themes = new UiThemeTokenSheet();
        themes.defineTheme("default", null, Map.of("--bg", "#000000"));
        themes.attach(root);
        root.layout(new Rect2f(0, 0, 200, 200));
        Object wake = new Object();
        try (UiStyleHotPatchBridge bridge = new UiStyleHotPatchBridge(() -> {
            synchronized (wake) {
                wake.notifyAll();
            }
        }); UiStyleHotPatchBridge.Client client = new UiStyleHotPatchBridge.Client(bridge.port(), bridge.key())) {
            long worst = 0;
            for (int i = 0; i < 50; i++) {
                long start = System.nanoTime();
                client.send("title", "padding", Integer.toString(i));
                int applied = 0;
                while (applied == 0 && System.nanoTime() - start < 2_000_000_000L) {
                    synchronized (wake) {
                        wake.wait(1);
                    }
                    applied = bridge.applyPending(root, themes);
                }
                assertEquals(1, applied);
                if (i > 4) {
                    worst = Math.max(worst, System.nanoTime() - start);
                }
            }
            client.send("", "--bg", "#ff0000");
            client.send("root", "spacing", "12");
            client.send("missing", "padding", "1");
            client.send("title", "width", "abc");
            int applied = 0;
            for (long start = System.nanoTime(); applied < 2 && System.nanoTime() - start < 2_000_000_000L;) {
                applied += bridge.applyPending(root, themes);
                Thread.sleep(2);
            }
            assertEquals(2, applied);
            assertEquals("#ff0000", root.getBackgroundColorHex());
            assertSame(child, root.getChildren().get(0));
            System.out.println("#1937 schlechteste Latenz bis angewandt: " + worst + " ns");
            if (Ch05A5Timing.enforce("#1937")) {
                assertTrue(worst < 16_000_000, "ns " + worst);
            }
            try (Socket intruder = new Socket("127.0.0.1", bridge.port())) {
                intruder.getOutputStream().write("falsch\ntitle\tpadding\t9\n".getBytes(StandardCharsets.UTF_8));
            }
        }
    }
}
