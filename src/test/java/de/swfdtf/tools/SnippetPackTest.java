package de.swfdtf.tools;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.xml.parsers.DocumentBuilderFactory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest {@code #5376}: Eine Snippet-Definition wird in das VSCode-/Neovim-JSON und in die
 * IntelliJ-Live-Template-Gruppe übersetzt. Das Erscheinen in einem echten Editor ist hier nicht geprüft.
 */
class SnippetPackTest {

    private static final Pattern VARIABLE_REFERENCE = Pattern.compile("\\$(V\\d+|END)\\$");

    @Test
    void vsCodeJsonContainsEverySnippetWithPrefixDescriptionAndEndPosition() {
        JsonObject root = JsonParser.parseString(SnippetPack.toVsCodeJson(SnippetPack.defaults())).getAsJsonObject();

        assertEquals(SnippetPack.defaults().size(), root.size());
        for (SnippetPack.Snippet snippet : SnippetPack.defaults()) {
            JsonObject entry = root.getAsJsonObject(snippet.prefix());
            assertEquals(snippet.prefix(), entry.get("prefix").getAsString());
            assertEquals(snippet.description(), entry.get("description").getAsString());
            String body = String.join("\n", entry.getAsJsonArray("body").asList().stream()
                    .map(e -> e.getAsString()).toList());
            assertTrue(body.endsWith("$0"), "Endposition fehlt: " + snippet.prefix());
        }
    }

    @Test
    void intelliJTemplatesDefineEveryReferencedVariable() throws Exception {
        String xml = SnippetPack.toIntelliJXml(SnippetPack.defaults());
        Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder()
                .parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));

        var templates = doc.getElementsByTagName("template");
        assertEquals(SnippetPack.defaults().size(), templates.getLength());
        for (int i = 0; i < templates.getLength(); i++) {
            Element template = (Element) templates.item(i);
            Set<String> defined = new HashSet<>();
            var variables = template.getElementsByTagName("variable");
            for (int v = 0; v < variables.getLength(); v++) {
                defined.add(((Element) variables.item(v)).getAttribute("name"));
            }
            Matcher reference = VARIABLE_REFERENCE.matcher(template.getAttribute("value"));
            while (reference.find()) {
                String name = reference.group(1);
                assertTrue("END".equals(name) || defined.contains(name),
                        "Variable " + name + " nicht definiert in " + template.getAttribute("name"));
            }
            assertTrue(template.getAttribute("value").contains("$END$"));
        }
    }

    @Test
    void intelliJTemplatesCarryVJavaContextAndEscapeNewlines() {
        String xml = SnippetPack.toIntelliJXml(List.of(new SnippetPack.Snippet("x", "a < b",
                "label ${1:n}:\n    return\n$0")));

        assertTrue(xml.contains("<option name=\"VJAVA\" value=\"true\" />"));
        assertTrue(xml.contains("&#10;"));
        assertTrue(xml.contains("a &lt; b"));
    }
}
