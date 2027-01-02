package de.swfdtf.tools;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.parser.VJavaAst;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** {@code #2794}: Spielstände aus jeder Sprache in jeder anderen laden, 5 × 5. */
class CrossLocaleSaveLoadTest {

    private static final List<String> LANGUAGES = List.of("deutsch", "english", "ja", "ar", "pl");
    private static final Map<String, List<String>> TEXTS = Map.of(
            "deutsch", List.of("Der Turm.", "Turm", "Finde den Turm"),
            "english", List.of("The tower.", "Tower", "Find the tower"),
            "ja", List.of("塔だ。", "塔", "塔を探せ"),
            "ar", List.of("البرج.", "برج", "جد البرج"),
            "pl", List.of("Wieża.", "Wieża", "Znajdź wieżę"));

    @TempDir
    Path dir;

    @Test
    void everySaveLoadsInEveryLanguage() throws IOException {
        StringBuilder script = new StringBuilder("label start:\n    \"Der Turm.\"\n    return\n");
        for (String language : LANGUAGES.subList(1, LANGUAGES.size())) {
            List<String> t = TEXTS.get(language);
            script.append("\ntranslate ").append(language).append(" strings:\n    old \"Der Turm.\"\n    new \"")
                    .append(t.get(0)).append("\"\n    old \"codex.tower\"\n    new \"").append(t.get(1))
                    .append("\"\n    old \"quest.find\"\n    new \"").append(t.get(2)).append("\"\n");
        }
        Files.writeString(dir.resolve("main.vjava"), script);
        VJavaAst.ProjectAst project = ProjectScanner.scan(dir);

        for (String from : LANGUAGES) {
            ScriptSession writer = session(project, from);
            writer.start("start");
            writer.saveToSlot("slot_" + from, from, 0, 0, null);
            for (String to : LANGUAGES) {
                ScriptSession reader = session(project, to);
                reader.loadFromSlot("slot_" + from);

                List<String> expected = TEXTS.get(to);
                String pair = from + " nach " + to;
                assertEquals(expected.get(0), reader.getRuntime().getActiveDialogue().interpolatedText(), pair);
                if (!"deutsch".equals(to)) {
                    assertEquals(expected.get(1), reader.getLocalizationManager().translateUi("codex.tower", "?"),
                            pair);
                    assertEquals(expected.get(2), reader.getLocalizationManager().translateUi("quest.find", "?"),
                            pair);
                }
            }
        }
    }

    private ScriptSession session(VJavaAst.ProjectAst project, String language) throws IOException {
        ScriptSession session = new ScriptSession(project,
                new EngineAPI(EngineConfig.builder().projectDir(dir).headless(true).build()));
        session.getPreferencesState().setLanguage(language);
        session.getLocalizationManager().setLanguage(language);
        return session;
    }
}
