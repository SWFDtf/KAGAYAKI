package de.swfdtf.ui;

import de.swfdtf.audio.AcousticMaterial;
import de.swfdtf.audio.AudioDecoder;
import de.swfdtf.audio.AudioOcclusionPipeline;
import de.swfdtf.audio.DspNode;
import de.swfdtf.audio.LipSyncAnalyzer;
import de.swfdtf.audio.PeakingEq;
import de.swfdtf.math.Rect2f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AudioToolPanelsTest {

    private static byte[] tone(double amplitude) {
        float[] samples = new float[24_000];
        for (int i = 0; i < samples.length; i++) {
            samples[i] = (float) (amplitude * Math.sin(2 * Math.PI * 997 * i / 48_000));
        }
        return AudioDecoder.encodeWav(AudioDecoder.floatToPcm16(samples), 1, 48_000);
    }

    @Test
    void auditListsFiveHundredFilesSortsAndFixes(@TempDir Path dir) throws IOException {
        for (int i = 0; i < 500; i++) {
            Files.write(dir.resolve(String.format(java.util.Locale.ROOT, "a%03d.wav", i)), tone(0.1 + i * 0.0015));
        }
        LoudnessAuditPanel panel = new LoudnessAuditPanel(-16);
        panel.scan(dir);
        assertEquals(500, panel.rows().size());
        panel.sortBy(LoudnessAuditPanel.Column.LUFS);
        assertTrue(panel.rows().getFirst().lufs() < panel.rows().getLast().lufs());
        assertEquals("a499.wav", panel.rows().getLast().file().getFileName().toString());
        LoudnessAuditPanel.Row quiet = panel.rows().getFirst();
        assertFalse(quiet.ok());
        LoudnessAuditPanel.Row fixed = panel.autoFix(quiet);
        assertEquals(-16, fixed.lufs(), 0.5);
        assertTrue(fixed.ok());
    }

    @Test
    void draggingAnEqKnotUpdatesItsCoefficients() {
        PeakingEq eq = new PeakingEq(48_000, 1000, 6, 2);
        List<DspNode> chain = List.of(eq);
        BodePlotPanel panel = new BodePlotPanel(48_000, () -> chain);
        panel.setBounds(new Rect2f(0, 0, 600, 240));
        assertEquals(6, panel.magnitudeDb(1000), 0.1);
        assertEquals(0, panel.magnitudeDb(60), 0.3);
        double[] before = eq.coefficients();
        assertTrue(panel.onMouseDown(panel.xOf(1000), panel.yOf(6), GLFW.GLFW_MOUSE_BUTTON_LEFT));
        panel.onMouseMoved(panel.xOf(4000), panel.yOf(-9), true);
        panel.onMouseUp(0, 0, GLFW.GLFW_MOUSE_BUTTON_LEFT);
        assertEquals(4000, eq.getParameter(PeakingEq.FREQUENCY), 5);
        assertEquals(-9, panel.magnitudeDb(4000), 0.2);
        assertFalse(java.util.Arrays.equals(before, eq.coefficients()));
    }

    @Test
    void gapInAWallShowsAsABrightStreak() {
        AudioOcclusionPipeline occlusion = new AudioOcclusionPipeline(16, 1);
        // Wand bei x = 3 mit einer Lücke von 0,6 m um z = 0.
        occlusion.addBox(new Vector3f(3, -3, -12), new Vector3f(3.3f, 3, -0.3f), AcousticMaterial.CONCRETE);
        occlusion.addBox(new Vector3f(3, -3, 0.3f), new Vector3f(3.3f, 3, 12), AcousticMaterial.CONCRETE);
        OcclusionHeatmapOverlay map = new OcclusionHeatmapOverlay(occlusion, new Vector3f(0, 0, 0), 8, 17);
        assertTrue(map.gainAt(15, 8) > 0.5f, "gap " + map.gainAt(15, 8));
        assertTrue(map.gainAt(15, 2) < 0.2f, "wall " + map.gainAt(15, 2));
        assertTrue(Integer.parseInt(map.colorAt(15, 8).substring(1, 3), 16) > 127);
    }

    @Test
    void scrubbingTheWaveformMovesThePuppetsMouth() {
        AudioDecoder.DecodedAudio audio = new AudioDecoder.DecodedAudio(new float[48_000], new short[48_000], 1,
                48_000, 1.0);
        List<LipSyncAnalyzer.MouthShape> frames = new ArrayList<>(java.util.Collections.nCopies(10,
                LipSyncAnalyzer.MouthShape.CLOSED));
        frames.set(5, LipSyncAnalyzer.MouthShape.OPEN);
        LipSyncTimelineEditor editor = new LipSyncTimelineEditor(audio,
                new LipSyncAnalyzer.BakedLipSync(10, frames), List.of());
        editor.setBounds(new Rect2f(0, 0, 100, 90));
        LipSyncPreviewPuppet puppet = new LipSyncPreviewPuppet(editor::timeline);
        editor.setOnScrub(puppet::showAt);
        assertTrue(editor.onMouseDown(10, 10, GLFW.GLFW_MOUSE_BUTTON_LEFT));
        assertEquals(LipSyncAnalyzer.MouthShape.CLOSED, puppet.shape());
        editor.onMouseMoved(55, 10, true);
        assertEquals(LipSyncAnalyzer.MouthShape.OPEN, puppet.shape());
        assertArrayEquals(frames.toArray(), editor.timeline().frames().toArray());
    }
}
