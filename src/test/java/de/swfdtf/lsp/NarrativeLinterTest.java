package de.swfdtf.lsp;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft die story-spezifischen Diagnosen ({@code #5266}) an einem Testprojekt mit fünf eingebauten Fehlern. */
class NarrativeLinterTest {

    private static final Path FILE = Path.of("story.vjava");

    /** Zeilen: 2 Charakter ohne Dialog, 6 nie gesetztes Flag, 9 und 12 unerreichbar, 15 Sackgasse. */
    private static final String FIVE_ERRORS = """
            define lena = Character("Lena")
            define tom = Character("Tom")
            default punkte = 0
            label start:
                lena "Hallo"
                if geheim:
                    lena "Geheim"
                jump sackgasse
            label verwaist:
                lena "Nie erreicht"
                return
            label verwaist2:
                lena "Auch nie"
                return
            label sackgasse:
                $ punkte = 1
            """;

    @Test
    void reportsAllFiveBuiltInStoryErrorsWithCodeAndLine() {
        List<NarrativeLinter.Finding> found = NarrativeLinter.lint(Map.of(FILE, FIVE_ERRORS));

        assertEquals(5, found.size(), () -> "Befunde: " + found);
        assertEquals(List.of(
                        NarrativeLinter.CODE_CHARACTER_WITHOUT_DIALOG + "@2",
                        NarrativeLinter.CODE_NEVER_SET_FLAG + "@6",
                        NarrativeLinter.CODE_UNREACHABLE + "@9",
                        NarrativeLinter.CODE_UNREACHABLE + "@12",
                        NarrativeLinter.CODE_DEAD_END_WITHOUT_RETURN + "@15"),
                found.stream().map(f -> f.code() + "@" + f.line()).toList());
    }

    @Test
    void cleanProjectHasNoFindings() {
        String clean = """
                define lena = Character("Lena")
                label start:
                    lena "Hi"
                    return
                """;

        assertTrue(NarrativeLinter.lint(Map.of(FILE, clean)).isEmpty());
    }

    @Test
    void flagSetByDefaultDeclarationIsNotReportedAsNeverSet() {
        String source = """
                default geheim = false
                label start:
                    if geheim:
                        return
                    return
                """;

        assertTrue(NarrativeLinter.lint(Map.of(FILE, source)).isEmpty());
    }

    @Test
    void unparsableFileIsSkippedWhileValidFilesStillGetDiagnostics() {
        Map<Path, String> sources = new LinkedHashMap<>();
        sources.put(Path.of("broken.vjava"), "label start:\n    $ = =\n");
        sources.put(FILE, "label start:\n    return\nlabel verwaist:\n    return\n");

        List<NarrativeLinter.Finding> found = NarrativeLinter.lint(sources);

        assertEquals(List.of(NarrativeLinter.CODE_UNREACHABLE + "@3"),
                found.stream().map(f -> f.code() + "@" + f.line()).toList());
    }
}
