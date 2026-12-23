package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Tests zu {@code #1315} und {@code #1336}. */
class Ch02TimelineToolsTest {

    @Test
    void draggingPoseToSecondFourPointFiveCreatesShowAndTransformKeyframes() {
        SceneTimeline timeline = new SceneTimeline();
        DopeSheetView sheet = new DopeSheetView(timeline);
        PoseLibraryPanel panel = new PoseLibraryPanel(timeline, sheet);
        DragItem item = panel.addPose(new PoseLibraryPanel.Pose("froh", "eva", "happy", "school",
                640f, 120f, 1.5f, 5f, 0.8f, "#ff8800"));
        panel.layout(new Rect2f(0, 0, 1000, 400));

        Rect2f from = item.getBounds();
        panel.dispatchMouseDown(from.centerX(), from.centerY(), 0);
        float x = sheet.keyX(4.5);
        float y = sheet.rowY(0);
        panel.dispatchMouseMove(x, y);
        panel.dispatchMouseUp(x, y, 0);

        List<String> keys = timeline.tracks().stream().flatMap(t -> t.keys().stream()
                .map(k -> t.target() + "|" + t.property() + "|" + k.time() + "|" + k.value())).toList();
        assertEquals(List.of("show eva happy school tint \"#ff8800\"|null|4.5|0.0", "eva|xpos|4.5|640.0",
                "eva|ypos|4.5|120.0", "eva|zoom|4.5|1.5", "eva|rotate|4.5|5.0", "eva|alpha|4.5|0.8"), keys);
    }

    @Test
    void halvingCompoundClipHalvesAllInnerKeyTimesIncludingNestedClips() {
        SceneTimeline inner = new SceneTimeline();
        inner.addTrack(SceneTimeline.TrackKind.CAMERA, "cam", "zoom").add(2.0, 2.0f);
        SceneTimeline outer = new SceneTimeline();
        SceneTimeline.Track x = outer.addTrack(SceneTimeline.TrackKind.CHARACTER, "eva", "xpos");
        x.add(1.0, 10f);
        x.add(8.0, 80f);
        outer.addTrack(SceneTimeline.TrackKind.AUDIO, "door", null).add(3.0, 0f);
        CompoundClip clip = CompoundClip.of("intro", outer, 8.0);
        clip.nest(CompoundClip.of("kamera", inner, 4.0), 4.0);

        assertEquals(List.of(1.0, 8.0, 3.0, 6.0), times(clip));
        clip.setDuration(4.0);
        assertEquals(List.of(0.5, 4.0, 1.5, 3.0), times(clip));

        clip.setCurve(List.of(new CompoundClip.CurvePoint(0, 1), new CompoundClip.CurvePoint(1, 0)));
        assertEquals(List.of(0.0, 3.5, 2.5, 1.0), times(clip), "Reverse");
    }

    private static List<Double> times(CompoundClip clip) {
        return clip.flatten(0).tracks().stream().flatMap(t -> t.keys().stream()).map(k -> k.time()).toList();
    }
}
