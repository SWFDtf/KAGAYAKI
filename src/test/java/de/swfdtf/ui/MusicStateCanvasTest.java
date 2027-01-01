package de.swfdtf.ui;

import de.swfdtf.audio.MusicTransitionScheduler;
import de.swfdtf.audio.TempoMap;
import de.swfdtf.math.Rect2f;
import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MusicStateCanvasTest {

    @Test
    void triggeringAStateShowsTheCountdownToTheBar() {
        int fs = 48_000;
        MusicTransitionScheduler scheduler = new MusicTransitionScheduler(fs);
        TempoMap tempo = TempoMap.constant(new TempoMap.TimeSignature(4, 4), 120);
        MusicTransitionScheduler.MusicSegment calm = MusicTransitionScheduler.MusicSegment.simple("calm", tempo);
        scheduler.start(calm, 0);
        MusicStateCanvas canvas = new MusicStateCanvas(scheduler, fs);
        canvas.addState(calm, List.of("pads"));
        canvas.addState(MusicTransitionScheduler.MusicSegment.simple("battle", tempo), List.of("drums"));
        canvas.setBounds(new Rect2f(0, 0, 480, 240));
        canvas.advance((long) (fs * 2.5));
        assertEquals("2.2", canvas.cursor());
        assertEquals(-1, canvas.countdownSeconds());
        assertTrue(canvas.onMouseDown(20, 40, GLFW.GLFW_MOUSE_BUTTON_LEFT));
        assertEquals(1.5, canvas.countdownSeconds(), 1e-4);
        canvas.advance(fs * 3L);
        assertEquals(1.0, canvas.countdownSeconds(), 1e-4);
        canvas.advance(fs * 4L + 1);
        assertEquals("battle", canvas.activeState());
        assertEquals(List.of("drums"), canvas.activeStems());
    }
}
