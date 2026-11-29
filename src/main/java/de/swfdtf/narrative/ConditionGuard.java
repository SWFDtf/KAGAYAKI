package de.swfdtf.narrative;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Bedingung einer {@link ChoiceEdge} im Story-Flowchart-IR ({@code #4222}): Originaltext plus Ausdrucksbaum.
 *
 * @param source Bedingungstext wie im Skript (getrimmt)
 * @param ast    zerlegter Ausdrucksbaum
 */
public record ConditionGuard(String source, GuardExpr ast) {

    /** Prüft die Komponenten. */
    public ConditionGuard {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(ast, "ast");
    }

    /**
     * Zerlegt einen vJava-Bedingungstext. Nicht unterstützte Syntax wird verlustfrei als {@link GuardExpr.Raw}
     * erhalten.
     *
     * @param source Bedingungstext (nicht {@code null})
     * @return Bedingung mit Ausdrucksbaum
     */
    public static ConditionGuard parse(String source) {
        Objects.requireNonNull(source, "source");
        String trimmed = source.trim();
        GuardExpr expr;
        try {
            ExprParser parser = new ExprParser(trimmed);
            expr = parser.parseOr();
            parser.expectEnd();
        } catch (IllegalArgumentException | StringIndexOutOfBoundsException ex) {
            expr = new GuardExpr.Raw(trimmed);
        }
        return new ConditionGuard(trimmed, expr);
    }

    /** Rekursiv-absteigender Parser für Bedingungsausdrücke. */
    private static final class ExprParser {
        private static final Set<String> COMPARISONS = Set.of("==", "!=", "<", "<=", ">", ">=");
        private final String src;
        private int pos;

        private ExprParser(String src) {
            this.src = src;
        }

        private GuardExpr parseOr() {
            GuardExpr left = parseAnd();
            while (true) {
                if (acceptWord("or") || accept("||")) {
                    left = new GuardExpr.Binary("||", left, parseAnd());
                } else {
                    return left;
                }
            }
        }

        private GuardExpr parseAnd() {
            GuardExpr left = parseNot();
            while (true) {
                if (acceptWord("and") || accept("&&")) {
                    left = new GuardExpr.Binary("&&", left, parseNot());
                } else {
                    return left;
                }
            }
        }

        private GuardExpr parseNot() {
            if (acceptWord("not")) {
                return new GuardExpr.Unary("!", parseNot());
            }
            skipWs();
            if (peekChar() == '!' && !src.startsWith("!=", pos)) {
                pos++;
                return new GuardExpr.Unary("!", parseNot());
            }
            return parseComparison();
        }

        private GuardExpr parseComparison() {
            GuardExpr left = parseAdditive();
            while (true) {
                skipWs();
                String op = null;
                for (String candidate : List.of("==", "!=", "<=", ">=", "<", ">")) {
                    if (src.startsWith(candidate, pos)) {
                        op = candidate;
                        break;
                    }
                }
                if (op != null && COMPARISONS.contains(op)) {
                    pos += op.length();
                    left = new GuardExpr.Binary(op, left, parseAdditive());
                } else if (acceptWord("in")) {
                    left = new GuardExpr.Binary("in", left, parseAdditive());
                } else {
                    return left;
                }
            }
        }

        private GuardExpr parseAdditive() {
            GuardExpr left = parseMultiplicative();
            while (true) {
                skipWs();
                char c = peekChar();
                if (c == '+' || c == '-') {
                    pos++;
                    left = new GuardExpr.Binary(String.valueOf(c), left, parseMultiplicative());
                } else {
                    return left;
                }
            }
        }

        private GuardExpr parseMultiplicative() {
            GuardExpr left = parseUnary();
            while (true) {
                skipWs();
                char c = peekChar();
                if (c == '*' || c == '/' || c == '%') {
                    pos++;
                    left = new GuardExpr.Binary(String.valueOf(c), left, parseUnary());
                } else {
                    return left;
                }
            }
        }

        private GuardExpr parseUnary() {
            skipWs();
            if (peekChar() == '-') {
                pos++;
                return new GuardExpr.Unary("-", parseUnary());
            }
            return parsePostfix(parsePrimary());
        }

        private GuardExpr parsePostfix(GuardExpr base) {
            GuardExpr expr = base;
            while (true) {
                skipWs();
                char c = peekChar();
                if (c == '.') {
                    pos++;
                    expr = new GuardExpr.Member(expr, identifier());
                } else if (c == '(') {
                    pos++;
                    List<GuardExpr> args = new ArrayList<>();
                    skipWs();
                    if (peekChar() != ')') {
                        do {
                            args.add(parseOr());
                        } while (accept(","));
                    }
                    expect(")");
                    expr = new GuardExpr.Call(expr, args);
                } else if (c == '[') {
                    pos++;
                    GuardExpr idx = parseOr();
                    expect("]");
                    expr = new GuardExpr.Index(expr, idx);
                } else {
                    return expr;
                }
            }
        }

        private GuardExpr parsePrimary() {
            skipWs();
            char c = peekChar();
            if (c == '(') {
                pos++;
                GuardExpr inner = parseOr();
                expect(")");
                return inner;
            }
            if (c == '"' || c == '\'') {
                return stringLiteral(c);
            }
            if (Character.isDigit(c)) {
                int start = pos;
                while (pos < src.length() && (Character.isDigit(src.charAt(pos)) || src.charAt(pos) == '.'
                        || src.charAt(pos) == '_')) {
                    pos++;
                }
                return new GuardExpr.Literal(GuardExpr.LiteralKind.NUMBER, src.substring(start, pos));
            }
            String word = identifier();
            return switch (word) {
                case "true", "false", "True", "False" -> new GuardExpr.Literal(GuardExpr.LiteralKind.BOOLEAN, word);
                case "null", "None" -> new GuardExpr.Literal(GuardExpr.LiteralKind.NULL, word);
                default -> new GuardExpr.Ref(word);
            };
        }

        private GuardExpr stringLiteral(char quote) {
            int start = ++pos;
            while (pos < src.length() && src.charAt(pos) != quote) {
                if (src.charAt(pos) == '\\') {
                    pos++;
                }
                pos++;
            }
            if (pos >= src.length()) {
                throw new IllegalArgumentException("unterminated string");
            }
            String text = src.substring(start, pos);
            pos++;
            return new GuardExpr.Literal(GuardExpr.LiteralKind.STRING, text);
        }

        private String identifier() {
            skipWs();
            int start = pos;
            while (pos < src.length()
                    && (Character.isLetterOrDigit(src.charAt(pos)) || src.charAt(pos) == '_')) {
                pos++;
            }
            if (start == pos || Character.isDigit(src.charAt(start))) {
                throw new IllegalArgumentException("identifier expected at " + start);
            }
            return src.substring(start, pos);
        }

        private boolean acceptWord(String word) {
            skipWs();
            int end = pos + word.length();
            if (src.startsWith(word, pos)
                    && (end >= src.length() || !(Character.isLetterOrDigit(src.charAt(end))
                    || src.charAt(end) == '_'))) {
                pos = end;
                return true;
            }
            return false;
        }

        private boolean accept(String token) {
            skipWs();
            if (src.startsWith(token, pos)) {
                pos += token.length();
                return true;
            }
            return false;
        }

        private void expect(String token) {
            if (!accept(token)) {
                throw new IllegalArgumentException("expected '" + token + "' at " + pos);
            }
        }

        private void expectEnd() {
            skipWs();
            if (pos != src.length()) {
                throw new IllegalArgumentException("trailing input at " + pos);
            }
        }

        private char peekChar() {
            return pos < src.length() ? src.charAt(pos) : '\0';
        }

        private void skipWs() {
            while (pos < src.length() && Character.isWhitespace(src.charAt(pos))) {
                pos++;
            }
        }
    }
}
