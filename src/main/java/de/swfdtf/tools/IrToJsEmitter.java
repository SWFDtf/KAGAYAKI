package de.swfdtf.tools;

import de.swfdtf.tools.KagayakiIr.Block;
import de.swfdtf.tools.KagayakiIr.BoolConst;
import de.swfdtf.tools.KagayakiIr.Branch;
import de.swfdtf.tools.KagayakiIr.FloatConst;
import de.swfdtf.tools.KagayakiIr.Instruction;
import de.swfdtf.tools.KagayakiIr.IntConst;
import de.swfdtf.tools.KagayakiIr.Jump;
import de.swfdtf.tools.KagayakiIr.Operand;
import de.swfdtf.tools.KagayakiIr.PhiInput;
import de.swfdtf.tools.KagayakiIr.Return;
import de.swfdtf.tools.KagayakiIr.Type;
import de.swfdtf.tools.KagayakiIr.ValueRef;

import java.util.ArrayList;
import java.util.List;

/**
 * KIR-Backend für JavaScript ({@code #5340}).
 *
 * <p>Erzeugt eine Fabrik {@code function createModule(host)}, die ein Objekt mit allen Modulfunktionen und dem
 * Array {@code trace} liefert. Semantik wie {@link IrInterpreter}: {@code int} ist ein {@code BigInt} mit
 * 64-Bit-Überlauf, {@code float} eine {@code number}, {@code bool} ein {@code boolean}; Ganzzahldivision durch
 * null wirft. Unbekannte Builtins rufen {@code host.name(..)} auf. Die Coroutinen-Builtins {@code frame} und
 * {@code sleep} werden nicht unterstützt.</p>
 */
public final class IrToJsEmitter {

    private static final String PRELUDE = """
              "use strict";
              const trace = [];
              const i64 = (v) => BigInt.asIntN(64, v);
              const div = (a, b) => { if (b === 0n) throw new Error("Division durch null"); return i64(a / b); };
              const rem = (a, b) => { if (b === 0n) throw new Error("Rest durch null"); return i64(a % b); };
              const toInt = (x) => x !== x ? 0n
                  : x >= 9223372036854775807 ? 9223372036854775807n
                  : x <= -9223372036854775808 ? -9223372036854775808n : BigInt(Math.trunc(x));
            """;

    private IrToJsEmitter() {
    }

    /**
     * Übersetzt ein Modul.
     *
     * @param module verifiziertes KIR-Modul
     * @return JavaScript-Quelltext mit der Fabrik {@code createModule}
     * @throws UnsupportedOperationException bei {@code frame}/{@code sleep}
     */
    public static String emit(KagayakiIr.Module module) {
        StringBuilder sb = new StringBuilder("function createModule(host) {\n").append(PRELUDE);
        for (KagayakiIr.Function f : module.functions()) {
            function(sb, f);
        }
        sb.append("  return { trace");
        for (KagayakiIr.Function f : module.functions()) {
            sb.append(", \"").append(f.name()).append("\": f_").append(f.name());
        }
        return sb.append(" };\n}\n").toString();
    }

    private static void function(StringBuilder sb, KagayakiIr.Function f) {
        sb.append("  function f_").append(f.name()).append('(');
        List<Integer> params = new ArrayList<>();
        for (int i = 0; i < f.params().size(); i++) {
            params.add(f.params().get(i).id());
            sb.append(i > 0 ? ", v" : "v").append(f.params().get(i).id());
        }
        sb.append(") {\n    let bb = ").append(f.blocks().get(0).id()).append(";\n");
        for (Block b : f.blocks()) {
            for (Instruction in : b.instructions()) {
                if (in.type() != Type.VOID && !params.contains(in.result())) {
                    sb.append("    let v").append(in.result()).append(";\n");
                }
            }
        }
        sb.append("    for (;;) switch (bb) {\n");
        for (Block b : f.blocks()) {
            sb.append("      case ").append(b.id()).append(": {\n");
            for (Instruction in : b.instructions()) {
                if (in.opcode() != KagayakiIr.Opcode.PHI) {
                    sb.append("        ");
                    if (in.type() != Type.VOID) {
                        sb.append('v').append(in.result()).append(" = ");
                    }
                    sb.append(expression(f, in)).append(";\n");
                }
            }
            switch (b.terminator()) {
                case Jump j -> sb.append("        ").append(edge(f, b.id(), j.target())).append('\n');
                case Branch br -> sb.append("        if (").append(operand(br.condition())).append(") { ")
                        .append(edge(f, b.id(), br.ifTrue())).append(" } else { ")
                        .append(edge(f, b.id(), br.ifFalse())).append(" }\n        break;\n");
                case Return r -> sb.append("        return").append(r.value() == null ? "" : " " + operand(r.value()))
                        .append(";\n");
            }
            sb.append("      }\n");
        }
        sb.append("      default: throw new Error(\"Unbekannter Block \" + bb);\n    }\n  }\n");
    }

    /** Phi-Kopien (parallel) und Blockwechsel; bei einem Sprung schließt {@code break} den Fall ab. */
    private static String edge(KagayakiIr.Function f, int from, int to) {
        List<String> targets = new ArrayList<>();
        List<String> sources = new ArrayList<>();
        for (Block b : f.blocks()) {
            if (b.id() == to) {
                for (Instruction in : b.instructions()) {
                    for (PhiInput pi : in.incoming()) {
                        if (pi.block() == from) {
                            targets.add("v" + in.result());
                            sources.add(operand(pi.value()));
                            break;
                        }
                    }
                }
            }
        }
        String copy = targets.isEmpty() ? ""
                : "[" + String.join(", ", targets) + "] = [" + String.join(", ", sources) + "]; ";
        boolean jump = f.blocks().stream().anyMatch(b -> b.id() == from && b.terminator() instanceof Jump);
        return copy + "bb = " + to + ";" + (jump ? " break;" : "");
    }

    private static String expression(KagayakiIr.Function f, Instruction in) {
        List<String> a = in.operands().stream().map(IrToJsEmitter::operand).toList();
        boolean isInt = in.type() == Type.INT;
        return switch (in.opcode()) {
            case ADD -> isInt ? "i64(" + a.get(0) + " + " + a.get(1) + ")" : a.get(0) + " + " + a.get(1);
            case SUB -> isInt ? "i64(" + a.get(0) + " - " + a.get(1) + ")" : a.get(0) + " - " + a.get(1);
            case MUL -> isInt ? "i64(" + a.get(0) + " * " + a.get(1) + ")" : a.get(0) + " * " + a.get(1);
            case DIV -> isInt ? "div(" + a.get(0) + ", " + a.get(1) + ")" : a.get(0) + " / " + a.get(1);
            case REM -> isInt ? "rem(" + a.get(0) + ", " + a.get(1) + ")" : a.get(0) + " % " + a.get(1);
            case CMP_EQ -> a.get(0) + " === " + a.get(1);
            case CMP_NE -> a.get(0) + " !== " + a.get(1);
            case CMP_LT -> a.get(0) + " < " + a.get(1);
            case CMP_LE -> a.get(0) + " <= " + a.get(1);
            case CMP_GT -> a.get(0) + " > " + a.get(1);
            case CMP_GE -> a.get(0) + " >= " + a.get(1);
            case NEG -> isInt ? "i64(-" + a.get(0) + ")" : "-" + a.get(0);
            case NOT -> "!" + a.get(0);
            case CALL -> "f_" + in.callee() + "(" + String.join(", ", a) + ")";
            case BUILTIN -> builtin(f, in, a);
            case PHI -> throw new IllegalStateException("Phi wird an den Kanten kopiert");
        };
    }

    private static String builtin(KagayakiIr.Function f, Instruction in, List<String> a) {
        return switch (in.callee()) {
            case "toFloat" -> "Number(" + a.get(0) + ")";
            case "toInt" -> "toInt(" + a.get(0) + ")";
            case "sqrt" -> "Math.sqrt(" + a.get(0) + ")";
            case "trace" -> "trace.push(" + a.get(0) + ")";
            case "frame", "sleep" -> throw new UnsupportedOperationException(
                    "Coroutinen-Builtin '" + in.callee() + "' in '" + f.name() + "' wird nicht unterstützt");
            default -> "host." + in.callee() + "(" + String.join(", ", a) + ")";
        };
    }

    private static String operand(Operand o) {
        return switch (o) {
            case ValueRef v -> "v" + v.id();
            // Klammern, damit ein vorangestelltes Minus nicht "--" ergibt.
            case IntConst c -> "(" + c.value() + "n)";
            case FloatConst c -> "(" + c.value() + ")";
            case BoolConst c -> Boolean.toString(c.value());
        };
    }
}
