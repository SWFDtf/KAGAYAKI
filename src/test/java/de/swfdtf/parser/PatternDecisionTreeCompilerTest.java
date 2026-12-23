package de.swfdtf.parser;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #1209}: jedes untersuchte Subfeld wird auf jedem Ausführungspfad höchstens einmal
 * inspiziert, und der Entscheidungsbaum liefert dieselbe Entscheidung wie die naive Erstübereinstimmung.
 */
class PatternDecisionTreeCompilerTest {

    private static final Map<String, List<String>> TYPE_CTORS = Map.of(
            "Opt", List.of("None", "Some"),
            "Bool", List.of("T", "F"),
            "Pair", List.of("Pair"),
            "Tri", List.of("A", "B", "C"));

    private static final Map<String, List<String>> ARG_TYPES = Map.of(
            "None", List.of(),
            "Some", List.of("Bool"),
            "T", List.of(),
            "F", List.of(),
            "Pair", List.of("Bool", "Opt"),
            "A", List.of(),
            "B", List.of("Bool"),
            "C", List.of());

    private static final List<PatternDecisionTreeCompiler.Adt> TYPES = TYPE_CTORS.entrySet().stream()
            .map(e -> new PatternDecisionTreeCompiler.Adt(e.getKey(), arities(e.getValue())))
            .toList();

    private static Map<String, Integer> arities(List<String> ctors) {
        Map<String, Integer> result = new HashMap<>();
        for (String ctor : ctors) {
            result.put(ctor, ARG_TYPES.get(ctor).size());
        }
        return result;
    }

    private static PatternDecisionTreeCompiler.Ctor ctor(String name, PatternDecisionTreeCompiler.Pat... args) {
        return new PatternDecisionTreeCompiler.Ctor(name, List.of(args));
    }

    private static final PatternDecisionTreeCompiler.Wild WILD = new PatternDecisionTreeCompiler.Wild();

    private static PatternDecisionTreeCompiler.Value value(String ctor, PatternDecisionTreeCompiler.Value... args) {
        return new PatternDecisionTreeCompiler.Value(ctor, List.of(args));
    }

    private static boolean matches(PatternDecisionTreeCompiler.Pat pat, PatternDecisionTreeCompiler.Value v) {
        if (pat instanceof PatternDecisionTreeCompiler.Wild) {
            return true;
        }
        PatternDecisionTreeCompiler.Ctor c = (PatternDecisionTreeCompiler.Ctor) pat;
        if (!c.name().equals(v.ctor()) || c.args().size() != v.args().size()) {
            return false;
        }
        for (int i = 0; i < c.args().size(); i++) {
            if (!matches(c.args().get(i), v.args().get(i))) {
                return false;
            }
        }
        return true;
    }

    private static int naive(List<PatternDecisionTreeCompiler.Row> rows, PatternDecisionTreeCompiler.Value v) {
        for (PatternDecisionTreeCompiler.Row row : rows) {
            if (matches(row.pats().get(0), v)) {
                return row.arm();
            }
        }
        return PatternDecisionTreeCompiler.NO_MATCH;
    }

    private static PatternDecisionTreeCompiler.Pat genPat(String type, int depth, Random rnd) {
        if (depth == 0 || rnd.nextInt(4) == 0) {
            return WILD;
        }
        List<String> ctors = TYPE_CTORS.get(type);
        String name = ctors.get(rnd.nextInt(ctors.size()));
        List<PatternDecisionTreeCompiler.Pat> args = new ArrayList<>();
        for (String argType : ARG_TYPES.get(name)) {
            args.add(genPat(argType, depth - 1, rnd));
        }
        return new PatternDecisionTreeCompiler.Ctor(name, args);
    }

    private static PatternDecisionTreeCompiler.Value genValue(String type, Random rnd) {
        List<String> ctors = TYPE_CTORS.get(type);
        String name = ctors.get(rnd.nextInt(ctors.size()));
        List<PatternDecisionTreeCompiler.Value> args = new ArrayList<>();
        for (String argType : ARG_TYPES.get(name)) {
            args.add(genValue(argType, rnd));
        }
        return new PatternDecisionTreeCompiler.Value(name, args);
    }

    @Test
    void nestedSomeMatchInspectsEachPositionOnce() {
        PatternDecisionTreeCompiler compiler = new PatternDecisionTreeCompiler(TYPES);
        List<PatternDecisionTreeCompiler.Row> rows = List.of(
                new PatternDecisionTreeCompiler.Row(List.of(ctor("Some", ctor("T"))), 0),
                new PatternDecisionTreeCompiler.Row(List.of(ctor("Some", ctor("F"))), 1),
                new PatternDecisionTreeCompiler.Row(List.of(ctor("None")), 2));
        PatternDecisionTreeCompiler.Node tree = compiler.compile(rows, List.of(List.of()));

        Map<List<Integer>, Integer> inspections = new HashMap<>();
        assertEquals(1, PatternDecisionTreeCompiler.evaluate(tree, value("Some", value("F")), inspections));
        assertEquals(Map.of(List.<Integer>of(), 1, List.of(0), 1), inspections);
        assertEquals(2, PatternDecisionTreeCompiler.evaluate(tree, value("None"), new HashMap<>()));
    }

    @Test
    void unknownConstructorAndArityMismatchAreRejected() {
        PatternDecisionTreeCompiler compiler = new PatternDecisionTreeCompiler(TYPES);
        assertThrows(IllegalArgumentException.class, () -> compiler.compile(
                List.of(new PatternDecisionTreeCompiler.Row(List.of(ctor("Zzz")), 0)), List.of(List.of())));
        assertThrows(IllegalArgumentException.class, () -> compiler.compile(
                List.of(new PatternDecisionTreeCompiler.Row(List.of(WILD, WILD), 0)), List.of(List.of())));
    }

    @Test
    void decisionTreeAgreesWithFirstMatchAndInspectsEachSubfieldAtMostOncePerPath() {
        PatternDecisionTreeCompiler compiler = new PatternDecisionTreeCompiler(TYPES);
        Random rnd = new Random(1209L);
        List<String> rootTypes = List.of("Opt", "Bool", "Pair", "Tri");
        int checkedValues = 0;
        for (int matrix = 0; matrix < 400; matrix++) {
            String rootType = rootTypes.get(rnd.nextInt(rootTypes.size()));
            List<PatternDecisionTreeCompiler.Row> rows = new ArrayList<>();
            int rowCount = 1 + rnd.nextInt(4);
            for (int r = 0; r < rowCount; r++) {
                rows.add(new PatternDecisionTreeCompiler.Row(List.of(genPat(rootType, 3, rnd)), r));
            }
            PatternDecisionTreeCompiler.Node tree = compiler.compile(rows, List.of(List.of()));
            for (int sample = 0; sample < 25; sample++) {
                PatternDecisionTreeCompiler.Value v = genValue(rootType, rnd);
                Map<List<Integer>, Integer> inspections = new HashMap<>();
                int arm = PatternDecisionTreeCompiler.evaluate(tree, v, inspections);
                assertEquals(naive(rows, v), arm, "Matrix " + matrix + " Wert " + v);
                for (Map.Entry<List<Integer>, Integer> e : inspections.entrySet()) {
                    assertTrue(e.getValue() <= 1, "Mehrfachinspektion an " + e.getKey() + " für " + v);
                }
                checkedValues++;
            }
        }
        assertEquals(400 * 25, checkedValues);
    }
}
