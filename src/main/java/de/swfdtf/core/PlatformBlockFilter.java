package de.swfdtf.core;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Plattformbedingte vJava-Blöcke {@code @platform(web, mobile) { … }} ({@code #5461}).
 *
 * <p>Der Filter läuft als Quelltext-Vorverarbeitung vor Lexer und Java-Block-Compiler: Passt das Ziel zu einem
 * der genannten Tags, wird der Block durch seinen Inhalt ersetzt (Klammern entfallen); sonst wird der gesamte
 * Block entfernt. Entfernte Zeilen werden als Leerzeilen erhalten, damit Zeilennummern in Diagnosen stabil bleiben.
 * Zeichenketten, Textblöcke und Kommentare werden beim Klammerabgleich übersprungen; verschachtelte
 * {@code @platform}-Blöcke werden rekursiv aufgelöst.</p>
 *
 * <p>Tags je Ziel-ID ({@code <os>-<arch>}): {@code macos}/{@code linux}/{@code windows} → {@code desktop} plus das
 * Betriebssystem; {@code web} → {@code web}; {@code android} → {@code mobile}, {@code android}; {@code ios} →
 * {@code mobile}, {@code ios}.</p>
 */
public final class PlatformBlockFilter {

    private static final String MARKER = "@platform";

    private PlatformBlockFilter() {
    }

    /**
     * Ermittelt die Plattform-Tags einer Ziel-ID.
     *
     * @param targetId Ziel-ID, z. B. {@code web-wasm32} oder {@code android-arm64}
     * @return unveränderliche Menge kleingeschriebener Tags
     * @throws IllegalArgumentException bei leerer Ziel-ID
     */
    public static Set<String> tagsFor(String targetId) {
        if (targetId == null || targetId.isBlank()) {
            throw new IllegalArgumentException("targetId darf nicht leer sein");
        }
        String normalized = targetId.trim().toLowerCase(Locale.ROOT);
        int dash = normalized.indexOf('-');
        String os = dash < 0 ? normalized : normalized.substring(0, dash);
        Set<String> tags = new LinkedHashSet<>();
        switch (os) {
            case "macos", "linux", "windows" -> {
                tags.add("desktop");
                tags.add(os);
            }
            case "web" -> tags.add("web");
            case "android", "ios" -> {
                tags.add("mobile");
                tags.add(os);
            }
            default -> tags.add(os);
        }
        return Set.copyOf(tags);
    }

    /**
     * Wertet alle {@code @platform}-Blöcke für ein Ziel aus.
     *
     * @param source   vJava-Quelltext (auch Java-Blockinhalt)
     * @param targetId Ziel-ID, z. B. {@code web-wasm32}
     * @return Quelltext ohne {@code @platform}-Blöcke fremder Ziele
     * @throws IllegalArgumentException bei fehlender Tag-Liste, fehlendem Block oder unausgeglichenen Klammern
     */
    public static String filter(String source, String targetId) {
        return filter(source, tagsFor(targetId));
    }

    /**
     * Wertet alle {@code @platform}-Blöcke für eine Tag-Menge aus.
     *
     * @param source vJava-Quelltext
     * @param tags   aktive Tags (kleingeschrieben)
     * @return Quelltext ohne {@code @platform}-Blöcke fremder Ziele
     * @throws IllegalArgumentException bei fehlender Tag-Liste, fehlendem Block oder unausgeglichenen Klammern
     */
    public static String filter(String source, Set<String> tags) {
        if (source == null || !source.contains(MARKER)) {
            return source;
        }
        StringBuilder out = new StringBuilder(source.length());
        int i = 0;
        int n = source.length();
        while (i < n) {
            int skip = skipLiteralOrComment(source, i);
            if (skip > i) {
                out.append(source, i, skip);
                i = skip;
                continue;
            }
            if (isMarkerAt(source, i)) {
                i = handleBlock(source, i, tags, out);
                continue;
            }
            out.append(source.charAt(i));
            i++;
        }
        return out.toString();
    }

    private static boolean isMarkerAt(String s, int i) {
        if (!s.startsWith(MARKER, i)) {
            return false;
        }
        if (i > 0 && Character.isJavaIdentifierPart(s.charAt(i - 1))) {
            return false;
        }
        int after = i + MARKER.length();
        return after >= s.length() || !Character.isJavaIdentifierPart(s.charAt(after));
    }

    private static int handleBlock(String s, int start, Set<String> tags, StringBuilder out) {
        int i = skipWhitespace(s, start + MARKER.length());
        if (i >= s.length() || s.charAt(i) != '(') {
            throw new IllegalArgumentException("@platform erwartet '(' (Zeile " + lineOf(s, start) + ")");
        }
        int close = s.indexOf(')', i);
        if (close < 0) {
            throw new IllegalArgumentException("@platform ohne ')' (Zeile " + lineOf(s, start) + ")");
        }
        List<String> listed = new ArrayList<>();
        for (String token : s.substring(i + 1, close).split(",")) {
            String tag = token.trim().toLowerCase(Locale.ROOT);
            if (!tag.isEmpty()) {
                listed.add(tag);
            }
        }
        if (listed.isEmpty()) {
            throw new IllegalArgumentException("@platform ohne Tags (Zeile " + lineOf(s, start) + ")");
        }
        int open = skipWhitespace(s, close + 1);
        if (open >= s.length() || s.charAt(open) != '{') {
            throw new IllegalArgumentException("@platform erwartet '{' (Zeile " + lineOf(s, start) + ")");
        }
        int end = matchingBrace(s, open);
        boolean keep = listed.stream().anyMatch(tags::contains);
        if (keep) {
            String inner = filter(s.substring(open + 1, end), tags);
            out.append(dedentIfBlockOnOwnLines(inner, markerIndent(out)));
        } else {
            for (int k = start; k <= end; k++) {
                if (s.charAt(k) == '\n') {
                    out.append('\n');
                }
            }
        }
        return end + 1;
    }

    /** Einrückung vor dem Marker, wenn davor in der Zeile nur Leerraum steht, sonst {@code -1}. */
    private static int markerIndent(StringBuilder out) {
        int i = out.length() - 1;
        while (i >= 0 && out.charAt(i) != '\n') {
            if (out.charAt(i) != ' ' && out.charAt(i) != '\t') {
                return -1;
            }
            i--;
        }
        return out.length() - 1 - i;
    }

    /**
     * Rückt den Inhalt eines über mehrere Zeilen geschriebenen Blocks auf die Einrückung des Markers zurück, damit
     * einrückungssensitive vJava-Statementblöcke nach dem Entpacken gültig bleiben. Inhalte mit Textblöcken bleiben
     * unverändert.
     */
    private static String dedentIfBlockOnOwnLines(String inner, int markerIndent) {
        if (markerIndent < 0 || inner.contains("\"\"\"")) {
            return inner;
        }
        int firstNewline = inner.indexOf('\n');
        if (firstNewline < 0 || !inner.substring(0, firstNewline).isBlank()) {
            return inner;
        }
        int innerIndent = -1;
        for (String line : inner.substring(firstNewline + 1).split("\n", -1)) {
            if (!line.isBlank()) {
                innerIndent = leadingWhitespace(line);
                break;
            }
        }
        int remove = innerIndent - markerIndent;
        if (remove <= 0) {
            return inner;
        }
        StringBuilder result = new StringBuilder(inner.substring(0, firstNewline + 1));
        String[] lines = inner.substring(firstNewline + 1).split("\n", -1);
        for (int k = 0; k < lines.length; k++) {
            String line = lines[k];
            result.append(line.substring(Math.min(remove, leadingWhitespace(line))));
            if (k < lines.length - 1) {
                result.append('\n');
            }
        }
        return result.toString();
    }

    private static int leadingWhitespace(String line) {
        int k = 0;
        while (k < line.length() && (line.charAt(k) == ' ' || line.charAt(k) == '\t')) {
            k++;
        }
        return k;
    }

    private static int matchingBrace(String s, int open) {
        int depth = 0;
        int i = open;
        while (i < s.length()) {
            int skip = skipLiteralOrComment(s, i);
            if (skip > i) {
                i = skip;
                continue;
            }
            char c = s.charAt(i);
            if (c == '{') {
                depth++;
            } else if (c == '}') {
                depth--;
                if (depth == 0) {
                    return i;
                }
            }
            i++;
        }
        throw new IllegalArgumentException("@platform-Block nicht geschlossen (Zeile " + lineOf(s, open) + ")");
    }

    /** Liefert das Ende eines Literals/Kommentars ab {@code i} oder {@code i}, wenn dort keines beginnt. */
    private static int skipLiteralOrComment(String s, int i) {
        char c = s.charAt(i);
        if (c == '/' && i + 1 < s.length()) {
            char next = s.charAt(i + 1);
            if (next == '/') {
                int nl = s.indexOf('\n', i);
                return nl < 0 ? s.length() : nl;
            }
            if (next == '*') {
                int end = s.indexOf("*/", i + 2);
                return end < 0 ? s.length() : end + 2;
            }
        }
        if (c == '"') {
            if (s.startsWith("\"\"\"", i)) {
                int end = i + 3;
                while (end < s.length() && !s.startsWith("\"\"\"", end)) {
                    end += s.charAt(end) == '\\' ? 2 : 1;
                }
                return Math.min(s.length(), end + 3);
            }
            int end = i + 1;
            while (end < s.length() && s.charAt(end) != '"' && s.charAt(end) != '\n') {
                end += s.charAt(end) == '\\' ? 2 : 1;
            }
            return Math.min(s.length(), end + 1);
        }
        if (c == '\'') {
            // Nur echte Zeichenliterale ('x' oder '\x'); Apostrophe in Texten bleiben unberührt.
            if (i + 2 < s.length() && s.charAt(i + 1) != '\\' && s.charAt(i + 2) == '\'') {
                return i + 3;
            }
            if (i + 3 < s.length() && s.charAt(i + 1) == '\\' && s.charAt(i + 3) == '\'') {
                return i + 4;
            }
        }
        return i;
    }

    private static int skipWhitespace(String s, int i) {
        int k = i;
        while (k < s.length() && Character.isWhitespace(s.charAt(k))) {
            k++;
        }
        return k;
    }

    private static int lineOf(String s, int index) {
        int line = 1;
        for (int k = 0; k < index && k < s.length(); k++) {
            if (s.charAt(k) == '\n') {
                line++;
            }
        }
        return line;
    }
}
