package de.swfdtf.tools;

import java.util.HashMap;
import java.util.Map;

/**
 * Referenzsemantik für eine Teilmenge von KIR ({@code #5405}). Die Auswertung ist eine unabhängige
 * Groß-Schritt-Umgebung über ganzzahlige SSA-Werte und dient als Vergleichsinstanz zum {@link IrInterpreter}.
 * Unterstützt werden einblockige
 * Funktionen mit {@code int}-Parametern, den Opcodes {@code add}, {@code sub}, {@code mul}, {@code neg} sowie
 * {@code return}. Eine formale Beweisumgebung in K oder Lean ist damit nicht enthalten.
 */
public final class KirReferenceSemantics {

    private KirReferenceSemantics() {
    }

    /**
     * Wertet eine unterstützte Funktion mit ganzzahligen Argumenten aus.
     *
     * @param function Funktion mit einem Block
     * @param args     Argumente in Parameterreihenfolge
     * @return Rückgabewert
     * @throws IllegalArgumentException bei nicht unterstützten Konstrukten oder falscher Argumentzahl
     */
    public static long evaluate(KagayakiIr.Function function, long... args) {
        if (function.blocks().size() != 1) {
            throw new IllegalArgumentException("nur einblockige Funktionen werden unterstützt");
        }
        if (args.length != function.params().size()) {
            throw new IllegalArgumentException("falsche Argumentzahl für " + function.name());
        }
        Map<Integer, Long> env = new HashMap<>();
        for (int i = 0; i < args.length; i++) {
            env.put(function.params().get(i).id(), args[i]);
        }
        KagayakiIr.Block block = function.blocks().get(0);
        for (KagayakiIr.Instruction in : block.instructions()) {
            env.put(in.result(), step(in, env));
        }
        if (!(block.terminator() instanceof KagayakiIr.Return ret) || ret.value() == null) {
            throw new IllegalArgumentException("nur return mit Wert wird unterstützt");
        }
        return operand(ret.value(), env);
    }

    private static long step(KagayakiIr.Instruction in, Map<Integer, Long> env) {
        return switch (in.opcode()) {
            case ADD -> operand(in.operands().get(0), env) + operand(in.operands().get(1), env);
            case SUB -> operand(in.operands().get(0), env) - operand(in.operands().get(1), env);
            case MUL -> operand(in.operands().get(0), env) * operand(in.operands().get(1), env);
            case NEG -> -operand(in.operands().get(0), env);
            default -> throw new IllegalArgumentException("nicht unterstützter Opcode " + in.opcode().mnemonic());
        };
    }

    private static long operand(KagayakiIr.Operand op, Map<Integer, Long> env) {
        if (op instanceof KagayakiIr.IntConst c) {
            return c.value();
        }
        if (op instanceof KagayakiIr.ValueRef ref && env.containsKey(ref.id())) {
            return env.get(ref.id());
        }
        throw new IllegalArgumentException("unbekannter oder nicht ganzzahliger Operand " + op);
    }
}
