package de.swfdtf.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import de.swfdtf.audio.AudioDecoder;
import de.swfdtf.core.EngineEventBus;
import de.swfdtf.math.Rect2f;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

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
