package de.swfdtf.narrative;

import org.joml.Matrix4f;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4225}: Zwei identische Runs mit festem Delta-Time-Step erzeugen identische Kamera- und
 * Posen-Matrizen; Keyframes werden frame-exakt erreicht.
 */
class StageDirectorTest {

    private static final String SCRIPT = """
            @stage spiegel_reveal {
                cam pos 0 1.6 8 target 0 1 0 fov 50
                pose schneewittchen pos -1 0 0 rot 0 0 0 scale 1
                pose koenigin pos 2 0 -1 rot 0 -30 0
                light key color 1 0.9 0.8 intensity 1.2
                wait 0.5
                cam pos 2 1.6 6 fov 40 over 2.0 ease ease_in_out   # Kamerafahrt
                pose schneewittchen rot 0 45 0 over 1.5 ease ease_out; light key intensity 0.4 over 1
                wait 1.0
                pose koenigin pos 1 0 0 scale 1.2 over 0.75 ease smoothstep
                wait 1.5
                cam target 0 1.2 0 over 0.25
            }
            """;

    @Test
    void identicalRunsWithFixedStepProduceIdenticalMatrices() {
        StageTimeline timeline = StageScriptParser.parse(SCRIPT, 60);
        assertEquals("spiegel_reveal", timeline.name());
        assertEquals(195, timeline.totalFrames(), "0,5 s + 2,0 s Kamerafahrt + … in 60-fps-Frames");

        List<float[]> first = run(timeline, 1.0 / 60.0);
        List<float[]> second = run(StageScriptParser.parse(SCRIPT, 60), 1.0 / 60.0);
        assertEquals(first.size(), second.size());
        for (int i = 0; i < first.size(); i++) {
            assertArrayEquals(bits(first.get(i)), bits(second.get(i)), "Frame-Schritt " + i);
        }
        assertNotEquals(first.get(40)[0], first.get(100)[0], "Kamera muss sich bewegen");

        // Feiner Zeitschritt (240 Hz) trifft dieselben Frames mit identischen Matrizen.
        List<float[]> fine = runFrames(timeline, 1.0 / 240.0);
        List<float[]> coarse = runFrames(timeline, 1.0 / 60.0);
        for (int f = 0; f <= timeline.totalFrames(); f++) {
            assertArrayEquals(bits(coarse.get(f)), bits(fine.get(f)), "Frame " + f);
        }
    }

    @Test
    void keyframesAreReachedFrameExactly() {
        StageTimeline timeline = StageScriptParser.parse(SCRIPT, 60);
        StageDirector director = new StageDirector(timeline);
        float[] cam = new float[7];
        director.seek(149);
        timeline.sample(StageTimeline.CAMERA, director.frame(), cam);
        assertNotEquals(2f, cam[0], "ein Frame vor dem Keyframe noch unterwegs");
        director.seek(150);
        timeline.sample(StageTimeline.CAMERA, director.frame(), cam);
        assertArrayEquals(new float[] {2f, 1.6f, 6f, 0f, 1f, 0f, 40f}, cam, 0f);

        float[] pose = timeline.sample("pose:schneewittchen", 120, new float[9]);
        assertEquals(45f, pose[4], 0f);
        float[] light = new StageDirector(timeline).light("key");
        assertEquals(1.2f, light[3], 0f);
        Matrix4f view = new StageDirector(timeline).cameraView(new Matrix4f());
        assertEquals(new Matrix4f().setLookAt(0, 1.6f, 8, 0, 1, 0, 0, 1, 0), view);
    }

    @Test
    void parserRejectsUnknownCommandsWithLineNumber() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> StageScriptParser.parse("@stage x {\n    cam pos 0 0 1\n    zoom 3\n}", 60));
        assertTrue(ex.getMessage().contains("Zeile 3"), ex.getMessage());
    }

    private static List<float[]> run(StageTimeline timeline, double dt) {
        StageDirector director = new StageDirector(timeline);
        List<float[]> out = new ArrayList<>();
        while (!director.finished()) {
            director.advance(dt);
            out.add(capture(director));
        }
        return out;
    }

    private static List<float[]> runFrames(StageTimeline timeline, double dt) {
        StageDirector director = new StageDirector(timeline);
        List<float[]> byFrame = new ArrayList<>();
        byFrame.add(capture(director));
        while (!director.finished()) {
            director.advance(dt);
            while (byFrame.size() <= director.frame()) {
                byFrame.add(capture(director));
            }
        }
        return byFrame;
    }

    private static float[] capture(StageDirector director) {
        float[] all = new float[16 * 4 + 4];
        director.cameraView(new Matrix4f()).get(all, 0);
        director.cameraProjection(16f / 9f, new Matrix4f()).get(all, 16);
        director.poseMatrix("schneewittchen", new Matrix4f()).get(all, 32);
        director.poseMatrix("koenigin", new Matrix4f()).get(all, 48);
        System.arraycopy(director.light("key"), 0, all, 64, 4);
        return all;
    }

    private static int[] bits(float[] values) {
        int[] result = new int[values.length];
        for (int i = 0; i < values.length; i++) {
            result[i] = Float.floatToRawIntBits(values[i]);
        }
        return result;
    }
}
