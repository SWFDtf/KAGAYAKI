package de.swfdtf.parser;

import java.util.Map;
import java.util.Objects;

/**
 * Farbige Ausgabe von vJava-Quelltext mit ANSI-Escapes für Diagnosen und CLI-Werkzeuge ({@code #5386}).
 *
 * <p>Die Einfärbung beruht auf dem verlustfreien CST ({@link VJavaCstParser#tokenize(String)}), damit
 * Kommentare und Leerraum unverändert erhalten bleiben. Farben werden nur ausgegeben, wenn
 * {@link #colorAllowed(Map, boolean)} sie erlaubt: {@code NO_COLOR} (nicht leer), {@code TERM=dumb}
 * und Ausgaben, die kein Terminal sind, schalten sie ab.</p>
 */
public final class AnsiHighlighter {

    private static final String RESET = "\u001B[0m";
    private static final String KEYWORD = "\u001B[1;35m";
    private static final String STRING = "\u001B[32m";
    private static final String NUMBER = "\u001B[33m";
    private static final String COMMENT = "\u001B[90m";
    private static final String ERROR = "\u001B[31m";

    private AnsiHighlighter() {
    }

    /**
     * Entscheidet, ob ANSI-Farben ausgegeben werden dürfen.
     *
     * @param env              Umgebungsvariablen (z. B. {@code System.getenv()})
     * @param outputIsTerminal {@code true}, wenn die Ausgabe an ein Terminal geht
     * @return {@code true} nur, wenn {@code NO_COLOR} fehlt oder leer ist, das Terminal nicht {@code dumb} ist
     *         und die Ausgabe ein Terminal ist
     */
    public static boolean colorAllowed(Map<String, String> env, boolean outputIsTerminal) {
        Objects.requireNonNull(env, "env must not be null");
        String noColor = env.get("NO_COLOR");
        if (noColor != null && !noColor.isEmpty()) {
            return false;
        }
        if (!outputIsTerminal) {
            return false;
        }
        return !"dumb".equals(env.get("TERM"));
    }

    /**
     * Färbt vJava-Quelltext ein. Ist {@code color} {@code false}, wird der Quelltext unverändert zurückgegeben.
     *
     * @param source Quelltext (nicht {@code null})
     * @param color  {@code true}, um ANSI-Escapes einzufügen
     * @return eingefärbter oder unveränderter Quelltext
     */
    public static String highlight(String source, boolean color) {
        Objects.requireNonNull(source, "source must not be null");
        if (!color) {
            return source;
        }
        StringBuilder out = new StringBuilder(source.length() + 64);
        for (GreenToken token : VJavaCstParser.tokenize(source)) {
            String style = styleFor(token.kind());
            if (style == null) {
                out.append(token.text());
            } else {
                out.append(style).append(token.text()).append(RESET);
            }
        }
        return out.toString();
    }

    private static String styleFor(VJavaSyntaxKind kind) {
        if (kind == VJavaSyntaxKind.COMMENT) {
            return COMMENT;
        }
        if (kind == VJavaSyntaxKind.STRING || kind == VJavaSyntaxKind.JAVA_BLOCK) {
            return STRING;
        }
        if (kind == VJavaSyntaxKind.INT_NUMBER || kind == VJavaSyntaxKind.FLOAT_NUMBER) {
            return NUMBER;
        }
        if (kind == VJavaSyntaxKind.ERROR_TOKEN) {
            return ERROR;
        }
        if (kind.category() == VJavaSyntaxKind.Category.KEYWORD) {
            return KEYWORD;
        }
        return null;
    }
}
