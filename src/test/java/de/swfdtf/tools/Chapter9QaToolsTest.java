package de.swfdtf.tools;

import de.swfdtf.tools.VoiceSubtitleSyncService.SubtitleCue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** Kapitel 9: Prüfwerkzeuge für Übersetzungen und Untertitel. */
class Chapter9QaToolsTest {

    @TempDir
    Path dir;

    private static boolean has(List<QaFinding> findings, String code) {
        return findings.stream().anyMatch(f -> f.code().equals(code));
    }

    @Test
    void changedNumberIsAnError() {
        QaFinding finding = NumericUnitQaCheck.check("100 Gold", "10 Gold").get(0);
        assertEquals("QA_NUMBER_MISMATCH", finding.code());
        assertEquals(VJavaLinter.Severity.ERROR, finding.severity());
        assertTrue(NumericUnitQaCheck.check("1.000,5 km", "1,000.5 km").isEmpty());
        assertTrue(has(NumericUnitQaCheck.check("5 km", "5 m"), "QA_UNIT_MISMATCH"));
    }

    @Test
    void frenchAndEnglishPunctuationTenCasesEach() {
        List<String> french = List.of("Bonjour!", "Quoi?", "Attention: feu", "Oui; non", "«Salut »", "« Salut»",
                "Fin .", "Deux  mots", "Alors ,", "Point..");
        List<String> english = List.of("Hello !", "What ?", "Note : now", "Yes ; no", "Well , no", "End .",
                "Two  words", " lead", "Wait..", "Yes,no");
        for (String text : french) {
            assertTrue(!PunctuationQaCheck.check(text, "fr").isEmpty(), text);
            assertTrue(PunctuationQaCheck.check(PunctuationQaCheck.normalize(text, "fr"), "fr").isEmpty(), text);
        }
        for (String text : english) {
            assertTrue(!PunctuationQaCheck.check(text, "en").isEmpty(), text);
            assertTrue(PunctuationQaCheck.check(PunctuationQaCheck.normalize(text, "en"), "en").isEmpty(), text);
        }
        assertTrue(PunctuationQaCheck.check("Bonjour\u202F! Voir https://a.org à 10:30…", "fr").isEmpty());
        assertTrue(PunctuationQaCheck.check("Hello! Wait... no?!", "en").isEmpty());
    }

    @Test
    void forgottenNegationShowsUpInBackTranslation() {
        List<QaFinding> findings = BackTranslationAudit.audit("l1", "Das ist nicht sicher.", "This is safe.",
                target -> "Das ist sicher.");
        assertTrue(has(findings, "BACK_QA_NEGATION_MISMATCH"), findings.toString());
    }

    @Test
    void subtitleLimitsNameTheTimecode() {
        String long3 = "Wort ".repeat(30).trim();
        List<QaFinding> findings = SubtitleReadabilityCheck.check(List.of(new SubtitleCue(61_000, 62_000, long3)));
        assertTrue(has(findings, "SUBTITLE_LINE_LIMIT") && has(findings, "SUBTITLE_CPS"));
        assertTrue(findings.get(0).message().startsWith("00:01:01.000") && findings.get(0).message()
                .contains("Zeichen zu viel"), findings.toString());
    }

    @Test
    void assFileIsAcceptedByFfmpeg() throws IOException, InterruptedException {
        List<SubtitleCue> cues = List.of(new SubtitleCue(0, 1500, "{color=#ff8000}Rot{/color}\nzweite Zeile"));
        String ass = SubtitleExporter.ass(cues);
        assertTrue(ass.contains("{\\c&H0080ff&}Rot{\\r}\\Nzweite Zeile"), ass);
        assertTrue(SubtitleExporter.srt(cues).contains("00:00:00,000 --> 00:00:01,500\n<font color=\"#ff8000\">Rot"));
        assertTrue(SubtitleExporter.vtt(cues).startsWith("WEBVTT\n\n00:00:00.000 --> 00:00:01.500\nRot"));
        boolean ffmpeg = System.getenv("PATH") != null && java.util.Arrays.stream(System.getenv("PATH")
                .split(java.io.File.pathSeparator)).anyMatch(p -> Files.isExecutable(Path.of(p, "ffmpeg")));
        assumeTrue(ffmpeg, "ffmpeg ist nicht installiert");
        Path file = dir.resolve("a.ass");
        Files.writeString(file, ass, StandardCharsets.UTF_8);
        Process process = new ProcessBuilder("ffmpeg", "-v", "error", "-i", file.toString(), "-f", "ass",
                dir.resolve("b.ass").toString()).redirectErrorStream(true).start();
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertEquals(0, process.waitFor(), output);
        assertEquals("", output);
        assertTrue(Files.readString(dir.resolve("b.ass")).contains("\\c&H0080ff&"));
    }

    @Test
    void concordanceFindsAllVariantsFast() {
        TmConcordanceIndex index = new TmConcordanceIndex();
        for (int i = 0; i < 10_000; i++) {
            index.add(i % 100 == 0 ? "Der Alte Spiegel " + i : "Zeile Nummer " + i, "Line " + i);
        }
        assertEquals(100, index.search("alter spiegel").size() + index.search("Alte Spiegel").size());
        for (int i = 0; i < 200; i++) {
            index.search("Alte Spiegel");
        }
        long best = Long.MAX_VALUE;
        for (int i = 0; i < 20; i++) {
            long start = System.nanoTime();
            index.search("Alte Spiegel");
            best = Math.min(best, System.nanoTime() - start);
        }
        assertTrue(best < 5_000_000, best + " ns");
    }

    @Test
    void wordsAreSplitByMatchCategory() {
        TranslationFuzzyIndex memory = new TranslationFuzzyIndex();
        memory.add("Der alte Spiegel hängt an der Wand", "x", null);
        Map<TranslationWordCounter.Category, Integer> words = TranslationWordCounter.count(
                List.of("Der alte Spiegel hängt an der Wand", "Der alte Spiegel hängt an der Tür",
                        "Etwas völlig anderes passiert jetzt"), memory, Locale.GERMAN);
        assertEquals(7, words.get(TranslationWordCounter.Category.EXACT));
        assertEquals(7, words.get(TranslationWordCounter.Category.FUZZY));
        assertEquals(5, words.get(TranslationWordCounter.Category.NEW));
        assertEquals(3, TranslationWordCounter.words("{b}日本語{/b}", Locale.JAPANESE));
    }

    @Test
    void lockedLinesSurviveCsvImport() throws IOException {
        TranslationExportService service = new TranslationExportService();
        Path csv = dir.resolve("a.csv");
        Path target = dir.resolve("translations.vjava");
        Files.writeString(csv, "id,speaker,source,translation\nline_01,,Hallo,Hello\nline_02,,Ja,Yes\n");
        service.importCsv(csv, "english", target);
        TranslationStatusStore states = new TranslationStatusStore();
        states.set("line_01", TranslationStatusStore.Status.LOCKED);
        states.save(dir.resolve(TranslationStatusStore.FILE_NAME));
        Files.writeString(csv, "id,speaker,source,translation\nline_01,,Hallo,Howdy\nline_02,,Ja,Yeah\n");
        service.importCsv(csv, "english", target);
        String result = Files.readString(target);
        assertTrue(result.contains("\"Hello\"") && !result.contains("Howdy") && result.contains("Yeah"), result);
    }
}
