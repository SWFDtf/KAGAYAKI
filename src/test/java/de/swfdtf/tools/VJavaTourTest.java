package de.swfdtf.tools;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptRuntime;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft die 20 Lektionen der Tour ({@code #5393}). */
class VJavaTourTest {

    private static final Pattern DEFINE = Pattern.compile("(?m)^define (\\w+)");

    @Test
    void allTwentyLessonsAreSolvableAndRunInTheEngine(@TempDir Path dir) throws IOException {
        assertEquals(20, VJavaTour.lessons().size());
        for (VJavaTour.Lesson lesson : VJavaTour.lessons()) {
            assertTrue(VJavaTour.check(lesson.id(), lesson.solution()).solved(),
                    lesson.id() + ": " + VJavaTour.check(lesson.id(), lesson.solution()));
            assertTrue(VJavaTour.check(lesson.id(), lesson.example()).parsed(), "Beispiel " + lesson.id());
            assertFalse(VJavaTour.check(lesson.id(), lesson.starter()).solved(), "Starter " + lesson.id());
            runToEnd(dir.resolve("e" + lesson.id()), lesson.example());
            runToEnd(dir.resolve("s" + lesson.id()), lesson.solution());
        }
    }

    @Test
    void solutionsUseOnlyWordsAlreadyShown() {
        Set<String> shown = new HashSet<>();
        for (VJavaTour.Lesson lesson : VJavaTour.lessons()) {
            shown.addAll(words(lesson.example()));
            Set<String> needed = new HashSet<>(words(lesson.solution()));
            needed.removeAll(shown);
            assertEquals(Set.of(), needed, "Lektion " + lesson.id());
        }
    }

    /** Erstes Wort jeder Zeile; Sprechernamen und Texte werden vereinheitlicht. */
    private static Set<String> words(String source) {
        Set<String> speakers = new HashSet<>();
        Matcher m = DEFINE.matcher(source);
        while (m.find()) {
            speakers.add(m.group(1));
        }
        Set<String> words = new HashSet<>();
        for (String line : source.lines().map(String::strip).filter(l -> !l.isEmpty()).toList()) {
            String first = line.split("[ :]", 2)[0];
            words.add(line.startsWith("\"") ? "text" : speakers.contains(first) ? "speaker" : first);
        }
        return words;
    }

    private static void runToEnd(Path dir, String source) throws IOException {
        Files.createDirectories(dir);
        Files.writeString(dir.resolve("main.vjava"), source);
        EngineAPI engine = new EngineAPI(EngineConfig.builder().projectDir(dir).headless(true).build());
        engine.getLogger().setConsoleOutputEnabled(false);
        ScriptRuntime runtime = new ScriptRuntime(ProjectScanner.scan(dir), engine);
        runtime.start();
        List<ScriptRuntime.Status> ended = List.of(ScriptRuntime.Status.ENDED);
        for (int i = 0; i < 200 && !ended.contains(runtime.getStatus()); i++) {
            switch (runtime.getStatus()) {
                case WAITING_MENU -> runtime.choose(0);
                case WAITING_INPUT -> runtime.submitInput("Test");
                case PAUSING -> {
                    runtime.update(10.0);
                    if (runtime.getStatus() == ScriptRuntime.Status.PAUSING) {
                        runtime.advance();
                    }
                }
                default -> runtime.advance();
            }
        }
        assertEquals(ScriptRuntime.Status.ENDED, runtime.getStatus(), source);
    }
}
