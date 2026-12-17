package de.swfdtf.tools;

import de.swfdtf.audio.AudioDecoder;
import de.swfdtf.tools.VoiceSubtitleSyncService.Finding;
import de.swfdtf.tools.VoiceSubtitleSyncService.SubtitleCue;
import de.swfdtf.tools.VoiceSubtitleSyncService.SyncResult;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link VoiceSubtitleSyncService} ({@code #2641}). */
class VoiceSubtitleSyncServiceTest {

    private static final String SRT_S1 = "1\n00:00:01,000 --> 00:00:03,010\nHallo\n\n"
            + "2\n00:00:03,500 --> 00:00:05,000\nWelt\n";
    private static final String VTT_S2 = "WEBVTT\n\n00:00:00.000 --> 00:00:02.000\nGute Nacht\n";
    private static final String SRT_S3_UNVOICED = "1\n00:00:00,000 --> 00:00:01,000\nStumm\n";
    private static final Pattern VTT_TIME = Pattern.compile("(\\d{2}):(\\d{2}):(\\d{2})\\.(\\d{3})");

    private static long ms(Matcher m) {
        return Long.parseLong(m.group(1)) * 3_600_000L + Long.parseLong(m.group(2)) * 60_000L
                + Long.parseLong(m.group(3)) * 1000L + Long.parseLong(m.group(4));
    }

    @Test
    void parsesSrtAndWebVttCues() {
        List<SubtitleCue> srt = VoiceSubtitleSyncService.parseCues(SRT_S1);
        assertEquals(2, srt.size());
        assertEquals(1000L, srt.get(0).startMs());
        assertEquals(3010L, srt.get(0).endMs());
        assertEquals("Hallo", srt.get(0).text());
        List<SubtitleCue> vtt = VoiceSubtitleSyncService.parseCues(VTT_S2);
        assertEquals(1, vtt.size());
        assertEquals(2000L, vtt.get(0).endMs());
    }

    @Test
    void quantizesToWholeFramesAtGivenFps() {
        assertEquals(3000L, VoiceSubtitleSyncService.quantizeToFrame(3010L, 25));
        assertEquals(3520L, VoiceSubtitleSyncService.quantizeToFrame(3500L, 25));
        assertThrows(IllegalArgumentException.class, () -> VoiceSubtitleSyncService.quantizeToFrame(1000L, 30));
    }

    @Test
    void generatesFrameAccurateVttForEveryVoicedSceneAndReportsOverrun() throws IOException {
        // Sprachlängen aus echtem WAV-Byte-Puffer (1,0 s bei 22050 Hz) plus Testwerte für die Grenzfälle
        byte[] wav = AudioDecoder.encodeWav(new short[22050], 1, 22050);
        double probed = AudioDecoder.probeDurationBytes(wav, "wav");
        assertEquals(1.0, probed, 1e-9);

        Map<String, String> subtitles = Map.of("s1", SRT_S1, "s2", VTT_S2, "s3", SRT_S3_UNVOICED);
        // s1: Cue 1 Anzeige 2000 ms, Sprache 2310 ms (> 15 %), Cue 2 Anzeige 1480 ms, Sprache 1700 ms (<= 15 %)
        // s2: Anzeige 2000 ms, Sprache 1,30 s (Überhang 0 %)
        Map<String, List<Double>> audio = Map.of(
                "s1", List.of(2.31, 1.7),
                "s2", List.of(probed + 0.3));
        SyncResult result = VoiceSubtitleSyncService.sync(subtitles, audio, 25);

        assertEquals(2, result.vttBySceneId().size(), "genau eine VTT je vertonter Szene");
        assertTrue(result.vttBySceneId().containsKey("s1"));
        assertTrue(result.vttBySceneId().containsKey("s2"));
        assertFalse(result.vttBySceneId().containsKey("s3"));

        for (String vtt : result.vttBySceneId().values()) {
            Matcher m = VTT_TIME.matcher(vtt);
            while (m.find()) {
                assertEquals(0L, ms(m) % 40L, "Zeit muss Vielfaches von 40 ms sein: " + m.group());
            }
        }
        assertTrue(result.vttBySceneId().get("s1").contains("00:00:03.520 --> 00:00:05.000"),
                "3500 ms rundet bei 25 fps auf den Frame 88 (3520 ms)");

        List<Finding> overruns = result.findings().stream()
                .filter(f -> VoiceSubtitleSyncService.CODE_DURATION_OVERRUN.equals(f.code())).toList();
        assertEquals(1, overruns.size(), "nur Cue 1 von s1 überschreitet 15 %");
        assertEquals("s1", overruns.get(0).sceneId());
        assertTrue(result.hasDurationOverrun());
    }

    @Test
    void exactlyFifteenPercentIsNotFlaggedButJustAboveIs() {
        Map<String, String> subtitles = Map.of("a", "1\n00:00:00,000 --> 00:00:02,000\nx\n");
        SyncResult exact = VoiceSubtitleSyncService.sync(subtitles, Map.of("a", List.of(2.30)), 25);
        SyncResult above = VoiceSubtitleSyncService.sync(subtitles, Map.of("a", List.of(2.31)), 25);
        assertFalse(exact.hasDurationOverrun(), "2,30 s bei 2,00 s Anzeige sind genau 15 %");
        assertTrue(above.hasDurationOverrun(), "2,31 s liegen über 15 %");
        assertEquals(VoiceSubtitleSyncService.CODE_DURATION_OVERRUN, above.findings().get(0).code());
    }

    @Test
    void reportsCueClipMismatch() {
        SyncResult result = VoiceSubtitleSyncService.sync(
                Map.of("s1", SRT_S1), Map.of("s1", List.of(1.0)), 25);
        assertTrue(result.findings().stream()
                .anyMatch(f -> VoiceSubtitleSyncService.CODE_CUE_MISMATCH.equals(f.code())));
    }

    @Test
    void rejectsFpsThatDoesNotDivideOneThousand() {
        assertThrows(IllegalArgumentException.class,
                () -> VoiceSubtitleSyncService.sync(Map.of(), Map.of(), 30));
    }
}
