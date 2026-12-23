package de.swfdtf.tools;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Erzeugt deterministisch zufällige einblockige KIR-Funktionen mit zwei {@code int}-Parametern für die
 * Differential- und Validierungstests ({@code #5405}, {@code #5406}).
 */
final class KirRandomPrograms {

    private static final KagayakiIr.Opcode[] OPCODES = {
        KagayakiIr.Opcode.ADD, KagayakiIr.Opcode.SUB, KagayakiIr.Opcode.MUL, KagayakiIr.Opcode.NEG
    };

    private KirRandomPrograms() {
    }

    /**
     * Erzeugt eine Funktion {@code f(a, b)} mit 1 bis 8 Instruktionen.
     *
     * @param seed Startwert
     * @return Funktion, deren Rückgabe die letzte Instruktion ist
     */
    static KagayakiIr.Function generate(long seed) {
        Random rnd = new Random(seed);
        List<Integer> available = new ArrayList<>(List.of(0, 1));
        List<KagayakiIr.Instruction> instructions = new ArrayList<>();
        int count = 1 + rnd.nextInt(8);
        int next = 2;
        for (int i = 0; i < count; i++) {
            KagayakiIr.Opcode op = OPCODES[rnd.nextInt(OPCODES.length)];
            int arity = op == KagayakiIr.Opcode.NEG ? 1 : 2;
            List<KagayakiIr.Operand> operands = new ArrayList<>();
            for (int k = 0; k < arity; k++) {
                operands.add(randomOperand(rnd, available));
            }
            instructions.add(new KagayakiIr.Instruction(next, KagayakiIr.Type.INT, op, null, operands,
                    List.of(), null));
            available.add(next);
            next++;
        }
        KagayakiIr.Block block = new KagayakiIr.Block(0, List.of(), instructions,
                new KagayakiIr.Return(new KagayakiIr.ValueRef(next - 1), null));
        return new KagayakiIr.Function("f",
                List.of(new KagayakiIr.Param(0, KagayakiIr.Type.INT), new KagayakiIr.Param(1, KagayakiIr.Type.INT)),
                KagayakiIr.Type.INT, null, List.of(block));
    }

    private static KagayakiIr.Operand randomOperand(Random rnd, List<Integer> available) {
        if (rnd.nextInt(3) == 0) {
            return new KagayakiIr.IntConst(rnd.nextInt(11) - 5);
        }
        return new KagayakiIr.ValueRef(available.get(rnd.nextInt(available.size())));
    }
}
