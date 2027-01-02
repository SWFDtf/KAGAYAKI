package de.swfdtf.parser;

import de.swfdtf.state.LocalizationManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** {@code #2679}: Verschobene Zeilen behalten ihre Übersetzung. */
class Chapter9MovedLinesTest {

    @TempDir
    Path dir;

    private static final String BLOCK = IntStream.range(0, 20)
            .mapToObj(i -> "    \"Zeile " + i + "\"\n").collect(Collectors.joining());

    @Test
    void movingTwentyLinesToAnotherFileKeepsEveryTranslation() throws IOException {
        Files.writeString(dir.resolve("main.vjava"), "label start:\n" + BLOCK);
        String template = VJavaLocalizationBridge.extractTranslationTemplate(ProjectScanner.scan(dir), "english");
        int i = 0;
        while (template.contains("\n    \"\"\n")) {
            template = template.replaceFirst("\n    \"\"\n", "\n    \"Line " + i++ + "\"\n");
        }
        Files.createDirectories(dir.resolve("tl/english"));
        Files.writeString(dir.resolve("tl/english/main.vjava"), template);

        Files.writeString(dir.resolve("main.vjava"), "label start:\n    jump moved\n");
        Files.writeString(dir.resolve("chapter2.vjava"), "label moved:\n" + BLOCK);
        LocalizationManager manager = new LocalizationManager();
        VJavaLocalizationBridge.indexProject(manager, ProjectScanner.scan(dir));
        manager.setLanguage("english");

        for (int line = 0; line < 20; line++) {
            assertEquals("Line " + line, manager.translateDialogue("chapter2.vjava:" + line, "Zeile " + line));
        }
    }
}
