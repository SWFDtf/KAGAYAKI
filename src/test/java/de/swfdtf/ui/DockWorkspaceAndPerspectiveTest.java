package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;
import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

import java.lang.management.ManagementFactory;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Drop-Zonen-Docking ({@code #1230}) und Perspektiven-Umschalter ({@code #1231}). */
class DockWorkspaceAndPerspectiveTest {

    private static final int LEFT = GLFW.GLFW_MOUSE_BUTTON_LEFT;

    private static DockWorkspace workspace(int width) {
        DockWorkspace workspace = new DockWorkspace(new DockLayoutEngine(new SplitNode("root",
                SplitNode.Orientation.VERTICAL, 0.5, new TabWellNode("target", List.of("scene"), 0),
                new TabWellNode("source", List.of("console", "log"), 0))));
        workspace.layout(new Rect2f(0.0f, 0.0f, width, 804.0f));
        return workspace;
    }

    private static Rect2f dragToEast(DockWorkspace workspace) {
        Rect2f header = workspace.headerBounds("log");
        Rect2f zone = workspace.zoneBounds("target", DockLayoutEngine.DockSide.RIGHT);
        float x = zone.x() + zone.width() * 0.5f;
        float y = zone.y() + zone.height() * 0.5f;
        assertTrue(workspace.dispatchMouseDown(header.x() + 5.0f, header.y() + 5.0f, LEFT));
        workspace.dispatchMouseMove(x, y);
        assertTrue(workspace.isOverlayVisible());
        Rect2f preview = workspace.previewBounds().orElseThrow();
        assertTrue(workspace.dispatchMouseUp(x, y, LEFT));
        assertFalse(workspace.isOverlayVisible());
        return preview;
    }

    @Test
    void eastDropSplitsSeventyThirtyExactlyAsPreviewed() {
        DockWorkspace workspace = workspace(1004);
        Rect2f preview = dragToEast(workspace);
        String docked = workspace.dock().wellOf("log").orElseThrow().id();
        assertEquals(700.0f, workspace.wellBounds("target").width());
        assertEquals(300.0f, workspace.wellBounds(docked).width());
        assertEquals(704.0f, workspace.wellBounds(docked).x());
        assertEquals(preview, workspace.wellBounds(docked));
    }

    @Test
    void storedMinimumWidthWinsOverThirtyPercent() {
        DockWorkspace workspace = workspace(1004);
        workspace.setMinimumSize("log", 450, 0);
        Rect2f preview = dragToEast(workspace);
        String docked = workspace.dock().wellOf("log").orElseThrow().id();
        assertEquals(550.0f, workspace.wellBounds("target").width());
        assertEquals(450.0f, workspace.wellBounds(docked).width());
        assertEquals(preview, workspace.wellBounds(docked));
    }

    @Test
    void centerZoneAddsTabAndDropOutsideZonesChangesNothing() {
        DockWorkspace workspace = workspace(1004);
        Rect2f header = workspace.headerBounds("log");
        workspace.dispatchMouseDown(header.x() + 5.0f, header.y() + 5.0f, LEFT);
        String before = workspace.dock().toJson();
        workspace.dispatchMouseMove(20.0f, 100.0f);
        workspace.dispatchMouseUp(20.0f, 100.0f, LEFT);
        assertEquals(before, workspace.dock().toJson());

        Rect2f zone = workspace.zoneBounds("target", DockLayoutEngine.DockSide.CENTER);
        header = workspace.headerBounds("log");
        workspace.dispatchMouseDown(header.x() + 5.0f, header.y() + 5.0f, LEFT);
        workspace.dispatchMouseMove(zone.x() + 3.0f, zone.y() + 3.0f);
        workspace.dispatchMouseUp(zone.x() + 3.0f, zone.y() + 3.0f, LEFT);
        assertEquals(List.of("scene", "log"), ((TabWellNode) workspace.dock().find("target").orElseThrow()).tabs());
    }

    @Test
    void switchingRestoresLastGeometryUnderSixteenMillis() {
        StudioPerspectiveManager manager = new StudioPerspectiveManager();
        manager.layout(new Rect2f(0.0f, 0.0f, 1600.0f, 900.0f));
        AtomicReference<StudioPerspectiveManager.WindowGeometry> window =
                new AtomicReference<>(new StudioPerspectiveManager.WindowGeometry(10, 10, 1600, 900));
        manager.setWindowAccess(window::get, window::set);

        manager.workspace().dock().layout(1600, 870);
        manager.workspace().dock().dragSplitter("root", 137.0);
        manager.workspace().dock().dock("preview", "left", DockLayoutEngine.DockSide.BOTTOM);
        manager.workspace().layout(manager.workspace().getBounds());
        String story = manager.workspace().dock().toJson();
        Rect2f storyPreview = manager.workspace().headerBounds("preview");

        assertTrue(manager.dispatchKeyPressed(GLFW.GLFW_KEY_3, GLFW.GLFW_MOD_CONTROL));
        assertEquals(StudioPerspectiveManager.Perspective.DEBUGGER, manager.current());
        assertEquals(List.of("variables"), manager.activeSidebars());
        assertTrue(manager.toolPalette().contains("breakpoint"));
        window.set(new StudioPerspectiveManager.WindowGeometry(50, 60, 1200, 800));
        manager.workspace().dock().dragSplitter("root", -60.0);
        String debugger = manager.workspace().dock().toJson();

        TextButton button = manager.button(StudioPerspectiveManager.Perspective.STORY);
        Rect2f b = button.getBounds();
        manager.dispatchMouseDown(b.x() + 5.0f, b.y() + 5.0f, LEFT);
        manager.dispatchMouseUp(b.x() + 5.0f, b.y() + 5.0f, LEFT);
        assertEquals(StudioPerspectiveManager.Perspective.STORY, manager.current());
        assertEquals(story, manager.workspace().dock().toJson());
        assertEquals(storyPreview, manager.workspace().headerBounds("preview"));
        assertEquals(new StudioPerspectiveManager.WindowGeometry(10, 10, 1600, 900), window.get());

        manager.switchTo(StudioPerspectiveManager.Perspective.DEBUGGER);
        assertEquals(debugger, manager.workspace().dock().toJson());
        assertEquals(new StudioPerspectiveManager.WindowGeometry(50, 60, 1200, 800), window.get());

        StudioPerspectiveManager restarted = new StudioPerspectiveManager();
        restarted.layout(new Rect2f(0.0f, 0.0f, 1600.0f, 900.0f));
        long coldStart = System.nanoTime();
        restarted.restore(manager.toJson());
        long cold = System.nanoTime() - coldStart;
        assertEquals(debugger, restarted.workspace().dock().toJson());
        restarted.switchTo(StudioPerspectiveManager.Perspective.STORY);
        assertEquals(story, restarted.workspace().dock().toJson());

        long best = Long.MAX_VALUE;
        for (int i = 0; i < 50; i++) {
            long start = System.nanoTime();
            manager.switchTo(StudioPerspectiveManager.Perspective.STORY);
            manager.switchTo(StudioPerspectiveManager.Perspective.DEBUGGER);
            best = Math.min(best, (System.nanoTime() - start) / 2);
        }
        int cores = Runtime.getRuntime().availableProcessors();
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        System.out.println("#1231 Perspektivwechsel best=" + best + " ns, Wiederherstellen aus JSON=" + cold
                + " ns, Load " + load);
        if (cores >= 8 && load >= 0 && load < cores * 0.5) {
            assertTrue(best < 16_000_000L, "Wechsel zu langsam: " + best + " ns");
        }
    }
}
