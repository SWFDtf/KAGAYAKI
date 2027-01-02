package de.swfdtf.assets;

import de.swfdtf.assets.ChapterSizeReport.AssetSizeEntry;
import de.swfdtf.assets.ChapterSizeReport.Report;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link ChapterSizeReport} ({@code #5707}). */
class ChapterSizeReportTest {

    /** Akzeptanz: Bericht weist eine neu hinzugefügte 40-MB-Datei im richtigen Kapitel aus. */
    @Test
    void reportAttributesAddedFortyMegabyteFileToCorrectChapter() {
        long fortyMb = 40L * 1024L * 1024L;
        long bgCh01 = 5L * 1024L * 1024L;
        long voiceCh02Ja = 2L * 1024L * 1024L;

        Map<String, Long> previous = Map.of(
                "ch01", bgCh01,
                "ch02", voiceCh02Ja
        );

        Report report = ChapterSizeReport.generate(List.of(
                new AssetSizeEntry("ch01/bg/park.ktx", "ch01", "texture", "common", bgCh01),
                new AssetSizeEntry("ch02/voice/ja/line01.ogg", "ch02", "audio", "ja", voiceCh02Ja),
                new AssetSizeEntry("ch02/video/intro.webm", "ch02", "video", "common", fortyMb)
        ), previous);

        assertEquals(bgCh01 + voiceCh02Ja + fortyMb, report.totalBytes());
        assertEquals(bgCh01, report.bytesByChapter().get("ch01"));
        assertEquals(voiceCh02Ja + fortyMb, report.bytesByChapter().get("ch02"));
        assertEquals(0L, report.deltaByChapter().get("ch01"));
        assertEquals(fortyMb, report.deltaByChapter().get("ch02"));
        assertEquals(fortyMb, report.bytesByType().get("video"));
        assertEquals(voiceCh02Ja, report.bytesByLanguage().get("ja"));

        String text = report.toText();
        assertTrue(text.contains("ch02: " + (voiceCh02Ja + fortyMb) + " B (+" + fortyMb + " B)"));
    }
}
