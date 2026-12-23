package de.swfdtf.tools;

import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.VJavaAst;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanztests zu {@code #5370} und {@code #5371}. */
class ScriptReportsTest {

    private static final String SCRIPT = """
            define anna = Character("Anna")
            define ben = Character("Ben")

            label start:
                "Es war einmal ein Morgen."
                anna "Hallo {b}Ben{/b}, wie geht's?"
                ben "Gut - danke ..."
                ben "Gut - danke ..."
                menu:
                    "Fragen":
                        anna "Wirklich?"
                        jump ende
                    "Gehen":
                        repeat 2:
                            anna "Tschüss!"
                        jump ende

            label ende:
                if 1 > 0:
                    ben "Ja, wirklich wahr."
                else:
                    ben "Nein."
                return
            """;

    @TempDir
    private Path dir;

    private VJavaAst.ProjectAst project(String script) throws IOException {
        Files.writeString(dir.resolve("main.vjava"), script);
        return ProjectScanner.scan(dir);
    }

    @Test
    void wordCountsMatchManualCount() throws IOException {
        ScriptMetricsReport report = ScriptMetricsReport.analyze(project(SCRIPT));
        // Von Hand gezählt. Anna: "Hallo Ben, wie geht's?" 4 + "Wirklich?" 1 + "Tschüss!" 1.
        // Ben: 2 + 2 ("-" und "..." sind keine Wörter) + 3 + 1. Erzähler: 5.
        assertEquals(Map.of("anna", 6, "ben", 8, "narrator", 5), report.wordsPerSpeaker());
        ScriptMetricsReport.LabelMetrics start = report.labels().stream()
                .filter(m -> m.name().equals("start")).findFirst().orElseThrow();
        assertEquals(15, start.words());
        assertEquals(2, start.complexity() - 1, "Menü mit zwei Auswahlen und eine Schleife");
        assertEquals(1, start.outDegree());
        assertTrue(report.toHtml().contains("<tr><td>anna</td><td>6</td></tr>"));
        assertTrue(report.toHtml().contains("<td>ende</td>"));
    }

    @Test
    void voiceScriptContainsEveryLineOnceWithStableIds() throws IOException {
        List<VoiceScriptExporter.VoiceLine> lines = VoiceScriptExporter.collect(project(SCRIPT));
        // 4 Zeilen vor dem Menü, 2 in den Auswahlen (eine in einer Schleife), 2 im if/else.
        assertEquals(8, lines.size());
        assertEquals(8, lines.stream().map(VoiceScriptExporter.VoiceLine::id).distinct().count());
        assertEquals(8, lines.stream().map(VoiceScriptExporter.VoiceLine::location).distinct().count());
        String html = VoiceScriptExporter.toHtml(ProjectScanner.scan(dir));
        for (VoiceScriptExporter.VoiceLine line : lines) {
            assertEquals(1, html.split("data-id=\"" + line.id() + "\"", -1).length - 1, line.text());
        }
        assertEquals("Erzähler: Es war einmal ein Morgen.", lines.stream()
                .filter(l -> l.speaker().equals("Anna")).findFirst().orElseThrow().context());

        Map<String, String> before = lines.stream()
                .collect(Collectors.toMap(VoiceScriptExporter.VoiceLine::id, VoiceScriptExporter.VoiceLine::text));
        List<VoiceScriptExporter.VoiceLine> after = VoiceScriptExporter.collect(project(
                SCRIPT.replace("    \"Es war einmal", "    \"Neu.\"\n    \"Es war einmal")));
        assertEquals(9, after.size());
        assertEquals(before, after.stream().filter(l -> !l.text().equals("Neu."))
                .collect(Collectors.toMap(VoiceScriptExporter.VoiceLine::id, VoiceScriptExporter.VoiceLine::text)));
    }
}
