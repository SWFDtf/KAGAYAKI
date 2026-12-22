package de.swfdtf.parser;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Objects;

/**
 * Offside-Regel für block-basierte Dialogabschnitte ({@code #5332}): erzeugt aus der Einrückung virtuelle
 * {@code INDENT}- und {@code DEDENT}-Token. Innerhalb offener Klammern und in {@code @->{ ... }<<}-Blöcken gilt die
 * Regel nicht. Tabs und Leerzeichen werden nie ineinander umgerechnet: Die Einrückung einer Zeile muss zeichengenau
 * auf der des offenen Blocks aufbauen und darf in der ganzen Datei nur eine der beiden Zeichenarten verwenden. Pro
 * Datei entsteht für diesen Fehler genau eine Diagnose an der ersten betroffenen Zeile.
 */
public final class LayoutResolver {

    /** Art eines Layout-Tokens. */
    public enum Kind {
        /** Inhaltszeile. */
        LINE,
        /** Virtueller Blockbeginn. */
        INDENT,
        /** Virtuelles Blockende. */
        DEDENT
    }

    /**
     * Layout-Token.
     *
     * @param kind Art
     * @param text getrimmter Zeileninhalt bei {@link Kind#LINE}, sonst leer
     * @param line 1-basierte Zeile
     */
    public record LayoutToken(Kind kind, String text, int line) {
    }

    /**
     * Ergebnis.
     *
     * @param tokens      Token mit ausgeglichenen INDENT/DEDENT
     * @param diagnostics höchstens eine Diagnose je Fehlerart
     */
    public record Result(List<LayoutToken> tokens, List<VJavaDiagnostic> diagnostics) {
    }

    private LayoutResolver() {
    }

    /**
     * Löst das Layout eines Skripts auf.
     *
     * @param source     Quelltext
     * @param sourceFile Dateiname für Diagnosen
     * @return Token und Diagnosen
     */
    public static Result resolve(String source, String sourceFile) {
        Objects.requireNonNull(source, "source");
        List<LayoutToken> tokens = new ArrayList<>();
        List<VJavaDiagnostic> diagnostics = new ArrayList<>();
        Deque<String> stack = new ArrayDeque<>();
        stack.push("");
        char fileIndent = 0;
        boolean mixedReported = false;
        boolean alignmentReported = false;
        boolean javaBlock = false;
        int depth = 0;
        int number = 0;
        for (String raw : source.split("\r\n|\r|\n", -1)) {
            number++;
            String line = number == 1 && raw.startsWith("\uFEFF") ? raw.substring(1) : raw;
            if (javaBlock) {
                javaBlock = !line.contains("}<<");
                continue;
            }
            int end = 0;
            while (end < line.length() && (line.charAt(end) == ' ' || line.charAt(end) == '\t')) {
                end++;
            }
            String content = line.substring(end).stripTrailing();
            if (content.isEmpty() || content.startsWith("#") || content.startsWith("//")) {
                continue;
            }
            boolean continuation = depth > 0;
            depth = Math.max(0, depth + bracketDelta(content));
            javaBlock = content.contains("@->{") && !content.contains("}<<");
            if (!continuation) {
                String indent = line.substring(0, end);
                if (!indent.isEmpty()) {
                    char expected = fileIndent != 0 ? fileIndent : indent.charAt(0);
                    int bad = 0;
                    while (bad < indent.length() && indent.charAt(bad) == expected) {
                        bad++;
                    }
                    if (bad < indent.length() && !mixedReported) {
                        mixedReported = true;
                        diagnostics.add(new VJavaDiagnostic(VJavaDiagnostic.Code.MIXED_INDENTATION,
                                VJavaDiagnostic.Severity.ERROR, "Gemischte Einrückung: " + name(indent.charAt(bad))
                                + " in Zeile " + number + ", Spalte " + (bad + 1) + ", die Datei rückt aber mit "
                                + name(expected) + " ein. Bitte durchgehend " + name(expected) + " verwenden.",
                                sourceFile, number, bad + 1));
                    }
                    fileIndent = expected;
                }
                // Nach der Mischungs-Diagnose zählt nur noch die Länge, damit keine Folgefehler entstehen.
                if (indent.length() > stack.peek().length()) {
                    stack.push(indent);
                    tokens.add(new LayoutToken(Kind.INDENT, "", number));
                } else {
                    while (indent.length() < stack.peek().length()) {
                        stack.pop();
                        tokens.add(new LayoutToken(Kind.DEDENT, "", number));
                    }
                    if (indent.length() != stack.peek().length() && !mixedReported && !alignmentReported) {
                        alignmentReported = true;
                        diagnostics.add(new VJavaDiagnostic(VJavaDiagnostic.Code.INCONSISTENT_DEDENT,
                                VJavaDiagnostic.Severity.ERROR,
                                "Ausrückung passt zu keinem offenen Block (Zeile " + number + ").",
                                sourceFile, number, end + 1));
                    }
                    if (indent.length() > stack.peek().length()) {
                        stack.push(indent);
                        tokens.add(new LayoutToken(Kind.INDENT, "", number));
                    }
                }
            }
            tokens.add(new LayoutToken(Kind.LINE, content, number));
        }
        while (stack.size() > 1) {
            stack.pop();
            tokens.add(new LayoutToken(Kind.DEDENT, "", number));
        }
        return new Result(List.copyOf(tokens), List.copyOf(diagnostics));
    }

    private static String name(char c) {
        return c == '\t' ? "Tabulator" : "Leerzeichen";
    }

    private static int bracketDelta(String content) {
        int delta = 0;
        char quote = 0;
        for (int i = 0; i < content.length(); i++) {
            char c = content.charAt(i);
            if (quote != 0) {
                if (c == '\\') {
                    i++;
                } else if (c == quote) {
                    quote = 0;
                }
            } else if (c == '"' || c == '\'') {
                quote = c;
            } else if (c == '#' || c == '/' && i + 1 < content.length() && content.charAt(i + 1) == '/') {
                break;
            } else if (c == '(' || c == '[' || c == '{') {
                delta++;
            } else if (c == ')' || c == ']' || c == '}') {
                delta--;
            }
        }
        return delta;
    }
}
