package de.swfdtf.tools;

import de.swfdtf.narrative.ChoiceEdge;
import de.swfdtf.narrative.ConditionGuard;
import de.swfdtf.narrative.GuardExpr;
import de.swfdtf.narrative.StoryGraph;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

/**
 * Statischer Erfüllbarkeitsprüfer für {@link ConditionGuard}-Ausdrücke an {@link ChoiceEdge}-Kanten ({@code #4229}).
 *
 * <p>Der Prüfer nimmt an, dass jede Variable ({@link GuardExpr.Ref}) einen booleschen Wert hat, und probiert alle
 * Belegungen durch. Ausdrücke mit Zahlen, Zeichenketten, Aufrufen, Feldzugriffen oder {@link GuardExpr.Raw} werden mit
 * dem Wert <em>unbekannt</em> ausgewertet. Eine Kante gilt nur dann als unerfüllbar ({@value #CODE_UNSAT}), wenn
 * jede Belegung sicher {@code false} ergibt. Dadurch gibt es keine falschen Meldungen für unbekannte Konstrukte.</p>
 *
 * <p>Geprüft werden nur Kanten, deren Quellknoten vom Startknoten erreichbar ist. Eine Pfadkonjunktion über mehrere
 * Kanten wird nicht modelliert.</p>
 */
public final class StoryGuardSatisfiability {

    /** Diagnosecode für eine unerfüllbare Bedingung. */
    public static final String CODE_UNSAT = "NAR004_UNSAT_GUARD";
    /** Obergrenze boolescher Variablen; darüber gilt jede Bedingung als erfüllbar (konservativ). */
    static final int MAX_VARIABLES = 16;

    /** Dreiwertige Logik: falsch, wahr oder unbekannt. */
    private enum Tri { FALSE, TRUE, UNKNOWN }

    /** Nicht instanziierbar. */
    private StoryGuardSatisfiability() {
    }

    /**
     * Prüft alle Kanten mit Bedingung, deren Quelle vom Startknoten aus erreichbar ist.
     *
     * @param graph    Graph
     * @param entryKey Schlüssel des Startknotens
     * @return je unerfüllbarer Kante eine Diagnose, sortiert nach Kanten-ID
     */
    public static List<StoryReachabilityAnalyzer.Diagnostic> analyze(StoryGraph graph, String entryKey) {
        Objects.requireNonNull(graph, "graph");
        int entryId = graph.nodeByKey(Objects.requireNonNull(entryKey, "entryKey"))
                .orElseThrow(() -> new IllegalArgumentException("unbekannter Startknoten: " + entryKey))
                .id();
        boolean[] reachable = StoryReachabilityAnalyzer.reachableFrom(graph, entryId);
        List<StoryReachabilityAnalyzer.Diagnostic> out = new ArrayList<>();
        for (ChoiceEdge edge : graph.edges()) {
            if (edge.guard() == null || !reachable[edge.from()]) {
                continue;
            }
            if (isUnsatisfiable(edge.guard())) {
                out.add(new StoryReachabilityAnalyzer.Diagnostic(CODE_UNSAT, graph.node(edge.from()).key(),
                        "Kante " + edge.id() + " hat unerfüllbare Bedingung: " + edge.guard().source()));
            }
        }
        return List.copyOf(out);
    }

    /**
     * Prüft, ob ein Ausdruck unter keiner booleschen Belegung wahr sein kann.
     *
     * @param guard Bedingung
     * @return {@code true}, wenn sicher unerfüllbar; {@code false} bei Erfüllbarkeit oder Unbekanntem
     */
    public static boolean isUnsatisfiable(ConditionGuard guard) {
        Objects.requireNonNull(guard, "guard");
        Set<String> names = new TreeSet<>();
        collectRefs(guard.ast(), names);
        if (names.size() > MAX_VARIABLES) {
            return false;
        }
        List<String> vars = List.copyOf(names);
        int assignments = 1 << vars.size();
        for (int mask = 0; mask < assignments; mask++) {
            Map<String, Boolean> env = new HashMap<>();
            for (int i = 0; i < vars.size(); i++) {
                env.put(vars.get(i), (mask & (1 << i)) != 0);
            }
            if (eval(guard.ast(), env) != Tri.FALSE) {
                return false;
            }
        }
        return true;
    }

    private static Tri eval(GuardExpr expr, Map<String, Boolean> env) {
        return switch (expr) {
            case GuardExpr.Literal literal -> literal.kind() == GuardExpr.LiteralKind.BOOLEAN
                    ? truth(literal.text().equals("true") || literal.text().equals("True"))
                    : Tri.UNKNOWN;
            case GuardExpr.Ref ref -> env.containsKey(ref.name()) ? truth(env.get(ref.name())) : Tri.UNKNOWN;
            case GuardExpr.Unary unary -> isNegation(unary.op()) ? not(eval(unary.operand(), env)) : Tri.UNKNOWN;
            case GuardExpr.Binary binary -> evalBinary(binary, env);
            default -> Tri.UNKNOWN;
        };
    }

    private static Tri evalBinary(GuardExpr.Binary binary, Map<String, Boolean> env) {
        Tri left = eval(binary.left(), env);
        Tri right = eval(binary.right(), env);
        return switch (binary.op()) {
            case "&&", "and" -> and(left, right);
            case "||", "or" -> or(left, right);
            case "==" -> equal(left, right);
            case "!=" -> not(equal(left, right));
            default -> Tri.UNKNOWN;
        };
    }

    private static boolean isNegation(String op) {
        return "!".equals(op) || "not".equals(op);
    }

    private static Tri truth(boolean value) {
        return value ? Tri.TRUE : Tri.FALSE;
    }

    private static Tri not(Tri value) {
        return switch (value) {
            case TRUE -> Tri.FALSE;
            case FALSE -> Tri.TRUE;
            case UNKNOWN -> Tri.UNKNOWN;
        };
    }

    private static Tri and(Tri a, Tri b) {
        if (a == Tri.FALSE || b == Tri.FALSE) {
            return Tri.FALSE;
        }
        return a == Tri.TRUE && b == Tri.TRUE ? Tri.TRUE : Tri.UNKNOWN;
    }

    private static Tri or(Tri a, Tri b) {
        if (a == Tri.TRUE || b == Tri.TRUE) {
            return Tri.TRUE;
        }
        return a == Tri.FALSE && b == Tri.FALSE ? Tri.FALSE : Tri.UNKNOWN;
    }

    private static Tri equal(Tri a, Tri b) {
        if (a == Tri.UNKNOWN || b == Tri.UNKNOWN) {
            return Tri.UNKNOWN;
        }
        return truth(a == b);
    }

    private static void collectRefs(GuardExpr expr, Set<String> names) {
        switch (expr) {
            case GuardExpr.Ref ref -> names.add(ref.name());
            case GuardExpr.Unary unary -> collectRefs(unary.operand(), names);
            case GuardExpr.Binary binary -> {
                collectRefs(binary.left(), names);
                collectRefs(binary.right(), names);
            }
            case GuardExpr.Call call -> {
                collectRefs(call.callee(), names);
                call.args().forEach(arg -> collectRefs(arg, names));
            }
            case GuardExpr.Member member -> collectRefs(member.target(), names);
            case GuardExpr.Index index -> {
                collectRefs(index.target(), names);
                collectRefs(index.index(), names);
            }
            default -> {
                // Literale und Raw tragen keine Variablen.
            }
        }
    }
}
