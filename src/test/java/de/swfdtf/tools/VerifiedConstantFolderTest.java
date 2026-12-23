package de.swfdtf.tools;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft die Translation Validation von {@code constfold} ({@code #5406}): der korrekte Pass wird akzeptiert,
 * ein absichtlich fehlerhafter Pass mit Gegenbeispiel abgelehnt.
 */
class VerifiedConstantFolderTest {

    /** Ersetzt jede Subtraktion durch eine Addition und ist damit eine fehlerhafte Optimierung. */
    private static final IrPass BROKEN_PASS = new IrPass() {
        @Override
        public String name() {
            return "broken-fold";
        }

        @Override
        public KagayakiIr.Function run(KagayakiIr.Function f, IrPassManager.Analyses analyses) {
            List<KagayakiIr.Block> blocks = new ArrayList<>();
            for (KagayakiIr.Block b : f.blocks()) {
                List<KagayakiIr.Instruction> instructions = new ArrayList<>();
                for (KagayakiIr.Instruction in : b.instructions()) {
                    instructions.add(in.opcode() == KagayakiIr.Opcode.SUB
                            ? new KagayakiIr.Instruction(in.result(), in.type(), KagayakiIr.Opcode.ADD,
                                    in.callee(), in.operands(), in.incoming(), in.anchor())
                            : in);
                }
                blocks.add(new KagayakiIr.Block(b.id(), b.predecessors(), instructions, b.terminator()));
            }
            return new KagayakiIr.Function(f.name(), f.params(), f.returnType(), f.anchor(), blocks);
        }
    };

    @Test
    void correctConstantFoldingIsAccepted() {
        KagayakiIr.Function f = foldableProgram();
        VerifiedConstantFolder.Verdict verdict = VerifiedConstantFolder.standard().check(f);
        assertTrue(verdict.accepted(), verdict.counterexample());
    }

    @Test
    void deliberatelyWrongOptimizationIsRejectedWithCounterexample() {
        VerifiedConstantFolder.Verdict verdict = new VerifiedConstantFolder(BROKEN_PASS).check(foldableProgram());
        assertFalse(verdict.accepted());
        assertNotNull(verdict.counterexample());
        assertTrue(verdict.counterexample().startsWith("args=["), verdict.counterexample());
    }

    @Test
    void thousandRandomProgramsWithConstantFoldingAreAccepted() {
        VerifiedConstantFolder folder = VerifiedConstantFolder.standard();
        for (long seed = 0; seed < 1000; seed++) {
            VerifiedConstantFolder.Verdict verdict = folder.check(KirRandomPrograms.generate(seed));
            assertTrue(verdict.accepted(), "Seed " + seed + ": " + verdict.counterexample());
        }
    }

    /** {@code f(a, b) = 2 * 3 + a - b}: der Pass faltet {@code 2 * 3} zu {@code 6}. */
    private static KagayakiIr.Function foldableProgram() {
        List<KagayakiIr.Instruction> instructions = List.of(
                new KagayakiIr.Instruction(2, KagayakiIr.Type.INT, KagayakiIr.Opcode.MUL, null,
                        List.of(new KagayakiIr.IntConst(2), new KagayakiIr.IntConst(3)), List.of(), null),
                new KagayakiIr.Instruction(3, KagayakiIr.Type.INT, KagayakiIr.Opcode.ADD, null,
                        List.of(new KagayakiIr.ValueRef(2), new KagayakiIr.ValueRef(0)), List.of(), null),
                new KagayakiIr.Instruction(4, KagayakiIr.Type.INT, KagayakiIr.Opcode.SUB, null,
                        List.of(new KagayakiIr.ValueRef(3), new KagayakiIr.ValueRef(1)), List.of(), null));
        KagayakiIr.Block block = new KagayakiIr.Block(0, List.of(), instructions,
                new KagayakiIr.Return(new KagayakiIr.ValueRef(4), null));
        return new KagayakiIr.Function("f",
                List.of(new KagayakiIr.Param(0, KagayakiIr.Type.INT), new KagayakiIr.Param(1, KagayakiIr.Type.INT)),
                KagayakiIr.Type.INT, null, List.of(block));
    }
}
