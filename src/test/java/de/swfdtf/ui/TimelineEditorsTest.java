package de.swfdtf.ui;

import de.swfdtf.graphics.ATLTransform;
import de.swfdtf.math.Rect2f;
import de.swfdtf.math.Transform2D;
import de.swfdtf.math.Vec2f;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.parser.VJavaParser;
import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

import java.lang.management.ManagementFactory;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Dope-Sheet ({@code #1233}) und Bezier-Kurven-Editor ({@code #1234}). */
class TimelineEditorsTest {

    private static final int LEFT = GLFW.GLFW_MOUSE_BUTTON_LEFT;

    @Test
    void boxSelectAndMoveFiftyKeyframesWithLiveScrubPreview() {
        SceneTimeline timeline = new SceneTimeline();
        List<SceneTimeline.Track> tracks = List.of(
                timeline.addTrack(SceneTimeline.TrackKind.CHARACTER, "eve", "xpos"),
                timeline.addTrack(SceneTimeline.TrackKind.CAMERA, "camera", "zoom"),
                timeline.addTrack(SceneTimeline.TrackKind.AUDIO, "bgm", null),
                timeline.addTrack(SceneTimeline.TrackKind.LIGHT, "lamp", "alpha"),
                timeline.addTrack(SceneTimeline.TrackKind.SAY, "say", null));
        List<SceneTimeline.Keyframe> keys = new ArrayList<>();
        for (SceneTimeline.Track track : tracks) {
            for (int i = 0; i < 10; i++) {
                keys.add(track.add(i * 0.5, i / 10.0f));
            }
        }
        DopeSheetView sheet = new DopeSheetView(timeline);
        sheet.layout(new Rect2f(0.0f, 0.0f, 1200.0f, 300.0f));

        sheet.dispatchMouseDown(5.0f, DopeSheetView.RULER_HEIGHT + 1.0f, LEFT);
        sheet.dispatchMouseMove(1100.0f, 250.0f);
        sheet.dispatchMouseUp(1100.0f, 250.0f, LEFT);
        assertEquals(50, sheet.selection().size());

        sheet.dispatchMouseDown(sheet.keyX(1.0), 5.0f, LEFT);
        sheet.dispatchMouseUp(sheet.keyX(1.0), 5.0f, LEFT);
        assertEquals(1.0, sheet.playhead(), 1e-6);
        assertEquals(0.2f, sheet.preview().get("eve").getXpos(), 1e-6f);

        float grabX = sheet.keyX(0.0);
        sheet.dispatchMouseDown(grabX, sheet.rowY(0), LEFT);
        long[] frames = new long[120];
        for (int i = 0; i < frames.length; i++) {
            long start = System.nanoTime();
            sheet.dispatchMouseMove(grabX + i + 1, sheet.rowY(0));
            sheet.layout(sheet.getBounds());
            sheet.update(1.0 / 60.0);
            sheet.render(null, null, null, i / 60.0);
            frames[i] = System.nanoTime() - start;
        }
        // Während des Ziehens (ohne Loslassen) folgt die Vorschau bereits.
        assertEquals(0.0f, sheet.preview().get("eve").getXpos(), 1e-6f);
        sheet.dispatchMouseUp(grabX + 120.0f, sheet.rowY(0), LEFT);
        for (int i = 0; i < keys.size(); i++) {
            assertEquals((i % 10) * 0.5 + 1.2, keys.get(i).time(), 1e-5);
        }

        Arrays.sort(frames);
        long worst = frames[frames.length - 1];
        System.out.println("#1233 CPU je Ziehframe (50 Keys): median=" + frames[frames.length / 2]
                + " ns, max=" + worst + " ns");
        int cores = Runtime.getRuntime().availableProcessors();
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        if (cores >= 8 && load >= 0 && load < cores * 0.5) {
            assertTrue(frames[frames.length / 2] < 16_666_667L);
        }
    }

    private static SceneTimeline curveTimeline() {
        SceneTimeline timeline = new SceneTimeline();
        String[] properties = {"xpos", "ypos", "zoom", "alpha", "rotate"};
        float[][] values = {{0, 400, 100}, {10, 200, 50}, {1, 2, 1.5f}, {0, 1, 0.5f}, {0, 90, 45}};
        for (int i = 0; i < properties.length; i++) {
            SceneTimeline.Track track = timeline.addTrack(SceneTimeline.TrackKind.CHARACTER, "eve", properties[i]);
            track.add(0.0, values[i][0]);
            track.add(1.0, values[i][1]);
            track.add(2.0, values[i][2]);
        }
        return timeline;
    }

    @Test
    void handleDragUpdatesEvaluatorLiveAndExportMatchesExactly() {
        SceneTimeline timeline = curveTimeline();
        SceneTimelineEvaluator evaluator = new SceneTimelineEvaluator(timeline);
        BezierCurveEditor editor = new BezierCurveEditor(timeline);
        editor.layout(new Rect2f(0.0f, 0.0f, 800.0f, 400.0f));

        for (SceneTimeline.Track track : timeline.tracks()) {
            editor.select(track);
            for (int segment = 0; segment < 2; segment++) {
                for (int handle = 1; handle <= 2; handle++) {
                    float before = evaluator.sample(track, segment + 0.5);
                    Vec2f grip = editor.handlePosition(segment, handle);
                    float toX = grip.x() + (handle == 1 ? 61.0f : -47.0f);
                    float toY = grip.y() + (handle == 1 ? -3.0f : 2.0f);
                    assertTrue(editor.dispatchMouseDown(grip.x(), grip.y(), LEFT), track.property());
                    editor.dispatchMouseMove(toX, toY);
                    assertNotEquals(before, evaluator.sample(track, segment + 0.5), "live vor dem Loslassen");
                    editor.dispatchMouseUp(toX, toY, LEFT);
                }
            }
        }

        String atl = evaluator.exportAtl("eve_move", "eve");
        VJavaAst.TransformDef transform = VJavaParser.parse(Path.of("curves.vjava"), atl).transforms().get(0);
        List<VJavaAst.AtlStep> blocks = transform.steps().get(0).children();
        assertEquals(5, blocks.size());
        for (int i = 0; i < blocks.size(); i++) {
            List<VJavaAst.AtlStep> warps = blocks.get(i).children().stream()
                    .filter(s -> "interpolate".equals(s.kind())).toList();
            assertEquals(2, warps.size());
            for (int segment = 0; segment < 2; segment++) {
                SceneTimeline.Keyframe key = timeline.tracks().get(i).keys().get(segment);
                String ease = warps.get(segment).easeName();
                String[] p = ease.substring(ease.indexOf('(') + 1, ease.indexOf(')')).split(",");
                assertEquals(key.x1(), Float.parseFloat(p[0]));
                assertEquals(key.y1(), Float.parseFloat(p[1]));
                assertEquals(key.x2(), Float.parseFloat(p[2]));
                assertEquals(key.y2(), Float.parseFloat(p[3]));
            }
        }

        ATLTransform runtime = ATLTransform.fromAst(transform);
        for (int step = 0; step <= 128; step++) {
            double time = step / 64.0;
            Transform2D expected = new Transform2D();
            Transform2D actual = new Transform2D();
            evaluator.apply("eve", time, expected);
            runtime.reset();
            runtime.update(time, actual);
            // Im ersten Segment bitgleich; danach nur Rundung der ATL-Restzeitrechnung.
            float tolerance = time < 1.0 ? 0.0f : 1e-3f;
            assertEquals(expected.getXpos(), actual.getXpos(), tolerance, "xpos @" + time);
            assertEquals(expected.getYpos(), actual.getYpos(), tolerance, "ypos @" + time);
            assertEquals(expected.getZoom(), actual.getZoom(), tolerance, "zoom @" + time);
            assertEquals(expected.getAlpha(), actual.getAlpha(), tolerance, "alpha @" + time);
            assertEquals(expected.getRotate(), actual.getRotate(), tolerance, "rotate @" + time);
        }
    }

    @Test
    void hermiteHandlesKeepThirdsAndOnlyChangeSlope() {
        SceneTimeline timeline = curveTimeline();
        BezierCurveEditor editor = new BezierCurveEditor(timeline);
        editor.layout(new Rect2f(0.0f, 0.0f, 800.0f, 400.0f));
        SceneTimeline.Track xpos = timeline.tracks().get(0);
        editor.select(xpos);
        editor.setHermite(true);
        Vec2f grip = editor.handlePosition(0, 1);
        editor.dispatchMouseDown(grip.x(), grip.y(), LEFT);
        editor.dispatchMouseMove(grip.x() + 90.0f, grip.y() - 40.0f);
        editor.dispatchMouseUp(grip.x() + 90.0f, grip.y() - 40.0f, LEFT);
        SceneTimeline.Keyframe key = xpos.keys().get(0);
        assertEquals(1.0f / 3.0f, key.x1());
        assertEquals(2.0f / 3.0f, key.x2());
        assertNotEquals(1.0f / 3.0f, key.y1());
    }
}
