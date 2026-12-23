package de.swfdtf.tools;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Erzeugt Railroad-Diagramme (SVG) aller Grammatikregeln für die Sprachreferenz ({@code #5367}): die Kernsprache aus
 * {@code vjava.ungram} und die Story-DSL aus den {@code ebnf}-Blöcken von {@code docs/VJAVA_EBNF.md}.
 */
public final class GrammarRailroadDocs {

    /** Zieldatei relativ zur Repository-Wurzel. */
    public static final String OUTPUT = "docs/grammatik-diagramme.html";

    private static final String UNGRAM = "/de/swfdtf/parser/vjava.ungram";
    private static final int CHAR = 8;
    private static final int GAP = 16;
    private static final Pattern EBNF_BLOCK = Pattern.compile("```ebnf\\s*\\n(.*?)```", Pattern.DOTALL);
    private static final Pattern TOKEN = Pattern.compile(
            "\"[^\"]*\"|'[^']*'|[A-Za-z_][A-Za-z0-9_]*:?|[=;|*?(){}\\[\\]\\-]|\\S");

    private GrammarRailroadDocs() {
    }

    /** Knoten eines Regelrumpfs. */
    sealed interface Node {
    }

    record Terminal(String text) implements Node {
    }

    record Ref(String name) implements Node {
    }

    record Seq(List<Node> items) implements Node {
    }

    record Choice(List<Node> options) implements Node {
    }

    record Loop(Node item) implements Node {
    }

    private record Drawing(int width, int up, int down, String svg) {
    }

    /**
     * Zerlegt die Ungrammar in Regeln.
     *
     * @param text Inhalt von {@code vjava.ungram}
     * @return Regelname auf Rumpf in Dateireihenfolge
     */
    static Map<String, Node> parseUngram(String text) {
        StringBuilder source = new StringBuilder();
        for (String line : text.split("\n")) {
            String stripped = line.strip();
            if (!stripped.startsWith("//") && !stripped.startsWith("@")) {
                source.append(line).append('\n');
            }
        }
        List<String> tokens = tokens(source.toString());
        Map<String, Node> rules = new LinkedHashMap<>();
        int i = 0;
        while (i < tokens.size()) {
            String name = tokens.get(i);
            if (i + 1 >= tokens.size() || !tokens.get(i + 1).equals("=")) {
                throw new IllegalArgumentException("Regelkopf erwartet bei: " + name);
            }
            Cursor cursor = new Cursor(tokens, i + 2);
            rules.put(name, cursor.choice());
            i = cursor.position;
        }
        return rules;
    }

    /**
     * Zerlegt alle {@code ebnf}-Blöcke eines Markdown-Dokuments in Regeln.
     *
     * @param markdown Dokument
     * @return Regelname auf Rumpf in Dokumentreihenfolge
     */
    static Map<String, Node> parseEbnf(String markdown) {
        Map<String, Node> rules = new LinkedHashMap<>();
        Matcher block = EBNF_BLOCK.matcher(markdown.replace("\r\n", "\n"));
        while (block.find()) {
            List<String> tokens = tokens(stripEbnfComments(block.group(1)));
            int i = 0;
            while (i < tokens.size()) {
                Cursor cursor = new Cursor(tokens, i + 2);
                Node body = cursor.choice();
                if (!tokens.get(i + 1).equals("=") || cursor.position >= tokens.size()
                        || !tokens.get(cursor.position).equals(";")) {
                    throw new IllegalArgumentException("Ungültige EBNF-Regel: " + tokens.get(i));
                }
                rules.put(tokens.get(i), body);
                i = cursor.position + 1;
            }
        }
        return rules;
    }

    private static String stripEbnfComments(String text) {
        // Kommentarzeichen innerhalb von Terminalen (z. B. "(") bleiben erhalten.
        Matcher m = Pattern.compile("\"[^\"]*\"|'[^']*'|\\(\\*.*?\\*\\)", Pattern.DOTALL).matcher(text);
        return m.replaceAll(r -> r.group().startsWith("(*") ? " " : Matcher.quoteReplacement(r.group()));
    }

    private static List<String> tokens(String text) {
        List<String> out = new ArrayList<>();
        Matcher m = TOKEN.matcher(text);
        while (m.find()) {
            out.add(m.group());
        }
        return out;
    }

    private static final class Cursor {
        private final List<String> tokens;
        private int position;

        private Cursor(List<String> tokens, int position) {
            this.tokens = tokens;
            this.position = position;
        }

        private String peek(int offset) {
            return position + offset < tokens.size() ? tokens.get(position + offset) : "";
        }

        private Node choice() {
            if (peek(0).equals("|")) {
                position++;
            }
            List<Node> options = new ArrayList<>();
            options.add(sequence());
            while (peek(0).equals("|")) {
                position++;
                options.add(sequence());
            }
            return options.size() == 1 ? options.get(0) : new Choice(options);
        }

        private Node sequence() {
            List<Node> items = new ArrayList<>();
            while (position < tokens.size() && !List.of("|", ")", "]", "}", ";").contains(peek(0))
                    && !peek(1).equals("=")) {
                String token = tokens.get(position);
                if (token.endsWith(":") && token.length() > 1) {
                    position++;
                } else if (token.equals("-") && !items.isEmpty()) {
                    position++;
                    items.add(new Terminal("außer"));
                } else {
                    items.add(postfix());
                }
            }
            return items.size() == 1 ? items.get(0) : new Seq(items);
        }

        private Node postfix() {
            String token = tokens.get(position++);
            Node node = switch (token) {
                case "(" -> group(")");
                case "[" -> optional(group("]"));
                case "{" -> new Loop(group("}"));
                default -> token.startsWith("\"") || token.startsWith("'")
                        ? new Terminal(token.substring(1, token.length() - 1)) : new Ref(token);
            };
            while (peek(0).equals("*") || peek(0).equals("?")) {
                node = tokens.get(position++).equals("*") ? new Loop(node) : optional(node);
            }
            return node;
        }

        private Node group(String close) {
            Node inner = choice();
            if (!peek(0).equals(close)) {
                throw new IllegalArgumentException("'" + close + "' erwartet, gefunden: " + peek(0));
            }
            position++;
            return inner;
        }

        private static Node optional(Node node) {
            return new Choice(List.of(new Seq(List.of()), node));
        }
    }

    /**
     * Rendert eine Regel als eigenständiges SVG.
     *
     * @param name Regelname (Beschriftung für Vorleser)
     * @param body Rumpf
     * @return SVG-Element
     */
    static String svg(String name, Node body) {
        Drawing d = draw(body);
        int width = d.width() + 60;
        int height = d.up() + d.down() + 16;
        int y = d.up() + 8;
        return "<svg class=\"railroad\" role=\"img\" aria-label=\"Regel " + escape(name) + "\" width=\"" + width
                + "\" height=\"" + height + "\" viewBox=\"0 0 " + width + " " + height + "\">"
                + "<circle cx=\"6\" cy=\"" + y + "\" r=\"4\"/>" + path("M10 " + y + "H30")
                + "<g transform=\"translate(30," + y + ")\">" + d.svg() + "</g>"
                + path("M" + (30 + d.width()) + " " + y + "h20")
                + "<circle cx=\"" + (width - 6) + "\" cy=\"" + y + "\" r=\"4\"/></svg>";
    }

    private static Drawing draw(Node node) {
        if (node instanceof Terminal t) {
            return box(t.text(), "terminal", 11);
        }
        if (node instanceof Ref r) {
            return box(r.name(), "rule", 0);
        }
        if (node instanceof Seq seq) {
            return sequence(seq.items());
        }
        if (node instanceof Choice choice) {
            return choice(choice.options());
        }
        return loop(draw(((Loop) node).item()));
    }

    private static Drawing box(String text, String kind, int radius) {
        int width = text.codePointCount(0, text.length()) * CHAR + 20;
        return new Drawing(width, 11, 11, "<rect class=\"" + kind + "\" y=\"-11\" width=\"" + width
                + "\" height=\"22\" rx=\"" + radius + "\"/><text x=\"" + width / 2 + "\" y=\"4\">" + escape(text)
                + "</text>");
    }

    private static Drawing sequence(List<Node> items) {
        StringBuilder svg = new StringBuilder();
        int x = 0;
        int up = 0;
        int down = 0;
        for (int i = 0; i < items.size(); i++) {
            Drawing d = draw(items.get(i));
            if (i > 0) {
                svg.append(path("M" + x + " 0h" + GAP));
                x += GAP;
            }
            svg.append("<g transform=\"translate(").append(x).append(",0)\">").append(d.svg()).append("</g>");
            x += d.width();
            up = Math.max(up, d.up());
            down = Math.max(down, d.down());
        }
        return new Drawing(x, up, down, svg.toString());
    }

    private static Drawing choice(List<Node> options) {
        List<Drawing> drawings = options.stream().map(GrammarRailroadDocs::draw).toList();
        int inner = drawings.stream().mapToInt(Drawing::width).max().orElse(0);
        int width = inner + 40;
        StringBuilder svg = new StringBuilder();
        int y = 0;
        for (int i = 0; i < drawings.size(); i++) {
            Drawing d = drawings.get(i);
            if (i > 0) {
                y += drawings.get(i - 1).down() + d.up() + 8;
                svg.append(path("M6 0V" + y + "H20")).append(path("M" + (20 + d.width()) + " " + y + "H"
                        + (width - 6) + "V0"));
            } else {
                svg.append(path("M20 0")).append(path("M" + (20 + d.width()) + " 0H" + (width - 20)));
            }
            svg.append("<g transform=\"translate(20,").append(y).append(")\">").append(d.svg()).append("</g>");
        }
        svg.append(path("M0 0H20")).append(path("M" + (width - 20) + " 0H" + width));
        return new Drawing(width, drawings.get(0).up(), y + drawings.get(drawings.size() - 1).down(),
                svg.toString());
    }

    private static Drawing loop(Drawing item) {
        int width = item.width() + 40;
        int y = item.up() + 10;
        String svg = path("M0 0H" + width) + path("M" + (width - 6) + " 0V" + y + "H" + (20 + item.width()))
                + path("M20 " + y + "H6V0") + "<g transform=\"translate(20," + y + ")\">" + item.svg() + "</g>";
        return new Drawing(width, 11, y + item.down(), svg);
    }

    private static String path(String data) {
        return "<path d=\"" + data + "\"/>";
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    /**
     * Baut die Referenzseite.
     *
     * @param ungram   Inhalt von {@code vjava.ungram}
     * @param ebnfDoc  Inhalt von {@code docs/VJAVA_EBNF.md}
     * @return vollständiges HTML-Dokument
     */
    public static String generate(String ungram, String ebnfDoc) {
        StringBuilder html = new StringBuilder("""
                <!DOCTYPE html>
                <html lang="de">
                <head>
                  <meta charset="utf-8">
                  <meta name="viewport" content="width=device-width, initial-scale=1">
                  <title>vJava-Grammatikdiagramme</title>
                  <link rel="stylesheet" href="css/style.css">
                  <style>
                    main { max-width: 68rem; margin: 0 auto; padding: 1rem; }
                    .diagram { overflow-x: auto; }
                    .railroad path { fill: none; stroke: var(--text-muted); stroke-width: 1.5; }
                    .railroad circle { fill: var(--text-muted); }
                    .railroad rect { fill: var(--bg-surface); stroke: var(--border-strong); }
                    .railroad rect.terminal { fill: var(--accent-soft); stroke: var(--accent); }
                    .railroad text { fill: var(--text-primary); font: 13px var(--font-mono); text-anchor: middle; }
                  </style>
                </head>
                <body>
                <main>
                <h1>vJava-Grammatikdiagramme</h1>
                <p>Automatisch erzeugt von <code>GrammarRailroadDocs</code>. Zurück zur
                <a href="sprachreferenz.html">Sprachreferenz</a>.</p>
                """);
        section(html, "core", "Kernsprache", parseUngram(ungram));
        section(html, "story", "Story-DSL", parseEbnf(ebnfDoc));
        return html.append("</main>\n</body>\n</html>\n").toString();
    }

    private static void section(StringBuilder html, String prefix, String title, Map<String, Node> rules) {
        html.append("<h2>").append(title).append("</h2>\n");
        rules.forEach((name, body) -> {
            html.append("<h3 id=\"").append(prefix).append('-').append(name).append("\"><code>").append(name)
                    .append("</code></h3>\n<div class=\"diagram\">").append(svg(name, body)).append("</div>\n");
            List<String> refs = new ArrayList<>();
            references(body, rules, refs);
            if (!refs.isEmpty()) {
                html.append("<p>Verwendet:");
                refs.forEach(r -> html.append(" <a href=\"#").append(prefix).append('-').append(r).append("\">")
                        .append(r).append("</a>"));
                html.append("</p>\n");
            }
        });
    }

    private static void references(Node node, Map<String, Node> rules, List<String> out) {
        if (node instanceof Ref r && rules.containsKey(r.name()) && !out.contains(r.name())) {
            out.add(r.name());
        } else if (node instanceof Seq s) {
            s.items().forEach(n -> references(n, rules, out));
        } else if (node instanceof Choice c) {
            c.options().forEach(n -> references(n, rules, out));
        } else if (node instanceof Loop l) {
            references(l.item(), rules, out);
        }
    }

    /**
     * Erzeugt die Seite aus dem Repository-Stand.
     *
     * @param repoRoot Repository-Wurzel
     * @return HTML
     * @throws IOException bei Lesefehlern
     */
    public static String generate(Path repoRoot) throws IOException {
        try (InputStream in = GrammarRailroadDocs.class.getResourceAsStream(UNGRAM)) {
            if (in == null) {
                throw new IOException("Ressource fehlt: " + UNGRAM);
            }
            return generate(new String(in.readAllBytes(), StandardCharsets.UTF_8).replace("\r\n", "\n"),
                    Files.readString(repoRoot.resolve("docs/VJAVA_EBNF.md"), StandardCharsets.UTF_8));
        }
    }

    /**
     * Schreibt {@value #OUTPUT}.
     *
     * @param args optional die Repository-Wurzel
     * @throws IOException bei Ein-/Ausgabefehlern
     */
    public static void main(String[] args) throws IOException {
        Path root = Path.of(args.length > 0 ? args[0] : ".");
        Files.writeString(root.resolve(OUTPUT), generate(root), StandardCharsets.UTF_8);
    }
}
