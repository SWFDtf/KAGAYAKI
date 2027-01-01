package de.swfdtf.ui;

import de.swfdtf.audio.AudioDecoder;
import de.swfdtf.audio.AudioEngine;
import de.swfdtf.audio.LipSyncAnalyzer;
import de.swfdtf.math.Rect2f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AudioStudioPanelsTest {

    @Test
    void overshootIsMarkedRedAndClickable() {
        LoudnessHistoryPanel panel = new LoudnessHistoryPanel(48_000);
        panel.layout(new Rect2f(0, 0, 500, 200));
        float[] signal = new float[48_000 * 5];
        for (int i = 0; i < signal.length; i++) {
            double amplitude = i >= 96_480 && i < 100_320 ? 0.99 : 0.1;
            signal[i] = (float) (amplitude * Math.sin(2 * Math.PI * 997 * i / 48_000.0));
        }
        panel.process(signal, signal);
        assertEquals(50, panel.points().size());
        List<LoudnessHistoryPanel.Point> overs = panel.points().stream().filter(LoudnessHistoryPanel.Point::over)
                .toList();
        assertEquals(1, overs.size());
        assertEquals(2.1, overs.getFirst().seconds(), 0.001);
        assertTrue(panel.points().getLast().integrated() < -10);
        assertTrue(panel.points().getLast().range() >= 0);

        List<LoudnessHistoryPanel.Point> clicked = new ArrayList<>();
        panel.setOnSelect(clicked::add);
        panel.dispatchMouseDown(panel.xOf(20), 100, GLFW.GLFW_MOUSE_BUTTON_LEFT);
        assertEquals(overs, clicked);
    }

    @Test
    void draggedVisemeOverridesAnalysisAndIsSaved(@TempDir Path dir) throws IOException {
        AudioDecoder.DecodedAudio silence = AudioDecoder.decodeWav(AudioDecoder.encodeWav(new short[8000], 1, 8000));
        var baked = new LipSyncAnalyzer.BakedLipSync(10, Collections.nCopies(10, LipSyncAnalyzer.MouthShape.CLOSED));
        LipSyncTimelineEditor editor = new LipSyncTimelineEditor(silence, baked, List.of());
        editor.layout(new Rect2f(0, 0, 100, 90));
        editor.dispatchMouseDown(25, 62, GLFW.GLFW_MOUSE_BUTTON_LEFT);
        editor.dispatchMouseMove(45, 62);
        editor.dispatchMouseUp(45, 62, GLFW.GLFW_MOUSE_BUTTON_LEFT);
        Path file = dir.resolve("line.lipsync.json");
        editor.save(file);
        var loaded = LipSyncAnalyzer.loadOrFallback(file, silence);
        assertEquals(LipSyncAnalyzer.MouthShape.OPEN, loaded.sampleAt(0.25));
        assertEquals(LipSyncAnalyzer.MouthShape.OPEN, loaded.sampleAt(0.45));
        assertEquals(LipSyncAnalyzer.MouthShape.CLOSED, loaded.sampleAt(0.05));
    }

    @Test
    void clickingALargeBufferJumpsToItsDeclaration(@TempDir Path dir) throws IOException {
        Files.write(dir.resolve("big.wav"), AudioDecoder.encodeWav(new short[800_000], 1, 8000));
        Path script = dir.resolve("main.vjava");
        Files.writeString(script, "label start:\n    play music \"big.wav\"\n");
        List<AudioMemoryPanel.Source> jumps = new ArrayList<>();
        try (AudioEngine audio = new AudioEngine(dir, true)) {
            audio.init();
            audio.createScriptAudioBridge().play("music", "big.wav", false, 0.0, 1.0);
            AudioMemoryPanel panel = new AudioMemoryPanel(jumps::add);
            panel.refresh(audio, null, List.of(script));
            AudioMemoryPanel.Row first = panel.rows().getFirst();
            assertTrue(first.bytes() > 3_000_000, first.label());
            panel.open(first);
        }
        assertEquals(List.of(new AudioMemoryPanel.Source(script, 2)), jumps);
    }
}
