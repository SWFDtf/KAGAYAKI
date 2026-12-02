package de.swfdtf.parser;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Transpiler von kompilierten Inkle-Ink-Stories ({@code .ink.json}, Runtime-Format ab Version 20) in kanonische
 * {@code .vjava}-Story-Flowchart-Knoten ({@code #4234}).
 *
 * <p>Abbildung:</p>
 * <ul>
 *   <li>Knot → {@code label knot}, Stitch → {@code label knot.stitch}, Wurzelinhalt → {@code label start}.
 *       Jeder per Divert, Choice oder Fall-through erreichbare innere Container (Gathers {@code g-N},
 *       Choice-Zweige {@code c-N}, positionsbezogene Diverts) wird ein eigenes Label mit statisch bestimmter
 *       Fortsetzung; relative Pfade ({@code .^.^.c-0}) werden wie in der Ink-Runtime aufgelöst.</li>
 *   <li>Text → Erzähler-Dialogzeile (Glue {@code <>} verbindet Zeilen, Tags werden als Kommentar bewahrt),
 *       Divert → {@code jump}, bedingter Divert → {@code if ...: jump}, Tunnel → {@code call}/
 *       {@code return}.</li>
 *   <li>Choices ({@code *}/{@code +}, Start- und Nur-Choice-Inhalt, Bedingung, Once-only) → {@code menu};
 *       Once-only über die Zustandsvariable {@code ink_seen_<label>}.</li>
 *   <li>Globale Variablen ({@code global decl}) → {@code default}, {@code VAR=}/{@code temp=} → {@code $},
 *       Ausdrücke der Ink-Stackmaschine werden zu vJava-Ausdrücken zurückgeführt.</li>
 * </ul>
 * <p>Nicht abbildbare Konstrukte (z. B. {@code seq}, {@code visit}, Listen, Fallback-Choices) bricht der
 * Transpiler nicht ab, sondern meldet sie in {@link Result#unsupported()}.</p>
 */
public final class InkJsonTranspiler {

    private static final Set<String> COMMAND_KEYS = Set.of("->", "->t->", "f()", "x()", "*", "VAR?", "VAR=",
            "temp=", "CNT?", "^->", "^var", "list", "#");
    private static final Pattern INTERNAL_NAME = Pattern.compile("(?:c|g|s|b)(?:-\\d+)?|\\$r\\d*");
    private static final Pattern DIGITS = Pattern.compile("\\d+");
    private static final Set<String> RESERVED = Set.of("label", "menu", "if", "elif", "else", "jump", "call",
            "return", "define", "default", "scene", "show", "hide", "play", "stop", "pause", "input", "match",
            "while", "repeat", "random", "set", "local", "pass", "include", "config", "image", "screen", "transform",
            "translate", "nvl", "window", "queue", "voice", "move", "with", "not", "and", "or", "true", "false");
    private static final Map<String, String> BINARY = Map.ofEntries(Map.entry("+", "+"), Map.entry("-", "-"),
            Map.entry("*", "*"), Map.entry("/", "/"), Map.entry("%", "%"), Map.entry("==", "=="),
            Map.entry("!=", "!="), Map.entry(">", ">"), Map.entry("<", "<"), Map.entry(">=", ">="),
            Map.entry("<=", "<="), Map.entry("&&", "&&"), Map.entry("||", "||"));

    private InkJsonTranspiler() {
    }

    /**
     * Ergebnis einer Transpilation.
     *
     * @param vjava       erzeugter {@code .vjava}-Quelltext
     * @param labels      alle erzeugten Labelnamen in Ausgabereihenfolge
     * @param knots       Anzahl der Knots
     * @param stitches    Anzahl der Stitches
     * @param textLines   Anzahl erzeugter Textzeilen
     * @param choices     Anzahl der Choice-Optionen
     * @param diverts     Anzahl der Diverts (inklusive Tunnel- und Funktionsaufrufe)
     * @param variables   Anzahl globaler Variablen
     * @param unsupported Beschreibung aller nicht abgebildeten Konstrukte (leer bei verlustfreier Übersetzung)
     */
    public record Result(String vjava, List<String> labels, int knots, int stitches, int textLines, int choices,
                         int diverts, int variables, List<String> unsupported) {
        /** Kopiert die Listen. */
        public Result {
            labels = List.copyOf(labels);
            unsupported = List.copyOf(unsupported);
        }
    }

    /**
     * Übersetzt eine kompilierte Ink-Story.
     *
     * @param inkJson Inhalt der {@code .ink.json}-Datei
     * @return Ergebnis mit dem {@code .vjava}-Quelltext
     * @throws IllegalArgumentException bei ungültigem JSON oder fehlender {@code root}/{@code inkVersion}
     */
    public static Result transpile(String inkJson) {
        Objects.requireNonNull(inkJson, "inkJson must not be null");
        JsonObject story;
        try {
            story = JsonParser.parseString(inkJson).getAsJsonObject();
        } catch (JsonParseException | IllegalStateException ex) {
            throw new IllegalArgumentException("Ungültige .ink.json: " + ex.getMessage(), ex);
        }
        if (!story.has("inkVersion") || !story.has("root") || !story.get("root").isJsonArray()) {
            throw new IllegalArgumentException("Keine kompilierte Ink-Story (inkVersion/root fehlt)");
        }
        return new Run(story.getAsJsonArray("root")).run();
    }

    // ---- Containerbaum ----

    private static final class Node {
        final Node parent;
        final int index;
        final String key;
        String name;
        final List<JsonElement> items = new ArrayList<>();
        final List<Node> childAt = new ArrayList<>();
        final Map<String, Node> named = new LinkedHashMap<>();
        boolean knot;
        boolean stitch;

        Node(Node parent, int index, String key) {
            this.parent = parent;
            this.index = index;
            this.key = key;
            this.name = key;
        }

        String path() {
            if (parent == null) {
                return "";
            }
            String part = key != null ? key : name != null ? name : Integer.toString(index);
            String base = parent.path();
            return base.isEmpty() ? part : base + "." + part;
        }
    }

    private record Target(Node node, int index) {
    }

    private static boolean isTerminator(JsonElement last) {
        if (last.isJsonNull()) {
            return true;
        }
        if (!last.isJsonObject()) {
            return false;
        }
        for (String key : last.getAsJsonObject().keySet()) {
            if (COMMAND_KEYS.contains(key)) {
                return false;
            }
        }
        return true;
    }

    private static Node build(JsonArray array, Node parent, int index, String key) {
        Node n = new Node(parent, index, key);
        int size = array.size();
        if (size > 0 && isTerminator(array.get(size - 1))) {
            JsonElement last = array.get(size - 1);
            size--;
            if (last.isJsonObject()) {
                for (Map.Entry<String, JsonElement> e : last.getAsJsonObject().entrySet()) {
                    if (e.getKey().equals("#n") && e.getValue().isJsonPrimitive()) {
                        n.name = e.getValue().getAsString();
                    } else if (e.getValue().isJsonArray()) {
                        n.named.put(e.getKey(), build(e.getValue().getAsJsonArray(), n, -1, e.getKey()));
                    }
                }
            }
        }
        for (int i = 0; i < size; i++) {
            JsonElement item = array.get(i);
            n.items.add(item);
            Node child = item.isJsonArray() ? build(item.getAsJsonArray(), n, i, null) : null;
            n.childAt.add(child);
            if (child != null && child.name != null) {
                n.named.putIfAbsent(child.name, child);
            }
        }
        return n;
    }

    // ---- Auswertung ----

    private record Val(String code, String text) {
    }

    private record Choice(String text, String condition, String label, boolean once) {
    }

    private static final class Run {
        private final Node root;
        private final Map<Node, Map<Integer, String>> labelOf = new IdentityHashMap<>();
        private final Set<String> usedNames = new HashSet<>();
        private final Set<String> onceLabels = new LinkedHashSet<>();
        private final Set<Node> inlineOnly = Collections.newSetFromMap(new IdentityHashMap<>());
        private final Deque<Object[]> queue = new ArrayDeque<>();
        private final List<String> labels = new ArrayList<>();
        private final List<String> unsupported = new ArrayList<>();
        private final List<String> defaults = new ArrayList<>();
        private final StringBuilder body = new StringBuilder();
        private int knots;
        private int stitches;
        private int textLines;
        private int choices;
        private int diverts;
        private int variables;

        Run(JsonArray rootArray) {
            this.root = build(rootArray, null, -1, null);
        }

        Result run() {
            Node globals = root.named.remove("global decl");
            for (Node k : root.named.values()) {
                k.knot = true;
                knots++;
                for (Map.Entry<String, Node> e : k.named.entrySet()) {
                    if (!INTERNAL_NAME.matcher(e.getKey()).matches()) {
                        e.getValue().stitch = true;
                        stitches++;
                    }
                }
            }
            markInlineOnly(root);
            reserve("start");
            prescan(root);
            if (globals != null) {
                Flow g = new Flow(null);
                g.globalDecl = true;
                runElements(globals, 0, g);
            }
            enqueue(root, 0, "start");
            for (Node k : root.named.values()) {
                labelFor(k, 0);
                for (Node s : k.named.values()) {
                    if (s.stitch) {
                        labelFor(s, 0);
                    }
                }
            }
            while (!queue.isEmpty()) {
                Object[] task = queue.poll();
                emitLabel((String) task[0], (Node) task[1], (Integer) task[2]);
            }
            StringBuilder out = new StringBuilder("// Erzeugt vom KAGAYAKI InkJsonTranspiler aus einer .ink.json\n");
            for (String d : defaults) {
                out.append(d).append('\n');
            }
            for (String once : onceLabels) {
                out.append("default ink_seen_").append(once.replace('.', '_')).append(" = false\n");
            }
            out.append(body);
            return new Result(out.toString(), labels, knots, stitches, textLines, choices, diverts, variables,
                    unsupported);
        }

        // ---- Zielermittlung ----

        private void prescan(Node n) {
            for (int i = 0; i < n.items.size(); i++) {
                JsonElement item = n.items.get(i);
                if (item.isJsonObject()) {
                    JsonObject o = item.getAsJsonObject();
                    String path = null;
                    if (o.has("->") && !o.has("var")) {
                        path = o.get("->").getAsString();
                    } else if (o.has("->t->")) {
                        path = o.get("->t->").getAsString();
                    } else if (o.has("f()")) {
                        path = o.get("f()").getAsString();
                    } else if (o.has("*")) {
                        path = o.get("*").getAsString();
                    }
                    if (path != null) {
                        Target t = resolve(path, n);
                        if (t != null) {
                            labelFor(t.node(), t.index());
                            if (o.has("*") && o.has("flg") && (o.get("flg").getAsInt() & 16) != 0 && t.index() == 0) {
                                onceLabels.add(labelFor(t.node(), 0));
                            }
                        }
                    }
                }
                if (n.childAt.get(i) != null) {
                    prescan(n.childAt.get(i));
                }
            }
            for (Node child : n.named.values()) {
                if (child.parent == n && child.key != null) {
                    prescan(child);
                }
            }
        }

        private void markInlineOnly(Node n) {
            if (!n.items.isEmpty()) {
                JsonElement last = n.items.get(n.items.size() - 1);
                if (last.isJsonObject() && last.getAsJsonObject().has("->")
                        && last.getAsJsonObject().has("var")
                        && "$r".equals(last.getAsJsonObject().get("->").getAsString())) {
                    inlineOnly.add(n);
                }
            }
            for (Node child : n.childAt) {
                if (child != null) {
                    markInlineOnly(child);
                }
            }
            for (Node child : n.named.values()) {
                if (child.parent == n && child.key != null) {
                    markInlineOnly(child);
                }
            }
        }

        private Target resolve(String path, Node context) {
            Node cur;
            boolean atObject = false;
            String rest;
            if (path.startsWith(".")) {
                cur = context;
                atObject = true;
                rest = path.substring(1);
            } else {
                cur = root;
                rest = path;
            }
            String[] comps = rest.isEmpty() ? new String[0] : rest.split("\\.");
            for (int c = 0; c < comps.length; c++) {
                String comp = comps[c];
                if (comp.equals("^")) {
                    if (atObject) {
                        atObject = false;
                    } else if (cur.parent != null) {
                        cur = cur.parent;
                    } else {
                        return null;
                    }
                    continue;
                }
                atObject = false;
                if (DIGITS.matcher(comp).matches()) {
                    int idx = Integer.parseInt(comp);
                    if (idx >= cur.items.size()) {
                        return null;
                    }
                    Node child = cur.childAt.get(idx);
                    if (child != null) {
                        cur = child;
                    } else if (c == comps.length - 1) {
                        return new Target(cur, idx);
                    } else {
                        return null;
                    }
                } else {
                    Node child = cur.named.get(comp);
                    if (child == null) {
                        return null;
                    }
                    cur = child;
                }
            }
            return new Target(cur, 0);
        }

        // ---- Labels ----

        private String reserve(String wanted) {
            String name = wanted;
            while (!usedNames.add(name)) {
                name = name + "_";
            }
            return name;
        }

        private String baseName(Node n) {
            if (n == root) {
                return "start";
            }
            String raw;
            if (n.knot || n.stitch) {
                raw = n.stitch ? n.parent.key + "." + n.key : n.key;
            } else {
                raw = "ink_" + n.path();
            }
            String clean = raw.replaceAll("[^A-Za-z0-9_.]", "_");
            if (clean.isEmpty() || Character.isDigit(clean.charAt(0))) {
                clean = "k_" + clean;
            }
            if (RESERVED.contains(clean)) {
                clean = clean + "_";
            }
            return clean;
        }

        private String labelFor(Node n, int index) {
            Map<Integer, String> map = labelOf.computeIfAbsent(n, k -> new HashMap<>());
            String existing = map.get(index);
            if (existing != null) {
                return existing;
            }
            String base = baseName(n);
            String name = reserve(index == 0 ? base : base + "_at" + index);
            map.put(index, name);
            if (!inlineOnly.contains(n)) {
                enqueue(n, index, name);
            }
            return name;
        }

        private void enqueue(Node n, int index, String name) {
            queue.add(new Object[]{name, n, index});
        }

        private boolean hasRemaining(Node n, int from) {
            return from < n.items.size();
        }

        private void emitLabel(String name, Node n, int from) {
            labels.add(name);
            Flow f = new Flow(name);
            runElements(n, from, f);
            if (!f.terminated) {
                int next = n.index + 1;
                if (n.parent != null && n.index >= 0 && hasRemaining(n.parent, next)) {
                    flushText(f);
                    if (!f.choices.isEmpty()) {
                        unsupported.add("Choices vor Fall-through in " + name);
                    }
                    f.line("jump " + labelFor(n.parent, next));
                    f.terminated = true;
                } else {
                    finish(f);
                }
            }
            body.append("\nlabel ").append(name).append(":\n");
            if (onceLabels.contains(name) && from == 0) {
                body.append("    $ ink_seen_").append(name.replace('.', '_')).append(" = true\n");
            }
            for (String l : f.lines) {
                body.append("    ").append(l).append('\n');
            }
        }

        // ---- Interpretation ----

        private final class Flow {
            final String label;
            final List<String> lines = new ArrayList<>();
            final Deque<Val> stack = new ArrayDeque<>();
            final Deque<StringBuilder> captures = new ArrayDeque<>();
            final List<Choice> choices = new ArrayList<>();
            final List<String> comments = new ArrayList<>();
            final Map<String, String> vars = new HashMap<>();
            StringBuilder tag;
            StringBuilder pending = new StringBuilder();
            boolean lineClosed;
            boolean glue;
            boolean evalMode;
            boolean terminated;
            boolean globalDecl;
            int indent;

            Flow(String label) {
                this.label = label;
            }

            void line(String text) {
                lines.add("    ".repeat(indent) + text);
            }
        }

        private void runElements(Node n, int from, Flow f) {
            for (int i = from; i < n.items.size() && !f.terminated; i++) {
                JsonElement item = n.items.get(i);
                Node child = n.childAt.get(i);
                if (child != null) {
                    runChild(n, i, child, f);
                } else if (item.isJsonPrimitive()) {
                    primitive(item, f);
                } else if (item.isJsonObject()) {
                    command(item.getAsJsonObject(), n, f);
                }
            }
        }

        private void runChild(Node parent, int i, Node child, Flow f) {
            Map<Integer, String> targets = labelOf.get(child);
            if (targets != null && targets.containsKey(0) && !inlineOnly.contains(child)) {
                flushText(f);
                if (!f.choices.isEmpty()) {
                    unsupported.add("Choices vor Fall-through in " + f.label);
                }
                f.line("jump " + targets.get(0));
                f.terminated = true;
                return;
            }
            runElements(child, 0, f);
        }

        private void primitive(JsonElement item, Flow f) {
            if (item.getAsJsonPrimitive().isString()) {
                String s = item.getAsString();
                switch (s) {
                    case "ev" -> f.evalMode = true;
                    case "/ev" -> f.evalMode = false;
                    case "str" -> f.captures.push(new StringBuilder());
                    case "/str" -> {
                        String text = f.captures.isEmpty() ? "" : f.captures.pop().toString();
                        f.stack.push(new Val("\"" + text + "\"", text));
                    }
                    case "out" -> output(pop(f, "out"), f);
                    case "pop" -> pop(f, "pop");
                    case "du" -> {
                        Val top = f.stack.peek();
                        f.stack.push(top != null ? top : new Val("null", ""));
                    }
                    case "\n" -> newline(f);
                    case "<>" -> {
                        f.lineClosed = false;
                        f.glue = true;
                    }
                    case "nop" -> {
                        // kein Effekt
                    }
                    case "done", "end" -> end(f);
                    case "->->" -> {
                        finishText(f);
                        f.line("return");
                        f.terminated = true;
                    }
                    case "~ret" -> {
                        finishText(f);
                        f.line("return " + pop(f, "~ret").code());
                        f.terminated = true;
                    }
                    case "#" -> f.tag = new StringBuilder();
                    case "/#" -> {
                        if (f.tag != null) {
                            f.comments.add("// #" + f.tag.toString().trim());
                            f.tag = null;
                        }
                    }
                    default -> {
                        if (s.startsWith("^")) {
                            text(s.substring(1), f);
                        } else if (!applyNative(s, f)) {
                            unsupported.add("Kommando '" + s + "' in " + f.label);
                        }
                    }
                }
            } else {
                f.stack.push(new Val(item.getAsString(), item.getAsString()));
            }
        }

        private boolean applyNative(String op, Flow f) {
            String binary = BINARY.get(op);
            if (binary != null) {
                Val b = pop(f, op);
                Val a = pop(f, op);
                f.stack.push(new Val("(" + a.code() + " " + binary + " " + b.code() + ")", ""));
                return true;
            }
            switch (op) {
                case "!" -> f.stack.push(new Val("(!" + pop(f, op).code() + ")", ""));
                case "_" -> f.stack.push(new Val("(-" + pop(f, op).code() + ")", ""));
                case "MIN", "MAX", "POW" -> {
                    Val b = pop(f, op);
                    Val a = pop(f, op);
                    String fn = op.equals("MIN") ? "min" : op.equals("MAX") ? "max" : "pow";
                    f.stack.push(new Val("Math." + fn + "(" + a.code() + ", " + b.code() + ")", ""));
                }
                case "FLOOR" -> f.stack.push(new Val("Math.floor(" + pop(f, op).code() + ")", ""));
                case "CEILING" -> f.stack.push(new Val("Math.ceil(" + pop(f, op).code() + ")", ""));
                default -> {
                    return false;
                }
            }
            return true;
        }

        private Val pop(Flow f, String what) {
            Val v = f.stack.poll();
            if (v == null) {
                unsupported.add("Leerer Auswertungsstack bei '" + what + "' in " + f.label);
                return new Val("null", "");
            }
            return v;
        }

        private void output(Val v, Flow f) {
            String piece = isLiteral(v) ? v.text() : "[" + v.code() + "]";
            appendText(piece, f);
        }

        private boolean isLiteral(Val v) {
            return v.code().startsWith("\"") || DIGITS.matcher(v.code().replace("-", "").replace(".", "")).matches()
                    || v.code().equals("true") || v.code().equals("false");
        }

        private void text(String raw, Flow f) {
            appendText(escape(raw), f);
        }

        private void appendText(String escaped, Flow f) {
            if (f.tag != null) {
                f.tag.append(unescape(escaped));
            } else if (!f.captures.isEmpty()) {
                f.captures.peek().append(escaped);
            } else {
                if (f.lineClosed) {
                    flushText(f);
                }
                f.glue = false;
                f.pending.append(escaped);
            }
        }

        private void newline(Flow f) {
            if (f.tag != null || !f.captures.isEmpty() || f.glue) {
                return;
            }
            if (f.pending.length() > 0) {
                f.lineClosed = true;
            }
        }

        private void flushText(Flow f) {
            if (f.pending.toString().isBlank()) {
                f.pending.setLength(0);
            } else {
                f.line("\"" + f.pending.toString().strip() + "\"");
                textLines++;
                f.pending.setLength(0);
            }
            f.lineClosed = false;
            for (String c : f.comments) {
                f.line(c);
            }
            f.comments.clear();
        }

        private void finishText(Flow f) {
            flushText(f);
        }

        private void end(Flow f) {
            finish(f);
        }

        private void finish(Flow f) {
            if (f.terminated) {
                return;
            }
            flushText(f);
            if (f.choices.isEmpty()) {
                f.line("return");
            } else {
                f.line("menu:");
                for (Choice c : f.choices) {
                    String cond = c.condition();
                    if (c.once()) {
                        String seen = "not ink_seen_" + c.label().replace('.', '_');
                        cond = cond == null ? seen : "(" + cond + ") and " + seen;
                    }
                    f.line("    \"" + c.text() + "\"" + (cond == null ? "" : " if " + cond) + " -> " + c.label());
                }
                choices += f.choices.size();
                f.choices.clear();
            }
            f.terminated = true;
        }

        private void command(JsonObject o, Node ctx, Flow f) {
            if (o.has("->")) {
                divert(o, ctx, f);
            } else if (o.has("->t->")) {
                Target t = resolve(o.get("->t->").getAsString(), ctx);
                flushText(f);
                diverts++;
                if (t == null) {
                    unsupported.add("Tunnel-Ziel " + o.get("->t->").getAsString() + " in " + f.label);
                } else {
                    f.line("call " + labelFor(t.node(), t.index()));
                }
            } else if (o.has("f()")) {
                Target t = resolve(o.get("f()").getAsString(), ctx);
                flushText(f);
                diverts++;
                if (t == null) {
                    unsupported.add("Funktionsziel " + o.get("f()").getAsString() + " in " + f.label);
                } else {
                    f.line("call " + labelFor(t.node(), t.index()));
                    f.stack.push(new Val("_return", "[_return]"));
                }
            } else if (o.has("*")) {
                choicePoint(o, ctx, f);
            } else if (o.has("VAR?")) {
                String name = ident(o.get("VAR?").getAsString());
                f.stack.push(new Val(name, "[" + name + "]"));
            } else if (o.has("VAR=") || o.has("temp=")) {
                assign(o, f);
            } else if (o.has("^->")) {
                f.stack.push(new Val("\"->" + o.get("^->").getAsString() + "\"", ""));
            } else if (o.has("#")) {
                f.comments.add("// #" + o.get("#").getAsString());
            } else {
                unsupported.add("Objekt " + o.keySet() + " in " + f.label);
            }
        }

        private String ident(String name) {
            return name.replaceAll("[^A-Za-z0-9_]", "_");
        }

        private void assign(JsonObject o, Flow f) {
            String key = o.has("VAR=") ? "VAR=" : "temp=";
            String raw = o.get(key).getAsString();
            Val v = pop(f, key);
            if (raw.equals("$r")) {
                f.vars.put("$r", v.code());
                return;
            }
            String name = ident(raw);
            if (f.globalDecl) {
                defaults.add("default " + name + " = " + v.code());
                variables++;
            } else {
                flushText(f);
                f.line("$ " + name + " = " + v.code());
            }
        }

        private void divert(JsonObject o, Node ctx, Flow f) {
            diverts++;
            String target = o.get("->").getAsString();
            flushText(f);
            if (o.has("var")) {
                if (target.equals("$r")) {
                    f.terminated = true;
                    return;
                }
                f.line("jump expression " + ident(target));
                f.terminated = true;
                return;
            }
            Target t = resolve(target, ctx);
            if (t == null) {
                unsupported.add("Divert-Ziel '" + target + "' in " + f.label);
                return;
            }
            boolean conditional = o.has("c") && o.get("c").getAsBoolean();
            if (inlineOnly.contains(t.node()) && t.index() == 0 && f.vars.containsKey("$r") && !conditional) {
                runElements(t.node(), 0, f);
                f.terminated = false;
                return;
            }
            String label = labelFor(t.node(), t.index());
            if (conditional) {
                Val cond = pop(f, "->c");
                f.line("if " + cond.code() + ":");
                f.line("    jump " + label);
                return;
            }
            f.line("jump " + label);
            f.terminated = true;
        }

        private void choicePoint(JsonObject o, Node ctx, Flow f) {
            int flags = o.has("flg") ? o.get("flg").getAsInt() : 0;
            Target t = resolve(o.get("*").getAsString(), ctx);
            String condition = (flags & 1) != 0 ? pop(f, "choice").code() : null;
            String choiceOnly = (flags & 4) != 0 ? choiceText(pop(f, "choice")) : "";
            String start = (flags & 2) != 0 ? choiceText(pop(f, "choice")) : "";
            if (t == null) {
                unsupported.add("Choice-Ziel '" + o.get("*").getAsString() + "' in " + f.label);
                return;
            }
            if ((flags & 8) != 0) {
                unsupported.add("Fallback-Choice in " + f.label);
                return;
            }
            String label = labelFor(t.node(), t.index());
            f.choices.add(new Choice(start + choiceOnly, condition, label, (flags & 16) != 0));
        }

        private String choiceText(Val v) {
            return isLiteral(v) ? v.text() : "[" + v.code() + "]";
        }

        private static String escape(String raw) {
            StringBuilder sb = new StringBuilder(raw.length() + 4);
            for (int i = 0; i < raw.length(); i++) {
                char c = raw.charAt(i);
                switch (c) {
                    case '\\' -> sb.append("\\\\");
                    case '"' -> sb.append("\\\"");
                    case '[' -> sb.append("[[");
                    case '{' -> sb.append("{{");
                    default -> sb.append(c);
                }
            }
            return sb.toString();
        }

        private static String unescape(String escaped) {
            return escaped.replace("\\\"", "\"").replace("\\\\", "\\").replace("[[", "[").replace("{{", "{");
        }
    }
}
