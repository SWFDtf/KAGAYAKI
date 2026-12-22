package de.swfdtf.tools;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.swfdtf.parser.VJavaAst.ScriptFileAst;
import de.swfdtf.parser.VJavaParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest #5291: {@code editors/vscode} enthält Kommentar-Token, Klammerpaare, Einrückungsregel, Word-Pattern und
 * Snippets für vJava. Belegt wird die Einrückungsregel nach {@code label x:} über dieselbe Regex, die VS Code über
 * {@code indentationRules.increaseIndentPattern} auswertet, sowie die Gültigkeit der Snippets gegen den echten
 * {@link VJavaParser}. Das Verhalten im Editor selbst (Enter-Taste) wird hier nicht ausgeführt.
 */
class VSCodeLanguageConfigTest {

    private static final Path EDITOR_DIR = Path.of("editors", "vscode");

    @Test
    void labelLineWithColonIndentsNextLine() throws IOException {
        Pattern increase = Pattern.compile(
                readConfig().getAsJsonObject("indentationRules").get("increaseIndentPattern").getAsString());

        assertTrue(increase.matcher("label start:").find());
        assertTrue(increase.matcher("    label intro:").find());
        assertTrue(increase.matcher("label szene(a, b):").find());
        assertTrue(increase.matcher("label start:   # kommentar").find());
        assertFalse(increase.matcher("label start").find());
        assertFalse(increase.matcher("label start: jump intro").find());
        assertFalse(increase.matcher("    jump intro").find());
    }

    @Test
    void commentTokensAreAcceptedByEngineParser() throws IOException {
        assertEquals("#", readConfig().getAsJsonObject("comments").get("lineComment").getAsString());
        parseOk("# kommentar\nlabel start:\n    jump start\n");
        parseOk("// kommentar\nlabel start:\n    jump start\n");
    }

    @Test
    void bracketsAndQuotePairsCoverVJavaDelimiters() throws IOException {
        JsonObject config = readConfig();
        JsonArray brackets = config.getAsJsonArray("brackets");
        assertEquals(3, brackets.size());
        JsonArray auto = config.getAsJsonArray("autoClosingPairs");
        assertTrue(hasPair(auto, "\"", "\""));
        assertTrue(hasPair(auto, "'", "'"));
        assertTrue(hasPair(auto, "{", "}"));
    }

    @Test
    void manifestRegistersLanguageConfigurationAndSnippets() throws IOException {
        JsonObject manifest = JsonParser.parseString(
                Files.readString(EDITOR_DIR.resolve("package.json"), StandardCharsets.UTF_8)).getAsJsonObject();
        JsonObject language = manifest.getAsJsonObject("contributes").getAsJsonArray("languages").get(0)
                .getAsJsonObject();
        assertEquals("vjava", language.get("id").getAsString());
        assertTrue(language.getAsJsonArray("extensions").toString().contains(".vjava"));
        assertTrue(Files.isRegularFile(EDITOR_DIR.resolve(language.get("configuration").getAsString())));

        JsonObject snippets = manifest.getAsJsonObject("contributes").getAsJsonArray("snippets").get(0)
                .getAsJsonObject();
        assertEquals("vjava", snippets.get("language").getAsString());
        assertTrue(Files.isRegularFile(EDITOR_DIR.resolve(snippets.get("path").getAsString())));
    }

    @Test
    void snippetsParseWithEngineParser() throws IOException {
        JsonObject snippets = JsonParser.parseString(Files.readString(
                EDITOR_DIR.resolve("snippets").resolve("vjava.code-snippets"), StandardCharsets.UTF_8))
                .getAsJsonObject();

        ScriptFileAst label = parseOk(snippetText(snippets.getAsJsonObject("Label")));
        assertEquals(1, label.labels().size());

        ScriptFileAst screen = parseOk(snippetText(snippets.getAsJsonObject("Screen")));
        assertEquals(1, screen.screens().size());
    }

    private static JsonObject readConfig() throws IOException {
        return JsonParser.parseString(Files.readString(
                EDITOR_DIR.resolve("language-configuration.json"), StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static boolean hasPair(JsonArray pairs, String open, String close) {
        for (JsonElement element : pairs) {
            JsonObject pair = element.getAsJsonObject();
            if (open.equals(pair.get("open").getAsString()) && close.equals(pair.get("close").getAsString())) {
                return true;
            }
        }
        return false;
    }

    /** Ersetzt die Platzhalter {@code ${n:Standard}} durch ihren Standardtext und gibt den Snippet-Text aus. */
    private static String snippetText(JsonObject snippet) {
        StringBuilder text = new StringBuilder();
        for (JsonElement line : snippet.getAsJsonArray("body")) {
            text.append(line.getAsString()).append('\n');
        }
        return text.toString().replaceAll("\\$\\{\\d+:([^}]*)}", "$1").replaceAll("\\$\\{\\d+}", "");
    }

    private static ScriptFileAst parseOk(String source) {
        return VJavaParser.parse(Path.of("snippet.vjava"), source);
    }
}
