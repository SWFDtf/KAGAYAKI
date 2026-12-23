package de.swfdtf.tools;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.xml.parsers.DocumentBuilderFactory;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GrammarRailroadDocsTest {

    private static final Path ROOT = Path.of(".");

    /** Regelnamen unabhängig vom Generator-Parser: Bezeichner am Zeilenanfang vor '='. */
    private static List<String> ruleNames(String text) {
        List<String> names = new ArrayList<>();
        Matcher m = Pattern.compile("(?m)^([A-Za-z_][A-Za-z0-9_]*)[ \\t]*=(?!>)").matcher(text);
        while (m.find()) {
            names.add(m.group(1));
        }
        return names;
    }

    @Test
    void everyGrammarRuleHasADiagramInTheCommittedReference() throws IOException {
        String page = Files.readString(ROOT.resolve(GrammarRailroadDocs.OUTPUT));
        String ungram = Files.readString(ROOT.resolve("src/main/resources/de/swfdtf/parser/vjava.ungram"));
        StringBuilder ebnf = new StringBuilder();
        Matcher block = Pattern.compile("```ebnf\\n(.*?)```", Pattern.DOTALL)
                .matcher(Files.readString(ROOT.resolve("docs/VJAVA_EBNF.md")).replace("\r\n", "\n"));
        while (block.find()) {
            ebnf.append(block.group(1));
        }
        List<String> core = ruleNames(ungram);
        List<String> story = ruleNames(ebnf.toString());
        assertTrue(core.size() > 40 && story.size() > 80, core.size() + " / " + story.size());
        for (String name : core) {
            assertTrue(page.contains("<h3 id=\"core-" + name + "\"><code>" + name
                    + "</code></h3>\n<div class=\"diagram\"><svg "), name);
        }
        for (String name : story) {
            assertTrue(page.contains("<h3 id=\"story-" + name + "\"><code>" + name
                    + "</code></h3>\n<div class=\"diagram\"><svg "), name);
        }
        assertEquals(core.size() + story.size(), page.split("<svg ", -1).length - 1);
    }

    @Test
    void committedReferenceIsUpToDate() throws IOException {
        assertEquals(GrammarRailroadDocs.generate(ROOT),
                Files.readString(ROOT.resolve(GrammarRailroadDocs.OUTPUT)),
                "./gradlew generateGrammarDiagrams ausführen");
    }

    @Test
    void everyDiagramIsWellFormedSvgAndShowsItsSymbols() throws Exception {
        var builder = DocumentBuilderFactory.newInstance().newDocumentBuilder();
        String page = Files.readString(ROOT.resolve(GrammarRailroadDocs.OUTPUT));
        Matcher svg = Pattern.compile("<svg .*?</svg>").matcher(page);
        while (svg.find()) {
            byte[] bytes = svg.group().getBytes(StandardCharsets.UTF_8);
            assertDoesNotThrow(() -> builder.parse(new ByteArrayInputStream(bytes)), svg.group());
        }
        var rules = GrammarRailroadDocs.parseEbnf("```ebnf\nA = \"x\" [ B ] { \"(*\" | C } ; (* c *)\n```");
        String drawn = GrammarRailroadDocs.svg("A", rules.get("A"));
        for (String symbol : new String[] {">x<", ">B<", ">(*<", ">C<"}) {
            assertTrue(drawn.contains(symbol), symbol);
        }
    }
}
