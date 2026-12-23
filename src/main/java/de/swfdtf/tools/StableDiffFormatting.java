package de.swfdtf.tools;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Diff-freundlicher Formatiermodus für Listen in {@code .vjava}-Quelltext ({@code #5401}).
 *
 * <p>Eine einzeilige Liste {@code name = [a, b, c]} wird in eine Zeile je Element aufgelöst, jede Elementzeile
 * endet mit einem Komma. Ein neues Listenelement erzeugt dadurch genau eine zusätzliche Zeile im Diff, weil die
 * übrigen Elemente unverändert bleiben. Kommentarzeilen ({@code #} bzw. {@code //}) und Inhalte in
 * {@code @->{ … }<<}-Java-Blöcken bleiben unverändert. Klammern und Kommas in Zeichenketten zählen nicht.</p>
 *
 * <p>Die Ausgabe ist idempotent: Bereits mehrzeilige Listen mit nachgestelltem Komma bleiben unverändert.</p>
 */
public final class StableDiffFormatting {

    private static final String JAVA_OPEN = "@->{";
    private static final String JAVA_CLOSE = "}<<";
    private static final String ELEMENT_INDENT = "    ";

    private StableDiffFormatting() {
    }

    /**
     * Löst einzeilige Listen am Zeilenende in Elementzeilen mit nachgestelltem Komma auf.
     *
     * @param source Quelltext
     * @return Quelltext mit aufgelösten Listen; Zeilenumbrüche werden als {@code \n} ausgegeben
     */
    public static String format(String source) {
        Objects.requireNonNull(source, "source");
        List<String> out = new ArrayList<>();
        boolean inJava = false;
        for (String raw : source.split("\r\n|\n|\r", -1)) {
            if (inJava) {
                out.add(raw);
                inJava = raw.indexOf(JAVA_CLOSE) < 0;
                continue;
            }
            if (raw.contains(JAVA_OPEN)) {
                out.add(raw);
                inJava = raw.indexOf(JAVA_CLOSE, raw.indexOf(JAVA_OPEN) + JAVA_OPEN.length()) < 0;
                continue;
            }
            String body = raw.strip();
            if (body.startsWith("#") || body.startsWith("//")) {
                out.add(raw);
                continue;
            }
            expandList(raw, out);
        }
        return String.join("\n", out);
    }

    private static void expandList(String line, List<String> out) {
        String text = line.stripTrailing();
        if (!text.endsWith("]")) {
            out.add(line);
            return;
        }
        boolean[] inString = stringMap(text);
        int close = text.length() - 1;
        if (inString[close]) {
            out.add(line);
            return;
        }
        int open = matchingOpen(text, inString, close);
        if (open < 0 || isIndexAccess(text, open)) {
            out.add(line);
            return;
        }
        String inner = text.substring(open + 1, close);
        List<String> items = splitTopLevel(inner);
        if (items.isEmpty()) {
            out.add(line);
            return;
        }
        String indent = leadingSpaces(text);
        out.add(text.substring(0, open + 1));
        for (String item : items) {
            out.add(indent + ELEMENT_INDENT + item + ",");
        }
        out.add(indent + "]" + text.substring(close + 1));
    }

    private static int matchingOpen(String text, boolean[] inString, int close) {
        int depth = 0;
        for (int i = close; i >= 0; i--) {
            if (inString[i]) {
                continue;
            }
            char c = text.charAt(i);
            if (c == ']') {
                depth++;
            } else if (c == '[') {
                depth--;
                if (depth == 0) {
                    return i;
                }
            }
        }
        return -1;
    }

    /** Ein {@code [} direkt nach Bezeichner, {@code )} oder {@code ]} ist Indexzugriff, keine Liste. */
    private static boolean isIndexAccess(String text, int open) {
        int p = open - 1;
        while (p >= 0 && text.charAt(p) == ' ') {
            p--;
        }
        if (p < 0) {
            return false;
        }
        char c = text.charAt(p);
        return Character.isLetterOrDigit(c) || c == '_' || c == ')' || c == ']';
    }

    private static List<String> splitTopLevel(String inner) {
        List<String> items = new ArrayList<>();
        boolean[] inString = stringMap(inner);
        int depth = 0;
        int start = 0;
        for (int i = 0; i < inner.length(); i++) {
            if (inString[i]) {
                continue;
            }
            char c = inner.charAt(i);
            if (c == '[' || c == '(' || c == '{') {
                depth++;
            } else if (c == ']' || c == ')' || c == '}') {
                depth--;
            } else if (c == ',' && depth == 0) {
                addItem(items, inner.substring(start, i));
                start = i + 1;
            }
        }
        addItem(items, inner.substring(start));
        return items;
    }

    private static void addItem(List<String> items, String raw) {
        String item = raw.strip();
        if (!item.isEmpty()) {
            items.add(item);
        }
    }

    private static boolean[] stringMap(String s) {
        boolean[] map = new boolean[s.length()];
        boolean in = false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '"' && (i == 0 || s.charAt(i - 1) != '\\')) {
                in = !in;
                map[i] = true;
            } else {
                map[i] = in;
            }
        }
        return map;
    }

    private static String leadingSpaces(String s) {
        int i = 0;
        while (i < s.length() && s.charAt(i) == ' ') {
            i++;
        }
        return s.substring(0, i);
    }
}
