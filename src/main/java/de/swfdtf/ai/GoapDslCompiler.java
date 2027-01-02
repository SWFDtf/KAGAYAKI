package de.swfdtf.ai;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Übersetzt {@code goap_action}-Blöcke aus {@code .vjava} in {@link GoapAction}s ({@code #4458}).
 *
 * <pre>{@code
 * goap_action Shoot(cost: 2) {
 *     require armed; require not targetDead
 *     check hasLineOfSight
 *     effect targetDead
 * }
 * }</pre>
 *
 * <p>Fakten bekommen in der Reihenfolge ihres ersten Auftretens ein Bit. {@code check} und {@code cost} verweisen auf
 * Java-Funktionen, die dem Compiler beim Erzeugen übergeben werden.</p>
 */
public final class GoapDslCompiler {

    private static final String CODE = "KAG-AI-002";
    private static final Pattern TOKEN = Pattern.compile("#[^\n]*|[A-Za-z_]\\w*|\\d+|[(){}:;]|\\S|\\n");
    private static final Pattern NAME = Pattern.compile("[A-Za-z_]\\w*");

    private final Map<String, Predicate<GoapState>> checks;
    private final Map<String, ToIntFunction<GoapState>> costs;
    private final Map<String, Integer> facts = new LinkedHashMap<>();

    /**
     * Compiler mit den von Skripten nutzbaren Funktionen.
     *
     * @param checks Prozedural-Checks nach Namen
     * @param costs  Kosten-Callbacks nach Namen
     */
    public GoapDslCompiler(Map<String, Predicate<GoapState>> checks, Map<String, ToIntFunction<GoapState>> costs) {
        this.checks = Map.copyOf(checks);
        this.costs = Map.copyOf(costs);
    }

    /**
     * Bit eines Fakts; unbekannte Namen erhalten das nächste freie.
     *
     * @param name Faktname
     * @return Bit
     */
    public int fact(String name) {
        return facts.computeIfAbsent(name, n -> facts.size());
    }

    /**
     * Übersetzt alle Blöcke.
     *
     * @param sources Blöcke
     * @return Aktionen in Quellreihenfolge
     * @throws BtCompileException bei Syntax- oder Namensfehlern
     */
    public List<GoapAction> compile(List<BehaviorDslCompiler.Source> sources) {
        List<GoapAction> actions = new ArrayList<>();
        for (BehaviorDslCompiler.Source source : sources) {
            actions.add(new Reader(source).action());
        }
        return actions;
    }

    private final class Reader {
        private final BehaviorDslCompiler.Source source;
        private final List<String> tokens = new ArrayList<>();
        private final List<Integer> lines = new ArrayList<>();
        private int pos;

        Reader(BehaviorDslCompiler.Source source) {
            this.source = source;
            int line = source.line();
            Matcher m = TOKEN.matcher(source.text());
            while (m.find()) {
                String text = m.group();
                if (text.equals("\n")) {
                    line++;
                } else if (!text.startsWith("#") && !text.equals(";")) {
                    tokens.add(text);
                    lines.add(line);
                }
            }
        }

        GoapAction action() {
            expect("goap_action");
            GoapActionBuilder builder = GoapAction.builder(name());
            if (accept("(")) {
                expect("cost");
                expect(":");
                String number = next();
                if (!number.matches("[1-9]\\d{0,8}")) {
                    throw error("cost needs a positive integer, found " + number);
                }
                builder.cost(Integer.parseInt(number));
                expect(")");
            }
            expect("{");
            while (!accept("}")) {
                statement(builder);
            }
            if (pos != tokens.size()) {
                throw error("unexpected text after goap_action block");
            }
            return builder.build();
        }

        private void statement(GoapActionBuilder builder) {
            String kind = next();
            switch (kind) {
                case "require", "effect" -> {
                    boolean value = !accept("not");
                    int bit = fact(name());
                    if (kind.equals("require")) {
                        builder.require(bit, value);
                    } else {
                        builder.effect(bit, value);
                    }
                }
                case "check" -> builder.check(lookup(checks, name(), "check"));
                case "cost" -> builder.dynamicCost(lookup(costs, name(), "cost"));
                default -> throw error("unknown statement '" + kind + "'");
            }
        }

        private <T> T lookup(Map<String, T> functions, String name, String kind) {
            T function = functions.get(name);
            if (function == null) {
                throw error("unknown " + kind + " '" + name + "'");
            }
            return function;
        }

        private String name() {
            String t = next();
            if (!NAME.matcher(t).matches()) {
                throw error("expected a name, found '" + t + "'");
            }
            return t;
        }

        private String next() {
            if (pos >= tokens.size()) {
                throw error("unexpected end of goap_action block");
            }
            return tokens.get(pos++);
        }

        private boolean accept(String text) {
            if (pos < tokens.size() && tokens.get(pos).equals(text)) {
                pos++;
                return true;
            }
            return false;
        }

        private void expect(String text) {
            if (!accept(text)) {
                throw error("expected '" + text + "'");
            }
        }

        private BtCompileException error(String message) {
            int line = lines.isEmpty() ? source.line() : lines.get(Math.clamp(pos - 1, 0, lines.size() - 1));
            return new BtCompileException(List.of(new BtDiagnostic(CODE, source.sourceFile(), line, message)));
        }
    }
}
