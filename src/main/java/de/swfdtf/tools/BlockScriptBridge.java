package de.swfdtf.tools;

import de.swfdtf.parser.VJavaAst;
import de.swfdtf.parser.VJavaParser;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntUnaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Blockmodell für einfache vJava-Skripte mit Konvertierung in beide Richtungen ({@code #5412}).
 *
 * <p>Unterstützt Erzähltext und Sprechzeilen, Ganzzahlvariablen (setzen, ändern, vergleichen), Menüs, Sprünge und
 * Ende. Jedes Label endet mit {@link Jump} oder {@link End}. {@link #toScript} erzeugt vJava-Text,
 * {@link #fromScript} liest ihn (oder gleichartige Skripte) zurück und lehnt alles außerhalb der Teilsprache ab.
 * {@link #run} führt ein Blockprogramm direkt aus, ohne den Umweg über Text. Die grafische Block-Oberfläche ist
 * nicht Teil dieser Klasse.</p>
 */
public final class BlockScriptBridge {

    private static final Pattern NAME = Pattern.compile("[A-Za-z_]\\w*");
    private static final Pattern ASSIGN = Pattern.compile("(-?\\d+)|([A-Za-z_]\\w*)\\s*([+-])\\s*(\\d+)");
    private static final Pattern COMPARE = Pattern.compile("([A-Za-z_]\\w*)\\s*(==|!=|<=|>=|<|>)\\s*(-?\\d+)");
    private static final int MAX_BLOCKS = 10_000;

    private BlockScriptBridge() {
    }

    /** Ein Block. */
    public sealed interface Block permits Say, SetVar, ChangeVar, If, Menu, Jump, End {
    }

    /**
     * Dialogzeile.
     *
     * @param speaker Sprecher-Kürzel oder {@code null} für Erzähltext
     * @param text    Text ohne Anführungszeichen, Backslash, Klammern und Zeilenumbrüche
     */
    public record Say(String speaker, String text) implements Block {
        /** Prüft Sprecher und Text. */
        public Say {
            if (speaker != null) {
                requireName(speaker);
            }
            requireText(text);
        }
    }

    /**
     * Variable setzen.
     *
     * @param name  Variablenname
     * @param value Wert
     */
    public record SetVar(String name, int value) implements Block {
        /** Prüft den Namen. */
        public SetVar {
            requireName(name);
        }
    }

    /**
     * Variable erhöhen oder verringern.
     *
     * @param name  Variablenname
     * @param delta Änderung
     */
    public record ChangeVar(String name, int delta) implements Block {
        /** Prüft den Namen. */
        public ChangeVar {
            requireName(name);
        }
    }

    /** Vergleichsoperator. */
    public enum Comparison {
        /** Gleich. */
        EQ("=="),
        /** Ungleich. */
        NE("!="),
        /** Kleiner. */
        LT("<"),
        /** Kleiner-gleich. */
        LE("<="),
        /** Größer. */
        GT(">"),
        /** Größer-gleich. */
        GE(">=");

        private final String symbol;

        Comparison(String symbol) {
            this.symbol = symbol;
        }

        private boolean test(int a, int b) {
            return switch (this) {
                case EQ -> a == b;
                case NE -> a != b;
                case LT -> a < b;
                case LE -> a <= b;
                case GT -> a > b;
                case GE -> a >= b;
            };
        }
    }

    /**
     * Verzweigung.
     *
     * @param name       Variablenname
     * @param comparison Operator
     * @param value      Vergleichswert
     * @param then       Blöcke bei wahr
     * @param otherwise  Blöcke bei falsch (darf leer sein)
     */
    public record If(String name, Comparison comparison, int value, List<Block> then, List<Block> otherwise)
            implements Block {
        /** Prüft den Namen und kopiert die Listen. */
        public If {
            requireName(name);
            then = List.copyOf(then);
            otherwise = List.copyOf(otherwise);
        }
    }

    /**
     * Menüoption.
     *
     * @param text Beschriftung
     * @param body Blöcke der Option (nicht leer)
     */
    public record Option(String text, List<Block> body) {
        /** Prüft und kopiert. */
        public Option {
            requireText(text);
            body = List.copyOf(body);
            requireBody(body);
        }
    }

    /**
     * Auswahlmenü.
     *
     * @param options Optionen (nicht leer)
     */
    public record Menu(List<Option> options) implements Block {
        /** Kopiert die Optionen. */
        public Menu {
            options = List.copyOf(options);
            if (options.isEmpty()) {
                throw new IllegalArgumentException("Menü ohne Optionen");
            }
        }
    }

    /**
     * Sprung zu einem Label.
     *
     * @param label Ziel
     */
    public record Jump(String label) implements Block {
        /** Prüft den Namen. */
        public Jump {
            requireName(label);
        }
    }

    /** Ende der Story. */
    public record End() implements Block {
    }

    /**
     * Blockprogramm.
     *
     * @param variables Startwerte der Variablen in Reihenfolge
     * @param labels    Label auf Blöcke in Reihenfolge; Start ist {@code start}
     */
    public record Program(Map<String, Integer> variables, Map<String, List<Block>> labels) {
        /** Prüft die Struktur. */
        public Program {
            variables = Collections.unmodifiableMap(new LinkedHashMap<>(variables));
            labels = Collections.unmodifiableMap(new LinkedHashMap<>(labels));
            variables.keySet().forEach(BlockScriptBridge::requireName);
            if (!labels.containsKey("start")) {
                throw new IllegalArgumentException("Label 'start' fehlt");
            }
            labels.forEach((name, body) -> {
                requireName(name);
                if (body.isEmpty() || !(body.get(body.size() - 1) instanceof Jump
                        || body.get(body.size() - 1) instanceof End)) {
                    throw new IllegalArgumentException("Label '" + name + "' muss mit Sprung oder Ende schließen");
                }
            });
        }
    }

    /**
     * Ablaufprotokoll eines Blockprogramms.
     *
     * @param events    Dialogzeilen ({@code sprecher:text}) und Menüs ({@code menu:[a, b]}) in Reihenfolge
     * @param variables Endbelegung
     */
    public record Trace(List<String> events, Map<String, Integer> variables) {
    }

    /**
     * Erzeugt vJava-Text.
     *
     * @param program Blockprogramm
     * @return Skript
     */
    public static String toScript(Program program) {
        StringBuilder out = new StringBuilder();
        program.variables().forEach((k, v) -> out.append("default ").append(k).append(" = ").append(v).append('\n'));
        program.labels().forEach((name, body) -> {
            out.append("\nlabel ").append(name).append(":\n");
            emit(out, body, 1);
        });
        return out.toString();
    }

    private static void emit(StringBuilder out, List<Block> blocks, int depth) {
        String pad = "    ".repeat(depth);
        for (Block block : blocks) {
            out.append(pad);
            switch (block) {
                case Say s -> out.append(s.speaker() == null ? "" : s.speaker() + " ").append('"').append(s.text())
                        .append("\"\n");
                case SetVar s -> out.append("$ ").append(s.name()).append(" = ").append(s.value()).append('\n');
                case ChangeVar c -> out.append("$ ").append(c.name()).append(" = ").append(c.name())
                        .append(c.delta() < 0 ? " - " : " + ").append(Math.abs((long) c.delta())).append('\n');
                case Jump j -> out.append("jump ").append(j.label()).append('\n');
                case End ignored -> out.append("return\n");
                case If i -> {
                    out.append("if ").append(i.name()).append(' ').append(i.comparison().symbol).append(' ')
                            .append(i.value()).append(":\n");
                    emit(out, i.then(), depth + 1);
                    if (i.then().isEmpty()) {
                        out.append(pad).append("    pass\n");
                    }
                    if (!i.otherwise().isEmpty()) {
                        out.append(pad).append("else:\n");
                        emit(out, i.otherwise(), depth + 1);
                    }
                }
                case Menu m -> {
                    out.append("menu:\n");
                    for (Option option : m.options()) {
                        out.append(pad).append("    \"").append(option.text()).append("\":\n");
                        emit(out, option.body(), depth + 2);
                    }
                }
            }
        }
    }

    /**
     * Liest ein Skript in Blöcke ein.
     *
     * @param source vJava-Text
     * @return Blockprogramm
     * @throws IllegalArgumentException bei Konstrukten außerhalb der Teilsprache
     */
    public static Program fromScript(String source) {
        VJavaAst.ScriptFileAst ast = VJavaParser.parse(Path.of("blocks.vjava"), source);
        if (!ast.characters().isEmpty() || !ast.images().isEmpty() || !ast.screens().isEmpty()
                || !ast.topLevelJavaBlocks().isEmpty() || !ast.coreDeclarations().isEmpty()
                || !ast.declarations3d().isEmpty()) {
            throw new IllegalArgumentException("Nur 'default' und 'label' werden unterstützt");
        }
        Map<String, Integer> variables = new LinkedHashMap<>();
        for (VJavaAst.SetVarStatement v : ast.defaultVariables()) {
            variables.put(v.varName(), Integer.parseInt(v.expression().strip()));
        }
        Map<String, List<Block>> labels = new LinkedHashMap<>();
        ast.labels().forEach(label -> labels.put(label.name(), blocks(label.statements())));
        return new Program(variables, labels);
    }

    private static List<Block> blocks(List<VJavaAst.Statement> statements) {
        List<Block> out = new ArrayList<>();
        for (VJavaAst.Statement statement : statements) {
            switch (statement) {
                case VJavaAst.SayStatement s when s.transitionExpr() == null ->
                    out.add(new Say(s.speakerId(), s.text()));
                case VJavaAst.SetVarStatement s when !s.isDefaultOnly() -> out.add(assignment(s));
                case VJavaAst.JumpStatement j when !j.isExpression() -> out.add(new Jump(j.targetLabel()));
                case VJavaAst.ReturnStatement r when r.expression() == null || r.expression().isBlank() ->
                    out.add(new End());
                case VJavaAst.IfStatement s -> out.add(condition(s.branches(), 0));
                case VJavaAst.MenuStatement m when m.caption() == null && m.timeoutSeconds() == null ->
                    out.add(menu(m));
                default -> throw new IllegalArgumentException("Zeile " + statement.lineNumber()
                        + ": nicht als Block darstellbar: " + statement.getClass().getSimpleName());
            }
        }
        return out;
    }

    private static Block assignment(VJavaAst.SetVarStatement s) {
        Matcher m = ASSIGN.matcher(s.expression().strip());
        if (m.matches() && m.group(1) != null) {
            return new SetVar(s.varName(), Integer.parseInt(m.group(1)));
        }
        if (m.matches() && m.group(2).equals(s.varName())) {
            int delta = Integer.parseInt(m.group(4));
            return new ChangeVar(s.varName(), m.group(3).equals("-") ? -delta : delta);
        }
        throw new IllegalArgumentException("Zeile " + s.lineNumber() + ": Ausdruck nicht darstellbar");
    }

    private static If condition(List<VJavaAst.IfBranch> branches, int index) {
        VJavaAst.IfBranch branch = branches.get(index);
        Matcher m = COMPARE.matcher(branch.conditionExpr().strip());
        if (!m.matches()) {
            throw new IllegalArgumentException("Bedingung nicht darstellbar: " + branch.conditionExpr());
        }
        List<Block> otherwise = List.of();
        if (index + 1 < branches.size()) {
            VJavaAst.IfBranch next = branches.get(index + 1);
            otherwise = next.conditionExpr() == null ? blocks(next.body()) : List.of(condition(branches, index + 1));
        }
        for (Comparison c : Comparison.values()) {
            if (c.symbol.equals(m.group(2))) {
                return new If(m.group(1), c, Integer.parseInt(m.group(3)), blocks(branch.body()), otherwise);
            }
        }
        throw new IllegalStateException(m.group(2));
    }

    private static Menu menu(VJavaAst.MenuStatement m) {
        List<Option> options = new ArrayList<>();
        for (VJavaAst.MenuChoice c : m.choices()) {
            if (c.conditionExpr() != null) {
                throw new IllegalArgumentException("Zeile " + c.lineNumber() + ": Bedingte Optionen nicht darstellbar");
            }
            List<Block> body = new ArrayList<>(blocks(c.body()));
            if (c.inlineJumpTarget() != null) {
                body.add(new Jump(c.inlineJumpTarget()));
            }
            options.add(new Option(c.text(), body));
        }
        return new Menu(options);
    }

    /**
     * Führt ein Blockprogramm aus.
     *
     * @param program Programm
     * @param chooser liefert zur Optionszahl den gewählten Index
     * @return Protokoll
     * @throws IllegalStateException nach mehr als {@value #MAX_BLOCKS} ausgeführten Blöcken
     */
    public static Trace run(Program program, IntUnaryOperator chooser) {
        Map<String, Integer> variables = new LinkedHashMap<>(program.variables());
        List<String> events = new ArrayList<>();
        List<Block> pending = new ArrayList<>(program.labels().get("start"));
        for (int executed = 0; !pending.isEmpty(); executed++) {
            if (executed >= MAX_BLOCKS) {
                throw new IllegalStateException("Mehr als " + MAX_BLOCKS + " Blöcke");
            }
            switch (pending.remove(0)) {
                case Say s -> events.add((s.speaker() == null ? "" : s.speaker()) + ":" + s.text());
                case SetVar s -> variables.put(s.name(), s.value());
                case ChangeVar c -> variables.put(c.name(), variables.get(c.name()) + c.delta());
                case If i -> pending.addAll(0, i.comparison().test(variables.get(i.name()), i.value())
                        ? i.then() : i.otherwise());
                case Menu m -> {
                    events.add("menu:" + m.options().stream().map(Option::text).toList());
                    pending.addAll(0, m.options().get(chooser.applyAsInt(m.options().size())).body());
                }
                case Jump j -> {
                    pending.clear();
                    pending.addAll(program.labels().get(j.label()));
                }
                case End ignored -> pending.clear();
            }
        }
        return new Trace(events, variables);
    }

    private static void requireName(String name) {
        if (name == null || !NAME.matcher(name).matches()) {
            throw new IllegalArgumentException("Ungültiger Name: " + name);
        }
    }

    private static void requireText(String text) {
        if (text == null || text.isEmpty() || text.chars().anyMatch(c -> "\"\\[]{}\n\r".indexOf(c) >= 0)) {
            throw new IllegalArgumentException("Ungültiger Text: " + text);
        }
    }

    private static void requireBody(List<Block> body) {
        if (body.isEmpty()) {
            throw new IllegalArgumentException("Leerer Blockrumpf");
        }
    }
}
