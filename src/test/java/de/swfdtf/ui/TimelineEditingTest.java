package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Snapping, Ripple, Zeitstreckung ({@code #1268}) und Mute/Solo/Lock ({@code #1269}). */
class TimelineEditingTest {

    private static DopeSheetView view(SceneTimeline timeline) {
        DopeSheetView view = new DopeSheetView(timeline);
        view.layout(new Rect2f(0, 0, 900, 200));
        return view;
    }

    private static void drag(DopeSheetView view, float x0, float y0, float x1, float y1, int downMods) {
        UiNode.setActiveModifiers(downMods);
        view.dispatchMouseDown(x0, y0, GLFW.GLFW_MOUSE_BUTTON_LEFT);
        view.dispatchMouseMove(x1, y1);
        view.dispatchMouseUp(x1, y1, GLFW.GLFW_MOUSE_BUTTON_LEFT);
        UiNode.setActiveModifiers(0);
    }

    private static void boxSelect(DopeSheetView view, double from, double to, int rows) {
        drag(view, view.keyX(from) - 8, view.rowY(0) - 9, view.keyX(to) + 8, view.rowY(rows - 1) + 9,
                GLFW.GLFW_MOD_SHIFT);
    }

    private static List<Double> times(SceneTimeline.Track track) {
        return track.keys().stream().map(SceneTimeline.Keyframe::time).toList();
    }

    @AfterEach
    void releaseModifiers() {
        UiNode.setActiveModifiers(0);
    }

    @Test
    void altDragDoublingTheGroupScalesAllInnerDistancesWithinOneMillisecond() {
        SceneTimeline timeline = new SceneTimeline();
        SceneTimeline.Track track = timeline.addTrack(SceneTimeline.TrackKind.CHARACTER, "eve", "xpos");
        double[] start = {1.0, 1.137, 1.55, 2.011, 2.5};
        for (double t : start) {
            track.add(t, 0);
        }
        DopeSheetView view = view(timeline);
        boxSelect(view, 1.0, 2.5, 1);
        assertEquals(5, view.selection().size());

        drag(view, view.keyX(2.5), view.rowY(0), view.keyX(4.0), view.rowY(0), GLFW.GLFW_MOD_ALT);

        List<Double> result = times(track);
        for (int i = 1; i < start.length; i++) {
            assertEquals(2.0 * (start[i] - start[i - 1]), result.get(i) - result.get(i - 1), 0.001);
        }
        assertEquals(1.0, result.get(0), 0.001, "Drehpunkt ruht");
    }

    @Test
    void draggingSnapsToNeighboursAndMarkersAndRippleShiftsFollowers() {
        SceneTimeline timeline = new SceneTimeline();
        SceneTimeline.Track track = timeline.addTrack(SceneTimeline.TrackKind.CAMERA, "cam", "zoom");
        track.add(1, 1);
        track.add(5, 2);
        timeline.addMarker(3.0);
        DopeSheetView view = view(timeline);
        drag(view, view.keyX(1), view.rowY(0), view.keyX(2.97), view.rowY(0), 0);
        assertEquals(List.of(3.0, 5.0), times(track), "Marker");
        drag(view, view.keyX(3), view.rowY(0), view.keyX(4.97), view.rowY(0), 0);
        assertEquals(List.of(5.0, 5.0), times(track), "Nachbar-Key");

        track.add(2, 0);
        view.setRippleMode(true);
        view.setSnapSeconds(0);
        drag(view, view.keyX(2), view.rowY(0), view.keyX(3), view.rowY(0), 0);
        assertEquals(List.of(3.0, 6.0, 6.0), times(track));
    }

    @Test
    void lockedTracksIgnoreShiftBoxMovesCompletely() {
        SceneTimeline timeline = new SceneTimeline();
        SceneTimeline.Track free = timeline.addTrack(SceneTimeline.TrackKind.CHARACTER, "a", "xpos");
        SceneTimeline.Track locked = timeline.addTrack(SceneTimeline.TrackKind.CHARACTER, "b", "xpos");
        for (SceneTimeline.Track t : List.of(free, locked)) {
            t.add(1, 1);
            t.add(2, 2);
        }
        DopeSheetView view = view(timeline);
        Rect2f lock = view.toggleBounds(1, 2);
        view.dispatchMouseDown(lock.x() + 2, lock.y() + 2, GLFW.GLFW_MOUSE_BUTTON_LEFT);
        assertTrue(locked.isLocked());
        view.setRippleMode(true);
        boxSelect(view, 1, 2, 2);
        assertEquals(4, view.selection().size());

        drag(view, view.keyX(1), view.rowY(0), view.keyX(3), view.rowY(0), GLFW.GLFW_MOD_SHIFT);
        assertEquals(List.of(3.0, 4.0), times(free));
        assertEquals(List.of(1.0, 2.0), times(locked));
        drag(view, view.keyX(4), view.rowY(0), view.keyX(6), view.rowY(0), GLFW.GLFW_MOD_ALT);
        assertEquals(List.of(1.0, 2.0), times(locked), "auch Strecken und Ripple");
    }

    @Test
    void muteAndSoloControlWhichTracksAreEvaluated() {
        SceneTimeline timeline = new SceneTimeline();
        SceneTimeline.Track a = timeline.addTrack(SceneTimeline.TrackKind.CHARACTER, "a", "xpos");
        SceneTimeline.Track b = timeline.addTrack(SceneTimeline.TrackKind.CHARACTER, "b", "xpos");
        a.add(0, 7);
        b.add(0, 9);
        DopeSheetView view = view(timeline);
        Rect2f mute = view.toggleBounds(0, 0);
        view.dispatchMouseDown(mute.x() + 2, mute.y() + 2, GLFW.GLFW_MOUSE_BUTTON_LEFT);
        assertFalse(timeline.isAudible(a));
        assertEquals(0.0f, view.preview().get("a").getXpos());
        assertEquals(9.0f, view.preview().get("b").getXpos());

        a.setMuted(false);
        Rect2f solo = view.toggleBounds(0, 1);
        view.dispatchMouseDown(solo.x() + 2, solo.y() + 2, GLFW.GLFW_MOUSE_BUTTON_LEFT);
        assertTrue(timeline.isAudible(a));
        assertFalse(timeline.isAudible(b));
    }
}
