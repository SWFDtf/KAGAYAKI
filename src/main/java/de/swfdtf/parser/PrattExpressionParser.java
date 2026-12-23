package de.swfdtf.parser;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pratt-Parser für vJava-Ausdrücke mit datengetriebener Präzedenztabelle ({@code #5331}). Die Standardtabelle
 * entspricht {@link ConditionEvaluator}: Ternär ({@code ?:}, rechtsassoziativ), {@code || or}, {@code && and},
 * {@code == !=}, {@code < <= > >= in between}, {@code + -}, {@code * / %}, Präfix {@code ! not -}. Postfix
 * ({@code .name}, {@code (...)}, {@code [...]}) bindet am stärksten. Projekte registrieren eigene Infix- und
 * Präfix-Operatoren über {@link #infix} bzw. {@link #prefix}.
 */
public final class PrattExpressionParser {

    /** Assoziativität eines Infix-Operators. */
    public enum Assoc {
        /** {@code (a op b) op c}. */
        LEFT,
        /** {@code a op (b op c)}. */
        RIGHT
    }

    /**
     * Tabelleneintrag.
     *
     * @param precedence Bindungsstärke ({@code > 0}; höher bindet stärker)
     * @param assoc      Assoziativität
     */
    public record Operator(int precedence, Assoc assoc) {
    }

    /**
     * Ausdrucksbaum.
     *
     * @param op       Operator, {@code "?:"}, {@code "."}, {@code "call"}, {@code "[]"} oder bei Blättern das Lexem
     * @param operands Teilausdrücke; bei Blättern leer
     */
    public record Expr(String op, List<Expr> operands) {

        /**
         * Vollständig geklammerte Darstellung.
         *
         * @return Quelltext, in dem jede Operation geklammert ist
         */
        public String toSource() {
            List<String> p = operands.stream().map(Expr::toSource).toList();
            if (p.isEmpty()) {
                return op;
            }
            return switch (op) {
                case "?:" -> "(" + p.get(0) + " ? " + p.get(1) + " : " + p.get(2) + ")";
                case "." -> p.get(0) + "." + p.get(1);
                case "call" -> p.get(0) + "(" + String.join(", ", p.subList(1, p.size())) + ")";
                case "[]" -> p.get(0) + "[" + p.get(1) + "]";
                case "between" -> "(" + p.get(0) + " between " + p.get(1) + " and " + p.get(2) + ")";
                case "in" -> "(" + p.get(0) + " in " + p.get(1) + ".." + p.get(2) + ")";
                default -> p.size() == 1 ? "(" + op + p.get(0) + ")" : "(" + p.get(0) + " " + op + " " + p.get(1) + ")";
            };
        }
    }

    private static final Map<String, String> ALIASES = Map.of("and", "&&", "or", "||", "not", "!");
    private static final List<String> PUNCTUATION = List.of("..", "(", ")", "[", "]", ".", ",", "?", ":");
    private static final int PREFIX_PRECEDENCE = 100;
    private static final Pattern DECLARATION =
            Pattern.compile("^(infixl|infixr)\\s+(\\d{1,3})\\s+(\\S+)$");

    private final Map<String, Operator> infix = new LinkedHashMap<>();
    private final Map<String, Integer> prefix = new LinkedHashMap<>();

    /** Erzeugt den Parser mit der Standardtabelle. */
    public PrattExpressionParser() {
        infix("||", 20, Assoc.LEFT).infix("&&", 30, Assoc.LEFT);
        infix("==", 40, Assoc.LEFT).infix("!=", 40, Assoc.LEFT);
        for (String op : new String[]{"<", "<=", ">", ">=", "in", "between"}) {
            infix(op, 50, Assoc.LEFT);
        }
        infix("+", 60, Assoc.LEFT).infix("-", 60, Assoc.LEFT);
        infix("*", 70, Assoc.LEFT).infix("/", 70, Assoc.LEFT).infix("%", 70, Assoc.LEFT);
        prefix("!", PREFIX_PRECEDENCE).prefix("-", PREFIX_PRECEDENCE);
    }

    /**
     * Registriert oder ersetzt einen Infix-Operator.
     *
     * @param symbol     Zeichenfolge oder Wort
     * @param precedence Bindungsstärke ({@code > 10}; der Ternär liegt bei 10)
     * @param assoc      Assoziativität
     * @return dieser Parser
     */
    public PrattExpressionParser infix(String symbol, int precedence, Assoc assoc) {
        check(symbol, precedence);
        infix.put(symbol, new Operator(precedence, Objects.requireNonNull(assoc, "assoc")));
        return this;
    }

    /**
     * Registriert einen Infix-Operator aus einer Deklarationszeile {@code infixl <Präzedenz> <Symbol>} oder
     * {@code infixr <Präzedenz> <Symbol>} ({@code #1169}).
     *
     * @param declaration Deklarationszeile, z. B. {@code infixl 60 dot}
     * @return dieser Parser
     * @throws IllegalArgumentException wenn die Zeile keine gültige Deklaration ist
     */
    public PrattExpressionParser declare(String declaration) {
        Matcher m = DECLARATION.matcher(Objects.requireNonNull(declaration, "declaration").strip());
        if (!m.matches()) {
            throw new IllegalArgumentException("Ungültige Operator-Deklaration: '" + declaration + "'");
        }
        Assoc assoc = "infixr".equals(m.group(1)) ? Assoc.RIGHT : Assoc.LEFT;
        return infix(m.group(3), Integer.parseInt(m.group(2)), assoc);
    }

    /**
     * Registriert oder ersetzt einen Präfix-Operator.
     *
     * @param symbol     Zeichenfolge oder Wort
     * @param precedence Bindungsstärke des Operanden
     * @return dieser Parser
     */
    public PrattExpressionParser prefix(String symbol, int precedence) {
        check(symbol, precedence);
        prefix.put(symbol, precedence);
        return this;
    }

    /**
     * Infix-Präzedenztabelle.
     *
     * @return Kopie in Registrierungsreihenfolge
     */
    public Map<String, Operator> table() {
        return new LinkedHashMap<>(infix);
    }

    /**
     * Parst einen vollständigen Ausdruck.
     *
     * @param source Ausdruck
     * @return Baum
     * @throws IllegalArgumentException bei Syntaxfehlern
     */
    public Expr parse(String source) {
        Cursor cursor = new Cursor(tokenize(Objects.requireNonNull(source, "source")), source);
        Expr result = expression(cursor, 0);
        if (cursor.peek() != null) {
            throw cursor.error("Unerwartetes Token '" + cursor.peek() + "'");
        }
        return result;
    }

    private static void check(String symbol, int precedence) {
        if (symbol == null || symbol.isBlank() || PUNCTUATION.contains(symbol) || precedence <= 10) {
            throw new IllegalArgumentException("Ungültiger Operator '" + symbol + "' mit Präzedenz " + precedence);
        }
    }

    private Expr expression(Cursor c, int minPrecedence) {
        Expr left = operand(c);
        while (c.peek() != null) {
            String token = c.peek();
            if (token.equals("?") && minPrecedence <= 10) {
                c.next();
                Expr whenTrue = expression(c, 0);
                c.expect(":");
                left = new Expr("?:", List.of(left, whenTrue, expression(c, 0)));
                continue;
            }
            String symbol = ALIASES.getOrDefault(token, token);
            Operator op = infix.get(symbol);
            if (op == null || op.precedence() < minPrecedence) {
                break;
            }
            c.next();
            int next = op.assoc() == Assoc.LEFT ? op.precedence() + 1 : op.precedence();
            if (symbol.equals("in") || symbol.equals("between")) {
                Expr low = expression(c, next);
                c.expect(symbol.equals("in") ? ".." : "&&");
                left = new Expr(symbol, List.of(left, low, expression(c, next)));
            } else {
                left = new Expr(symbol, List.of(left, expression(c, next)));
            }
        }
        return left;
    }

    private Expr operand(Cursor c) {
        String token = c.next();
        String symbol = ALIASES.getOrDefault(token, token);
        Integer precedence = prefix.get(symbol);
        if (precedence != null) {
            return new Expr(symbol, List.of(expression(c, precedence)));
        }
        Expr node;
        if (token.equals("(")) {
            node = expression(c, 0);
            c.expect(")");
        } else if (PUNCTUATION.contains(token) || infix.containsKey(symbol)) {
            throw c.error("Operand erwartet, gefunden '" + token + "'");
        } else {
            node = new Expr(token, List.of());
        }
        return postfix(c, node);
    }

    private Expr postfix(Cursor c, Expr node) {
        Expr result = node;
        while (c.peek() != null) {
            if (c.peek().equals(".")) {
                c.next();
                result = new Expr(".", List.of(result, new Expr(c.next(), List.of())));
            } else if (c.peek().equals("[")) {
                c.next();
                result = new Expr("[]", List.of(result, expression(c, 0)));
                c.expect("]");
            } else if (c.peek().equals("(")) {
                c.next();
                List<Expr> parts = new ArrayList<>(List.of(result));
                while (!")".equals(c.peek())) {
                    parts.add(expression(c, 0));
                    if (!")".equals(c.peek())) {
                        c.expect(",");
                    }
                }
                c.next();
                result = new Expr("call", parts);
            } else {
                break;
            }
        }
        return result;
    }

    private List<String> tokenize(String s) {
        List<String> symbols = new ArrayList<>(PUNCTUATION);
        symbols.addAll(infix.keySet());
        symbols.addAll(prefix.keySet());
        symbols.add("&&");
        List<String> out = new ArrayList<>();
        int i = 0;
        while (i < s.length()) {
            char ch = s.charAt(i);
            int start = i;
            if (Character.isWhitespace(ch)) {
                i++;
                continue;
            }
            if (ch == '"' || ch == '\'') {
                i++;
                while (i < s.length() && s.charAt(i) != ch) {
                    i += s.charAt(i) == '\\' ? 2 : 1;
                }
                if (i >= s.length()) {
                    throw new IllegalArgumentException("Nicht geschlossener String in: " + s);
                }
                i++;
            } else if (Character.isDigit(ch)) {
                while (i < s.length() && (Character.isLetterOrDigit(s.charAt(i)) || s.charAt(i) == '_'
                        || s.charAt(i) == '.' && i + 1 < s.length() && Character.isDigit(s.charAt(i + 1)))) {
                    i++;
                }
            } else if (Character.isJavaIdentifierStart(ch)) {
                while (i < s.length() && Character.isJavaIdentifierPart(s.charAt(i))) {
                    i++;
                }
            } else {
                String best = null;
                for (String symbol : symbols) {
                    if (s.startsWith(symbol, i) && (best == null || symbol.length() > best.length())) {
                        best = symbol;
                    }
                }
                if (best == null) {
                    throw new IllegalArgumentException("Unerwartetes Zeichen '" + ch + "' in: " + s);
                }
                i += best.length();
            }
            out.add(s.substring(start, i));
        }
        return out;
    }

    private static final class Cursor {
        private final List<String> tokens;
        private final String source;
        private int position;

        Cursor(List<String> tokens, String source) {
            this.tokens = tokens;
            this.source = source;
        }

        String peek() {
            return position < tokens.size() ? tokens.get(position) : null;
        }

        String next() {
            if (position >= tokens.size()) {
                throw error("Unerwartetes Ende");
            }
            return tokens.get(position++);
        }

        void expect(String expected) {
            String actual = peek();
            if (actual == null || !expected.equals(ALIASES.getOrDefault(actual, actual))) {
                throw error("'" + expected + "' erwartet");
            }
            position++;
        }

        IllegalArgumentException error(String message) {
            return new IllegalArgumentException(message + " in: " + source);
        }
    }
}
