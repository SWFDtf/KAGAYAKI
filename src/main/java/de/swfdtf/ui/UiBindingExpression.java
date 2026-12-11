package de.swfdtf.ui;

import de.swfdtf.state.StateStore;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/**
 * Einmal übersetzter Bindungsausdruck der Direktiven {@code bind(…)}, {@code twoWay($pfad)} und {@code expr(…)}
 * ({@code #1829}). Der Ausdruck wird zu einem Baum aus Lambdas kompiliert (keine Reflection, kein erneutes Parsen
 * je Frame) und lässt sich gegen ein Pfad-Schema typprüfen.
 *
 * <p>Grammatik: Zahlen, Zeichenketten, {@code true}/{@code false}, {@code $pfad.teil}, Klammern,
 * {@code ! - * / % + - < <= > >= == != && || ?:}. {@code +} verkettet, sobald eine Seite eine Zeichenkette ist.</p>
 */
public final class UiBindingExpression {

    /** Statischer Typ eines Ausdrucks. */
    public enum Type {
        /** Zahl. */
        NUMBER,
        /** Zeichenkette. */
        STRING,
        /** Wahrheitswert. */
        BOOLEAN,
        /** Nicht statisch bestimmbar. */
        UNKNOWN
    }

    /** Art der Direktive. */
    public enum Kind {
        /** Reaktiv: folgt dem State. */
        BIND,
        /** Reaktiv in beide Richtungen. */
        TWO_WAY,
        /** Einmalig beim Aufbau berechnet. */
        EXPR
    }

    private interface Node {
        Object eval(StateStore state);

        Type check(Function<String, Type> schema, List<String> errors);
    }

    private final String source;
    private final Node root;
    private final Set<String> paths;
    private final boolean singlePath;

    private UiBindingExpression(String source, Node root, Set<String> paths, boolean singlePath) {
        this.source = source;
        this.root = root;
        this.paths = paths;
        this.singlePath = singlePath;
    }

    /**
     * Erkennt eine Direktive in einem Eigenschaftswert.
     *
     * @param raw Wert wie {@code bind($a + 1)}, {@code twoWay($a)} oder {@code expr: $a > 0}
     * @return Art oder {@code null}, wenn es keine Direktive ist
     */
    public static Kind directiveOf(String raw) {
        if (raw == null) {
            return null;
        }
        String s = raw.trim();
        for (Kind kind : Kind.values()) {
            String name = name(kind);
            if (s.startsWith(name)) {
                String rest = s.substring(name.length()).stripLeading();
                if (rest.startsWith(":") || rest.startsWith("(")) {
                    return kind;
                }
            }
        }
        return null;
    }

    private static String name(Kind kind) {
        return switch (kind) {
            case BIND -> "bind";
            case TWO_WAY -> "twoWay";
            case EXPR -> "expr";
        };
    }

    /**
     * Übersetzt den Inhalt einer Direktive.
     *
     * @param raw Wert, für den {@link #directiveOf(String)} nicht {@code null} liefert
     * @return Ausdruck
     * @throws IllegalArgumentException bei Syntaxfehlern
     */
    public static UiBindingExpression compile(String raw) {
        Kind kind = directiveOf(raw);
        if (kind == null) {
            throw new IllegalArgumentException("Keine Bindungs-Direktive: " + raw);
        }
        String body = raw.trim().substring(name(kind).length()).stripLeading();
        if (body.startsWith(":")) {
            body = body.substring(1);
        } else if (body.endsWith(")")) {
            body = body.substring(1, body.length() - 1);
        } else {
            throw new IllegalArgumentException("Schließende Klammer fehlt: " + raw);
        }
        Parser parser = new Parser(body.trim());
        Node node = parser.ternary();
        parser.expectEnd();
        boolean single = body.trim().matches("\\$[A-Za-z_][A-Za-z0-9_]*(\\.[A-Za-z_][A-Za-z0-9_]*)*");
        return new UiBindingExpression(body.trim(), node, parser.paths, single);
    }

    /**
     * Wertet gegen den State aus.
     *
     * @param state Variablen
     * @return Zahl, Zeichenkette, Wahrheitswert oder {@code null}
     */
    public Object evaluate(StateStore state) {
        return root.eval(state);
    }

    /**
     * Typprüfung gegen ein Schema.
     *
     * @param schema Typ je Pfad; {@code null} bedeutet unbekannter Pfad
     * @param errors sammelt Fehlermeldungen
     * @return Ergebnistyp
     */
    public Type check(Function<String, Type> schema, List<String> errors) {
        return root.check(schema, errors);
    }

    /**
     * Verwendete Pfade ohne {@code $}.
     *
     * @return Pfade
     */
    public Set<String> paths() {
        return paths;
    }

    /**
     * Ob der Ausdruck genau ein Pfad ist (Voraussetzung für {@code twoWay}).
     *
     * @return {@code true} bei {@code $pfad}
     */
    public boolean isSinglePath() {
        return singlePath;
    }

    /**
     * Darstellung eines Ergebnisses als Text; ganze Zahlen ohne {@code .0}.
     *
     * @param value Wert
     * @return Text, für {@code null} leer
     */
    public static String format(Object value) {
        if (value == null) {
            return "";
        }
        if (value instanceof Number n && n.doubleValue() == Math.rint(n.doubleValue())
                && Math.abs(n.doubleValue()) < 1.0e15) {
            return Long.toString(n.longValue());
        }
        return value.toString();
    }

    @Override
    public String toString() {
        return source;
    }

    private static double number(Object v) {
        if (v instanceof Number n) {
            return n.doubleValue();
        }
        if (v instanceof Boolean b) {
            return b ? 1.0 : 0.0;
        }
        try {
            return v == null ? 0.0 : Double.parseDouble(v.toString().trim());
        } catch (NumberFormatException ex) {
            return 0.0;
        }
    }

    private static boolean truth(Object v) {
        return v instanceof Boolean b ? b : number(v) != 0.0;
    }

    private static Object resolve(StateStore state, String path) {
        if (state == null) {
            return null;
        }
        if (state.has(path)) {
            return state.get(path);
        }
        int dot = path.indexOf('.');
        if (dot < 0) {
            return null;
        }
        Object current = state.get(path.substring(0, dot));
        for (String part : path.substring(dot + 1).split("\\.")) {
            current = current instanceof Map<?, ?> map ? map.get(part) : null;
        }
        return current;
    }

    private static Node constant(Object value, Type type) {
        return new Node() {
            @Override
            public Object eval(StateStore state) {
                return value;
            }

            @Override
            public Type check(Function<String, Type> schema, List<String> errors) {
                return type;
            }
        };
    }

    private static Node variable(String path) {
        return new Node() {
            @Override
            public Object eval(StateStore state) {
                return resolve(state, path);
            }

            @Override
            public Type check(Function<String, Type> schema, List<String> errors) {
                Type type = schema.apply(path);
                if (type == null) {
                    errors.add("Unbekannter StateStore-Pfad '$" + path + "'");
                    return Type.UNKNOWN;
                }
                return type;
            }
        };
    }

    private static void require(Type actual, Type expected, String op, List<String> errors) {
        if (actual != expected && actual != Type.UNKNOWN) {
            errors.add("Typfehler: '" + op + "' erwartet " + expected + ", erhalten " + actual);
        }
    }

    private static Node binary(String op, Node left, Node right) {
        return new Node() {
            @Override
            public Object eval(StateStore state) {
                if ("&&".equals(op)) {
                    return truth(left.eval(state)) && truth(right.eval(state));
                }
                if ("||".equals(op)) {
                    return truth(left.eval(state)) || truth(right.eval(state));
                }
                Object a = left.eval(state);
                Object b = right.eval(state);
                return switch (op) {
                    case "+" -> a instanceof String || b instanceof String
                            ? format(a) + format(b) : (Object) (number(a) + number(b));
                    case "-" -> number(a) - number(b);
                    case "*" -> number(a) * number(b);
                    case "/" -> number(b) == 0.0 ? 0.0 : number(a) / number(b);
                    case "%" -> number(b) == 0.0 ? 0.0 : number(a) % number(b);
                    case "<" -> number(a) < number(b);
                    case "<=" -> number(a) <= number(b);
                    case ">" -> number(a) > number(b);
                    case ">=" -> number(a) >= number(b);
                    case "==" -> same(a, b);
                    default -> !same(a, b);
                };
            }

            private boolean same(Object a, Object b) {
                return a instanceof Number && b instanceof Number
                        ? number(a) == number(b) : java.util.Objects.equals(a, b);
            }

            @Override
            public Type check(Function<String, Type> schema, List<String> errors) {
                Type a = left.check(schema, errors);
                Type b = right.check(schema, errors);
                switch (op) {
                    case "&&", "||" -> {
                        require(a, Type.BOOLEAN, op, errors);
                        require(b, Type.BOOLEAN, op, errors);
                        return Type.BOOLEAN;
                    }
                    case "==", "!=" -> {
                        if (a != b && a != Type.UNKNOWN && b != Type.UNKNOWN) {
                            errors.add("Typfehler: '" + op + "' vergleicht " + a + " mit " + b);
                        }
                        return Type.BOOLEAN;
                    }
                    case "+" -> {
                        if (a == Type.STRING || b == Type.STRING) {
                            return Type.STRING;
                        }
                        require(a, Type.NUMBER, op, errors);
                        require(b, Type.NUMBER, op, errors);
                        return a == Type.UNKNOWN || b == Type.UNKNOWN ? Type.UNKNOWN : Type.NUMBER;
                    }
                    default -> {
                        require(a, Type.NUMBER, op, errors);
                        require(b, Type.NUMBER, op, errors);
                        return "-*/%".contains(op) ? Type.NUMBER : Type.BOOLEAN;
                    }
                }
            }
        };
    }

    private static Node unary(char op, Node operand) {
        return new Node() {
            @Override
            public Object eval(StateStore state) {
                Object v = operand.eval(state);
                return op == '!' ? (Object) !truth(v) : (Object) (-number(v));
            }

            @Override
            public Type check(Function<String, Type> schema, List<String> errors) {
                Type expected = op == '!' ? Type.BOOLEAN : Type.NUMBER;
                require(operand.check(schema, errors), expected, String.valueOf(op), errors);
                return expected;
            }
        };
    }

    private static Node conditional(Node condition, Node then, Node otherwise) {
        return new Node() {
            @Override
            public Object eval(StateStore state) {
                return truth(condition.eval(state)) ? then.eval(state) : otherwise.eval(state);
            }

            @Override
            public Type check(Function<String, Type> schema, List<String> errors) {
                require(condition.check(schema, errors), Type.BOOLEAN, "?:", errors);
                Type a = then.check(schema, errors);
                Type b = otherwise.check(schema, errors);
                if (a != b && a != Type.UNKNOWN && b != Type.UNKNOWN) {
                    errors.add("Typfehler: '?:' mischt " + a + " und " + b);
                }
                return a != Type.UNKNOWN ? a : b;
            }
        };
    }

    private static final class Parser {
        private static final List<List<String>> LEVELS = List.of(
                List.of("||"), List.of("&&"), List.of("==", "!="), List.of("<=", ">=", "<", ">"),
                List.of("+", "-"), List.of("*", "/", "%"));

        private final String text;
        private final Set<String> paths = new LinkedHashSet<>();
        private int pos;
        private int depth;

        Parser(String text) {
            this.text = text;
        }

        Node ternary() {
            if (++depth > 64) {
                throw new IllegalArgumentException("Ausdruck zu tief verschachtelt: " + text);
            }
            Node node = level(0);
            if (eat("?")) {
                Node then = ternary();
                if (!eat(":")) {
                    throw new IllegalArgumentException("':' erwartet in: " + text);
                }
                node = conditional(node, then, ternary());
            }
            depth--;
            return node;
        }

        private Node level(int index) {
            if (index == LEVELS.size()) {
                return operand();
            }
            Node node = level(index + 1);
            boolean matched = true;
            while (matched) {
                matched = false;
                for (String op : LEVELS.get(index)) {
                    if (eat(op)) {
                        node = binary(op, node, level(index + 1));
                        matched = true;
                        break;
                    }
                }
            }
            return node;
        }

        private Node operand() {
            skip();
            if (pos >= text.length()) {
                throw new IllegalArgumentException("Unerwartetes Ende: " + text);
            }
            char c = text.charAt(pos);
            if (c == '!' || c == '-') {
                pos++;
                return unary(c, operand());
            }
            if (c == '(') {
                pos++;
                Node inner = ternary();
                if (!eat(")")) {
                    throw new IllegalArgumentException("')' erwartet in: " + text);
                }
                return inner;
            }
            if (c == '"' || c == '\'') {
                int end = text.indexOf(c, pos + 1);
                if (end < 0) {
                    throw new IllegalArgumentException("Offene Zeichenkette: " + text);
                }
                String value = text.substring(pos + 1, end);
                pos = end + 1;
                return constant(value, Type.STRING);
            }
            if (c == '$') {
                pos++;
                String path = word("._");
                if (path.isEmpty() || path.endsWith(".")) {
                    throw new IllegalArgumentException("Pfad erwartet in: " + text);
                }
                paths.add(path);
                return variable(path);
            }
            String word = word("._");
            if ("true".equals(word) || "false".equals(word)) {
                return constant(Boolean.valueOf(word), Type.BOOLEAN);
            }
            if (word.matches("[0-9]+(\\.[0-9]+)?")) {
                return constant(Double.valueOf(word), Type.NUMBER);
            }
            throw new IllegalArgumentException("Unbekanntes Symbol '" + word + "' in: " + text);
        }

        private String word(String extra) {
            int start = pos;
            while (pos < text.length()
                    && (Character.isLetterOrDigit(text.charAt(pos)) || extra.indexOf(text.charAt(pos)) >= 0)) {
                pos++;
            }
            return text.substring(start, pos);
        }

        private boolean eat(String token) {
            skip();
            if (text.startsWith(token, pos)) {
                pos += token.length();
                return true;
            }
            return false;
        }

        private void skip() {
            while (pos < text.length() && Character.isWhitespace(text.charAt(pos))) {
                pos++;
            }
        }

        void expectEnd() {
            skip();
            if (pos < text.length()) {
                throw new IllegalArgumentException("Unerwarteter Rest '" + text.substring(pos) + "' in: " + text);
            }
        }
    }
}
