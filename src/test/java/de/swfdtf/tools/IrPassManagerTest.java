package de.swfdtf.tools;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5304}: Pipeline per Konfiguration änderbar, Analysen nur nach Invalidierung neu.
 */
class IrPassManagerTest {

    static final String SOURCE = """
            module opt
            def f(n: Int) -> Int:
                let a = 2 + 3
                let unused = n * 7
                if a > 4:
                    return a * n
                return 0
            def g(n: Int) -> Int:
                var i = 0
                var s = 0
                while i < n:
                    s = s + i
                    i = i + 1
                return s / (n - n)
            """;

    private static KagayakiIr.Module module() {
        return IrLowering.lowerSource("opt.vjava", SOURCE);
    }

    private static String text(KagayakiIr.Module m) {
        return KagayakiIr.print(m);
    }

    @Test
    void tomlConfigurationChangesThePipelineAndItsEffect() {
        IrPassManager full = IrPassManager.standard();
        full.configureFromToml("[ir]\npasses = [\"constfold\", \"simplifycfg\", \"dce\"] # alle\n");
        IrPassManager dceOnly = IrPassManager.standard();
        dceOnly.configureFromToml("[window]\nwidth = 1\n[ir]\npasses = [\n  \"dce\"\n]\n");

        IrPassManager.Result a = full.run(module());
        IrPassManager.Result b = dceOnly.run(module());

        assertEquals(List.of("constfold", "simplifycfg", "dce"), full.pipeline());
        assertEquals(List.of("dce"), dceOnly.pipeline());
        assertEquals(6, a.steps().size());
        assertEquals(2, b.steps().size());
        assertNotEquals(text(a.module()), text(b.module()));
        assertEquals(1, a.module().function("f").blocks().stream()
                .mapToInt(blk -> blk.instructions().size()).sum(), "nur 5 * n bleibt");
        assertThrows(IllegalArgumentException.class, () -> full.configure(List.of("inline")));
        assertEquals(3, full.pipeline().size(), "alte Pipeline bleibt");
        full.configureFromToml("[ir]\nmy_passes = [\"x\"]\n");
        assertEquals(3, full.pipeline().size(), "fremder Schlüssel wird ignoriert");
        assertThrows(IllegalArgumentException.class, () -> full.configureFromToml("[ir]\npasses = \"dce\"\n"));
    }

    @Test
    void optimizedProgramBehavesLikeTheOriginalIncludingDivisionByZero() {
        KagayakiIr.Module before = module();
        KagayakiIr.Module after = IrPassManager.standard().run(before).module();
        for (long n = -3; n < 8; n++) {
            assertEquals(IrInterpreter.evaluate(before, "f", n), IrInterpreter.evaluate(after, "f", n));
            long arg = n;
            assertThrows(IrInterpreter.IrExecutionException.class, () -> IrInterpreter.evaluate(after, "g", arg));
        }
        assertEquals(before, KagayakiIr.parse(text(before)));
        assertEquals(after, KagayakiIr.parse(text(after)));
    }

    @Test
    void analysisIsRecomputedOnlyAfterInvalidation() {
        IrAnalysis<Integer> size = new IrAnalysis<>("size", f -> f.blocks().stream()
                .mapToInt(b -> b.instructions().size()).sum());
        IrPassManager manager = new IrPassManager();
        manager.register(reader("read", size));
        for (IrPass pass : IrStandardPasses.all()) {
            manager.register(pass);
        }
        manager.configure(List.of("read", "read", "read"));
        manager.run(module());
        assertEquals(1, manager.computationCount(size, "f"));
        assertEquals(1, manager.computationCount(size, "g"));

        // dce ändert nur f (g enthält keine toten Werte): genau f wird neu berechnet.
        manager.configure(List.of("dce", "read", "dce", "read"));
        KagayakiIr.Module original = module();
        manager.run(original);
        assertEquals(2, manager.computationCount(size, "f"));
        assertEquals(1, manager.computationCount(size, "g"));
    }

    @Test
    void preservedAnalysisSurvivesAChangingPass() {
        IrPassManager manager = IrPassManager.standard();
        KagayakiIr.Function f = module().function("f");
        manager.analyses().get(f, IrStandardPasses.REACHABLE_BLOCKS);
        manager.analyses().get(f, IrStandardPasses.USE_COUNTS);
        manager.configure(List.of("dce"));
        KagayakiIr.Function after = manager.run(new KagayakiIr.Module("opt", "opt.vjava", List.of(f)))
                .module().function("f");
        assertFalse(after.equals(f));
        manager.analyses().get(after, IrStandardPasses.REACHABLE_BLOCKS);
        assertEquals(1, manager.computationCount(IrStandardPasses.REACHABLE_BLOCKS, "f"), "erhalten");
        manager.analyses().get(after, IrStandardPasses.USE_COUNTS);
        assertEquals(2, manager.computationCount(IrStandardPasses.USE_COUNTS, "f"), "invalidiert");
        assertTrue(IrVerifier.verify(new KagayakiIr.Module("opt", "opt.vjava", List.of(after))).isEmpty());
    }

    private static IrPass reader(String name, IrAnalysis<Integer> analysis) {
        return new IrPass() {
            @Override
            public String name() {
                return name;
            }

            @Override
            public KagayakiIr.Function run(KagayakiIr.Function function, IrPassManager.Analyses analyses) {
                analyses.get(function, analysis);
                return function;
            }

            @Override
            public Set<IrAnalysis<?>> preservedAnalyses() {
                return Set.of();
            }
        };
    }
}
