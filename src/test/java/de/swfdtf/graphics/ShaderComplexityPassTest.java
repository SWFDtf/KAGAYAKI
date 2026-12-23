package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link ShaderComplexityPass} (#1581) auf synthetischen SPIR-V-Wortströmen. */
class ShaderComplexityPassTest {

    private static final int OP_FUNCTION = 54;
    private static final int OP_FUNCTION_END = 56;
    private static final int OP_FADD = 129;
    private static final int OP_BRANCH_CONDITIONAL = 250;
    private static final int MAGIC = 0x07230203;

    /** Akzeptanz #1581: mehr als 64 ALU-Ops markieren die Funktion rot, 64 selbst nicht. */
    @Test
    void functionAboveSixtyFourAluOpsIsMarkedRedAndExactlySixtyFourIsNot() {
        List<Integer> words = header();
        function(words, 65, 0);
        function(words, 64, 0);
        List<ShaderComplexityPass.FunctionCost> costs = ShaderComplexityPass.analyze(toArray(words));
        assertEquals(2, costs.size());
        assertEquals(65, costs.get(0).aluOps());
        assertTrue(costs.get(0).overBudget());
        assertEquals(0xFFFF0000, ShaderComplexityPass.overlayArgb(costs.get(0)));
        assertEquals(64, costs.get(1).aluOps());
        assertFalse(costs.get(1).overBudget());
        assertEquals(0, ShaderComplexityPass.overlayArgb(costs.get(1)));
    }

    /** Verzweigungen werden getrennt von den ALU-Operationen gezählt. */
    @Test
    void branchesAreCountedSeparately() {
        List<Integer> words = header();
        function(words, 10, 1);
        List<ShaderComplexityPass.FunctionCost> costs = ShaderComplexityPass.analyze(toArray(words));
        assertEquals(10, costs.get(0).aluOps());
        assertEquals(1, costs.get(0).branches());
    }

    /** Kein SPIR-V-Modul wird abgelehnt. */
    @Test
    void nonSpirvInputIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> ShaderComplexityPass.analyze(new int[] {1, 2, 3, 4, 5}));
    }

    private static List<Integer> header() {
        List<Integer> words = new ArrayList<>();
        words.add(MAGIC);
        words.add(0x00010000);
        words.add(0);
        words.add(100);
        words.add(0);
        return words;
    }

    private static void function(List<Integer> words, int adds, int branches) {
        inst(words, OP_FUNCTION, 1, 2, 0, 3);
        for (int i = 0; i < adds; i++) {
            inst(words, OP_FADD, 1, 10 + i, 11, 12);
        }
        for (int i = 0; i < branches; i++) {
            inst(words, OP_BRANCH_CONDITIONAL, 20, 21, 22);
        }
        inst(words, OP_FUNCTION_END);
    }

    private static void inst(List<Integer> words, int opcode, int... operands) {
        words.add(((operands.length + 1) << 16) | opcode);
        for (int o : operands) {
            words.add(o);
        }
    }

    private static int[] toArray(List<Integer> words) {
        return words.stream().mapToInt(Integer::intValue).toArray();
    }
}
