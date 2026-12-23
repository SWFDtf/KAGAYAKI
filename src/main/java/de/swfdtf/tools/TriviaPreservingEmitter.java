package de.swfdtf.tools;

import de.swfdtf.parser.GreenToken;
import de.swfdtf.parser.SyntaxNode;
import de.swfdtf.parser.SyntaxToken;
import de.swfdtf.parser.VJavaCstParser;
import de.swfdtf.parser.VJavaSyntaxKind;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.Function;

/**
 * Kommentar-erhaltende Code-Generierung für {@code .vjava}-Werkzeuge ({@code #5391}).
 *
 * <p>Werkzeuge ersetzen Textbereiche durch generierten Code ({@link Edit}). Alles außerhalb der Bereiche bleibt
 * byte-genau erhalten. Kommentare innerhalb eines ersetzten Bereichs, die der generierte Code nicht selbst enthält,
 * werden mit der Einrückung der ersten ersetzten Zeile direkt darüber eingefügt; Leerzeilen zwischen ihnen bleiben
 * als eine Leerzeile erhalten. Erfasst werden {@code #}- und {@code //}-Kommentare sowie die Java-Kommentare in
 * {@code @->{ … }<<}-Blöcken. Wandert ein Java-Blockkommentar aus seinem Block heraus, wird er zeilenweise als
 * {@code //}-Kommentar geschrieben.</p>
 */
public final class TriviaPreservingEmitter {

    private static final String JAVA_OPEN = "@->{";

    /**
     * Ersetzung eines Bereichs.
     *
     * @param start       erster ersetzter Offset
     * @param end         Offset hinter dem Bereich
     * @param replacement generierter Code
     */
    public record Edit(int start, int end, String replacement) {

        /**
         * Prüft den Bereich.
         *
         * @throws IllegalArgumentException bei ungültigem Bereich
         */
        public Edit {
            Objects.requireNonNull(replacement, "replacement");
            if (start < 0 || end < start) {
                throw new IllegalArgumentException("Ungültiger Bereich: " + start + ".." + end);
            }
        }
    }

    /**
     * Ein Kommentar im Quelltext.
     *
     * @param start Offset des Kommentaranfangs
     * @param end   Offset hinter dem Kommentar
     * @param text  Kommentar inklusive Markierung
     */
    public record Comment(int start, int end, String text) {
    }

    private TriviaPreservingEmitter() {
    }

    /**
     * Liefert alle Kommentare in Quellreihenfolge, auch die in Java-Blöcken.
     *
     * @param source Quelltext
     * @return Kommentare
     */
    public static List<Comment> comments(String source) {
        Objects.requireNonNull(source, "source");
        List<Comment> out = new ArrayList<>();
        int offset = 0;
        for (GreenToken token : VJavaCstParser.tokenize(source)) {
            String text = token.text();
            if (token.kind() == VJavaSyntaxKind.COMMENT) {
                out.add(new Comment(offset, offset + text.length(), text));
            } else if (isJavaBlock(token)) {
                scanJava(text, offset, out, new ArrayList<>());
            }
            offset += text.length();
        }
        return out;
    }

    /**
     * Liefert die Kommentare des Originals, die in der Ausgabe fehlen. Verglichen wird der Inhalt jeder
     * Kommentarzeile ohne Markierung, mit Vielfachheit.
     *
     * @param original Ausgangstext
     * @param output   erzeugter Text
     * @return fehlende Kommentarzeilen; leer, wenn alle erhalten sind
     */
    public static List<String> missingComments(String original, String output) {
        Map<String, Integer> available = new HashMap<>();
        for (Comment comment : comments(output)) {
            contentLines(comment.text()).forEach(line -> available.merge(line, 1, Integer::sum));
        }
        List<String> missing = new ArrayList<>();
        for (Comment comment : comments(original)) {
            for (String line : contentLines(comment.text())) {
                Integer left = available.get(line);
                if (left == null || left == 0) {
                    missing.add(line);
                } else {
                    available.put(line, left - 1);
                }
            }
        }
        return missing;
    }

    /**
     * Wendet die Ersetzungen an und bettet verdrängte Kommentare ein.
     *
     * @param source Quelltext
     * @param edits  überschneidungsfreie Ersetzungen
     * @return erzeugter Text
     * @throws IllegalArgumentException wenn sich Bereiche überschneiden, außerhalb liegen oder einen Kommentar
     *                                  bzw. eine Java-Block-Grenze durchschneiden
     */
    public static String emit(String source, List<Edit> edits) {
        Objects.requireNonNull(source, "source");
        List<Edit> sorted = new ArrayList<>(edits);
        sorted.sort(Comparator.comparingInt(Edit::start).thenComparingInt(Edit::end));
        List<Comment> comments = comments(source);
        List<GreenToken> tokens = VJavaCstParser.tokenize(source);
        String eol = source.contains("\r\n") ? "\r\n" : source.contains("\r") && !source.contains("\n") ? "\r" : "\n";
        TreeMap<Integer, StringBuilder> inserts = new TreeMap<>();
        int previousStart = 0;
        int previousEnd = 0;
        int previousAnchor = 0;
        for (Edit edit : sorted) {
            if (edit.start() < previousEnd || edit.end() > source.length()) {
                throw new IllegalArgumentException("Überschneidender oder zu großer Bereich: " + edit);
            }
            if (cutsJavaBlock(tokens, edit)) {
                throw new IllegalArgumentException("Bereich schneidet durch eine Java-Block-Grenze: " + edit);
            }
            Map<String, Integer> generated = new HashMap<>();
            comments(edit.replacement()).forEach(c -> generated.merge(c.text(), 1, Integer::sum));
            List<Comment> lost = new ArrayList<>();
            for (Comment c : comments) {
                if (c.end() <= edit.start() || c.start() >= edit.end()) {
                    continue;
                }
                if (c.start() < edit.start() || c.end() > edit.end()) {
                    throw new IllegalArgumentException("Bereich schneidet durch einen Kommentar: " + edit);
                }
                Integer n = generated.get(c.text());
                if (n != null && n > 0) {
                    generated.put(c.text(), n - 1);
                } else {
                    lost.add(c);
                }
            }
            int anchor = anchor(tokens, source, edit.start());
            if (anchor > previousStart && anchor < previousEnd) {
                anchor = previousAnchor;
            }
            previousAnchor = anchor;
            if (!lost.isEmpty()) {
                inserts.computeIfAbsent(anchor, key -> new StringBuilder())
                        .append(render(source, lost, anchor, insideJavaBlock(tokens, anchor), eol));
            }
            previousStart = edit.start();
            previousEnd = edit.end();
        }
        StringBuilder out = new StringBuilder(source.length());
        int copied = 0;
        for (Edit edit : sorted) {
            // Einfügungen liegen nie innerhalb eines früheren Bereichs: erst sie, dann die Ersetzung.
            for (Map.Entry<Integer, StringBuilder> e : inserts.subMap(copied, true, edit.start(), true).entrySet()) {
                out.append(source, copied, e.getKey()).append(e.getValue());
                copied = e.getKey();
            }
            inserts.headMap(edit.start(), true).clear();
            out.append(source, copied, edit.start()).append(edit.replacement());
            copied = edit.end();
        }
        return out.append(source, copied, source.length()).toString();
    }

    /**
     * Erzeugt Code für Syntaxknoten neu. Der äußerste Knoten, für den der Generator etwas liefert, wird ersetzt
     * (vom ersten bis zum letzten Nicht-Trivia-Token); seine Kinder werden dann nicht mehr besucht.
     *
     * @param source    Quelltext
     * @param generator liefert den neuen Code eines Knotens oder leer
     * @return erzeugter Text mit allen Kommentaren des Originals
     */
    public static String transform(String source, Function<SyntaxNode, Optional<String>> generator) {
        List<Edit> edits = new ArrayList<>();
        int covered = 0;
        for (SyntaxNode node : VJavaCstParser.parse(source).root().descendants()) {
            if (node.offset() < covered) {
                continue;
            }
            Optional<String> code = generator.apply(node);
            if (code.isEmpty()) {
                continue;
            }
            List<SyntaxToken> solid = node.tokens().stream().filter(t -> !t.kind().isTrivia()).toList();
            if (solid.isEmpty()) {
                continue;
            }
            int end = solid.get(solid.size() - 1).endOffset();
            edits.add(new Edit(solid.get(0).offset(), end, code.get()));
            covered = end;
        }
        return emit(source, edits);
    }

    private static boolean isJavaBlock(GreenToken token) {
        return token.kind() == VJavaSyntaxKind.JAVA_BLOCK
                || (token.kind() == VJavaSyntaxKind.ERROR_TOKEN && token.text().startsWith(JAVA_OPEN));
    }

    /** Sammelt Kommentare und mehrzeilige Konstrukte (Kommentare, Textblöcke) eines Java-Blocks. */
    private static void scanJava(String s, int base, List<Comment> comments, List<int[]> spans) {
        int n = s.length();
        int i = 0;
        while (i < n) {
            char c = s.charAt(i);
            if (s.startsWith("//", i)) {
                int end = i;
                while (end < n && s.charAt(end) != '\n' && s.charAt(end) != '\r') {
                    end++;
                }
                comments.add(new Comment(base + i, base + end, s.substring(i, end)));
                i = end;
            } else if (s.startsWith("/*", i)) {
                int close = s.indexOf("*/", i + 2);
                int end = close < 0 ? n : close + 2;
                comments.add(new Comment(base + i, base + end, s.substring(i, end)));
                spans.add(new int[] {base + i, base + end});
                i = end;
            } else if (s.startsWith("\"\"\"", i)) {
                int j = i + 3;
                while (j < n && !s.startsWith("\"\"\"", j)) {
                    j += s.charAt(j) == '\\' ? 2 : 1;
                }
                int end = Math.min(n, j + 3);
                spans.add(new int[] {base + i, base + end});
                i = end;
            } else if (c == '"' || c == '\'') {
                int j = i + 1;
                while (j < n && s.charAt(j) != c && s.charAt(j) != '\n') {
                    j += s.charAt(j) == '\\' ? 2 : 1;
                }
                i = Math.min(n, j + 1);
            } else {
                i++;
            }
        }
    }

    /** Zeilenanfang vor {@code position}, der nicht innerhalb eines mehrzeiligen Konstrukts liegt. */
    private static int anchor(List<GreenToken> tokens, String source, int position) {
        int line = lineStart(source, position);
        int offset = 0;
        for (GreenToken token : tokens) {
            int end = offset + token.width();
            if (offset < line && line < end) {
                if (!isJavaBlock(token)) {
                    return anchor(tokens, source, offset);
                }
                List<int[]> spans = new ArrayList<>();
                scanJava(token.text(), offset, new ArrayList<>(), spans);
                for (int[] span : spans) {
                    if (span[0] < line && line < span[1]) {
                        return anchor(tokens, source, span[0]);
                    }
                }
            }
            offset = end;
        }
        return line;
    }

    /** Ein Bereich muss einen Java-Block ganz enthalten, ganz in seinem Inneren liegen oder außerhalb bleiben. */
    private static boolean cutsJavaBlock(List<GreenToken> tokens, Edit edit) {
        int offset = 0;
        for (GreenToken token : tokens) {
            int end = offset + token.width();
            if (isJavaBlock(token) && edit.start() < end && edit.end() > offset) {
                boolean contains = edit.start() <= offset && edit.end() >= end;
                boolean within = edit.start() >= offset + JAVA_OPEN.length() && edit.end() <= end - 3;
                if (!contains && !within) {
                    return true;
                }
                List<int[]> spans = new ArrayList<>();
                scanJava(token.text(), offset, new ArrayList<>(), spans);
                for (int[] span : spans) {
                    boolean startInside = edit.start() > span[0] && edit.start() < span[1];
                    boolean endInside = edit.end() > span[0] && edit.end() < span[1];
                    if (startInside != endInside) {
                        return true;
                    }
                }
            }
            offset = end;
        }
        return false;
    }

    private static boolean insideJavaBlock(List<GreenToken> tokens, int position) {
        int offset = 0;
        for (GreenToken token : tokens) {
            if (offset < position && position < offset + token.width()) {
                return isJavaBlock(token);
            }
            offset += token.width();
        }
        return false;
    }

    private static int lineStart(String source, int position) {
        int i = position;
        while (i > 0 && source.charAt(i - 1) != '\n' && source.charAt(i - 1) != '\r') {
            i--;
        }
        return i;
    }

    private static String render(String source, List<Comment> lost, int anchor, boolean inJava, String eol) {
        int i = anchor;
        while (i < source.length() && (source.charAt(i) == ' ' || source.charAt(i) == '\t')) {
            i++;
        }
        String indent = source.substring(anchor, i);
        StringBuilder sb = new StringBuilder();
        boolean first = true;
        for (Comment c : lost) {
            if (!first && blankLineBefore(source, c.start())) {
                sb.append(eol);
            }
            first = false;
            String text = c.text();
            if (inJava && text.startsWith("#")) {
                sb.append(indent).append("//").append(text.substring(1)).append(eol);
            } else if (text.startsWith("/*") && !inJava) {
                for (String line : contentLines(text)) {
                    sb.append(indent).append("// ").append(line).append(eol);
                }
            } else {
                sb.append(indent).append(text).append(eol);
            }
        }
        return sb.toString();
    }

    private static boolean blankLineBefore(String source, int position) {
        int newlines = 0;
        for (int i = position - 1; i >= 0 && Character.isWhitespace(source.charAt(i)); i--) {
            if (source.charAt(i) == '\n') {
                newlines++;
            }
        }
        return newlines > 1;
    }

    private static List<String> contentLines(String comment) {
        String body = comment;
        if (body.startsWith("//")) {
            body = body.substring(2);
        } else if (body.startsWith("#")) {
            body = body.substring(1);
        } else if (body.startsWith("/*")) {
            body = body.substring(2, body.endsWith("*/") && body.length() >= 4 ? body.length() - 2 : body.length());
        }
        List<String> lines = new ArrayList<>();
        for (String line : body.split("\r\n|\n|\r")) {
            String stripped = line.strip();
            if (comment.startsWith("/*") && stripped.startsWith("*")) {
                stripped = stripped.substring(1).strip();
            }
            if (!stripped.isEmpty()) {
                lines.add(stripped);
            }
        }
        return lines;
    }
}
