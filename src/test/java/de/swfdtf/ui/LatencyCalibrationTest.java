package de.swfdtf.ui;

import de.swfdtf.audio.AudioEngine;
import de.swfdtf.audio.AudioRuntimeServices;
import de.swfdtf.audio.LipSyncAnalyzer;
import de.swfdtf.state.PreferencesState;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LatencyCalibrationTest {

    @Test
    void tappingLateStoresTheMedianOffset() {
        PreferencesState prefs = new PreferencesState();
        AtomicInteger clicks = new AtomicInteger();
        LatencyCalibrationPanel panel = new LatencyCalibrationPanel(prefs, clicks::incrementAndGet);
        panel.update(0.18);
        for (int i = 0; i < LatencyCalibrationPanel.TAPS_NEEDED; i++) {
            panel.tap();
            panel.update(1.0);
        }
        assertEquals(180, prefs.getAvOffsetMillis());
        assertEquals(9, clicks.get());
        prefs.setAvOffsetMillis(900);
        assertEquals(300, prefs.getAvOffsetMillis());
    }

    @Test
    void offsetShiftsSubtitleRevealBothWays() {
        TextWidget late = new TextWidget("abcdefghijklmnopqrstuvwxyz");
        late.setTypewriterCps(20.0f);
        late.setText("abcdefghijklmnopqrstuvwxyz");
        late.shiftReveal(0.3);
        late.update(0.3);
        assertEquals(0, late.getTypewriter().getVisibleCharCount());
        late.update(0.5);
        assertEquals(10, late.getTypewriter().getVisibleCharCount());
        late.setText("abcdefghijklmnopqrstuvwxyz");
        late.shiftReveal(-0.3);
        assertEquals(6, late.getTypewriter().getVisibleCharCount());
    }

    @Test
    void offsetShiftsBeatCues() {
        AudioRuntimeServices.BeatSyncClock beats = new AudioRuntimeServices.BeatSyncClock(60.0, 0.0);
        beats.setLatencySeconds(0.3);
        assertEquals(1, beats.advanceTo(0.3).size());
        assertTrue(beats.advanceTo(1.29).isEmpty());
        assertEquals(1, beats.advanceTo(1.31).size());
        beats.setLatencySeconds(-0.3);
        assertEquals(1, beats.advanceTo(1.71).size());
    }

    @Test
    void offsetDelaysLipSync(@TempDir Path dir) {
        AudioEngine audio = new AudioEngine(dir, true);
        audio.init();
        LipSyncAnalyzer lips = new LipSyncAnalyzer();
        lips.setAvOffsetSeconds(0.3);
        audio.playVoiceBleep(440.0, 2.0);
        int frames = 0;
        while (lips.getOpenness() == 0.0f && frames < 100) {
            lips.update(audio, 0.05);
            frames++;
        }
        assertTrue(frames >= 6 && frames <= 8, "frames=" + frames);
        audio.dispose();
    }
}
