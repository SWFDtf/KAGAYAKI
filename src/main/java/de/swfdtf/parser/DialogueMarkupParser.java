package de.swfdtf.parser;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parser für Inline-Tags in Dialogtexten ({@code #5300}) wie <code>{b}</code>, <code>{color=#f00}</code>,
 * <code>{w=0.5}</code> und <code>{nod}</code>.
 *
 * <p>Der Parser erzeugt einen eigenen Teilbaum ({@link Node}): {@link Text}, {@link Interpolation}
 * (<code>[ausdruck]</code>, verschachtelte Klammern und Strings erlaubt), {@link Cue} für Tags ohne Inhalt
 * (<code>{w}</code>, <code>{p}</code>, <code>{nw}</code>, <code>{fast}</code>, <code>{nod}</code>,
 * <code>{image=…}</code>, <code>{plain}</code>, unbekannte Namen) und {@link Tag} für Paare
 * (<code>{b}…{/b}</code>, <code>{color=…}…{/color}</code> usw., beliebig verschachtelt). Die Paar-Tags entsprechen
 * den Tags des Renderers {@code TextTagParser}.</p>
 *
 * <p>Fehler werden nicht geworfen, sondern als {@link Diagnostic} mit exakter Position gemeldet:
 * ein nicht geschlossenes Tag an seiner öffnenden Klammer ({@link Problem#UNCLOSED_TAG}), ein schließendes Tag
 * ohne Gegenstück an der schließenden Klammer ({@link Problem#UNEXPECTED_CLOSE}), dazu fehlende <code>}</code>,
 * leere oder ungültige Tags und nicht geschlossene Interpolationen. <code>{{</code> und <code>[[</code> sind
 * Escape-Sequenzen. ICU-Platzhalter wie <code>{n, plural, …}</code> gehören der Lokalisierung und bleiben Text.</p>
 */
public final class DialogueMarkupParser {

    /** Paar-Tags, die einen Inhalt umschließen und mit <code>{/name}</code> enden. */
    public static final Set<String> PAIRED_TAGS = Set.of(
            "b", "i", "u", "s", "sc", "color", "alpha", "size", "font", "k", "cps", "rb", "rt", "ruby", "a", "ot",
            "axis", "wave", "jitter", "shake", "gradient");

    private static final Pattern TAG_BODY = Pattern.compile("(/)?([A-Za-z_][A-Za-z0-9_]*)(?:=(.*))?", Pattern.DOTALL);

    /** Art eines Problems. */
    public enum Problem {
        /** Öffnendes Paar-Tag ohne schließendes Gegenstück. */
        UNCLOSED_TAG,
        /** Schließendes Tag ohne passendes öffnendes Tag. */
        UNEXPECTED_CLOSE,
        /** Öffnende Klammer <code>{</code> ohne schließende <code>}</code>. */
        UNTERMINATED_TAG,
        /** Leeres Tag <code>{}</code>. */
        EMPTY_TAG,
        /** Inhalt der Klammern ist kein gültiges Tag. */
        INVALID_TAG,
        /** Öffnende Klammer <code>[</code> ohne schließende <code>]</code>. */
        UNTERMINATED_INTERPOLATION
    }

    /** Knoten des Teilbaums. */
    public sealed interface Node permits Text, Interpolation, Cue, Tag {

        /**
         * Beginn im Eingabetext.
         *
         * @return Offset (inklusive)
         */
        int start();

        /**
         * Ende im Eingabetext.
         *
         * @return Offset (exklusive)
         */
        int end();
    }

    /**
     * Anzeigetext.
     *
     * @param start Beginn
     * @param end   Ende
     * @param text  Text ohne Escape-Zeichen (<code>{{</code> wird <code>{</code>)
     */
    public record Text(int start, int end, String text) implements Node {
    }

    /**
     * Interpolation <code>[ausdruck]</code>.
     *
     * @param start      Beginn (an der öffnenden Klammer)
     * @param end        Ende (hinter der schließenden Klammer)
     * @param expression Ausdruck zwischen den Klammern
     */
    public record Interpolation(int start, int end, String expression) implements Node {
    }

    /**
     * Tag ohne Inhalt.
     *
     * @param start    Beginn
     * @param end      Ende
     * @param name     Name, z. B. <code>w</code>
     * @param argument Argument hinter <code>=</code> oder {@code null}
     */
    public record Cue(int start, int end, String name, String argument) implements Node {
    }

    /**
     * Tag-Paar mit Inhalt.
     *
     * @param start      Beginn des öffnenden Tags
     * @param end        Ende des schließenden Tags (bzw. des Inhalts, wenn nicht geschlossen)
     * @param name       Name, z. B. <code>color</code>
     * @param argument   Argument des öffnenden Tags oder {@code null}
     * @param openEnd    Ende des öffnenden Tags
     * @param closeStart Beginn des schließenden Tags oder {@code -1}, wenn das Tag nicht geschlossen wurde
     * @param children   Inhalt
     */
    public record Tag(int start, int end, String name, String argument, int openEnd, int closeStart,
                      List<Node> children) implements Node {

        /** Kopiert die Kinder unveränderlich. */
        public Tag {
            children = List.copyOf(children);
        }

        /**
         * Gibt an, ob das schließende Tag vorhanden ist.
         *
         * @return {@code true}, wenn geschlossen
         */
        public boolean closed() {
            return closeStart >= 0;
        }
    }

    /**
     * Problem mit exakter Position.
     *
     * @param problem Art
     * @param offset  Versatz im Eingabetext (0-basiert)
     * @param length  Länge des betroffenen Textes
     * @param line    Zeile (1-basiert, relativ zu {@code baseLine})
     * @param column  Spalte (1-basiert, in der ersten Zeile relativ zu {@code baseColumn})
     * @param message Meldung
     */
    public record Diagnostic(Problem problem, int offset, int length, int line, int column, String message) {
    }

    /**
     * Ergebnis eines Laufs.
     *
     * @param nodes       Wurzelknoten in Textreihenfolge
     * @param diagnostics Probleme nach Position sortiert
     */
    public record Result(List<Node> nodes, List<Diagnostic> diagnostics) {

        /** Kopiert die Listen unveränderlich. */
        public Result {
            nodes = List.copyOf(nodes);
            diagnostics = List.copyOf(diagnostics);
        }

        /**
         * Gibt an, ob alle Tags ausgewogen sind.
         *
         * @return {@code true}, wenn keine Probleme gemeldet wurden
         */
        public boolean balanced() {
            return diagnostics.isEmpty();
        }
    }

    /** Offenes Tag während des Parsens. */
    private static final class Open {
        private final String name;
        private final String argument;
        private final int start;
        private final int openEnd;
        private final List<Node> children = new ArrayList<>();

        private Open(String name, String argument, int start, int openEnd) {
            this.name = name;
            this.argument = argument;
            this.start = start;
            this.openEnd = openEnd;
        }
    }

    private final String text;
    private final int baseLine;
    private final int baseColumn;
    private final List<Diagnostic> diagnostics = new ArrayList<>();
    private final List<Open> stack = new ArrayList<>();
    private final List<Node> root = new ArrayList<>();
    private final StringBuilder pending = new StringBuilder();
    private int pendingStart = -1;
    private int pendingEnd;

    private DialogueMarkupParser(String text, int baseLine, int baseColumn) {
        this.text = text;
        this.baseLine = baseLine;
        this.baseColumn = baseColumn;
    }

    /**
     * Parst einen Dialogtext; Positionen beginnen bei Zeile 1, Spalte 1.
     *
     * @param text Dialogtext (Inhalt des Strings ohne Anführungszeichen)
     * @return Teilbaum und Diagnosen
     */
    public static Result parse(String text) {
        return parse(text, 1, 1);
    }

    /**
     * Parst einen Dialogtext, dessen erstes Zeichen an {@code baseLine}/{@code baseColumn} der Quelldatei steht.
     *
     * @param text       Dialogtext (Inhalt des Strings ohne Anführungszeichen)
     * @param baseLine   Zeile des ersten Zeichens (1-basiert)
     * @param baseColumn Spalte des ersten Zeichens (1-basiert)
     * @return Teilbaum und Diagnosen
     */
    public static Result parse(String text, int baseLine, int baseColumn) {
        Objects.requireNonNull(text, "text");
        DialogueMarkupParser parser = new DialogueMarkupParser(text, baseLine, baseColumn);
        parser.run();
        return new Result(parser.root, parser.diagnostics);
    }

    private void run() {
        int i = 0;
        int len = text.length();
        while (i < len) {
            char c = text.charAt(i);
            if (text.startsWith("{{", i) || text.startsWith("[[", i)) {
                appendText(i, 2, String.valueOf(c));
                i += 2;
            } else if (c == '{') {
                i = tag(i);
            } else if (c == '[') {
                i = interpolation(i);
            } else {
                appendText(i, 1, String.valueOf(c));
                i++;
            }
        }
        flushText();
        while (!stack.isEmpty()) {
            Open open = stack.remove(stack.size() - 1);
            report(Problem.UNCLOSED_TAG, open.start, open.openEnd - open.start,
                    "Tag {" + open.name + "} wird nicht geschlossen (erwartet {/" + open.name + "})");
            attach(new Tag(open.start, len, open.name, open.argument, open.openEnd, -1, open.children));
        }
        diagnostics.sort(Comparator.comparingInt(Diagnostic::offset));
    }

    private void appendText(int offset, int rawLength, String display) {
        if (pendingStart < 0) {
            pendingStart = offset;
        }
        pending.append(display);
        pendingEnd = offset + rawLength;
    }

    private void flushText() {
        if (pendingStart >= 0) {
            attach(new Text(pendingStart, pendingEnd, pending.toString()));
            pending.setLength(0);
            pendingStart = -1;
        }
    }

    private void attach(Node node) {
        if (stack.isEmpty()) {
            root.add(node);
        } else {
            stack.get(stack.size() - 1).children.add(node);
        }
    }

    private void report(Problem problem, int offset, int length, String message) {
        int line = baseLine;
        int column = baseColumn;
        for (int i = 0; i < offset; i++) {
            if (text.charAt(i) == '\n') {
                line++;
                column = 1;
            } else {
                column++;
            }
        }
        diagnostics.add(new Diagnostic(problem, offset, length, line, column, message));
    }

    /** Index hinter dem {@code ]}, das die Interpolation ab {@code from} schließt, oder {@code -1}. */
    private int skipBrackets(int from) {
        int depth = 0;
        int i = from;
        while (i < text.length()) {
            char c = text.charAt(i);
            if (c == '"' || c == '\'') {
                i = skipString(i);
                continue;
            }
            if (c == '[') {
                depth++;
            } else if (c == ']' && --depth == 0) {
                return i + 1;
            }
            i++;
        }
        return -1;
    }

    private int skipString(int from) {
        char quote = text.charAt(from);
        int i = from + 1;
        while (i < text.length()) {
            char c = text.charAt(i);
            if (c == '\\') {
                i += 2;
            } else if (c == quote) {
                return i + 1;
            } else {
                i++;
            }
        }
        return text.length();
    }

    private int interpolation(int start) {
        int end = skipBrackets(start);
        if (end < 0) {
            report(Problem.UNTERMINATED_INTERPOLATION, start, 1, "Interpolation [ wird nicht mit ] geschlossen");
            appendText(start, 1, "[");
            return start + 1;
        }
        flushText();
        attach(new Interpolation(start, end, text.substring(start + 1, end - 1)));
        return end;
    }

    /** Index der {@code }}, die das Tag ab {@code from} schließt (Interpolationen werden übersprungen), sonst -1. */
    private int findTagEnd(int from) {
        int i = from + 1;
        while (i < text.length()) {
            char c = text.charAt(i);
            if (c == '}') {
                return i;
            }
            if (c == '[') {
                int end = skipBrackets(i);
                i = end < 0 ? i + 1 : end;
                continue;
            }
            if (c == '\n') {
                return -1;
            }
            i++;
        }
        return -1;
    }

    private int tag(int start) {
        int close = findTagEnd(start);
        if (close < 0) {
            report(Problem.UNTERMINATED_TAG, start, 1, "Tag { wird nicht mit } geschlossen");
            appendText(start, 1, "{");
            return start + 1;
        }
        int end = close + 1;
        String body = text.substring(start + 1, close);
        if (body.isEmpty()) {
            report(Problem.EMPTY_TAG, start, 2, "Leeres Tag {}");
            appendText(start, 2, "{}");
            return end;
        }
        Matcher m = TAG_BODY.matcher(body);
        if (!m.matches()) {
            int icuEnd = body.matches("(?s)\\s*[A-Za-z0-9_.]+\\s*,.*") ? skipBraces(start) : -1;
            if (icuEnd > 0) {
                for (int k = start; k < icuEnd; k++) {
                    appendText(k, 1, String.valueOf(text.charAt(k)));
                }
                return icuEnd;
            }
            report(Problem.INVALID_TAG, start, end - start, "Ungültiges Tag " + text.substring(start, end));
            appendText(start, end - start, text.substring(start, end));
            return end;
        }
        boolean closing = m.group(1) != null;
        String name = m.group(2);
        String argument = m.group(3);
        flushText();
        if (closing) {
            closeTag(start, end, name);
        } else if (PAIRED_TAGS.contains(name)) {
            stack.add(new Open(name, argument, start, end));
        } else {
            attach(new Cue(start, end, name, argument));
        }
        return end;
    }

    /** Ende der durch geschachtelte {@code {}}-Paare begrenzten Gruppe ab {@code from} oder {@code -1}. */
    private int skipBraces(int from) {
        int depth = 0;
        for (int i = from; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '{') {
                depth++;
            } else if (c == '}' && --depth == 0) {
                return i + 1;
            }
        }
        return -1;
    }

    private void closeTag(int start, int end, String name) {
        int match = -1;
        for (int k = stack.size() - 1; k >= 0; k--) {
            if (stack.get(k).name.equals(name)) {
                match = k;
                break;
            }
        }
        if (match < 0) {
            report(Problem.UNEXPECTED_CLOSE, start, end - start,
                    "Schließendes Tag {/" + name + "} ohne öffnendes Tag");
            return;
        }
        while (stack.size() - 1 > match) {
            Open inner = stack.remove(stack.size() - 1);
            report(Problem.UNCLOSED_TAG, inner.start, inner.openEnd - inner.start,
                    "Tag {" + inner.name + "} wird nicht geschlossen, bevor {/" + name + "} folgt");
            attach(new Tag(inner.start, start, inner.name, inner.argument, inner.openEnd, -1, inner.children));
        }
        Open open = stack.remove(stack.size() - 1);
        attach(new Tag(open.start, end, open.name, open.argument, open.openEnd, start, open.children));
    }
}
