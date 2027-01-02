package de.swfdtf.assets;

import de.swfdtf.assets.AudioLoudnessReport.Report;
import de.swfdtf.assets.AudioLoudnessReport.TrackInput;
import de.swfdtf.assets.AudioLoudnessReport.TrackReport;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link AudioLoudnessReport} ({@code #5669}). */
class AudioLoudnessReportTest {

    /** Akzeptanz: Bericht markiert Tracks über -1 dBTP als Warnung. */
    @Test
    void reportFlagsTracksAboveMinusOneDbtpAsWarning() {
        int sampleRate = 48000;
        int frames = sampleRate * 4;
        float[] quiet = sine(frames, sampleRate, 1000.0, 0.2);
        float[] hot = sine(frames, sampleRate, 1000.0, 0.99);

        Report report = AudioLoudnessReport.analyze(List.of(
                new TrackInput("bgm/quiet.ogg", quiet, 1, sampleRate),
                new TrackInput("bgm/hot.ogg", hot, 1, sampleRate)
        ));

        assertTrue(report.hasWarnings());
        assertEquals(1, report.warningTracks().size());

        TrackReport quietReport = report.tracks().get(0);
        TrackReport hotReport = report.tracks().get(1);

        assertFalse(quietReport.truePeakWarning());
        assertTrue(quietReport.warnings().isEmpty());
        assertTrue(quietReport.truePeakDbtp() < -1.0);

        assertTrue(hotReport.truePeakWarning());
        assertTrue(hotReport.truePeakDbtp() > -1.0);
        assertTrue(hotReport.integratedLufs() > quietReport.integratedLufs());
        assertTrue(hotReport.loudnessRangeLu() >= 0.0);

        String text = report.toText();
        assertTrue(text.contains("[OK] bgm/quiet.ogg"));
        assertTrue(text.contains("[WARN] bgm/hot.ogg"));
        assertTrue(text.contains("TRUE_PEAK_EXCEEDED"));
    }

    @Test
    void detectsLoudnessRangeOnDynamicTrack() {
        int sampleRate = 48000;
        int frames = sampleRate * 8;
        float[] dynamic = new float[frames];
        for (int i = 0; i < frames; i++) {
            double amp = i < frames / 2 ? 0.05 : 0.5;
            dynamic[i] = (float) (amp * Math.sin(2.0 * Math.PI * 1000.0 * i / sampleRate));
        }
        TrackReport track = AudioLoudnessReport.analyzeTrack(
                new TrackInput("bgm/dyn.ogg", dynamic, 1, sampleRate), -1.0);
        assertTrue(track.loudnessRangeLu() > 10.0,
                "Dynamischer Track sollte hohen LRA haben, war: " + track.loudnessRangeLu());
    }

    private static float[] sine(int frames, int sampleRate, double freqHz, double amplitude) {
        float[] out = new float[frames];
        for (int i = 0; i < frames; i++) {
            out[i] = (float) (amplitude * Math.sin(2.0 * Math.PI * freqHz * i / sampleRate));
        }
        return out;
    }
}
