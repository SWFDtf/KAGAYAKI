package de.swfdtf.lsp;

import de.swfdtf.parser.VJavaCoreInterpreter;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link ExtractFunctionRefactor} ({@code #5274}): Der extrahierte Code verhält sich in allen Testfällen
 * (Rückgabewerte und {@code print}-Ausgaben des Kerninterpreters) identisch zum Original.
 */
class ExtractFunctionRefactorTest {

    private static final String FILE = "/p/t.vjava";

    private static final String PROGRAM = """
            module t

            def sumTo(n: Int, step: Int) -> Int:
                var total = 0
                var i = 0
                while i < n:
                    total = total + i
                    i = i + step
                if total > 20:
                    total = total - 1
                return total * 2

            def stats(n: Int) -> Int:
                var sum = 0
                var count = 0
                var i = 0
                while i < n:
                    sum = sum + i
                    count = count + 1
                    i = i + 1
                return sum * 100 + count

            def classify(x: Int) -> Int:
                let base = x * 2
                print("classify")
                if base > 10:
                    return 1000 + base
                return base

            def square(a: Int, b: Int) -> Int:
                let sq = a * a + b
                let cube = sq * a
                print("sq")
                return sq + cube

            def nested(x: Int) -> Int:
                var acc = 1
                if x > 2:
                    let doubled = x * 2
                    acc = acc + doubled
                    acc = acc * 3
                return acc

            def helperUser(x: Int) -> Int:
                def inner(k: Int) -> Int = k + 1
                let y = inner(x)
                return y * 2
            """;

    private static RefactoringResult extract(String source, String from, String to, String name) {
        AnalysisDatabase db = new AnalysisDatabase();
        db.setFileText(FILE, source);
        assertEquals(List.of(), db.diagnostics(FILE), "Ausgangsprogramm muss fehlerfrei sein");
        int start = source.indexOf(from);
        int end = source.indexOf(to, start) + to.length();
        assertTrue(start >= 0 && end >= to.length(), "Marker nicht gefunden");
        return new ExtractFunctionRefactor(db).extract(FILE, start, end, name);
    }

    /** Ruft Funktion und Argumente in beiden Programmen auf und vergleicht Wert und Ausgabe. */
    private static void assertSameBehaviour(String original, String refactored, String function,
                                            List<List<Long>> cases) {
        for (List<Long> args : cases) {
            VJavaCoreInterpreter a = VJavaCoreInterpreter.fromSource("t.vjava", original);
            VJavaCoreInterpreter b = VJavaCoreInterpreter.fromSource("t.vjava", refactored);
            Object[] argv = args.toArray();
            assertEquals(a.call("t", function, argv), b.call("t", function, argv), function + args);
            assertEquals(a.output(), b.output(), function + args);
        }
    }

    private static List<List<Long>> range(int from, int to) {
        List<List<Long>> out = new ArrayList<>();
        for (long v = from; v <= to; v++) {
            out.add(List.of(v));
        }
        return out;
    }

    @Test
    void extractedLoopBehavesIdenticallyInAllTestCases() {
        RefactoringResult r = extract(PROGRAM, "    var total = 0\n    var i = 0", "i = i + step", "accumulate");
        assertTrue(r.isApplied(), r.warnings().toString());
        String after = r.applyTo(FILE, PROGRAM);
        assertTrue(after.contains("def accumulate(n: Int, step: Int):"), after);
        assertTrue(after.contains("var total = accumulate(n, step)")
                || after.contains("accumulate(n, step)"), after);
        List<List<Long>> cases = new ArrayList<>();
        for (long n = 0; n <= 12; n++) {
            for (long step = 1; step <= 3; step++) {
                cases.add(List.of(n, step));
            }
        }
        assertSameBehaviour(PROGRAM, after, "sumTo", cases);
    }

    @Test
    void severalResultsAreReturnedAsTupleAndUnpackedAtTheCallSite() {
        RefactoringResult r = extract(PROGRAM, "    var sum = 0\n    var count = 0\n    var i = 0", "i = i + 1",
                "tally");
        assertTrue(r.isApplied(), r.warnings().toString());
        String after = r.applyTo(FILE, PROGRAM);
        assertTrue(after.contains("return (sum, count)"), after);
        assertSameBehaviour(PROGRAM, after, "stats", range(0, 15));
    }

    @Test
    void aSelectionEndingInReturnBecomesAReturnedCall() {
        RefactoringResult r = extract(PROGRAM, "    if base > 10:\n        return 1000 + base\n    return base",
                "    return base", "finish");
        assertTrue(r.isApplied(), r.warnings().toString());
        String after = r.applyTo(FILE, PROGRAM);
        assertTrue(after.contains("return finish(base)"), after);
        assertSameBehaviour(PROGRAM, after, "classify", range(-3, 12));
    }

    @Test
    void declaredNamesUsedAfterwardsAreReturnedAndSideEffectsKeepTheirOrder() {
        RefactoringResult r = extract(PROGRAM, "    let sq = a * a + b\n    let cube = sq * a\n    print(\"sq\")",
                "print(\"sq\")", "powers");
        assertTrue(r.isApplied(), r.warnings().toString());
        String after = r.applyTo(FILE, PROGRAM);
        assertTrue(after.contains("return (sq, cube)"), after);
        List<List<Long>> cases = new ArrayList<>();
        for (long a = -2; a <= 4; a++) {
            cases.add(List.of(a, a + 3));
        }
        assertSameBehaviour(PROGRAM, after, "square", cases);
    }

    @Test
    void selectionsInsideNestedBlocksAreExtractedWithTheirOuterVariable() {
        RefactoringResult r = extract(PROGRAM,
                "        let doubled = x * 2\n        acc = acc + doubled\n        acc = acc * 3", "acc = acc * 3",
                "bump");
        assertTrue(r.isApplied(), r.warnings().toString());
        String after = r.applyTo(FILE, PROGRAM);
        assertTrue(after.contains("def bump(x: Int, acc_in):"), after);
        assertTrue(after.contains("    var acc = acc_in\n"), after);
        assertSameBehaviour(PROGRAM, after, "nested", range(-1, 6));
    }

    @Test
    void unsafeSelectionsAreRefusedWithAReason() {
        RefactoringResult partial = extract(PROGRAM, "< n:", "total = total + i", "part");
        assertFalse(partial.isApplied());
        assertTrue(partial.warnings().get(0).contains("vollständigen Anweisungen"), partial.warnings().toString());

        RefactoringResult early = extract(PROGRAM, "    if base > 10:\n        return 1000 + base",
                "return 1000 + base", "early");
        assertFalse(early.isApplied());

        RefactoringResult localFn = extract(PROGRAM, "    let y = inner(x)", "let y = inner(x)", "callInner");
        assertFalse(localFn.isApplied());
        assertTrue(localFn.warnings().get(0).contains("lokale Funktion"), localFn.warnings().toString());

        RefactoringResult clash = extract(PROGRAM, "    if total > 20:", "total = total - 1", "stats");
        assertFalse(clash.isApplied());
        assertTrue(clash.warnings().get(0).contains("bereits"), clash.warnings().toString());

        RefactoringResult badName = extract(PROGRAM, "    var acc = 1", "var acc = 1", "not valid");
        assertFalse(badName.isApplied());
        assertNotEquals("", badName.warnings().get(0));
    }

    @Test
    void closuresThatWriteOuterVariablesAreRefused() {
        String source = """
                module t
                def f(n: Int) -> Int:
                    var calls = 0
                    def tick(x: Int) -> Int:
                        calls = calls + 1
                        return x + 1
                    let r = tick(n)
                    return r + calls
                """;
        RefactoringResult r = extract(source, "    def tick(x: Int) -> Int:", "return x + 1", "makeTick");
        assertFalse(r.isApplied());
        assertTrue(r.warnings().get(0).contains("Closure"), r.warnings().toString());
    }
}
