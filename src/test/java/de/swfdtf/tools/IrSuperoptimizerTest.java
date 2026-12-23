package de.swfdtf.tools;

import de.swfdtf.parser.VJavaCoreParser;
import de.swfdtf.parser.VJavaTypeChecker;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link IrSuperoptimizer} ({@code #5407}) auf echt übersetzten vJava-Funktionen. */
class IrSuperoptimizerTest {

    private static final String SOURCE = """
            def distribute(a: Int, b: Int, c: Int) -> Int:
                return a * b + a * c

            def factor(x: Int, y: Int, z: Int) -> Int:
                return x * y + x * z + x

            def cancel(x: Int, y: Int) -> Int:
                return (x + y) * 2 - y - y

            def binomial(a: Int, b: Int) -> Int:
                return a * a + 2 * a * b + b * b

            def identity(x: Int) -> Int:
                return (x + 1) * (x - 1) - x * x + 1 + x
            """;

    private static KagayakiIr.Module lowered() {
        KagayakiIr.Module module = KagayakiIr.lower(VJavaTypeChecker.checkUnits(
                List.of(VJavaCoreParser.parse("opt.vjava", SOURCE))), "opt");
        return IrPassManager.standard().run(module).module();
    }

    @Test
    void findsAtLeastTenPercentShorterSequencesBeyondTheStandardPasses() {
        KagayakiIr.Module before = lowered();
        IrSuperoptimizer optimizer = new IrSuperoptimizer();
        SplittableRandom random = new SplittableRandom(1);
        for (KagayakiIr.Function fn : before.functions()) {
            IrSuperoptimizer.Result result = optimizer.optimize(fn);
            assertTrue(result.reduction() >= 0.10, fn.name() + ": " + result.before() + " -> " + result.after());
            KagayakiIr.Module after = new KagayakiIr.Module(before.name(), before.sourceFile(),
                    List.of(result.function()));
            assertEquals(List.of(), KagayakiIr.verify(after), fn.name());
            for (int run = 0; run < 500; run++) {
                Object[] args = new Object[fn.params().size()];
                for (int i = 0; i < args.length; i++) {
                    args[i] = run % 2 == 0 ? random.nextLong() : (long) random.nextInt(-9, 9);
                }
                assertEquals(IrInterpreter.evaluate(before, fn.name(), args),
                        IrInterpreter.evaluate(after, fn.name(), args), fn.name());
            }
        }
    }

    @Test
    void leavesAlreadyMinimalFunctionsAlone() {
        KagayakiIr.Module module = KagayakiIr.lower(VJavaTypeChecker.checkUnits(List.of(VJavaCoreParser.parse(
                "m.vjava", "def q(a: Int, b: Int) -> Int:\n    return a * a - b * b\n"))), "m");
        assertEquals(3, new IrSuperoptimizer().optimize(module.functions().get(0)).after());
    }

    @Test
    void leavesUnsupportedFunctionsUntouched() {
        KagayakiIr.Module module = KagayakiIr.lower(VJavaTypeChecker.checkUnits(List.of(VJavaCoreParser.parse(
                "d.vjava", "def q(a: Int, b: Int) -> Int:\n    return a / b\n"))), "d");
        KagayakiIr.Function fn = module.functions().get(0);
        assertSame(fn, new IrSuperoptimizer().optimize(fn).function());
    }
}
