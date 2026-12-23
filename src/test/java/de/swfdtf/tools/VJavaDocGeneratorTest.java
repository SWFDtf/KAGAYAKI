package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft {@link VJavaDocGenerator}: Querverweise, Beispiele und ein interner Linkcheck ohne tote Links ({@code #5363}).
 */
class VJavaDocGeneratorTest {

    private static final Pattern HREF = Pattern.compile("href=\"([^\"]+)\"");

    @TempDir
    Path tmp;

    @Test
    void generatedPagesHaveNoDeadLinks() throws IOException {
        Path src = writeFixtureSources();
        Path out = tmp.resolve("docs");

        int count = VJavaDocGenerator.generate(src, out);

        assertEquals(2, count, "zwei dokumentierte Deklarationen; der lose Kommentar ohne Deklaration zählt nicht");
        String page = Files.readString(out.resolve("a.html"), StandardCharsets.UTF_8);
        assertTrue(page.contains("href=\"sub_b.html#d"), "Querverweis auf greet zeigt auf die andere Seite");
        assertTrue(page.contains("<code>unknownThing</code>") && !page.contains("href=\"unknownThing"),
                "unbekannter Querverweis bleibt Text ohne Link");
        assertTrue(page.contains("<code>code</code>"), "Backtick-Code wird ausgezeichnet");
        assertLinksResolve(out);
    }

    @Test
    void examplesRenderAsCodeAndIndexListsNamedDeclarations() throws IOException {
        Path src = writeFixtureSources();
        Path out = tmp.resolve("docs");
        VJavaDocGenerator.generate(src, out);

        String example = Files.readString(out.resolve("sub_b.html"), StandardCharsets.UTF_8);
        assertTrue(example.contains("<pre><code>call start\n</code></pre>"), "Beispiel als Codeblock");
        assertTrue(example.contains("href=\"a.html#d"), "Querverweis auf start zeigt auf a.html");

        String index = Files.readString(out.resolve(VJavaDocGenerator.INDEX_FILE), StandardCharsets.UTF_8);
        assertTrue(index.contains("<code>greet</code>") && index.contains("<code>start</code>"));
        assertLinksResolve(out);
    }

    @Test
    void escapesHtmlInDocumentation() throws IOException {
        Path src = Files.createDirectories(tmp.resolve("src"));
        Files.writeString(src.resolve("x.vjava"),
                "/// Vergleich a < b & \"c\"\nvar limit = 3\n", StandardCharsets.UTF_8);
        Path out = tmp.resolve("docs");

        VJavaDocGenerator.generate(src, out);

        String page = Files.readString(out.resolve("x.html"), StandardCharsets.UTF_8);
        assertTrue(page.contains("a &lt; b &amp; &quot;c&quot;"));
        assertFalse(page.contains("a < b"));
        assertLinksResolve(out);
    }

    private Path writeFixtureSources() throws IOException {
        Path src = tmp.resolve("src");
        Files.createDirectories(src.resolve("sub"));
        Files.writeString(src.resolve("a.vjava"), String.join("\n",
                "/// Begrüßt den Spieler.",
                "/// Verwendet [[greet]] und [[unknownThing]] sowie `code`.",
                "/// @param name Name der Person",
                "/// @returns Text, siehe [[greet]]",
                "label start:",
                "",
                "/// Ohne Dokumentation folgt kein Eintrag.",
                "",
                "") + "\n", StandardCharsets.UTF_8);
        Files.writeString(src.resolve("sub").resolve("b.vjava"), String.join("\n",
                "/// Ein Beispiel:",
                "/// ```",
                "/// call start",
                "/// ```",
                "/// Siehe [[start]].",
                "label greet:",
                ""), StandardCharsets.UTF_8);
        return src;
    }

    // Prüft jeden internen Link: Zieldatei muss existieren; ein Anker muss als id in dieser Datei vorkommen.
    private static void assertLinksResolve(Path out) throws IOException {
        int checked = 0;
        List<String> dead = new ArrayList<>();
        try (Stream<Path> files = Files.list(out)) {
            for (Path page : files.filter(p -> p.toString().endsWith(".html")).toList()) {
                String html = Files.readString(page, StandardCharsets.UTF_8);
                Matcher m = HREF.matcher(html);
                while (m.find()) {
                    String href = m.group(1);
                    int hash = href.indexOf('#');
                    String file = hash < 0 ? href : href.substring(0, hash);
                    String anchor = hash < 0 ? null : href.substring(hash + 1);
                    Path target = file.isEmpty() ? page : out.resolve(file);
                    checked++;
                    if (!Files.isRegularFile(target)) {
                        dead.add(href + " (in " + page.getFileName() + ")");
                        continue;
                    }
                    if (anchor != null && !Files.readString(target, StandardCharsets.UTF_8)
                            .contains("id=\"" + anchor + "\"")) {
                        dead.add(href + " (Anker fehlt, in " + page.getFileName() + ")");
                    }
                }
            }
        }
        assertTrue(checked > 0, "es gibt interne Links zu prüfen");
        assertEquals(List.of(), dead, "tote Links");
    }
}
