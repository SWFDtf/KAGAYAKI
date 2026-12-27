package de.swfdtf.parser;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Lexer für Yarn-Spinner-Dateien ({@code .yarn}, {@code #4235}).
 *
 * <p>Zerlegt eine Datei zeilenweise in {@link Token}: Node-Kopfzeilen ({@code key: value}), die Trenner
 * {@code ---} (Kopf → Rumpf) und {@code ===} (Node-Ende), Textzeilen, Shortcut-Options ({@code -> Text}) und
 * Befehle ({@code <<if …>>}, {@code <<set …>>}, …). Leerzeilen und reine {@code //}-Kommentarzeilen entfallen.
 * Zeilen-Tags am Zeilenende ({@code #line:abc123}) werden abgetrennt und in {@link Token#tags()} geführt. Fehlt
 * das abschließende {@code ===} am Dateiende, schließt der Lexer den Node implizit.</p>
 */
public final class YarnLexer {

    private static final Pattern HEADER = Pattern.compile("^([A-Za-z_][\\w.-]*)\\s*:\\s*(.*)$");
    private static final Pattern TRAILING_TAG = Pattern.compile("\\s+#(\\S+)\\s*$");
    private static final Pattern INLINE_IF = Pattern.compile("^(.*?)\\s*<<\\s*if\\s+(.+?)\\s*>>\\s*$");

    private YarnLexer() {
    }

    /** Art eines Tokens. */
    public enum Kind {
        /** Node-Kopfzeile; {@code text} = Schlüssel, {@code arg} = Wert. */
        HEADER,
        /** Trenner {@code ---} zwischen Kopf und Rumpf. */
        BODY_START,
        /** Trenner {@code ===} am Node-Ende. */
        NODE_END,
        /** Dialog- oder Textzeile. */
        TEXT,
        /** Shortcut-Option {@code -> Text}; {@code arg} = optionale Inline-Bedingung. */
        OPTION,
        /** Befehl {@code <<…>>}; {@code text} = Inhalt ohne Klammern. */
        COMMAND
    }

    /**
     * Ein Token einer Yarn-Zeile.
     *
     * @param kind   Art
     * @param line   1-basierte Zeilennummer
     * @param indent Einrückung (Tab = 4 Spalten)
     * @param text   Haupttext (siehe {@link Kind})
     * @param arg    Zusatzwert oder {@code null}
     * @param tags   Zeilen-Tags ohne führendes {@code #}
     */
    public record Token(Kind kind, int line, int indent, String text, String arg, List<String> tags) {
        /** Kopiert die Tags unveränderlich. */
        public Token {
            tags = List.copyOf(tags);
        }
    }

    /**
     * Zerlegt eine Yarn-Datei in Token.
     *
     * @param source Dateiinhalt
     * @return Token in Dateireihenfolge
     * @throws IllegalArgumentException bei einer Zeile, die weder Kopfzeile noch Trenner ist, oder bei einem Befehl
     *                                  ohne schließendes {@code >>}
     */
    public static List<Token> tokenize(String source) {
        Objects.requireNonNull(source, "source");
        List<Token> out = new ArrayList<>();
        String[] lines = source.split("\\r\\n|\\r|\\n", -1);
        boolean body = false;
        for (int i = 0; i < lines.length; i++) {
            String raw = lines[i];
            String s = raw.strip();
            int no = i + 1;
            if (s.isEmpty() || s.startsWith("//")) {
                continue;
            }
            if (!body) {
                if (s.equals("---")) {
                    out.add(new Token(Kind.BODY_START, no, 0, s, null, List.of()));
                    body = true;
                } else {
                    Matcher h = HEADER.matcher(s);
                    if (!h.matches()) {
                        throw new IllegalArgumentException("Zeile " + no + ": Node-Kopfzeile erwartet: " + s);
                    }
                    out.add(new Token(Kind.HEADER, no, 0, h.group(1), h.group(2).strip(), List.of()));
                }
            } else if (s.equals("===")) {
                out.add(new Token(Kind.NODE_END, no, 0, s, null, List.of()));
                body = false;
            } else {
                out.add(bodyToken(raw, s, no));
            }
        }
        if (body) {
            out.add(new Token(Kind.NODE_END, lines.length, 0, "===", null, List.of()));
        }
        return out;
    }

    private static Token bodyToken(String raw, String s, int no) {
        int indent = indentOf(raw);
        if (s.startsWith("<<")) {
            if (!s.endsWith(">>")) {
                throw new IllegalArgumentException("Zeile " + no + ": Befehl ohne schließendes '>>': " + s);
            }
            return new Token(Kind.COMMAND, no, indent, s.substring(2, s.length() - 2).strip(), null, List.of());
        }
        List<String> tags = new ArrayList<>();
        String rest = s;
        Matcher t = TRAILING_TAG.matcher(rest);
        while (t.find()) {
            tags.add(0, t.group(1));
            rest = rest.substring(0, t.start());
            t = TRAILING_TAG.matcher(rest);
        }
        if (rest.startsWith("->")) {
            String text = rest.substring(2).strip();
            String cond = null;
            Matcher c = INLINE_IF.matcher(text);
            if (c.matches()) {
                text = c.group(1).strip();
                cond = c.group(2);
            }
            return new Token(Kind.OPTION, no, indent, text, cond, tags);
        }
        return new Token(Kind.TEXT, no, indent, rest, null, tags);
    }

    private static int indentOf(String raw) {
        int indent = 0;
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (c == ' ') {
                indent++;
            } else if (c == '\t') {
                indent += 4;
            } else {
                break;
            }
        }
        return indent;
    }
}
