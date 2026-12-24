package de.swfdtf.parser;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Inline-Tokenizer für Codex- und Beweis-Hyperlinks in {@code .vjava}-Dialogzeilen ({@code #4232}).
 *
 * <p>Erkennt {@code [[codex:id|Anzeigetext]]} und {@code [[ev:id]]} (der Anzeigetext ist bei beiden Arten optional)
 * und zerlegt eine Zeile verlustfrei in {@link Text}-, {@link Tag}- und {@link Link}-Token mit zeichengenauen
 * Offsets. Kollisionen mit den vorhandenen Markups sind aufgelöst:</p>
 * <ul>
 *   <li>{@code [[} sonst bleibt das Escape für ein literales {@code [}; nur die exakten Präfixe {@code [[codex:} und
 *       {@code [[ev:} öffnen einen Link. Ein literales {@code [[codex:} schreibt man {@code \[[codex:}.</li>
 *   <li>{@code [variable]}-Interpolation innerhalb des Anzeigetexts ist erlaubt ({@code [[codex:id|[name]]]}); das
 *       Link-Ende ist das erste {@code ]]} außerhalb einer Interpolation.</li>
 *   <li>Formatierungs-Tags ({@code {b}}, {@code {/i}}, {@code {color=#f00}}) dürfen Links umschließen und im
 *       Anzeigetext stehen; ICU-Klammern ({@code {n, plural, ...}}) sind kein Tag und bleiben Text.</li>
 * </ul>
 * <p>Links lassen sich nicht verschachteln. Fehlerhafte oder unvollständige Links bleiben Text.</p>
 */
public final class CodexLinkTokenizer {

    private static final Pattern TAG = Pattern.compile("\\{/?[A-Za-z][A-Za-z0-9_]*(?:=[^{}]*)?\\}");
    private static final Pattern ID = Pattern.compile("[A-Za-z0-9_./-]+");

    private CodexLinkTokenizer() {
    }

    /** Art eines Links. */
    public enum LinkKind {
        /** Codex-Eintrag ({@code [[codex:...]]}). */
        CODEX("codex"),
        /** Beweisstück/Ereignis ({@code [[ev:...]]}). */
        EVENT("ev");

        private final String prefix;

        LinkKind(String prefix) {
            this.prefix = prefix;
        }

        /**
         * Liefert das Präfix im Markup.
         *
         * @return {@code codex} oder {@code ev}
         */
        public String prefix() {
            return prefix;
        }
    }

    /** Token einer Dialogzeile; die Offsets beziehen sich auf den Originaltext. */
    public sealed interface Token permits Text, Tag, Link {
        /**
         * Liefert den Beginn.
         *
         * @return Index des ersten Zeichens
         */
        int start();

        /**
         * Liefert das Ende.
         *
         * @return Index hinter dem letzten Zeichen
         */
        int end();

        /**
         * Liefert den Originaltext des Tokens.
         *
         * @return Rohtext
         */
        String raw();
    }

    /**
     * Literaler Text.
     *
     * @param start Beginn
     * @param end   Ende
     * @param raw   Rohtext
     * @param value Text nach Auflösen von {@code \[[}
     */
    public record Text(int start, int end, String raw, String value) implements Token {
    }

    /**
     * Formatierungs-Tag.
     *
     * @param start Beginn
     * @param end   Ende
     * @param raw   Rohtext, z. B. {@code {b}}
     */
    public record Tag(int start, int end, String raw) implements Token {
    }

    /**
     * Hyperlink.
     *
     * @param start        Beginn von {@code [[}
     * @param end          Ende hinter {@code ]]}
     * @param raw          Rohtext des gesamten Links
     * @param kind         Art
     * @param id           Ziel-ID
     * @param idStart      Beginn der ID
     * @param idEnd        Ende der ID
     * @param labelStart   Beginn des Anzeigetexts ({@code -1} ohne Anzeigetext)
     * @param labelEnd     Ende des Anzeigetexts ({@code -1} ohne Anzeigetext)
     * @param label        Token des Anzeigetexts (Offsets im Originaltext)
     * @param displayStart Beginn im sichtbaren Text ({@link #plainText})
     * @param displayEnd   Ende im sichtbaren Text
     */
    public record Link(int start, int end, String raw, LinkKind kind, String id, int idStart, int idEnd,
                       int labelStart, int labelEnd, List<Token> label, int displayStart, int displayEnd)
            implements Token {
        /** Kopiert die Label-Token. */
        public Link {
            label = List.copyOf(label);
        }

        /**
         * Liefert den Rohtext des Anzeigetexts.
         *
         * @return Anzeigetext mit Tags oder leer
         */
        public String labelRaw() {
            return labelStart < 0 ? "" : raw.substring(labelStart - start, labelEnd - start);
        }
    }

    /**
     * Zerlegt eine Dialogzeile verlustfrei in Token; {@link #render} liefert den Originaltext zurück.
     *
     * @param text Dialogzeile
     * @return Token in Reihenfolge
     */
    public static List<Token> tokenize(String text) {
        Objects.requireNonNull(text, "text must not be null");
        List<Token> raw = scan(text, 0, text.length(), true);
        List<Token> out = new ArrayList<>(raw.size());
        int display = 0;
        for (Token t : raw) {
            if (t instanceof Text x) {
                display += x.value().length();
                out.add(t);
            } else if (t instanceof Link l) {
                int len = plainLength(l.label());
                out.add(new Link(l.start(), l.end(), l.raw(), l.kind(), l.id(), l.idStart(), l.idEnd(),
                        l.labelStart(), l.labelEnd(), l.label(), display, display + len));
                display += len;
            } else {
                out.add(t);
            }
        }
        return List.copyOf(out);
    }

    /**
     * Setzt Token wieder zum Originaltext zusammen (Round-Trip).
     *
     * @param tokens Token
     * @return Originaltext
     */
    public static String render(List<? extends Token> tokens) {
        StringBuilder sb = new StringBuilder();
        for (Token t : tokens) {
            sb.append(t.raw());
        }
        return sb.toString();
    }

    /**
     * Liefert alle Links einer Zeile.
     *
     * @param text Dialogzeile
     * @return Links in Reihenfolge
     */
    public static List<Link> links(String text) {
        List<Link> out = new ArrayList<>();
        for (Token t : tokenize(text)) {
            if (t instanceof Link l) {
                out.add(l);
            }
        }
        return List.copyOf(out);
    }

    /**
     * Liefert den sichtbaren Text: Tags entfallen, Links werden durch ihren Anzeigetext ersetzt.
     *
     * @param text Dialogzeile
     * @return sichtbarer Text
     */
    public static String plainText(String text) {
        StringBuilder sb = new StringBuilder();
        for (Token t : tokenize(text)) {
            if (t instanceof Text x) {
                sb.append(x.value());
            } else if (t instanceof Link l) {
                sb.append(plain(l.label()));
            }
        }
        return sb.toString();
    }

    private static String plain(List<Token> tokens) {
        StringBuilder sb = new StringBuilder();
        for (Token t : tokens) {
            if (t instanceof Text x) {
                sb.append(x.value());
            }
        }
        return sb.toString();
    }

    private static int plainLength(List<Token> tokens) {
        return plain(tokens).length();
    }

    // ---- Scanner ----

    private static List<Token> scan(String s, int from, int to, boolean allowLinks) {
        List<Token> out = new ArrayList<>();
        StringBuilder value = new StringBuilder();
        int litStart = from;
        int i = from;
        while (i < to) {
            char c = s.charAt(i);
            if (c == '\\' && s.startsWith("[[", i + 1) && i + 3 <= to) {
                value.append("[[");
                i += 3;
            } else if (c == '[' && s.startsWith("[[", i)) {
                Link link = allowLinks ? parseLink(s, i, to) : null;
                if (link != null) {
                    flush(out, s, litStart, i, value);
                    out.add(link);
                    i = link.end();
                    litStart = i;
                } else {
                    value.append("[[");
                    i += 2;
                }
            } else if (c == '[') {
                int close = s.indexOf(']', i + 1);
                int end = close < 0 || close >= to ? i + 1 : close + 1;
                value.append(s, i, end);
                i = end;
            } else if (c == '{') {
                Matcher m = TAG.matcher(s).region(i, to);
                if (m.lookingAt()) {
                    flush(out, s, litStart, i, value);
                    out.add(new Tag(i, m.end(), s.substring(i, m.end())));
                    i = m.end();
                    litStart = i;
                } else {
                    value.append(c);
                    i++;
                }
            } else {
                value.append(c);
                i++;
            }
        }
        flush(out, s, litStart, to, value);
        return out;
    }

    private static void flush(List<Token> out, String s, int start, int end, StringBuilder value) {
        if (end > start) {
            out.add(new Text(start, end, s.substring(start, end), value.toString()));
        }
        value.setLength(0);
    }

    private static Link parseLink(String s, int at, int limit) {
        for (LinkKind kind : LinkKind.values()) {
            String opener = "[[" + kind.prefix() + ":";
            if (!s.startsWith(opener, at)) {
                continue;
            }
            int idStart = at + opener.length();
            Matcher m = ID.matcher(s).region(idStart, limit);
            if (!m.lookingAt()) {
                return null;
            }
            int idEnd = m.end();
            if (s.startsWith("]]", idEnd) && idEnd + 2 <= limit) {
                return new Link(at, idEnd + 2, s.substring(at, idEnd + 2), kind, s.substring(idStart, idEnd),
                        idStart, idEnd, -1, -1, List.of(), 0, 0);
            }
            if (idEnd >= limit || s.charAt(idEnd) != '|') {
                return null;
            }
            int labelStart = idEnd + 1;
            int labelEnd = findLabelEnd(s, labelStart, limit);
            if (labelEnd < 0) {
                return null;
            }
            int end = labelEnd + 2;
            return new Link(at, end, s.substring(at, end), kind, s.substring(idStart, idEnd), idStart, idEnd,
                    labelStart, labelEnd, scan(s, labelStart, labelEnd, false), 0, 0);
        }
        return null;
    }

    private static int findLabelEnd(String s, int from, int limit) {
        int k = from;
        while (k < limit) {
            char ch = s.charAt(k);
            if (ch == '\\' && k + 1 < limit) {
                k += s.startsWith("[[", k + 1) ? 3 : 2;
            } else if (ch == '[') {
                if (s.startsWith("[[", k)) {
                    k += 2;
                } else {
                    int close = s.indexOf(']', k + 1);
                    if (close < 0 || close >= limit) {
                        return -1;
                    }
                    k = close + 1;
                }
            } else if (ch == ']' && s.startsWith("]]", k)) {
                return k;
            } else {
                k++;
            }
        }
        return -1;
    }
}
