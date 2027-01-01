package de.swfdtf.tools;

import de.swfdtf.graphics.OpenTypeFontFile;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #2693}: jeder Screen in jeder Sprache, ohne fehlende Glyphen und Schlüssel. */
class LocaleSmokeRunnerTest {

    private static final List<String> LOCALES = List.of("deutsch", "english", "ar", "pl", "pseudo");

    @TempDir
    Path dir;

    // Die Schriften aus den Testressourcen, damit das Ergebnis nicht von Systemschriften abhängt.
    private static List<OpenTypeFontFile> fonts() throws IOException {
        Path folder = Path.of("src/test/resources/fonts/arabic");
        return List.of(OpenTypeFontFile.parse(Files.readAllBytes(folder.resolve("Cairo.ttf"))),
                OpenTypeFontFile.parse(Files.readAllBytes(folder.resolve("Amiri-Regular.ttf"))));
    }

    private Path project(String japanese) throws IOException {
        Files.writeString(dir.resolve("main.vjava"), "label start:\n    \"Hallo.\"\n    return\n\n"
                + "translate english strings:\n    old \"Hallo.\"\n    new \"Hello.\"\n\n"
                + "translate ar strings:\n    old \"Hallo.\"\n    new \"مرحبا.\"\n\n"
                + "translate pl strings:\n    old \"Hallo.\"\n    new \"Zażółć.\"\n" + japanese);
        return dir;
    }

    @Test
    void theBuiltInScreensPassInEveryLanguage() throws IOException {
        List<LocaleSmokeRunner.Finding> findings = LocaleSmokeRunner.run(project(""), fonts(), LOCALES);

        assertEquals("", LocaleSmokeRunner.report(findings));
    }

    @Test
    void aGlyphNoFontHasAndAnUnresolvedKeyAreReported() throws IOException {
        Path root = project("\ntranslate ja strings:\n    old \"Hallo.\"\n    new \"塔\"\n"
                + "    old \"x\"\n    new \"menu.start.title\"\n");

        String report = LocaleSmokeRunner.report(LocaleSmokeRunner.run(root, fonts(), List.of("ja")));

        assertTrue(report.contains("MissingGlyph U+5854"), report);
        assertTrue(report.contains("MissingKey menu.start.title"), report);
    }
}
