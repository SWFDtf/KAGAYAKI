package de.swfdtf.git;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Leichtgewichtiges, zustandsbehaftetes Syntax-Highlighting für den Git-Diff-Viewer ({@code #1237}): Schlüsselwörter,
 * Zeichenketten, Kommentare (auch mehrzeilig) und Zahlen für Java/vJava-artige Quelltexte und JSON.
 *
 * <p>Die Token-Bereiche beziehen sich auf den Anzeigetext der Zeile ohne Zeilenende.</p>
 */
public final class GitSyntaxHighlighter {

    private static final Set<String> KEYWORDS = Set.of(
            "abstract", "assert", "boolean", "break", "byte", "case", "catch", "char", "class", "const", "continue",
            "default", "do", "double", "else", "enum", "extends", "final", "finally", "float", "for", "goto", "if",
            "implements", "import", "instanceof", "int", "interface", "long", "native", "new", "package", "private",
            "protected", "public", "record", "return", "short", "static", "super", "switch", "synchronized", "this",
            "throw", "throws", "try", "var", "void", "volatile", "while", "true", "false", "null");

    /** Unterstützte Sprachen. */
    public enum Language {
        /** Java, vJava, GLSL und ähnliche C-artige Syntax. */
        JAVA,
        /** JSON. */
        JSON,
        /** Kein Highlighting. */
        PLAIN;

        /**
         * Wählt die Sprache anhand der Dateiendung.
         *
         * @param path Dateipfad
         * @return passende Sprache
         */
        public static Language forPath(String path) {
            String p = path == null ? "" : path.toLowerCase(Locale.ROOT);
            if (p.endsWith(".java") || p.endsWith(".vjava") || p.endsWith(".glsl") || p.endsWith(".vert")
                    || p.endsWith(".frag") || p.endsWith(".gradle")) {
                return JAVA;
            }
            if (p.endsWith(".json")) {
                return JSON;
            }
            return PLAIN;
        }
    }

    /** Token-Klassen. */
    public enum TokenType {
        /** Schlüsselwort. */
        KEYWORD,
        /** Zeichenkette oder Zeichenliteral. */
        STRING,
        /** Kommentar. */
        COMMENT,
        /** Zahlenliteral. */
        NUMBER
    }

    /**
     * Ein hervorgehobener Bereich {@code [start, end)} einer Zeile.
     *
     * @param start erstes Zeichen
     * @param end   exklusives Ende
     * @param type  Token-Klasse
     */
    public record Token(int start, int end, TokenType type) {
    }

    private GitSyntaxHighlighter() {
    }

    /**
     * Hebt eine Zeilenfolge hervor; der Blockkommentar-Zustand wird über Zeilengrenzen getragen.
     *
     * @param lines    Zeilen (mit oder ohne Zeilenende)
     * @param language Sprache
     * @return je Zeile die Token (ohne einfachen Text)
     */
    public static List<List<Token>> highlight(List<String> lines, Language language) {
        List<List<Token>> out = new ArrayList<>(lines.size());
        boolean inBlock = false;
        for (String raw : lines) {
            String line = stripEol(raw);
            List<Token> tokens = new ArrayList<>();
            if (language == Language.PLAIN) {
                out.add(tokens);
                continue;
            }
            boolean block = language == Language.JAVA;
            int i = 0;
            int n = line.length();
            while (i < n) {
                char c = line.charAt(i);
                if (inBlock) {
                    int close = line.indexOf("*/", i);
                    int end = close < 0 ? n : close + 2;
                    tokens.add(new Token(i, end, TokenType.COMMENT));
                    inBlock = close < 0;
                    i = end;
                } else if (block && c == '/' && i + 1 < n && line.charAt(i + 1) == '/') {
                    tokens.add(new Token(i, n, TokenType.COMMENT));
                    i = n;
                } else if (block && c == '/' && i + 1 < n && line.charAt(i + 1) == '*') {
                    int close = line.indexOf("*/", i + 2);
                    int end = close < 0 ? n : close + 2;
                    tokens.add(new Token(i, end, TokenType.COMMENT));
                    inBlock = close < 0;
                    i = end;
                } else if (c == '"' || (block && c == '\'')) {
                    int end = i + 1;
                    while (end < n && line.charAt(end) != c) {
                        end += line.charAt(end) == '\\' ? 2 : 1;
                    }
                    end = Math.min(n, end + 1);
                    tokens.add(new Token(i, end, TokenType.STRING));
                    i = end;
                } else if (Character.isDigit(c)) {
                    int end = i + 1;
                    while (end < n && (Character.isLetterOrDigit(line.charAt(end)) || line.charAt(end) == '.'
                            || line.charAt(end) == '_')) {
                        end++;
                    }
                    tokens.add(new Token(i, end, TokenType.NUMBER));
                    i = end;
                } else if (Character.isJavaIdentifierStart(c)) {
                    int end = i + 1;
                    while (end < n && Character.isJavaIdentifierPart(line.charAt(end))) {
                        end++;
                    }
                    if (KEYWORDS.contains(line.substring(i, end))) {
                        tokens.add(new Token(i, end, TokenType.KEYWORD));
                    }
                    i = end;
                } else {
                    i++;
                }
            }
            out.add(tokens);
        }
        return out;
    }

    private static String stripEol(String line) {
        int end = line.length();
        if (end > 0 && line.charAt(end - 1) == '\n') {
            end--;
        }
        if (end > 0 && line.charAt(end - 1) == '\r') {
            end--;
        }
        return end == line.length() ? line : line.substring(0, end);
    }
}
