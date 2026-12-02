package de.swfdtf.tools;

import de.swfdtf.audio.AudioDecoder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztests für {@code #2049} (Diagnosen für Adaptive-Music-/DSP-Graphen) und {@code #2628} (statische
 * ICU-Argument-Typprüfung): spezifische Fehlercodes mit exakter Zeilenangabe.
 */
class VJavaAudioAndIcuLintTest {

    private static void writeWav(Path file, int sampleRate, int frames) throws IOException {
        Files.createDirectories(file.getParent());
        Files.write(file, AudioDecoder.encodeWav(new short[frames], 1, sampleRate));
    }

    private static int lineOf(String source, String needle) {
        String[] lines = source.split("\n", -1);
        for (int i = 0; i < lines.length; i++) {
            if (lines[i].contains(needle)) {
                return i + 1;
            }
        }
        throw new AssertionError("nicht gefunden: " + needle);
    }

    private static List<VJavaLinter.LintIssue> byCode(VJavaLinter.LintReport report, String code) {
        return report.issues().stream().filter(i -> i.code().equals(code)).toList();
    }

    private static void assertSingle(VJavaLinter.LintReport report, String code, String file, int line) {
        List<VJavaLinter.LintIssue> found = byCode(report, code);
        assertEquals(1, found.size(), code + " in " + report.issues());
        assertEquals(line, found.get(0).lineNumber(), found.get(0).toString());
        assertEquals(file, found.get(0).sourceFile());
    }

    @Test
    void audioGraphDiagnosticsCarryExactLineNumbers(@TempDir Path root) throws IOException {
        writeWav(root.resolve("assets/music/a.wav"), 8000, 8000);
        writeWav(root.resolve("assets/music/b.wav"), 8000, 12000);
        writeWav(root.resolve("assets/music/c.wav"), 16000, 16000);
        String source = String.join("\n",
                "music_graph forest:",
                "    initial calm",
                "    state calm:",
                "        stem \"music/a.wav\"",
                "        stem \"music/b.wav\"",
                "        stem \"music/missing.wav\"",
                "    state danger:",
                "        stem \"music/c.wav\"",
                "    state lonely:",
                "        stem \"music/a.wav\"",
                "    transition calm -> danger on \"alarm\"",
                "",
                "dsp_bus master",
                "dsp_bus alpha -> beta",
                "dsp_bus beta -> gamma",
                "dsp_bus gamma -> alpha",
                "dsp_bus fine -> master",
                "",
                "label start:",
                "    return",
                "");
        Files.writeString(root.resolve("script.vjava"), source, StandardCharsets.UTF_8);

        VJavaLinter.LintReport report = VJavaLinter.lint(root);

        assertSingle(report, "AUDIO_GRAPH_CYCLE", "script.vjava", lineOf(source, "dsp_bus alpha"));
        assertTrue(byCode(report, "AUDIO_GRAPH_CYCLE").get(0).message().contains("alpha -> beta -> gamma -> alpha"));
        assertSingle(report, "STEM_DURATION_MISMATCH", "script.vjava", lineOf(source, "music/b.wav"));
        assertSingle(report, "STEM_SAMPLE_RATE_MISMATCH", "script.vjava", lineOf(source, "music/c.wav"));
        assertSingle(report, "MISSING_STEM_FILE", "script.vjava", lineOf(source, "music/missing.wav"));
        assertSingle(report, "UNREACHABLE_MUSIC_STATE", "script.vjava", lineOf(source, "state lonely"));
        assertEquals(VJavaLinter.Severity.ERROR, byCode(report, "AUDIO_GRAPH_CYCLE").get(0).severity());
    }

    @Test
    void consistentAudioGraphProducesNoAudioDiagnostics(@TempDir Path root) throws IOException {
        writeWav(root.resolve("assets/music/a.wav"), 8000, 8000);
        writeWav(root.resolve("assets/music/b.wav"), 8000, 8000);
        Files.writeString(root.resolve("script.vjava"), String.join("\n",
                "music_graph forest:",
                "    state calm:",
                "        stem \"music/a.wav\"",
                "        stem \"music/b.wav\"",
                "    state danger:",
                "        stem \"music/a.wav\"",
                "    transition * -> danger on \"alarm\"",
                "dsp_bus master",
                "dsp_bus sfx -> master",
                "label start:",
                "    return",
                ""), StandardCharsets.UTF_8);

        Predicate<VJavaLinter.LintIssue> audio = i -> i.code().startsWith("STEM_") || i.code().startsWith("AUDIO_")
                || i.code().equals("MISSING_STEM_FILE") || i.code().equals("UNREACHABLE_MUSIC_STATE");
        assertEquals(List.of(), VJavaLinter.lint(root).issues().stream().filter(audio).toList());
    }

    @Test
    void icuArgumentsAreCheckedAgainstDeclaredStateVariables(@TempDir Path root) throws IOException {
        String source = String.join("\n",
                "default coins = 3",
                "default gender = \"female\"",
                "default ratio = 0.5",
                "label start:",
                "    \"Ok {coins, plural, one {# Münze} other {# Münzen}} {b}fett{/b}\"",
                "    \"Ok {gender, select, female {Frau} male {Herr} other {Person}} {ratio, plural, other {#}}\"",
                "    \"Kaputt {coins, plural, one {# Münze}}\"",
                "    \"Typ {gender, plural, one {x} other {y}}\"",
                "    \"Typ {coins, select, a {x} other {y}}\"",
                "    \"Unbekannt {ghost, plural, one {a} other {b}}\"",
                "    return",
                "");
        Files.writeString(root.resolve("script.vjava"), source, StandardCharsets.UTF_8);

        List<VJavaLinter.LintIssue> found = byCode(VJavaLinter.lint(root), "ICU_SCHEMA_MISMATCH");

        assertEquals(List.of(lineOf(source, "Kaputt"), lineOf(source, "Typ {gender"), lineOf(source, "Typ {coins"),
                lineOf(source, "Unbekannt")), found.stream().map(VJavaLinter.LintIssue::lineNumber).toList(),
                found.toString());
        assertTrue(found.get(0).message().contains("other"), found.get(0).message());
        assertTrue(found.get(1).message().contains("int/double"), found.get(1).message());
        assertTrue(found.get(2).message().contains("enum"), found.get(2).message());
        assertTrue(found.get(3).message().contains("not declared"), found.get(3).message());
        assertEquals("script.vjava", found.get(0).sourceFile());
    }
}
