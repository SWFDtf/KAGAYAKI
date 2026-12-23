package de.swfdtf.tools;

import de.swfdtf.parser.DocCommentParser;
import de.swfdtf.parser.DocCommentParser.DocComment;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Erzeugt durchsuchbare HTML-Dokumentation aus {@code ///}-Kommentaren in {@code .vjava}-Dateien ({@code #5363}).
 *
 * <p>Ein Dokumentationsblock steht unmittelbar über seiner Deklaration. Jede Deklaration erhält einen Anker
 * {@code d<Zeile>} auf ihrer Seite. Querverweise {@code [[name]]} werden zu Links auf die Deklaration, deren Name
 * im Projekt eindeutig ist; unbekannte Namen bleiben als Text stehen, damit keine toten Links entstehen. Eine
 * Startseite {@code index.html} listet alle benannten Deklarationen alphabetisch auf. Code in Zäunen
 * ({@code ```}) wird als Beispiel ausgegeben.</p>
 */
public final class VJavaDocGenerator {

    /** Name der Startseite im Ausgabeverzeichnis. */
    public static final String INDEX_FILE = "index.html";

    private static final Pattern IDENTIFIER = Pattern.compile("[A-Za-z_][A-Za-z0-9_]*");
    private static final Pattern INLINE = Pattern.compile("\\[\\[([A-Za-z_][A-Za-z0-9_]*)]]|`([^`]+)`");

    private VJavaDocGenerator() {
    }

    /** Eine dokumentierte Deklaration mit ihrer Seite und ihrem Anker. */
    private record Decl(String page, String anchor, String name, String signature, DocComment doc) {
    }

    /**
     * Erzeugt die Dokumentation aller {@code .vjava}-Dateien unterhalb von {@code sourceRoot}.
     *
     * @param sourceRoot Quellverzeichnis mit {@code .vjava}-Dateien
     * @param outDir     Ausgabeverzeichnis (wird angelegt; vorhandene Seiten werden überschrieben)
     * @return Anzahl der dokumentierten Deklarationen
     * @throws IOException bei Lese- oder Schreibfehlern
     */
    public static int generate(Path sourceRoot, Path outDir) throws IOException {
        List<Path> sources;
        try (Stream<Path> walk = Files.walk(sourceRoot)) {
            sources = walk.filter(p -> p.getFileName().toString().endsWith(".vjava") && Files.isRegularFile(p))
                    .sorted().toList();
        }
        Map<String, List<Decl>> pages = new LinkedHashMap<>();
        for (Path source : sources) {
            String rel = sourceRoot.relativize(source).toString().replace('\\', '/');
            String page = rel.replace('/', '_').replaceAll("\\.vjava$", ".html");
            pages.put(page, parse(page, Files.readAllLines(source, StandardCharsets.UTF_8)));
        }
        Map<String, Decl> byName = new TreeMap<>();
        pages.values().forEach(decls -> decls.forEach(d -> {
            if (d.name() != null) {
                byName.putIfAbsent(d.name(), d);
            }
        }));
        Function<String, String> linkFor = name -> {
            Decl d = byName.get(name);
            return d == null ? null : d.page() + "#" + d.anchor();
        };

        Files.createDirectories(outDir);
        int count = 0;
        for (Map.Entry<String, List<Decl>> entry : pages.entrySet()) {
            count += entry.getValue().size();
            Files.writeString(outDir.resolve(entry.getKey()), renderPage(entry.getKey(), entry.getValue(), linkFor),
                    StandardCharsets.UTF_8);
        }
        Files.writeString(outDir.resolve(INDEX_FILE), renderIndex(pages, byName), StandardCharsets.UTF_8);
        return count;
    }

    private static List<Decl> parse(String page, List<String> lines) {
        List<Decl> decls = new ArrayList<>();
        List<String> pending = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i).strip();
            if (line.startsWith("///")) {
                String text = line.substring(3);
                pending.add(text.startsWith(" ") ? text.substring(1) : text);
            } else if (!pending.isEmpty() && !line.isEmpty() && !line.startsWith("//")) {
                decls.add(new Decl(page, "d" + (i + 1), nameOf(line), line, DocCommentParser.parse(pending)));
                pending.clear();
            }
        }
        return decls;
    }

    // Name = letzter Bezeichner vor dem ersten Zeichen von ( = : { oder ".
    private static String nameOf(String declaration) {
        int cut = declaration.length();
        for (char c : new char[] {'(', '=', ':', '{', '"'}) {
            int at = declaration.indexOf(c);
            if (at >= 0 && at < cut) {
                cut = at;
            }
        }
        Matcher m = IDENTIFIER.matcher(declaration.substring(0, cut));
        String last = null;
        while (m.find()) {
            last = m.group();
        }
        return last;
    }

    private static String renderPage(String page, List<Decl> decls, Function<String, String> linkFor) {
        StringBuilder html = new StringBuilder(htmlHead(page));
        html.append("<p><a href=\"").append(INDEX_FILE).append("\">Übersicht</a></p>\n");
        for (Decl d : decls) {
            html.append("<section id=\"").append(d.anchor()).append("\">\n<h3><code>")
                    .append(escape(d.signature())).append("</code></h3>\n");
            html.append(renderDoc(d.doc(), linkFor));
            html.append("</section>\n");
        }
        return html.append("</body>\n</html>\n").toString();
    }

    private static String renderIndex(Map<String, List<Decl>> pages, Map<String, Decl> byName) {
        StringBuilder html = new StringBuilder(htmlHead(INDEX_FILE));
        html.append("<h2>Deklarationen</h2>\n<ul>\n");
        byName.forEach((name, d) -> html.append("<li><a href=\"").append(escape(d.page())).append('#')
                .append(d.anchor()).append("\"><code>").append(escape(name)).append("</code></a></li>\n"));
        html.append("</ul>\n<h2>Seiten</h2>\n<ul>\n");
        pages.keySet().forEach(p -> html.append("<li><a href=\"").append(escape(p)).append("\">")
                .append(escape(p)).append("</a></li>\n"));
        return html.append("</ul>\n</body>\n</html>\n").toString();
    }

    private static String htmlHead(String title) {
        return "<!DOCTYPE html>\n<html lang=\"de\">\n<head>\n<meta charset=\"UTF-8\">\n<title>"
                + escape(title) + "</title>\n</head>\n<body>\n";
    }

    private static String renderDoc(DocComment doc, Function<String, String> linkFor) {
        StringBuilder html = new StringBuilder();
        boolean inCode = false;
        StringBuilder paragraph = new StringBuilder();
        for (String line : doc.body()) {
            String stripped = line.strip();
            if (stripped.startsWith("```")) {
                flush(paragraph, html, linkFor);
                html.append(inCode ? "</code></pre>\n" : "<pre><code>");
                inCode = !inCode;
            } else if (inCode) {
                html.append(escape(line)).append('\n');
            } else if (stripped.isEmpty()) {
                flush(paragraph, html, linkFor);
            } else {
                paragraph.append(stripped).append(' ');
            }
        }
        if (inCode) {
            html.append("</code></pre>\n");
        }
        flush(paragraph, html, linkFor);
        if (!doc.params().isEmpty()) {
            html.append("<h4>Parameter</h4>\n<ul>\n");
            doc.params().forEach((name, text) -> html.append("<li><code>").append(escape(name)).append("</code>")
                    .append(text.isEmpty() ? "" : " — " + inline(text, linkFor)).append("</li>\n"));
            html.append("</ul>\n");
        }
        if (doc.returns() != null) {
            html.append("<p><strong>Rückgabe:</strong> ").append(inline(doc.returns(), linkFor)).append("</p>\n");
        }
        return html.toString();
    }

    private static void flush(StringBuilder paragraph, StringBuilder html, Function<String, String> linkFor) {
        if (paragraph.isEmpty()) {
            return;
        }
        html.append("<p>").append(inline(paragraph.toString().strip(), linkFor)).append("</p>\n");
        paragraph.setLength(0);
    }

    // Escaping zuerst; [[name]] und `code` enthalten keine HTML-Sonderzeichen und bleiben erhalten.
    private static String inline(String text, Function<String, String> linkFor) {
        Matcher m = INLINE.matcher(escape(text));
        StringBuilder out = new StringBuilder();
        while (m.find()) {
            String replacement;
            if (m.group(1) != null) {
                String href = linkFor.apply(m.group(1));
                replacement = href == null ? "<code>" + m.group(1) + "</code>"
                        : "<a href=\"" + href + "\"><code>" + m.group(1) + "</code></a>";
            } else {
                replacement = "<code>" + m.group(2) + "</code>";
            }
            m.appendReplacement(out, Matcher.quoteReplacement(replacement));
        }
        m.appendTail(out);
        return out.toString();
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
