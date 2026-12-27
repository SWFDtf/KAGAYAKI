package de.swfdtf.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Vorkompilierter CSS-Wertausdruck ({@code #1855}) mit {@code calc()}, {@code clamp()}, {@code min()},
 * {@code max()}, den Grundrechenarten und den Einheiten {@code %}, {@code dp}, {@code px}, {@code vw}, {@code vh}
 * und {@code rem}. {@link #parse(String)} baut den Syntaxbaum einmal, {@link #evaluate} liest keinen Text mehr.
 */
public final class CssExpression {

    /** Pixel je {@code rem}. */
    public static final float REM = 16.0f;

    private static final Pattern DYNAMIC = Pattern.compile(
            "(?i)^\\s*((calc|clamp|min|max)\\s*\\(.*|[-+]?[0-9.]+\\s*(%|dp|px|vw|vh|rem))\\s*$");

    /**
     * Bezugsgrößen der Auswertung in logischen Pixeln; {@code dp} und {@code px} sind logische Pixel.
     *
     * @param percentBase Bezug für {@code %}
     * @param viewWidth   Bezug für {@code vw}
     * @param viewHeight  Bezug für {@code vh}
     */
    public record Context(float percentBase, float viewWidth, float viewHeight) {
    }

    private interface Node {
        double eval(Context c);
    }

    private final Node root;
    private final String source;

    private CssExpression(Node root, String source) {
        this.root = root;
        this.source = source;
    }

    /**
     * Liefert, ob der Wert ein Ausdruck oder eine Länge mit Einheit ist.
     *
     * @param value Rohwert (darf {@code null} sein)
     * @return {@code true}, wenn {@link #parse(String)} zuständig ist
     */
    public static boolean isDynamic(String value) {
        return value != null && DYNAMIC.matcher(value).matches();
    }

    /**
     * Übersetzt einen Ausdruck.
     *
     * @param text Ausdruck, z. B. {@code clamp(280dp, 35vw, 560dp)}
     * @return Syntaxbaum
     * @throws IllegalArgumentException bei Syntaxfehlern
     */
    public static CssExpression parse(String text) {
        Parser parser = new Parser(Objects.requireNonNull(text, "text").toLowerCase(Locale.ROOT));
        Node node = parser.sum();
        parser.skip();
        if (parser.pos < parser.s.length()) {
            throw parser.fail();
        }
        return new CssExpression(node, text);
    }

    // Ohne die Klemmung auf Längen, für Zahlenfelder ({@code #1959}).
    double evaluateRaw(Context context) {
        return root.eval(context);
    }

    /**
     * Wertet den Baum aus.
     *
     * @param context Bezugsgrößen
     * @return Länge in logischen Pixeln, mindestens {@code 0}
     */
    public float evaluate(Context context) {
        double value = root.eval(context);
        return Double.isFinite(value) ? (float) Math.max(0.0, value) : 0.0f;
    }

    @Override
    public String toString() {
        return source;
    }

    private static final class Parser {
        private final String s;
        private int pos;
        private int depth;

        Parser(String s) {
            this.s = s;
        }

        IllegalArgumentException fail() {
            return new IllegalArgumentException("Ungültiger CSS-Ausdruck an Stelle " + pos + ": " + s);
        }

        void skip() {
            while (pos < s.length() && Character.isWhitespace(s.charAt(pos))) {
                pos++;
            }
        }

        private boolean eat(char ch) {
            skip();
            if (pos < s.length() && s.charAt(pos) == ch) {
                pos++;
                return true;
            }
            return false;
        }

        Node sum() {
            Node left = product();
            while (true) {
                Node l = left;
                if (eat('+')) {
                    Node r = product();
                    left = c -> l.eval(c) + r.eval(c);
                } else if (eat('-')) {
                    Node r = product();
                    left = c -> l.eval(c) - r.eval(c);
                } else {
                    return left;
                }
            }
        }

        private Node product() {
            Node left = atom();
            while (true) {
                Node l = left;
                if (eat('*')) {
                    Node r = atom();
                    left = c -> l.eval(c) * r.eval(c);
                } else if (eat('/')) {
                    Node r = atom();
                    left = c -> l.eval(c) / r.eval(c);
                } else {
                    return left;
                }
            }
        }

        private Node atom() {
            if (++depth > 64) {
                throw fail();
            }
            Node node = primary();
            depth--;
            return node;
        }

        private Node primary() {
            skip();
            if (eat('(')) {
                Node inner = sum();
                require(')');
                return inner;
            }
            if (eat('-')) {
                Node inner = atom();
                return c -> -inner.eval(c);
            }
            int start = pos;
            while (pos < s.length() && s.charAt(pos) >= 'a' && s.charAt(pos) <= 'z') {
                pos++;
            }
            if (pos > start) {
                return function(s.substring(start, pos));
            }
            return number();
        }

        private void require(char ch) {
            if (!eat(ch)) {
                throw fail();
            }
        }

        private Node function(String name) {
            require('(');
            List<Node> args = new ArrayList<>();
            do {
                args.add(sum());
            } while (eat(','));
            require(')');
            Node first = args.get(0);
            if (name.equals("calc") && args.size() == 1) {
                return first;
            }
            if (name.equals("clamp") && args.size() == 3) {
                Node value = args.get(1);
                Node high = args.get(2);
                return c -> Math.max(first.eval(c), Math.min(value.eval(c), high.eval(c)));
            }
            if (name.equals("min") || name.equals("max")) {
                boolean min = name.equals("min");
                Node[] all = args.toArray(Node[]::new);
                return c -> {
                    double best = all[0].eval(c);
                    for (int i = 1; i < all.length; i++) {
                        double v = all[i].eval(c);
                        best = min ? Math.min(best, v) : Math.max(best, v);
                    }
                    return best;
                };
            }
            throw fail();
        }

        private Node number() {
            int start = pos;
            while (pos < s.length() && (Character.isDigit(s.charAt(pos)) || s.charAt(pos) == '.')) {
                pos++;
            }
            double value;
            try {
                value = Double.parseDouble(s.substring(start, pos));
            } catch (NumberFormatException ex) {
                throw fail();
            }
            int unitStart = pos;
            while (pos < s.length() && (s.charAt(pos) == '%' || s.charAt(pos) >= 'a' && s.charAt(pos) <= 'z')) {
                pos++;
            }
            return switch (s.substring(unitStart, pos)) {
                case "", "px", "dp" -> c -> value;
                case "%" -> c -> value * c.percentBase() / 100.0;
                case "vw" -> c -> value * c.viewWidth() / 100.0;
                case "vh" -> c -> value * c.viewHeight() / 100.0;
                case "rem" -> c -> value * REM;
                default -> throw fail();
            };
        }
    }
}
