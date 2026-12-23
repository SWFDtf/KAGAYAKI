package de.swfdtf.ui;

import de.swfdtf.audio.AudioDecoder;
import de.swfdtf.core.EngineEventBus;
import de.swfdtf.math.Rect2f;
import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Akzeptanztests für {@code #1267} und {@code #1271}. */
class DopeSheetBeatAndCueTest {

    @Test
    void draggedKeyframesSnapToQuarterNotesAt120Bpm() {
        SceneTimeline timeline = new SceneTimeline();
        SceneTimeline.Track track = timeline.addTrack(SceneTimeline.TrackKind.CHARACTER, "mira", "xpos");
        SceneTimeline.Keyframe key = track.add(0.5, 1.0f);
        DopeSheetView view = new DopeSheetView(timeline);
        view.layout(new Rect2f(0, 0, 900, 200));
        view.setBeatGrid(120.0, 4);
        for (float pixels : new float[] {33.0f, 71.0f, 140.0f, -42.0f}) {
            float x = view.keyX(key.time());
            view.dispatchMouseDown(x, view.rowY(0), GLFW.GLFW_MOUSE_BUTTON_LEFT);
            view.dispatchMouseMove(x + pixels, view.rowY(0));
            view.dispatchMouseUp(x + pixels, view.rowY(0), GLFW.GLFW_MOUSE_BUTTON_LEFT);
            assertEquals(0.0, key.time() % 0.5, 0.0, "Zeit " + key.time());
        }
        assertEquals(2.5, key.time(), 0.0);
    }

    @Test
    void rippleWithBeatGridShiftsFollowersRigidly() {
        SceneTimeline timeline = new SceneTimeline();
        SceneTimeline.Track track = timeline.addTrack(SceneTimeline.TrackKind.CHARACTER, "mira", "xpos");
        SceneTimeline.Keyframe key = track.add(0.5, 1.0f);
        SceneTimeline.Keyframe follower = track.add(1.2, 2.0f);
        DopeSheetView view = new DopeSheetView(timeline);
        view.layout(new Rect2f(0, 0, 900, 200));
        view.setBeatGrid(120.0, 4);
        view.setRippleMode(true);
        drag(view, key.time(), 1.4, 0);
        assertEquals(1.5, key.time(), 1e-9);
        assertEquals(2.2, follower.time(), 1e-9);
    }

    @Test
    void stretchWithBeatGridStaysProportional() {
        SceneTimeline timeline = new SceneTimeline();
        SceneTimeline.Track track = timeline.addTrack(SceneTimeline.TrackKind.CHARACTER, "mira", "xpos");
        track.add(1.0, 1.0f);
        SceneTimeline.Keyframe middle = track.add(1.3, 2.0f);
        SceneTimeline.Keyframe last = track.add(2.0, 3.0f);
        DopeSheetView view = new DopeSheetView(timeline);
        view.layout(new Rect2f(0, 0, 900, 200));
        view.setBeatGrid(120.0, 4);
        view.dispatchMouseDown(view.keyX(1.0) - 8, view.rowY(0) - 9, GLFW.GLFW_MOUSE_BUTTON_LEFT);
        view.dispatchMouseMove(view.keyX(2.0) + 8, view.rowY(0) + 9);
        view.dispatchMouseUp(view.keyX(2.0) + 8, view.rowY(0) + 9, GLFW.GLFW_MOUSE_BUTTON_LEFT);
        drag(view, last.time(), 3.1, GLFW.GLFW_MOD_ALT);
        assertEquals(3.0, last.time(), 1e-9);
        assertEquals(1.6, middle.time(), 1e-9);
    }

    private static void drag(DopeSheetView view, double from, double to, int modifiers) {
        UiNode.setActiveModifiers(modifiers);
        view.dispatchMouseDown(view.keyX(from), view.rowY(0), GLFW.GLFW_MOUSE_BUTTON_LEFT);
        view.dispatchMouseMove(view.keyX(to), view.rowY(0));
        view.dispatchMouseUp(view.keyX(to), view.rowY(0), GLFW.GLFW_MOUSE_BUTTON_LEFT);
        UiNode.setActiveModifiers(0);
    }

    @Test
    void waveformKeepsStereoPeaks() {
        float[] samples = new float[2 * 48000];
        samples[0] = 0.5f;
        samples[1] = -0.75f;
        TimelineWaveform wave = TimelineWaveform.of(
                new AudioDecoder.DecodedAudio(samples, new short[samples.length], 2, 48000, 1.0));
        assertEquals(2, wave.channels());
        assertEquals(100, wave.buckets());
        assertEquals(0.5f, wave.max(0, 0));
        assertEquals(-0.75f, wave.min(1, 0));
    }

    @Test
    void passingAMarkerDuringPlaybackFiresExactlyOnce() {
        DopeSheetView view = new DopeSheetView(new SceneTimeline());
        TimelineCues cues = new TimelineCues();
        cues.add(new TimelineCues.Cue("start", 0.0, TimelineCues.Action.SCREEN, "hud"));
        cues.add(new TimelineCues.Cue("knall", 0.5, TimelineCues.Action.PLAY_SFX, "boom.ogg"));
        EngineEventBus bus = new EngineEventBus();
        List<String> fired = new ArrayList<>();
        bus.subscribe(TimelineCues.Cue.class, c -> fired.add(c.name()));
        view.setCues(cues, bus::publish);
        view.play();
        for (int i = 0; i < 120; i++) {
            view.tick(1.0 / 60.0);
        }
        view.pause();
        view.tick(1.0);
        assertEquals(List.of("start", "knall"), fired);
    }
}
