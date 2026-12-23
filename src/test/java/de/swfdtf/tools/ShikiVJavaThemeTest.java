package de.swfdtf.tools;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShikiVJavaThemeTest {

    private static final Pattern BLOCK = Pattern.compile(
            "<pre><code class=\"language-vjava\">(.*?)</code></pre>", Pattern.DOTALL);

    @Test
    void everyVJavaBlockInTheDocumentationPagesIsHighlighted() throws IOException {
        List<Path> pages;
        try (Stream<Path> list = Files.list(Path.of("docs"))) {
            pages = list.filter(p -> p.toString().endsWith(".html")).toList();
        }
        int blocks = 0;
        for (Path page : pages) {
            String html = Files.readString(page);
            assertEquals(ShikiVJavaTheme.highlightPage(html), html, page + ": ./gradlew highlightDocs ausführen");
            Matcher m = BLOCK.matcher(html);
            while (m.find()) {
                blocks++;
                assertTrue(m.group(1).contains("<span class=\"tok-"), page + ": " + m.group(1));
                assertTrue(html.contains("href=\"css/style.css\""), page.toString());
            }
        }
        assertTrue(blocks >= 50, "Blöcke: " + blocks);
        String css = Files.readString(Path.of("docs/css/style.css"));
        for (String kind : new String[] {"keyword", "string", "comment", "number", "variable", "java"}) {
            assertTrue(css.contains(".tok-" + kind + " {"), kind);
        }
    }

    @Test
    void tokensAreClassifiedAndTextIsPreserved() throws IOException {
        String source = "label start:\n    $ punkte = 10 // Kommentar\n    lena \"Zeig <b> & show\"\n"
                + "    show lena at left\n    set_show = 1\n    \"Weiter\" -> jump ende\n";
        String html = ShikiVJavaTheme.highlight(source);
        for (String expected : new String[] {
            "<span class=\"tok-keyword\">label</span>",
            "<span class=\"tok-variable\">$ punkte</span>",
            "<span class=\"tok-number\">10</span>",
            "<span class=\"tok-comment\">// Kommentar</span>",
            "<span class=\"tok-string\">&quot;Zeig &lt;b&gt; &amp; show&quot;</span>",
            "<span class=\"tok-keyword\">show</span> lena <span class=\"tok-keyword\">at</span> left",
            "-&gt; <span class=\"tok-keyword\">jump</span> ende",
            "    set_show = "}) {
            assertTrue(html.contains(expected), expected + " fehlt in " + html);
        }
        assertEquals(source, ShikiVJavaTheme.unescape(html.replaceAll("</?span[^>]*>", "")));
    }

    @Test
    void shikiAndPrismDefinitionsAreCommittedAndConsistent() throws IOException {
        for (String[] file : ShikiVJavaTheme.definitionFiles()) {
            assertEquals(file[1], Files.readString(Path.of("editors/highlighting", file[0])), file[0]);
        }
        JsonObject language = new Gson().fromJson(ShikiVJavaTheme.shikiLanguage(), JsonObject.class);
        assertEquals("source.vjava", language.get("scopeName").getAsString());
        Pattern story = Pattern.compile(language.getAsJsonArray("patterns").get(0).getAsJsonObject()
                .get("match").getAsString(), Pattern.MULTILINE);
        assertTrue(story.matcher("    scene bg_hof").find());
        assertTrue(ShikiVJavaTheme.prismDefinition().contains("Prism.languages.vjava"));
    }
}
