package de.swfdtf.tools;

import de.swfdtf.parser.VJavaParseException;
import de.swfdtf.parser.VJavaParser;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Strukturelles Suchen-und-Ersetzen mit Pattern-Variablen wie {@code show $c at $pos} ({@code #1314}).
 *
 * <p>Muster werden tokenweise gegen ganze Anweisungen verglichen: Leerraum, Einrückung und Zeilenumbrüche
 * innerhalb von Klammern spielen keine Rolle. {@code $name} bindet einen Ausdruck (bis zum nächsten festen
 * Token des Musters); ein alleinstehendes {@code $} ist wörtlich gemeint. Ersetzt wird nur der Trefferbereich,
 * alles andere bleibt byteweise erhalten. Ergibt die Ersetzung keinen gültigen AST, wird nichts geändert.</p>
 */
public final class StructuralAstReplace {

    /**
     * Ergebnis einer Ersetzung.
     *
     * @param source  neuer Quelltext (bei Fehler unverändert)
     * @param matches Anzahl der Treffer
     * @param error   Parserfehler oder {@code null}
     */
    public record Result(String source, int matches, String error) {
    }

    private record Token(String text, int start, int end, boolean placeholder) {
    }

    /** Erzeugt den Dienst. */
    public StructuralAstReplace() {
    }

    /**
     * Ersetzt alle Treffer von {@code pattern} durch {@code template}.
     *
     * @param file     Dateipfad für Parsermeldungen
     * @param source   Quelltext
     * @param pattern  Muster mit Pattern-Variablen
     * @param template Ersatz mit denselben Variablen
     * @return Ergebnis
     * @throws IllegalArgumentException bei leerem Muster oder unbekannter Variable im Ersatz
     */
    public Result replace(Path file, String source, String pattern, String template) {
        List<Token> needle = tokenize(pattern, null);
        List<Token> replacement = tokenize(template, null);
        if (needle.isEmpty()) {
            throw new IllegalArgumentException("pattern must not be empty");
        }
        for (Token t : replacement) {
            if (t.placeholder() && needle.stream().noneMatch(n -> n.placeholder() && n.text().equals(t.text()))) {
                throw new IllegalArgumentException("Unbekannte Pattern-Variable: " + t.text());
            }
        }
        StringBuilder out = new StringBuilder(source);
        List<List<Token>> statements = statements(source);
        int matches = 0;
        for (int s = statements.size() - 1; s >= 0; s--) {
            List<Token> statement = statements.get(s);
            Map<String, int[]> bindings = new LinkedHashMap<>();
            List<Integer> literalAt = new ArrayList<>();
            if (!match(needle, 0, statement, 0, bindings, literalAt)) {
                continue;
            }
            int end = statement.size();
            if (statement.get(end - 1).text().equals(":") && !needle.get(needle.size() - 1).text().equals(":")) {
                end--;
            }
            String text = render(source, needle, replacement, statement, bindings);
            out.replace(statement.get(0).start(), statement.get(end - 1).end(), text);
            matches++;
        }
        if (matches == 0) {
            return new Result(source, 0, null);
        }
        try {
            VJavaParser.parse(file, out.toString());
        } catch (VJavaParseException ex) {
            return new Result(source, matches, ex.getMessage());
        }
        return new Result(out.toString(), matches, null);
    }

    private static boolean match(List<Token> needle, int n, List<Token> hay, int h, Map<String, int[]> bindings,
            List<Integer> literalAt) {
        if (n == needle.size()) {
            return h == hay.size() || h == hay.size() - 1 && hay.get(h).text().equals(":");
        }
        Token want = needle.get(n);
        if (!want.placeholder()) {
            return h < hay.size() && hay.get(h).text().equals(want.text())
                    && match(needle, n + 1, hay, h + 1, bindings, literalAt);
        }
        int depth = 0;
        for (int end = h; end < hay.size(); end++) {
            String t = hay.get(end).text();
            depth += "([{".contains(t) ? 1 : ")]}".contains(t) ? -1 : 0;
            if (depth < 0) {
                return false;
            }
            if (depth == 0 && !(t.equals(":") && end == hay.size() - 1)) {
                bindings.put(want.text(), new int[] {h, end + 1});
                if (match(needle, n + 1, hay, end + 1, bindings, literalAt)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static String render(String source, List<Token> needle, List<Token> template, List<Token> statement,
            Map<String, int[]> bindings) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < template.size(); i++) {
            Token token = template.get(i);
            if (i > 0) {
                out.append(gap(source, needle, template.get(i - 1), token, statement, bindings));
            }
            if (token.placeholder()) {
                int[] range = bindings.get(token.text());
                out.append(source, statement.get(range[0]).start(), statement.get(range[1] - 1).end());
            } else {
                out.append(token.text());
            }
        }
        return out.toString();
    }

    /** Behält den Originalabstand, wenn das Tokenpaar so schon im Muster benachbart war. */
    private static String gap(String source, List<Token> needle, Token left, Token right, List<Token> statement,
            Map<String, int[]> bindings) {
        int index = 0;
        for (int n = 0; n < needle.size(); n++) {
            int width = needle.get(n).placeholder()
                    ? bindings.get(needle.get(n).text())[1] - bindings.get(needle.get(n).text())[0] : 1;
            index += width;
            if (n + 1 < needle.size() && needle.get(n).text().equals(left.text())
                    && needle.get(n + 1).text().equals(right.text())) {
                return source.substring(statement.get(index - 1).end(), statement.get(index).start());
            }
        }
        return right.start() > left.end() ? " " : "";
    }

    /** Zerlegt den Quelltext in Anweisungen (Zeilenende außerhalb von Klammern), Java-Blöcke ausgenommen. */
    private static List<List<Token>> statements(String source) {
        VJavaSourceRegions.Region[] regions = VJavaSourceRegions.classify(source);
        List<List<Token>> statements = new ArrayList<>();
        List<Token> current = new ArrayList<>();
        int depth = 0;
        int previousEnd = 0;
        for (Token token : tokenize(source, regions)) {
            if (depth <= 0 && !current.isEmpty() && source.substring(previousEnd, token.start()).contains("\n")) {
                statements.add(current);
                current = new ArrayList<>();
                depth = 0;
            }
            depth += "([{".contains(token.text()) ? 1 : ")]}".contains(token.text()) ? -1 : 0;
            current.add(token);
            previousEnd = token.end();
        }
        if (!current.isEmpty()) {
            statements.add(current);
        }
        return statements;
    }

    private static List<Token> tokenize(String text, VJavaSourceRegions.Region[] given) {
        VJavaSourceRegions.Region[] regions = given != null ? given : VJavaSourceRegions.classify(text);
        List<Token> tokens = new ArrayList<>();
        int i = 0;
        while (i < text.length()) {
            char c = text.charAt(i);
            VJavaSourceRegions.Region region = regions[i];
            if (Character.isWhitespace(c)
                    || region != VJavaSourceRegions.Region.CODE && region != VJavaSourceRegions.Region.STRING) {
                i++;
                continue;
            }
            int end = i + 1;
            boolean placeholder = false;
            if (region == VJavaSourceRegions.Region.STRING) {
                while (end < text.length() && regions[end] == region
                        && !(end - i > 1 && text.charAt(end - 1) == c && text.charAt(end - 2) != '\\')) {
                    end++;
                }
            } else if (Character.isLetterOrDigit(c) || c == '_' || c == '$') {
                while (end < text.length()
                        && (Character.isLetterOrDigit(text.charAt(end)) || text.charAt(end) == '_'
                        || text.charAt(end) == '.')) {
                    end++;
                }
                placeholder = given == null && c == '$' && end > i + 1;
            }
            tokens.add(new Token(text.substring(i, end), i, end, placeholder));
            i = end;
        }
        return tokens;
    }
}
