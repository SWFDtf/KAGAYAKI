package de.swfdtf.lsp;

import de.swfdtf.parser.VJavaCoreInterpreter;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link VariableRefactorings} ({@code #5276}): Inline-Variable und Introduce-Variable mit
 * Seiteneffekt-Prüfung.
 */
class VariableRefactoringsTest {

    private static final String FILE = "/p/t.vjava";

    private static final String PROGRAM = """
            module t

            var counter = 0

            def tick() -> Int:
                counter = counter + 1
                return counter

            def sq(x: Int) -> Int = x * x

            def area(w: Int, h: Int) -> Int:
                let a = w * h
                return a + a * 2

            def usePure(n: Int) -> Int:
                let s = sq(n) + 1
                return s * s

            def withEffect() -> Int:
                let t = tick()
                return t + t

            def printed(n: Int) -> Int:
                let p = print("hallo")
                return n

            def moved(n: Int) -> Int:
                var m = n
                let c = m + 1
                m = m + 10
                return c + m

            def rewritten(n: Int) -> Int:
                var v = n * 2
                v = v + 1
                return v

            def typed(n: Int) -> Float:
                let f: Float = 1.5
                return f

            def compute(a: Int, b: Int) -> Int:
                let base = 10
                let r = a * a + b
                if r > base:
                    return r - base
                return r + base

            def loopy(n: Int) -> Int:
                var i = 0
                var acc = 0
                while i < n * 2:
                    acc = acc + i * i
                    i = i + 1
                return acc

            def shortCircuit(x: Int) -> Int:
                if x > 0 && tick() > 1:
                    return 1
                return 0

            def twice() -> Int:
                return tick() + tick()

            def once() -> Int:
                return tick() + 1
            """;

    private static int at(String needle) {
        return PROGRAM.indexOf(needle);
    }

    private static AnalysisDatabase db() {
        AnalysisDatabase db = new AnalysisDatabase();
        db.setFileText(FILE, PROGRAM);
        assertEquals(List.of(), db.diagnostics(FILE), "Ausgangsprogramm muss fehlerfrei sein");
        return db;
    }

    private static Object call(String source, String function, Object... args) {
        return VJavaCoreInterpreter.fromSource("t.vjava", source).call("t", function, args);
    }

    @Test
    void inliningAPureExpressionKeepsTheResultAndRemovesTheDeclaration() {
        RefactoringResult r = new VariableRefactorings(db()).inlineVariable(FILE, at("let a = w * h") + 4);
        assertTrue(r.isApplied(), r.warnings().toString());
        String after = r.applyTo(FILE, PROGRAM);
        assertTrue(after.contains("return (w * h) + (w * h) * 2"), after);
        assertFalse(after.contains("let a ="), after);
        for (long w = -2; w <= 4; w++) {
            assertEquals(call(PROGRAM, "area", w, w + 3), call(after, "area", w, w + 3));
        }
    }

    @Test
    void inliningFromAUsageAndOfPureFunctionCallsWorks() {
        AnalysisDatabase db = db();
        RefactoringResult r = new VariableRefactorings(db).inlineVariable(FILE, at("return s * s") + 7);
        assertTrue(r.isApplied(), r.warnings().toString());
        String after = r.applyTo(FILE, PROGRAM);
        assertTrue(after.contains("return (sq(n) + 1) * (sq(n) + 1)"), after);
        for (long n = -3; n <= 3; n++) {
            assertEquals(call(PROGRAM, "usePure", n), call(after, "usePure", n));
        }
    }

    @Test
    void inliningAnExpressionWithSideEffectIsRefusedWithAWarning() {
        VariableRefactorings v = new VariableRefactorings(db());
        RefactoringResult mutating = v.inlineVariable(FILE, at("let t = tick()") + 4);
        assertFalse(mutating.isApplied());
        assertEquals(null, mutating.edit());
        assertTrue(mutating.warnings().get(0).contains("Seiteneffekt"), mutating.warnings().toString());
        assertTrue(mutating.warnings().get(0).contains("tick"), mutating.warnings().toString());

        RefactoringResult printing = v.inlineVariable(FILE, at("let p = print") + 4);
        assertFalse(printing.isApplied());
        assertTrue(printing.warnings().get(0).contains("Seiteneffekt"), printing.warnings().toString());
    }

    @Test
    void inliningIsRefusedWhenMeaningWouldChange() {
        VariableRefactorings v = new VariableRefactorings(db());
        RefactoringResult moved = v.inlineVariable(FILE, at("let c = m + 1") + 4);
        assertFalse(moved.isApplied());
        assertTrue(moved.warnings().get(0).contains("verändert"), moved.warnings().toString());

        RefactoringResult reassigned = v.inlineVariable(FILE, at("var v = n * 2") + 4);
        assertFalse(reassigned.isApplied());
        assertTrue(reassigned.warnings().get(0).contains("neu zugewiesen"), reassigned.warnings().toString());

        RefactoringResult typed = v.inlineVariable(FILE, at("let f: Float") + 4);
        assertFalse(typed.isApplied());

        RefactoringResult notLocal = v.inlineVariable(FILE, at("var counter") + 4);
        assertFalse(notLocal.isApplied());
    }

    @Test
    void introducingAVariableKeepsTheResultInAllCases() {
        String expression = "a * a + b";
        int start = at("let r = a * a + b") + "let r = ".length();
        RefactoringResult r = new VariableRefactorings(db()).introduceVariable(FILE, start,
                start + expression.length(), "square");
        assertTrue(r.isApplied(), r.warnings().toString());
        String after = r.applyTo(FILE, PROGRAM);
        assertTrue(after.contains("    let square = a * a + b\n    let r = square\n"), after);
        for (long a = -3; a <= 5; a++) {
            assertEquals(call(PROGRAM, "compute", a, 2L), call(after, "compute", a, 2L));
        }
        // Ausdruck in einer if-Bedingung: neue Zeile steht vor dem if
        int cond = at("if r > base:") + 3;
        RefactoringResult c = new VariableRefactorings(db()).introduceVariable(FILE, cond, cond + "r > base".length(),
                "big");
        assertTrue(c.isApplied(), c.warnings().toString());
        String viaIf = c.applyTo(FILE, PROGRAM);
        assertTrue(viaIf.contains("    let big = r > base\n    if big:"), viaIf);
        assertEquals(call(PROGRAM, "compute", 4L, 1L), call(viaIf, "compute", 4L, 1L));
    }

    @Test
    void introducingAnImpureExpressionIsOnlyAllowedWhereOrderAndCountStayTheSame() {
        VariableRefactorings v = new VariableRefactorings(db());
        int first = at("return tick() + 1") + "return ".length();
        RefactoringResult ok = v.introduceVariable(FILE, first, first + "tick()".length(), "next");
        assertTrue(ok.isApplied(), ok.warnings().toString());
        assertEquals(call(PROGRAM, "once"), call(ok.applyTo(FILE, PROGRAM), "once"));

        int second = at("return tick() + tick()") + "return tick() + ".length();
        RefactoringResult reordered = v.introduceVariable(FILE, second, second + "tick()".length(), "later");
        assertFalse(reordered.isApplied());
        assertTrue(reordered.warnings().get(0).contains("Reihenfolge"), reordered.warnings().toString());

        int conditional = at("tick() > 1");
        RefactoringResult skipped = v.introduceVariable(FILE, conditional, conditional + "tick() > 1".length(),
                "hit");
        assertFalse(skipped.isApplied());
        assertTrue(skipped.warnings().get(0).contains("bedingt"), skipped.warnings().toString());
    }

    @Test
    void introduceRefusesLoopConditionsTargetsAndBadNames() {
        VariableRefactorings v = new VariableRefactorings(db());
        int loop = at("while i < n * 2:") + "while i < ".length();
        RefactoringResult whileCond = v.introduceVariable(FILE, loop, loop + "n * 2".length(), "limit");
        assertFalse(whileCond.isApplied());
        assertTrue(whileCond.warnings().get(0).contains("Schleifenbedingung"), whileCond.warnings().toString());

        int target = at("acc = acc + i * i");
        assertFalse(v.introduceVariable(FILE, target, target + 3, "t").isApplied());

        int partial = at("a * a + b") + 4;
        RefactoringResult notAnExpression = v.introduceVariable(FILE, partial, partial + 5, "p");
        assertFalse(notAnExpression.isApplied());

        int ok = at("a * a + b");
        assertFalse(v.introduceVariable(FILE, ok, ok + "a * a + b".length(), "base").isApplied(), "Name vergeben");
        assertFalse(v.introduceVariable(FILE, ok, ok + "a * a + b".length(), "let").isApplied(), "reserviert");
    }
}
