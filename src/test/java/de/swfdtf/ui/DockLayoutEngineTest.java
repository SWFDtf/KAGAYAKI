package de.swfdtf.ui;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * P0-Welle 23 ({@code #1222}): binärer BSP-Docking-Tree mit JSON-Serialisierung und stufenlosen Splittern.
 */
class DockLayoutEngineTest {

    @TempDir
    Path tmp;

    @Test
    void fiveLevelTreeSurvivesHundredResizesWithoutOverlapAndRestoresPixelExactly() throws Exception {
        DockLayoutEngine engine = new DockLayoutEngine(buildNested(5));
        assertEquals(5, engine.root().depth());
        SplittableRandom rnd = new SplittableRandom(1222);
        List<String> splitIds = new ArrayList<>(engine.layout(1920, 1080).splits().keySet());
        int lastW = 0;
        int lastH = 0;
        for (int event = 0; event < 100; event++) {
            lastW = 320 + rnd.nextInt(3520);
            lastH = 240 + rnd.nextInt(1920);
            if (event % 10 == 5) {
                lastW = 60 + rnd.nextInt(200);
                lastH = 40 + rnd.nextInt(120);
            }
            DockLayoutEngine.Layout layout = engine.layout(lastW, lastH);
            assertNoOverlapAndFullCoverage(layout);
            if (event % 3 == 0) {
                String split = splitIds.get(rnd.nextInt(splitIds.size()));
                engine.dragSplitter(split, rnd.nextDouble(-300, 300));
                assertNoOverlapAndFullCoverage(engine.layout(lastW, lastH));
            }
        }
        DockLayoutEngine.Layout before = engine.layout(lastW, lastH);

        Path file = tmp.resolve("studio-layout.json");
        Files.writeString(file, engine.toJson(), StandardCharsets.UTF_8);
        DockLayoutEngine restored = DockLayoutEngine.fromJson(Files.readString(file, StandardCharsets.UTF_8));
        DockLayoutEngine.Layout after = restored.layout(lastW, lastH);
        assertEquals(before, after, "nach Neustart pixelgenau identisch");
        assertEquals(engine.toJson(), restored.toJson());
        for (int[] size : new int[][] {{1920, 1080}, {2560, 1440}, {800, 600}}) {
            assertEquals(engine.layout(size[0], size[1]), restored.layout(size[0], size[1]));
        }
    }

    @Test
    void splitterHandlesAreDraggableAndClampedToMinimumSizes() {
        TabWellNode left = new TabWellNode("left", List.of("FLOW_GRAPH"), 0);
        TabWellNode right = new TabWellNode("right", List.of("CONSOLE", "LINTER"), 1);
        DockLayoutEngine engine = new DockLayoutEngine(
                new SplitNode("root", SplitNode.Orientation.HORIZONTAL, 0.5, left, right));
        DockLayoutEngine.Layout l = engine.layout(1004, 600);
        assertEquals(new DockLayoutEngine.PixelRect(0, 0, 500, 600), l.wells().get("left"));
        assertEquals(new DockLayoutEngine.PixelRect(500, 0, 4, 600), l.splitters().get("root"));
        assertEquals("root", engine.hitTestSplitter(502, 300).orElseThrow());
        assertTrue(engine.hitTestSplitter(10, 10).isEmpty());

        engine.dragSplitter("root", 123.5);
        assertEquals(623.5 / 1000.0, engine.root() instanceof SplitNode s ? s.ratio() : -1, 1e-12);
        engine.dragSplitter("root", 10_000);
        DockLayoutEngine.Layout clamped = engine.layout(1004, 600);
        assertEquals(TabWellNode.MIN_WIDTH, clamped.wells().get("right").width());

        assertEquals("CONSOLE", ((TabWellNode) engine.find("right").orElseThrow()).tabs().get(0));
        assertEquals("LINTER", ((TabWellNode) engine.find("right").orElseThrow()).activeTab());
    }

    @Test
    void dockingAndRemovingPanelsRestructuresTheTree() {
        DockLayoutEngine engine = new DockLayoutEngine(new TabWellNode("main", List.of("EDITOR"), 0));
        String bottom = engine.dock("CONSOLE", "main", DockLayoutEngine.DockSide.BOTTOM);
        String left = engine.dock("FLOW_GRAPH", "main", DockLayoutEngine.DockSide.LEFT);
        engine.dock("LINTER", bottom, DockLayoutEngine.DockSide.CENTER);
        assertEquals(2, engine.root().depth());
        DockLayoutEngine.Layout layout = engine.layout(1280, 720);
        assertNoOverlapAndFullCoverage(layout);
        assertTrue(layout.wells().get(left).x() < layout.wells().get("main").x());
        assertTrue(layout.wells().get(bottom).y() > layout.wells().get("main").y());

        assertTrue(engine.removePanel("FLOW_GRAPH"));
        assertTrue(engine.find(left).isEmpty(), "leerer Container wird eingeklappt");
        assertEquals(1, engine.root().depth());
        assertFalse(engine.removePanel("UNBEKANNT"));
        DockLayoutEngine restored = DockLayoutEngine.fromJson(engine.toJson());
        assertEquals(engine.layout(1280, 720), restored.layout(1280, 720));
    }

    static DockNode buildNested(int depth) {
        int[] counter = {0};
        return build(depth, counter);
    }

    private static DockNode build(int depth, int[] counter) {
        int n = counter[0]++;
        if (depth == 0) {
            return new TabWellNode("well-" + n, List.of("panel-" + n + "-a", "panel-" + n + "-b"), n % 2);
        }
        SplitNode.Orientation o = depth % 2 == 0 ? SplitNode.Orientation.VERTICAL : SplitNode.Orientation.HORIZONTAL;
        DockNode first = build(depth - 1, counter);
        DockNode second = n % 3 == 0 ? new TabWellNode("leaf-" + n, List.of("tool-" + n), 0)
                : build(depth - 1, counter);
        return new SplitNode("split-" + n, o, 0.2 + (n % 7) * 0.1, first, second);
    }

    static void assertNoOverlapAndFullCoverage(DockLayoutEngine.Layout layout) {
        List<DockLayoutEngine.PixelRect> rects = new ArrayList<>(layout.wells().values());
        rects.addAll(layout.splitters().values());
        long area = 0;
        for (int i = 0; i < rects.size(); i++) {
            DockLayoutEngine.PixelRect a = rects.get(i);
            assertTrue(a.width() >= 0 && a.height() >= 0, "negative Größe " + a);
            assertTrue(a.x() >= 0 && a.y() >= 0 && a.x() + a.width() <= layout.width()
                    && a.y() + a.height() <= layout.height(), "außerhalb " + a);
            area += a.area();
            for (int j = i + 1; j < rects.size(); j++) {
                assertFalse(a.overlaps(rects.get(j)), "Überlappung " + a + " / " + rects.get(j));
            }
        }
        assertEquals((long) layout.width() * layout.height(), area, "lückenlose Überdeckung");
    }
}
