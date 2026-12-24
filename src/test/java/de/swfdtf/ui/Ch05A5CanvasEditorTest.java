package de.swfdtf.ui;

import de.swfdtf.math.CubicBezierLut;
import de.swfdtf.math.Rect2f;
import de.swfdtf.math.Transform2D;
import de.swfdtf.parser.VJavaParser;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Ch05A5CanvasEditorTest {

    @Test
    void skillTreeCullsSearchesPansZoomsAndLightsPrerequisites() {
        SkillTreeCanvasWidget tree = new SkillTreeCanvasWidget();
        tree.addNode(new SkillTreeCanvasWidget.Node("a", "Grundlagen", 0, 0, true));
        tree.addNode(new SkillTreeCanvasWidget.Node("b", "Feuer", 300, 0, false));
        tree.addNode(new SkillTreeCanvasWidget.Node("c", "Feuerball", 600, 0, false));
        tree.addNode(new SkillTreeCanvasWidget.Node("z", "Weit weg", 90000, 90000, false));
        tree.addEdge("a", "b");
        tree.addEdge("b", "c");
        tree.layout(new Rect2f(0, 0, 800, 600));
        tree.render(null, null, null, 0.0);
        assertEquals(3, tree.drawnNodes() + 1);
        assertEquals("z", tree.search("weit").orElseThrow().id());
        for (int i = 0; i < 180; i++) {
            tree.update(1.0 / 60.0);
        }
        assertEquals(90000, tree.centerX(), 1.0);
        tree.search("Feuerball");
        assertEquals(2, tree.prerequisitePath().size());
        tree.setView(0, 0, 1);
        tree.dispatchMouseDown(100, 100, 0);
        tree.dispatchMouseMove(50, 100);
        tree.dispatchMouseUp(50, 100, 0);
        assertEquals(50, tree.centerX(), 0.01);
        tree.dispatchMouseScroll(400, 300, 2);
        assertTrue(tree.zoom() > 1.2f);
        assertEquals(50, tree.centerX(), 0.01);
        Rect2f mini = tree.minimapBounds();
        tree.dispatchMouseDown(mini.right() - 2, mini.bottom() - 2, 0);
        for (int i = 0; i < 180; i++) {
            tree.update(1.0 / 60.0);
        }
        assertTrue(tree.centerX() > 10000);
    }

    @Test
    void draggingPlayheadOverThousandKeyframesUpdatesPreviewImmediately() {
        SceneTimeline timeline = new SceneTimeline();
        for (int t = 0; t < 10; t++) {
            SceneTimeline.Track track =
                    timeline.addTrack(SceneTimeline.TrackKind.values()[0], "obj" + t, "xpos");
            for (int k = 0; k < 100; k++) {
                track.add(k * 0.1, k);
            }
        }
        TimelineScrubberWidget widget = new TimelineScrubberWidget(timeline, 10.0);
        widget.layout(new Rect2f(0, 0, 1120, 260));
        List<Map<String, Transform2D>> previews = new ArrayList<>();
        widget.setPreview((time, values) -> previews.add(values));
        widget.dispatchMouseDown(widget.toX(1.0), 5, 0);
        long worst = 0;
        for (int i = 0; i < 200; i++) {
            int before = previews.size();
            long start = System.nanoTime();
            widget.dispatchMouseMove(120 + i * 5, 5);
            worst = Math.max(worst, System.nanoTime() - start);
            assertEquals(before + 1, previews.size(), "Vorschau im selben Ereignis");
        }
        assertEquals(10, previews.get(previews.size() - 1).size());
        widget.dispatchMouseMove(widget.toX(5.0) + 3, 5);
        assertEquals(5.0, widget.playhead(), 1.0e-9, "rastet am Keyframe ein");
        widget.dispatchMouseUp(0, 0, 0);
        widget.setLoop(2.0, 4.0);
        widget.seek(3.9);
        widget.setPlaying(true);
        widget.update(0.2);
        assertEquals(2.1, widget.playhead(), 1.0e-6);
        System.out.println("#1916 längstes Maus-Ereignis: " + worst + " ns");
        if (Ch05A5Timing.enforce("#1916")) {
            assertTrue(worst < 16_000_000, "ns " + worst);
        }
    }

    @Test
    void exportedBezierRoundTripsThroughVjavaKeyframes() {
        EasingCurveEditorWidget editor = new EasingCurveEditorWidget();
        editor.layout(new Rect2f(0, 0, 360, 432));
        float[] handle = editor.handlePosition(0);
        editor.dispatchMouseDown(handle[0], handle[1], 0);
        editor.dispatchMouseMove(handle[0] + 33.333f, handle[1] - 71.7f);
        editor.dispatchMouseUp(0, 0, 0);
        StringBuilder copied = new StringBuilder();
        editor.setClipboard(copied::append);
        editor.copy();
        assertEquals(editor.export(), copied.toString());
        String source = "screen demo():\n    vbox:\n        keyframes \"k\":\n            duration 1.0\n"
                + "            easing \"" + copied + "\"\n            0%:\n                opacity 0\n"
                + "            100%:\n                opacity 1\n";
        Screen screen = ScreenAstBuilder.build(
                VJavaParser.parse(Path.of("demo.vjava"), source).screens().get(0), null, a -> {
                });
        float[] p = editor.controlPoints();
        CubicBezierLut expected = new CubicBezierLut(p[0], p[1], p[2], p[3]);
        UiNode box = screen.getRoot().getChildren().get(0);
        screen.update(0.3);
        assertEquals(expected.evaluate(0.3), box.getAlpha(), 0.002);
        String[] numbers = copied.substring("cubic-bezier(".length(), copied.length() - 1).split(", ");
        for (int i = 0; i < 4; i++) {
            assertEquals(Float.floatToIntBits(p[i]), Float.floatToIntBits(Float.parseFloat(numbers[i])));
        }
        editor.setControlPoints(0.0001f, 0, 1, 1);
        assertEquals("cubic-bezier(0, 0, 1, 1)", editor.export());
        assertArrayEquals(new float[] {0, 0, 1, 1}, editor.controlPoints());
        editor.setSpring(0.8, 0.3);
        assertEquals("spring(0.8, 0.3)", editor.export());
        editor.update(0.1);
        assertTrue(editor.previewProgress() > 0.0);
    }
}
