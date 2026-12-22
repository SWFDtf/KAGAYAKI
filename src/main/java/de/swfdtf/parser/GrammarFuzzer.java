package de.swfdtf.parser;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Erzeugt vJava-Programme direkt aus einer EBNF-Grammatik ({@code #5303}): ausgehend von einer Startregel werden
 * Alternativen, Optionen und Wiederholungen zufällig abgeleitet. Ein Seed legt jedes Programm eindeutig fest,
 * ein Fehlerfall lässt sich so mit seinem Seed reproduzieren.
 *
 * <p>Gültige Ableitungen und gezielt beschädigte Varianten (Löschen, Einfügen, Abschneiden,
 * Zeilen duplizieren) sind beide Bestandteil der Ausgabe. Terminierung: ab einer Tiefe- oder
 * Längengrenze wird nur noch die Alternative mit der kürzesten möglichen Ableitung gewählt. Die
 * Kürzestlängen werden vorab als Fixpunkt berechnet.</p>
 */
public final class GrammarFuzzer {

    /** Tiefengrenze der Ableitung, danach nur noch kürzeste Ableitungen. */
    private static final int MAX_DEPTH = 18;
    /** Längengrenze in Zeichen, danach nur noch kürzeste Ableitungen. */
    private static final int MAX_LENGTH = 4000;
    private static final String MUTATION_CHARS = "\"{}[]()$@#%:;,=+-*/<>!&|'\\\t\n ";
    private static final String TOP_RULE = "Script";
    /** Lexikalische Regeln: ihre Zeichen werden ohne Leerzeichen zusammengesetzt. */
    private static final Set<String> LEXICAL = Set.of("Ident", "Number", "String");

    private final Map<String, Node> rules;
    private final Map<String, Integer> minCost;

    private GrammarFuzzer(Map<String, Node> rules) {
        this.rules = rules;
        this.minCost = computeMinCosts(rules);
    }

    /**
     * Liest die Regeln aus EBNF-Text ({@code Name = Ausdruck ;}, Kommentare {@code (* … *)}).
     *
     * @param ebnf EBNF-Quelltext, z. B. aus {@code docs/VJAVA_EBNF.md}
     * @return Fuzzer für die Grammatik
     * @throws IllegalArgumentException wenn die Startregel {@code Script} fehlt
     */
    public static GrammarFuzzer fromEbnf(String ebnf) {
        Map<String, Node> rules = new HashMap<>();
        for (String rule : stripComments(ebnf).split(";")) {
            int eq = rule.indexOf('=');
            if (eq < 0) {
                continue;
            }
            String name = rule.substring(0, eq).strip();
            if (!name.matches("[A-Za-z][A-Za-z0-9]*")) {
                continue;
            }
            rules.put(name, new Parser(tokenize(rule.substring(eq + 1))).expression());
        }
        if (!rules.containsKey(TOP_RULE)) {
            throw new IllegalArgumentException("Startregel " + TOP_RULE + " fehlt in der Grammatik");
        }
        return new GrammarFuzzer(rules);
    }

    /**
     * Erzeugt ein Programm aus einer Startregel. Der Seed bestimmt Ableitung und Mutation vollständig.
     *
     * @param seed Seed des Programms
     * @return Quelltext (gültig oder beschädigt)
     */
    public String program(long seed) {
        Random rnd = new Random(seed);
        Derivation d = new Derivation(rnd);
        d.derive(rules.get(TOP_RULE), 0, false);
        String text = d.out.toString();
        if (rnd.nextInt(3) == 0) {
            text = mutate(text, rnd);
        }
        return text;
    }

    /**
     * Liefert die Regelnamen der Grammatik.
     *
     * @return Regelnamen
     */
    public Set<String> ruleNames() {
        return rules.keySet();
    }

    private String mutate(String text, Random rnd) {
        StringBuilder sb = new StringBuilder(text);
        int ops = 1 + rnd.nextInt(3);
        for (int i = 0; i < ops; i++) {
            int at = sb.length() == 0 ? 0 : rnd.nextInt(sb.length() + 1);
            switch (rnd.nextInt(5)) {
                case 0 -> {
                    if (sb.length() > 0) {
                        int end = Math.min(sb.length(), at + 1 + rnd.nextInt(8));
                        sb.delete(Math.min(at, sb.length()), end);
                    }
                }
                case 1 -> sb.insert(at, MUTATION_CHARS.charAt(rnd.nextInt(MUTATION_CHARS.length())));
                case 2 -> sb.setLength(at);
                case 3 -> {
                    int a = Math.min(at, sb.length());
                    int b = Math.min(sb.length(), a + 40);
                    sb.insert(a, sb.substring(a, b));
                }
                default -> sb.insert(at, "\n" + "    ".repeat(rnd.nextInt(12)));
            }
        }
        return sb.toString();
    }

    private static Map<String, Integer> computeMinCosts(Map<String, Node> rules) {
        Map<String, Integer> cost = new HashMap<>();
        boolean changed = true;
        while (changed) {
            changed = false;
            for (Map.Entry<String, Node> e : rules.entrySet()) {
                int c = costOf(e.getValue(), cost);
                if (c < cost.getOrDefault(e.getKey(), Integer.MAX_VALUE)) {
                    cost.put(e.getKey(), c);
                    changed = true;
                }
            }
        }
        return cost;
    }

    private static int costOf(Node n, Map<String, Integer> cost) {
        return switch (n) {
            case Lit l -> l.text.isEmpty() ? 0 : 1;
            case Ref r -> cost.getOrDefault(r.name, 1);
            case Seq s -> {
                int sum = 0;
                for (Node c : s.items) {
                    sum = saturatingAdd(sum, costOf(c, cost));
                }
                yield sum;
            }
            case Alt a -> {
                int best = Integer.MAX_VALUE;
                for (Node c : a.items) {
                    best = Math.min(best, costOf(c, cost));
                }
                yield best;
            }
            case Opt o -> 0;
            case Rep r -> 0;
        };
    }

    private static int saturatingAdd(int a, int b) {
        return a > Integer.MAX_VALUE - b ? Integer.MAX_VALUE : a + b;
    }

    private static String stripComments(String text) {
        StringBuilder out = new StringBuilder();
        int i = 0;
        while (i < text.length()) {
            if (text.startsWith("(*", i)) {
                int end = text.indexOf("*)", i + 2);
                i = end < 0 ? text.length() : end + 2;
            } else {
                out.append(text.charAt(i++));
            }
        }
        return out.toString();
    }

    private static List<String> tokenize(String s) {
        List<String> tokens = new ArrayList<>();
        int i = 0;
        while (i < s.length()) {
            char c = s.charAt(i);
            if (Character.isWhitespace(c)) {
                i++;
            } else if (c == '"' || c == '\'') {
                int end = s.indexOf(c, i + 1);
                tokens.add("L" + s.substring(i + 1, end));
                i = end + 1;
            } else if (Character.isLetter(c)) {
                int start = i;
                while (i < s.length() && (Character.isLetterOrDigit(s.charAt(i)) || s.charAt(i) == '_')) {
                    i++;
                }
                tokens.add("N" + s.substring(start, i));
            } else {
                tokens.add("S" + c);
                i++;
            }
        }
        return tokens;
    }

    /** Knoten des Regelausdrucks. */
    private sealed interface Node permits Lit, Ref, Seq, Alt, Opt, Rep {
    }

    private record Lit(String text) implements Node {
    }

    private record Ref(String name) implements Node {
    }

    private record Seq(List<Node> items) implements Node {
    }

    private record Alt(List<Node> items) implements Node {
    }

    private record Opt(Node inner) implements Node {
    }

    private record Rep(Node inner) implements Node {
    }

    /** Rekursiver Abstieg über die Token-Liste einer Regel. */
    private static final class Parser {
        private final List<String> tokens;
        private int pos;

        Parser(List<String> tokens) {
            this.tokens = tokens;
        }

        Node expression() {
            List<Node> alts = new ArrayList<>();
            alts.add(sequence());
            while (peek("S|")) {
                pos++;
                alts.add(sequence());
            }
            return alts.size() == 1 ? alts.get(0) : new Alt(alts);
        }

        private Node sequence() {
            List<Node> items = new ArrayList<>();
            while (pos < tokens.size() && !peek("S|") && !peek("S)") && !peek("S]") && !peek("S}")) {
                if (peek("S-")) {
                    pos++;
                    factor();
                    continue;
                }
                items.add(factor());
            }
            return new Seq(items);
        }

        private Node factor() {
            String t = tokens.get(pos++);
            switch (t.charAt(0)) {
                case 'L':
                    return new Lit(t.substring(1));
                case 'N':
                    return new Ref(t.substring(1));
                default:
                    break;
            }
            return switch (t) {
                case "S(" -> closing(")");
                case "S[" -> new Opt(closing("]"));
                case "S{" -> new Rep(closing("}"));
                default -> new Lit(t.substring(1));
            };
        }

        private Node closing(String close) {
            Node inner = expression();
            if (peek("S" + close)) {
                pos++;
            }
            return inner;
        }

        private boolean peek(String token) {
            return pos < tokens.size() && tokens.get(pos).equals(token);
        }
    }

    /** Eine einzelne Ableitung mit Layout-Zustand. */
    private final class Derivation {
        private final Random rnd;
        private final StringBuilder out = new StringBuilder();
        private int indent;
        private int lexical;

        Derivation(Random rnd) {
            this.rnd = rnd;
        }

        void derive(Node n, int depth, boolean minimal) {
            boolean cheapest = minimal || depth > MAX_DEPTH || out.length() > MAX_LENGTH;
            switch (n) {
                case Lit l -> emit(l.text);
                case Ref r -> {
                    if (r.name.equals("INDENT")) {
                        indent++;
                    } else if (r.name.equals("DEDENT")) {
                        indent = Math.max(0, indent - 1);
                    } else if (rules.containsKey(r.name)) {
                        if (r.name.endsWith("Statement") || r.name.endsWith("Declaration")) {
                            out.append('\n').append("    ".repeat(indent));
                        }
                        boolean lex = LEXICAL.contains(r.name);
                        if (lex && lexical == 0) {
                            separate();
                        }
                        lexical += lex ? 1 : 0;
                        derive(rules.get(r.name), depth + 1, cheapest);
                        lexical -= lex ? 1 : 0;
                    } else {
                        emit(builtin(r.name));
                    }
                }
                case Seq s -> s.items.forEach(c -> derive(c, depth, cheapest));
                case Alt a -> derive(cheapest ? cheapestOf(a) : a.items.get(rnd.nextInt(a.items.size())),
                        depth, cheapest);
                case Opt o -> {
                    if (!cheapest && rnd.nextBoolean()) {
                        derive(o.inner, depth, false);
                    }
                }
                case Rep r -> {
                    int n2 = 0;
                    while (!cheapest && n2 < 3 && rnd.nextInt(3) != 0) {
                        derive(r.inner, depth, false);
                        n2++;
                    }
                }
            }
        }

        private Node cheapestOf(Alt a) {
            Node best = a.items.get(0);
            int bestCost = Integer.MAX_VALUE;
            for (Node c : a.items) {
                int cost = costOf(c, minCost);
                if (cost < bestCost) {
                    bestCost = cost;
                    best = c;
                }
            }
            return best;
        }

        private String builtin(String name) {
            return switch (name) {
                case "letter" -> String.valueOf((char) ('a' + rnd.nextInt(26)));
                case "digit" -> String.valueOf(rnd.nextInt(10));
                case "character" -> String.valueOf((char) ('a' + rnd.nextInt(26)));
                case "JavaCode" -> "x = 1";
                default -> name.toLowerCase(Locale.ROOT);
            };
        }

        private void emit(String text) {
            if (lexical == 0 && !text.isEmpty() && text.charAt(0) != ':' && text.charAt(0) != ')'
                    && text.charAt(0) != ']' && text.charAt(0) != ',') {
                separate();
            }
            out.append(text);
        }

        private void separate() {
            if (out.length() > 0 && out.charAt(out.length() - 1) != '\n' && out.charAt(out.length() - 1) != ' ') {
                out.append(' ');
            }
        }
    }
}
