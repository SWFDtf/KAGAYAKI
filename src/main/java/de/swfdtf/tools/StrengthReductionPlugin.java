package de.swfdtf.tools;

import java.util.ArrayList;
import java.util.List;

/**
 * Beispiel-Plugin zur Compiler-Plugin-API ({@code #5344}): der Pass {@code strength-reduce} ersetzt die
 * Ganzzahlmultiplikation {@code x * 2} durch {@code x + x}.
 */
public final class StrengthReductionPlugin implements CompilerPluginHost.Plugin {

    /** Name des Passes in Pipeline und KIR-Explorer. */
    public static final String PASS = "strength-reduce";

    /** Erzeugt das Plugin. */
    public StrengthReductionPlugin() {
    }

    @Override
    public String id() {
        return "example.strength-reduction";
    }

    @Override
    public void register(CompilerPluginHost.Registry registry) {
        registry.pass(new IrPass() {
            @Override
            public String name() {
                return PASS;
            }

            @Override
            public KagayakiIr.Function run(KagayakiIr.Function function, IrPassManager.Analyses analyses) {
                return reduce(function);
            }
        });
    }

    private static KagayakiIr.Function reduce(KagayakiIr.Function f) {
        List<KagayakiIr.Block> blocks = new ArrayList<>();
        for (KagayakiIr.Block b : f.blocks()) {
            List<KagayakiIr.Instruction> body = b.instructions().stream().map(in -> {
                boolean doubling = in.opcode() == KagayakiIr.Opcode.MUL && in.type() == KagayakiIr.Type.INT
                        && in.operands().get(1).equals(new KagayakiIr.IntConst(2));
                return doubling ? new KagayakiIr.Instruction(in.result(), in.type(), KagayakiIr.Opcode.ADD, null,
                        List.of(in.operands().get(0), in.operands().get(0)), List.of(), in.anchor()) : in;
            }).toList();
            blocks.add(new KagayakiIr.Block(b.id(), b.predecessors(), body, b.terminator()));
        }
        return new KagayakiIr.Function(f.name(), f.params(), f.returnType(), f.anchor(), blocks);
    }
}
