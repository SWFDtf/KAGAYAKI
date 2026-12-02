package de.swfdtf.parser;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Yarn-Spinner-Importer ({@code #4235}): übersetzt {@code .yarn}-Skripte in {@code .vjava}.
 *
 * <p>Abbildung (Lexer: {@link YarnLexer}):</p>
 * <ul>
 *   <li>Node → {@code label <title>:}; Rumpfende ohne {@code <<jump>>}/{@code <<stop>>} → {@code return}. Heißt
 *       kein Node {@code start}, erzeugt der Importer {@code label start:} mit {@code jump <erster Node>}, damit der
 *       Einstieg der Engine greift.</li>
 *   <li>{@code Sprecher: Text} → {@code define sprecher = Character("Sprecher")} und Dialogzeile; Text ohne Sprecher
 *       → Erzählerzeile. {@code {$var}} im Text → {@code [var]}-Interpolation.</li>
 *   <li>{@code <<if>>/<<elseif>>/<<else>>/<<endif>>} → {@code if/elif/else}; {@code <<set $x to e>>} (auch
 *       {@code =}, {@code +=}, {@code -=}, {@code *=}, {@code /=}, {@code %=}) → {@code $ x = e}; {@code <<declare>>}
 *       und jede sonst genutzte Variable → {@code default}.</li>
 *   <li>{@code ->}-Shortcut-Options (mit eingerücktem Rumpf und optionalem {@code <<if …>>}) → {@code menu:} mit
 *       Blockauswahlen; Anweisungen hinter der Options-Gruppe laufen nach der gewählten Option weiter.</li>
 *   <li>{@code <<jump Node>>} → {@code jump}, {@code <<stop>>} → {@code return}; Zeilen-Tags
 *       ({@code #line:abc}) bleiben als {@code // #tag}-Kommentar und in {@link Result#lines()} erhalten.</li>
 *   <li>Ausdrücke: {@code $x}→{@code x}, {@code eq/is/neq/gt/lt/gte/lte}→Operatoren, {@code &&}/{@code ||}/{@code !}
 *       → {@code and}/{@code or}/{@code not}.</li>
 * </ul>
 * <p>Nicht abbildbare Befehle ({@code <<wait>>}, eigene Befehle) und Funktionsaufrufe in Ausdrücken bleiben als
 * Kommentar bzw. Text erhalten und stehen in {@link Result#warnings()}.</p>
 */
public final class YarnImporter {

    private static final Pattern SPEAKER = Pattern.compile("^([\\p{L}_][\\p{L}\\p{N}_]*):\\s+(.+)$");
    private static final Pattern SET = Pattern.compile("^set\\s+\\$(\\w+)\\s*(to|=|\\+=|-=|\\*=|/=|%=)\\s*(.+)$");
    private static final Pattern DECLARE = Pattern.compile(
            "^declare\\s+\\$(\\w+)\\s*(?:to|=)\\s*(.+?)(?:\\s+as\\s+\\w+)?$");
    private static final Pattern LITERAL = Pattern.compile("-?\\d+(?:\\.\\d+)?|true|false|\"(?:[^\"\\\\]|\\\\.)*\"");
    private static final Pattern WORD = Pattern.compile("[\\p{L}_]\\w*");
    private static final Map<String, String> WORD_OPS = Map.of("eq", "==", "is", "==", "neq", "!=", "gt", ">",
            "lt", "<", "gte", ">=", "lte", "<=");
    private static final Set<String> RESERVED = Set.of("label", "menu", "if", "elif", "else", "jump", "call",
            "return", "define", "default", "scene", "show", "hide", "play", "stop", "pause", "input", "match",
            "while", "repeat", "random", "set", "local", "pass", "include", "config", "image", "screen", "transform",
            "translate", "nvl", "window", "queue", "voice", "move", "with", "not", "and", "or", "true", "false");

    private YarnImporter() {
    }

    /**
     * Eine importierte Dialog- oder Optionszeile (für Lokalisierung über {@code #line:}-Tags).
     *
     * @param label   Label des Nodes
     * @param speaker Sprecher oder {@code null}
     * @param text    Rohtext der Yarn-Zeile
     * @param tags    Zeilen-Tags ohne {@code #}
     * @param option  {@code true} bei einer Shortcut-Option
     */
    public record LineInfo(String label, String speaker, String text, List<String> tags, boolean option) {
        /** Kopiert die Tags unveränderlich. */
        public LineInfo {
            tags = List.copyOf(tags);
        }
    }

    /**
     * Ergebnis eines Imports.
     *
     * @param vjava        erzeugter {@code .vjava}-Quelltext
     * @param labels       Labelnamen der Nodes in Dateireihenfolge (ohne Einstiegs-Alias)
     * @param nodes        Anzahl der Nodes
     * @param options      Anzahl der Shortcut-Options
     * @param conditions   Anzahl der {@code if}-/{@code elseif}-Bedingungen
     * @param assignments  Anzahl der {@code <<set>>}-Zuweisungen
     * @param dialogLines  Anzahl der Dialog-/Textzeilen
     * @param lines        Dialog- und Optionszeilen mit Tags
     * @param warnings     nicht abbildbare Konstrukte (leer bei verlustfreiem Import)
     */
    public record Result(String vjava, List<String> labels, int nodes, int options, int conditions,
                         int assignments, int dialogLines, List<LineInfo> lines, List<String> warnings) {
        /** Kopiert die Listen unveränderlich. */
        public Result {
            labels = List.copyOf(labels);
            lines = List.copyOf(lines);
            warnings = List.copyOf(warnings);
        }
    }

    /**
     * Importiert ein Yarn-Skript.
     *
     * @param source Inhalt einer {@code .yarn}-Datei
     * @return erzeugtes {@code .vjava} samt Statistik
     * @throws IllegalArgumentException bei Strukturfehlern (Node ohne {@code title}, doppelter Titel, nicht
     *                                  geschlossenes {@code <<if>>}, ungültiges {@code <<set>>})
     */
    public static Result importYarn(String source) {
        return new Run(YarnLexer.tokenize(Objects.requireNonNull(source, "source"))).run();
    }

    private sealed interface Stmt permits Say, Assign, Jump, Stop, Cond, Menu, Raw {
    }

    private record Say(String speaker, String text, List<String> tags) implements Stmt {
    }

    private record Assign(String variable, String op, String expr) implements Stmt {
    }

    private record Jump(String target, int line) implements Stmt {
    }

    private record Stop() implements Stmt {
    }

    private record Branch(String condition, List<Stmt> body) {
    }

    private record Cond(List<Branch> branches) implements Stmt {
    }

    private record Opt(String text, String condition, List<String> tags, List<Stmt> body) {
    }

    private record Menu(List<Opt> options) implements Stmt {
    }

    private record Raw(String command) implements Stmt {
    }

    private record Node(String title, List<Stmt> body) {
    }

    private static final class Run {
        private final List<YarnLexer.Token> tokens;
        private int pos;
        private final List<String> warnings = new ArrayList<>();
        private final Map<String, String> variables = new LinkedHashMap<>();
        private final Map<String, String> speakers = new LinkedHashMap<>();
        private final List<LineInfo> lines = new ArrayList<>();
        private int options;
        private int conditions;
        private int assignments;
        private int dialogLines;
        private String currentLabel = "";

        Run(List<YarnLexer.Token> tokens) {
            this.tokens = tokens;
        }

        Result run() {
            List<Node> nodes = new ArrayList<>();
            while (pos < tokens.size()) {
                nodes.add(parseNode());
            }
            if (nodes.isEmpty()) {
                throw new IllegalArgumentException("Keine Nodes in der Yarn-Datei");
            }
            Set<String> labels = new LinkedHashSet<>();
            for (Node n : nodes) {
                if (!labels.add(ident(n.title()))) {
                    throw new IllegalArgumentException("Doppelter Node-Titel: " + n.title());
                }
            }
            StringBuilder body = new StringBuilder();
            for (Node n : nodes) {
                currentLabel = ident(n.title());
                body.append("\nlabel ").append(currentLabel).append(":\n");
                emitBlock(n.body(), 1, body);
                Stmt last = n.body().isEmpty() ? null : n.body().get(n.body().size() - 1);
                if (!(last instanceof Jump) && !(last instanceof Stop)) {
                    body.append("    return\n");
                }
            }
            StringBuilder out = new StringBuilder("// Importiert aus Yarn Spinner (YarnImporter)\n");
            for (Map.Entry<String, String> e : speakers.entrySet()) {
                out.append("define ").append(e.getKey()).append(" = Character(\"").append(e.getValue())
                        .append("\")\n");
            }
            for (Map.Entry<String, String> e : variables.entrySet()) {
                out.append("default ").append(e.getKey()).append(" = ").append(e.getValue()).append('\n');
            }
            if (!labels.contains("start")) {
                out.append("\nlabel start:\n    jump ").append(labels.iterator().next()).append('\n');
            }
            out.append(body);
            return new Result(out.toString(), new ArrayList<>(labels), nodes.size(), options, conditions,
                    assignments, dialogLines, lines, warnings);
        }

        // ---- Parser ----

        private Node parseNode() {
            String title = null;
            while (pos < tokens.size() && tokens.get(pos).kind() == YarnLexer.Kind.HEADER) {
                YarnLexer.Token h = tokens.get(pos++);
                if (h.text().equals("title")) {
                    title = h.arg();
                }
            }
            YarnLexer.Token start = pos < tokens.size() ? tokens.get(pos) : null;
            if (start == null || start.kind() != YarnLexer.Kind.BODY_START) {
                throw new IllegalArgumentException("Node ohne '---' nach den Kopfzeilen"
                        + (start == null ? "" : " (Zeile " + start.line() + ")"));
            }
            if (title == null || title.isBlank()) {
                throw new IllegalArgumentException("Node ohne title (Zeile " + start.line() + ")");
            }
            pos++;
            List<Stmt> body = parseBlock(-1, false);
            if (pos >= tokens.size() || tokens.get(pos).kind() != YarnLexer.Kind.NODE_END) {
                throw new IllegalArgumentException("Node '" + title + "' nicht mit '===' beendet");
            }
            pos++;
            return new Node(title, body);
        }

        private List<Stmt> parseBlock(int parentIndent, boolean inIf) {
            List<Stmt> out = new ArrayList<>();
            while (pos < tokens.size()) {
                YarnLexer.Token t = tokens.get(pos);
                if (t.kind() == YarnLexer.Kind.NODE_END || t.indent() <= parentIndent) {
                    break;
                }
                if (t.kind() == YarnLexer.Kind.COMMAND) {
                    String name = commandName(t.text());
                    if (name.equals("elseif") || name.equals("else") || name.equals("endif")) {
                        if (inIf) {
                            break;
                        }
                        throw new IllegalArgumentException("Zeile " + t.line() + ": <<" + name + ">> ohne <<if>>");
                    }
                    pos++;
                    out.add(command(t, parentIndent));
                } else if (t.kind() == YarnLexer.Kind.OPTION) {
                    out.add(parseMenu(t.indent(), inIf));
                } else {
                    pos++;
                    out.add(say(t));
                }
            }
            return out;
        }

        private Menu parseMenu(int groupIndent, boolean inIf) {
            List<Opt> opts = new ArrayList<>();
            while (pos < tokens.size() && tokens.get(pos).kind() == YarnLexer.Kind.OPTION
                    && tokens.get(pos).indent() == groupIndent) {
                YarnLexer.Token o = tokens.get(pos++);
                options++;
                lines.add(new LineInfo(currentLabel, null, o.text(), o.tags(), true));
                opts.add(new Opt(o.text(), o.arg(), o.tags(), parseBlock(groupIndent, inIf)));
            }
            return new Menu(opts);
        }

        private Stmt command(YarnLexer.Token t, int parentIndent) {
            String text = t.text();
            String name = commandName(text);
            switch (name) {
                case "if" -> {
                    return parseIf(t, parentIndent);
                }
                case "set" -> {
                    Matcher m = SET.matcher(text);
                    if (!m.matches()) {
                        throw new IllegalArgumentException("Zeile " + t.line() + ": ungültiges <<set>>: " + text);
                    }
                    assignments++;
                    String rhs = m.group(3).strip();
                    variables.putIfAbsent(ident(m.group(1)),
                            m.group(2).equals("to") || m.group(2).equals("=") ? literalOrZero(rhs) : "0");
                    return new Assign(ident(m.group(1)), m.group(2), rhs);
                }
                case "declare" -> {
                    Matcher m = DECLARE.matcher(text);
                    if (!m.matches()) {
                        throw new IllegalArgumentException("Zeile " + t.line() + ": ungültiges <<declare>>: " + text);
                    }
                    variables.put(ident(m.group(1)), convertExpr(m.group(2).strip()));
                    return new Raw(null);
                }
                case "jump" -> {
                    return new Jump(text.substring(4).strip(), t.line());
                }
                case "stop" -> {
                    return new Stop();
                }
                default -> {
                    warnings.add("Zeile " + t.line() + ": Befehl <<" + text + ">> nicht abbildbar");
                    return new Raw(text);
                }
            }
        }

        private Cond parseIf(YarnLexer.Token ifToken, int parentIndent) {
            List<Branch> branches = new ArrayList<>();
            String cond = ifToken.text().substring(2).strip();
            while (true) {
                conditions++;
                branches.add(new Branch(cond, parseBlock(parentIndent, true)));
                if (pos >= tokens.size() || tokens.get(pos).kind() != YarnLexer.Kind.COMMAND) {
                    throw new IllegalArgumentException("Zeile " + ifToken.line() + ": <<if>> ohne <<endif>>");
                }
                YarnLexer.Token t = tokens.get(pos++);
                String name = commandName(t.text());
                if (name.equals("endif")) {
                    return new Cond(branches);
                }
                if (name.equals("elseif")) {
                    cond = t.text().substring(6).strip();
                } else {
                    branches.add(new Branch(null, parseBlock(parentIndent, true)));
                    if (pos >= tokens.size() || tokens.get(pos).kind() != YarnLexer.Kind.COMMAND
                            || !commandName(tokens.get(pos).text()).equals("endif")) {
                        throw new IllegalArgumentException("Zeile " + t.line() + ": <<else>> ohne <<endif>>");
                    }
                    pos++;
                    return new Cond(branches);
                }
            }
        }

        private Say say(YarnLexer.Token t) {
            dialogLines++;
            Matcher m = SPEAKER.matcher(t.text());
            String speaker = null;
            String text = t.text();
            if (m.matches()) {
                speaker = m.group(1);
                text = m.group(2);
                speakers.putIfAbsent(ident(speaker.toLowerCase(Locale.ROOT)), speaker);
            }
            lines.add(new LineInfo(currentLabel, speaker, text, t.tags(), false));
            return new Say(speaker, text, t.tags());
        }

        // ---- Ausgabe ----

        private void emitBlock(List<Stmt> block, int depth, StringBuilder out) {
            int before = out.length();
            for (Stmt s : block) {
                emit(s, depth, out);
            }
            if (out.length() == before) {
                indent(out, depth).append("pass\n");
            }
        }

        private void emit(Stmt s, int depth, StringBuilder out) {
            switch (s) {
                case Say say -> {
                    indent(out, depth);
                    if (say.speaker() != null) {
                        out.append(ident(say.speaker().toLowerCase(Locale.ROOT))).append(' ');
                    }
                    out.append('"').append(text(say.text())).append("\"\n");
                    for (String tag : say.tags()) {
                        indent(out, depth).append("// #").append(tag).append('\n');
                    }
                }
                case Assign a -> {
                    String rhs = convertExpr(a.expr());
                    indent(out, depth).append("$ ").append(a.variable()).append(" = ");
                    if (a.op().equals("to") || a.op().equals("=")) {
                        out.append(rhs);
                    } else {
                        out.append(a.variable()).append(' ').append(a.op().charAt(0)).append(" (").append(rhs)
                                .append(')');
                    }
                    out.append('\n');
                }
                case Jump j -> {
                    indent(out, depth).append("jump ").append(ident(j.target())).append('\n');
                }
                case Stop st -> {
                    indent(out, depth).append("return\n");
                }
                case Cond c -> {
                    for (int i = 0; i < c.branches().size(); i++) {
                        Branch b = c.branches().get(i);
                        indent(out, depth).append(b.condition() == null ? "else" : (i == 0 ? "if " : "elif ")
                                + convertExpr(b.condition())).append(":\n");
                        emitBlock(b.body(), depth + 1, out);
                    }
                }
                case Menu m -> {
                    indent(out, depth).append("menu:\n");
                    for (Opt o : m.options()) {
                        indent(out, depth + 1).append('"').append(text(o.text())).append('"');
                        if (o.condition() != null) {
                            out.append(" if ").append(convertExpr(o.condition()));
                        }
                        out.append(":\n");
                        emitBlock(o.body(), depth + 2, out);
                    }
                }
                case Raw r -> {
                    if (r.command() != null) {
                        indent(out, depth).append("// <<").append(r.command()).append(">>\n");
                    }
                }
            }
        }

        private static StringBuilder indent(StringBuilder out, int depth) {
            return out.append("    ".repeat(depth));
        }

        /** Escaped Yarn-Text für ein vJava-String-Literal; {@code {expr}} wird zu {@code [expr]}. */
        private String text(String raw) {
            StringBuilder sb = new StringBuilder(raw.length() + 8);
            for (int i = 0; i < raw.length(); i++) {
                char c = raw.charAt(i);
                if (c == '\\' && i + 1 < raw.length()) {
                    sb.append(escape(raw.charAt(++i)));
                } else if (c == '{' && raw.indexOf('}', i) > i) {
                    int end = raw.indexOf('}', i);
                    sb.append('[').append(convertExpr(raw.substring(i + 1, end).strip())).append(']');
                    i = end;
                } else {
                    sb.append(escape(c));
                }
            }
            return sb.toString();
        }

        private static String escape(char c) {
            return switch (c) {
                case '\\' -> "\\\\";
                case '"' -> "\\\"";
                case '[' -> "[[";
                case '{' -> "{{";
                default -> String.valueOf(c);
            };
        }

        /** Übersetzt einen Yarn-Ausdruck nach vJava und registriert benutzte Variablen. */
        private String convertExpr(String expr) {
            StringBuilder sb = new StringBuilder(expr.length() + 8);
            int i = 0;
            while (i < expr.length()) {
                char c = expr.charAt(i);
                if (c == '"') {
                    int end = i + 1;
                    while (end < expr.length() && expr.charAt(end) != '"') {
                        end += expr.charAt(end) == '\\' ? 2 : 1;
                    }
                    end = Math.min(end + 1, expr.length());
                    sb.append(expr, i, end);
                    i = end;
                } else if (c == '$') {
                    Matcher m = WORD.matcher(expr).region(i + 1, expr.length());
                    if (m.lookingAt()) {
                        String name = ident(m.group());
                        variables.putIfAbsent(name, "0");
                        sb.append(name);
                        i = m.end();
                    } else {
                        sb.append(c);
                        i++;
                    }
                } else if (expr.startsWith("&&", i)) {
                    sb.append("and");
                    i += 2;
                } else if (expr.startsWith("||", i)) {
                    sb.append("or");
                    i += 2;
                } else if (c == '!' && !expr.startsWith("!=", i)) {
                    sb.append("not ");
                    i++;
                } else if (Character.isLetter(c) || c == '_') {
                    Matcher m = WORD.matcher(expr).region(i, expr.length());
                    m.lookingAt();
                    String word = m.group();
                    boolean call = m.end() < expr.length() && expr.charAt(m.end()) == '(';
                    if (call) {
                        warnings.add("Funktionsaufruf " + word + "(...) in '" + expr + "' nicht übersetzt");
                    }
                    sb.append(WORD_OPS.getOrDefault(word, word));
                    i = m.end();
                } else {
                    sb.append(c);
                    i++;
                }
            }
            return sb.toString().strip();
        }

        private String literalOrZero(String rhs) {
            return LITERAL.matcher(rhs).matches() ? rhs : "0";
        }

        private static String commandName(String text) {
            int sp = 0;
            while (sp < text.length() && !Character.isWhitespace(text.charAt(sp))) {
                sp++;
            }
            return text.substring(0, sp);
        }

        private static String ident(String name) {
            StringBuilder sb = new StringBuilder(name.length());
            for (int i = 0; i < name.length(); i++) {
                char c = name.charAt(i);
                sb.append(Character.isLetterOrDigit(c) || c == '_' ? c : '_');
            }
            if (sb.isEmpty() || Character.isDigit(sb.charAt(0)) || RESERVED.contains(sb.toString())) {
                sb.insert(0, "yarn_");
            }
            return sb.toString();
        }
    }
}
