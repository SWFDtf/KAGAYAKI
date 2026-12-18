package de.swfdtf.tools;

import de.swfdtf.parser.VJavaParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztests für {@code #4250} (Narrative-Linter mit Fehlerschwelle für {@code checkNarrative}) und
 * {@code #4244} (Flag-Abhängigkeitsanalyse mit {@code NAR002_ORPHAN_FLAG}).
 */
class NarrativeLinterTest {

    /** Schreibt eine Skriptdatei in das Projektverzeichnis. */
    private static void write(Path root, String name, String source) throws IOException {
        Files.writeString(root.resolve(name), source, StandardCharsets.UTF_8);
    }

    /** Eine Schreibstelle ohne Lesestelle in der Szene {@code start}, eine gelesene Stelle. */
    private static final String ORPHAN_SCRIPT = """
            define hero = Character("Held")
            label start:
                $ verwaist = 1
                $ gelesen = 2
                hero "Hallo"
                if gelesen >= 1:
                    hero "Ja"
                jump ende
            label ende:
                hero "Ende"
            """;

    /** Schreibstelle in {@code start}, Lesestelle nur in der Szene {@code ende}. */
    private static final String CROSS_SCENE_SCRIPT = """
            define hero = Character("Held")
            label start:
                $ quer_flag = 1
                jump ende
            label ende:
                if quer_flag >= 1:
                    hero "Ende"
            """;

    @Test
    void orphanFlagWriteIsReportedWithExactFileAndLine(@TempDir Path root) throws IOException {
        write(root, "start.vjava", ORPHAN_SCRIPT);

        List<NarrativeLinter.Diagnostic> orphans = StoryFlagDependencyAnalyzer.analyze(
                List.of(VJavaParser.parse(root.resolve("start.vjava"))));

        assertEquals(1, orphans.size(), "genau eine verwaiste Schreibstelle");
        NarrativeLinter.Diagnostic orphan = orphans.get(0);
        assertEquals(StoryFlagDependencyAnalyzer.CODE_ORPHAN_FLAG, orphan.code());
        assertEquals(NarrativeLinter.Severity.WARNING, orphan.severity());
        assertTrue(orphan.sourceFile().endsWith("start.vjava"), orphan.sourceFile());
        assertEquals(3, orphan.lineNumber(), "Zeile der Zuweisung '$ verwaist = 1'");
        assertTrue(orphan.message().contains("verwaist"));
    }

    @Test
    void flagReadInAnotherSceneIsNotOrphan(@TempDir Path root) throws IOException {
        write(root, "story.vjava", CROSS_SCENE_SCRIPT);

        NarrativeLinter.Report report = NarrativeLinter.lint(root);

        assertEquals(0, report.diagnostics().stream()
                .filter(d -> d.code().equals(StoryFlagDependencyAnalyzer.CODE_ORPHAN_FLAG)).count(),
                "Lesestelle in Szene ende zählt projektweit");
    }

    @Test
    void emptyChoiceIsAnErrorAndAbortsReport(@TempDir Path root) throws IOException {
        write(root, "menu.vjava", """
                define hero = Character("Held")
                label start:
                    menu "Wahl":
                        "":
                            hero "Leer"
                        "Weiter":
                            jump ende
                label ende:
                    hero "Ende"
                """);

        NarrativeLinter.Report report = NarrativeLinter.lint(root);

        assertTrue(report.hasErrors(), report.summary());
        assertTrue(report.diagnostics().stream().anyMatch(d -> d.code().equals(NarrativeLinter.CODE_EMPTY_CHOICE)
                && d.severity() == NarrativeLinter.Severity.ERROR), report.summary());
    }

    @Test
    void unknownSpeakerIsAnError(@TempDir Path root) throws IOException {
        write(root, "geist.vjava", """
                label start:
                    geist "Buh"
                """);

        NarrativeLinter.Report report = NarrativeLinter.lint(root);

        assertTrue(report.diagnostics().stream().anyMatch(d -> d.code().equals(NarrativeLinter.CODE_UNKNOWN_SPEAKER)
                && d.severity() == NarrativeLinter.Severity.ERROR), report.summary());
    }

    @Test
    void cliReturnsOneForErrorsWithSummary(@TempDir Path root) throws IOException {
        write(root, "geist.vjava", """
                label start:
                    geist "Buh"
                """);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ByteArrayOutputStream err = new ByteArrayOutputStream();

        int exit = NarrativeLintCli.run(new String[] {root.toString()},
                new PrintStream(out, true, StandardCharsets.UTF_8), new PrintStream(err, true, StandardCharsets.UTF_8));

        assertEquals(NarrativeLintCli.EXIT_ERRORS, exit);
        String text = out.toString(StandardCharsets.UTF_8);
        assertTrue(text.contains("Narrative lint: errors="), text);
        assertTrue(text.contains(NarrativeLinter.CODE_UNKNOWN_SPEAKER), text);
    }

    @Test
    void cliReturnsZeroWithoutErrors(@TempDir Path root) throws IOException {
        write(root, "clean.vjava", """
                define hero = Character("Held")
                label start:
                    hero "Hallo"
                    jump ende
                label ende:
                    hero "Ende"
                """);
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        int exit = NarrativeLintCli.run(new String[] {root.toString()},
                new PrintStream(out, true, StandardCharsets.UTF_8),
                new PrintStream(new ByteArrayOutputStream(), true, StandardCharsets.UTF_8));

        assertEquals(NarrativeLintCli.EXIT_OK, exit);
        assertFalse(out.toString(StandardCharsets.UTF_8).contains("[ERROR]"));
    }

    @Test
    void cliReturnsUsageCodeForMissingDirectory() {
        int exit = NarrativeLintCli.run(new String[] {"/does/not/exist/kagayaki"},
                new PrintStream(new ByteArrayOutputStream(), true, StandardCharsets.UTF_8),
                new PrintStream(new ByteArrayOutputStream(), true, StandardCharsets.UTF_8));

        assertEquals(NarrativeLintCli.EXIT_USAGE, exit);
    }
}
