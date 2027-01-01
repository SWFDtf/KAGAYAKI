package de.swfdtf.ui;

import de.swfdtf.audio.AmbisonicDecoder;
import de.swfdtf.math.Rect2f;
import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SubtitleAndHeadKnobTest {

    @Test
    void nudgingMovesOnlyTheSelectedCues() {
        String srt = "1\n00:00:01,000 --> 00:00:02,500\nEins 00:00:09,000\n\n2\n00:59:59,900 --> 01:00:01,000\nZwei\n";
        assertEquals(srt.replace("00:59:59,900 --> 01:00:01,000", "01:00:00,100 --> 01:00:01,200"),
                SubtitleNudger.shift(srt, 200, 1, 1));
        assertEquals(srt, SubtitleNudger.shift(SubtitleNudger.shift(srt, 200, 0, 9), -200, 0, 9));
        assertEquals("WEBVTT\n\n00:01.200 --> 00:02.700\nx\n",
                SubtitleNudger.shift("WEBVTT\n\n00:01.000 --> 00:02.500\nx\n", 200, 0, 0));
        assertEquals("Dialogue: 0,0:00:01.20,0:00:02.20,Default,,0,0,0,,um 0:00:05.00",
                SubtitleNudger.shift("Dialogue: 0,0:00:01.00,0:00:02.00,Default,,0,0,0,,um 0:00:05.00", 200, 0, 0));
    }

    @Test
    void draggingTheKnobRotatesTheRunningSoundField() {
        AmbisonicDecoder decoder = new AmbisonicDecoder();
        HeadRotationKnob knob = new HeadRotationKnob(decoder);
        knob.setBounds(new Rect2f(0, 0, 100, 100));
        // Quelle vorne: W und X.
        float[] left = new float[64];
        float[] right = new float[64];
        assertTrue(knob.onMouseDown(100, 50, GLFW.GLFW_MOUSE_BUTTON_LEFT));
        assertEquals(-90, knob.azimuthDegrees(), 1e-4);
        for (int block = 0; block < 2; block++) {
            float[][] field = new float[4][64];
            java.util.Arrays.fill(field[0], 1f);
            java.util.Arrays.fill(field[3], 1f);
            decoder.process(field, left, right, 64);
        }
        // Kopf nach rechts gedreht: die Quelle vorne liegt jetzt links.
        assertTrue(left[63] > right[63] + 0.5f, left[63] + " " + right[63]);
    }
}
