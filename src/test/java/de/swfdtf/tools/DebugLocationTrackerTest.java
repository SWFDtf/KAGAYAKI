package de.swfdtf.tools;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanztest für {@code #5343}: nach Optimierung hat jede Instruktion eine gültige Quellposition. */
class DebugLocationTrackerTest {

    private static Set<KagayakiIr.Anchor> anchors(KagayakiIr.Module module) {
        Set<KagayakiIr.Anchor> out = new HashSet<>();
        for (KagayakiIr.Function f : module.functions()) {
            for (KagayakiIr.Block b : f.blocks()) {
                b.instructions().forEach(in -> out.add(in.anchor()));
                out.add(b.terminator().anchor());
            }
        }
        return out;
    }

    @Test
    void everyInstructionKeepsAValidPositionAfterOptimisation() {
        CompilerPluginHost host = new CompilerPluginHost();
        host.register(new StrengthReductionPlugin());
        int instructions = 0;
        int phis = 0;
        for (int i = 0; i < 1000; i++) {
            KirProgramGenerator.Program p = new KirProgramGenerator(0x5343L + i).generate(i);
            KagayakiIr.Module module = IrLowering.lowerSource(p.module() + ".vjava", p.source());
            KagayakiIr.Module optimized = host.passManager().run(module).module();
            assertEquals(List.of(), DebugLocationTracker.missing(optimized), p.source());
            assertTrue(anchors(module).containsAll(anchors(optimized)), "nur Positionen aus dem Original");
            for (KagayakiIr.Function f : optimized.functions()) {
                for (KagayakiIr.Block b : f.blocks()) {
                    instructions += b.instructions().size();
                    phis += (int) b.instructions().stream()
                            .filter(in -> in.opcode() == KagayakiIr.Opcode.PHI).count();
                }
            }
        }
        assertTrue(instructions > 1000 && phis > 100, instructions + " Instruktionen, " + phis + " Phis");
    }

    @Test
    void passDroppingPositionsIsRepaired() {
        IrPassManager manager = new IrPassManager();
        manager.register(new IrPass() {
            @Override
            public String name() {
                return "strip";
            }

            @Override
            public KagayakiIr.Function run(KagayakiIr.Function f, IrPassManager.Analyses analyses) {
                List<KagayakiIr.Block> blocks = new ArrayList<>();
                for (KagayakiIr.Block b : f.blocks()) {
                    blocks.add(new KagayakiIr.Block(b.id(), b.predecessors(), b.instructions().stream()
                            .map(in -> new KagayakiIr.Instruction(in.result(), in.type(), in.opcode(), in.callee(),
                                    in.operands(), in.incoming(), null)).toList(),
                            new DebugStripped(b.terminator()).get()));
                }
                return new KagayakiIr.Function(f.name(), f.params(), f.returnType(), f.anchor(), blocks);
            }
        });
        manager.configure(List.of("strip"));
        KagayakiIr.Module module = IrLowering.lowerSource("opt.vjava", IrPassManagerTest.SOURCE);
        KagayakiIr.Module result = manager.run(module).module();
        assertEquals(List.of(), DebugLocationTracker.missing(result));
        assertEquals(module, result, "Positionen der Werte und Blöcke werden wiederhergestellt");
        KagayakiIr.Function f = module.function("f");
        assertSame(f, DebugLocationTracker.repair(f, f));
    }

    private record DebugStripped(KagayakiIr.Terminator t) {
        KagayakiIr.Terminator get() {
            return switch (t) {
                case KagayakiIr.Jump j -> new KagayakiIr.Jump(j.target(), null);
                case KagayakiIr.Branch b -> new KagayakiIr.Branch(b.condition(), b.ifTrue(), b.ifFalse(), null);
                case KagayakiIr.Return r -> new KagayakiIr.Return(r.value(), null);
            };
        }
    }

    @Test
    void breakpointOnARemovedLineMovesToTheNextSurvivingLine() {
        KagayakiIr.Module module = IrLowering.lowerSource("opt.vjava", IrPassManagerTest.SOURCE);
        KagayakiIr.Function original = module.function("f");
        KagayakiIr.Function optimized = IrPassManager.standard().run(module).module().function("f");
        // Zeile 4 ("let unused = n * 7") entfällt durch dce, Zeile 5 ("if a > 4") wird gefaltet.
        var moved = DebugLocationTracker.resolveBreakpoint(original, optimized, 4).orElseThrow();
        assertTrue(moved.line() > 4, moved.toString());
        assertEquals(6, DebugLocationTracker.resolveBreakpoint(original, optimized, 6).orElseThrow().line());
        assertTrue(DebugLocationTracker.resolveBreakpoint(original, optimized, 999).isEmpty());
    }
}
