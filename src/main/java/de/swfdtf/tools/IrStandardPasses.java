package de.swfdtf.tools;

import de.swfdtf.tools.KagayakiIr.Block;
import de.swfdtf.tools.KagayakiIr.BoolConst;
import de.swfdtf.tools.KagayakiIr.Branch;
import de.swfdtf.tools.KagayakiIr.FloatConst;
import de.swfdtf.tools.KagayakiIr.Function;
import de.swfdtf.tools.KagayakiIr.Instruction;
import de.swfdtf.tools.KagayakiIr.IntConst;
import de.swfdtf.tools.KagayakiIr.Jump;
import de.swfdtf.tools.KagayakiIr.Opcode;
import de.swfdtf.tools.KagayakiIr.Operand;
import de.swfdtf.tools.KagayakiIr.PhiInput;
import de.swfdtf.tools.KagayakiIr.Return;
import de.swfdtf.tools.KagayakiIr.Terminator;
import de.swfdtf.tools.KagayakiIr.ValueRef;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Standard-Passes und -Analysen für den {@link IrPassManager} ({@code #5304}): Konstantenfaltung
 * ({@code constfold}), Entfernen toter Kanten und Blöcke ({@code simplifycfg}) und Entfernen toter Instruktionen
 * ({@code dce}).
 */
public final class IrStandardPasses {

    /** Vom Eintrittsblock erreichbare Block-IDs. */
    public static final IrAnalysis<Set<Integer>> REACHABLE_BLOCKS =
            new IrAnalysis<>("reachable-blocks", IrStandardPasses::reachable);

    /** Anzahl der Verwendungen je SSA-Wert. */
    public static final IrAnalysis<Map<Integer, Integer>> USE_COUNTS =
            new IrAnalysis<>("use-counts", IrStandardPasses::useCounts);

    private IrStandardPasses() {
    }

    /**
     * Liefert die Standard-Passes in sinnvoller Reihenfolge.
     *
     * @return {@code constfold}, {@code simplifycfg}, {@code dce}
     */
    public static List<IrPass> all() {
        return List.of(pass("constfold", (f, a) -> foldConstants(f), Set.of(REACHABLE_BLOCKS)),
                pass("simplifycfg", IrStandardPasses::simplifyCfg, Set.of()),
                pass("dce", IrStandardPasses::eliminateDeadCode, Set.of(REACHABLE_BLOCKS)));
    }

    private static IrPass pass(String name,
            java.util.function.BiFunction<Function, IrPassManager.Analyses, Function> body,
            Set<IrAnalysis<?>> preserved) {
        return new IrPass() {
            @Override
            public String name() {
                return name;
            }

            @Override
            public Function run(Function function, IrPassManager.Analyses analyses) {
                return body.apply(function, analyses);
            }

            @Override
            public Set<IrAnalysis<?>> preservedAnalyses() {
                return preserved;
            }
        };
    }

    // ---- Analysen -------------------------------------------------------------------------------------------

    private static Set<Integer> reachable(Function f) {
        Map<Integer, Block> byId = new HashMap<>();
        f.blocks().forEach(b -> byId.put(b.id(), b));
        Set<Integer> seen = new HashSet<>();
        Deque<Integer> work = new ArrayDeque<>();
        seen.add(f.blocks().get(0).id());
        work.add(f.blocks().get(0).id());
        while (!work.isEmpty()) {
            for (int next : byId.get(work.poll()).terminator().successors()) {
                if (seen.add(next)) {
                    work.add(next);
                }
            }
        }
        return Set.copyOf(seen);
    }

    private static Map<Integer, Integer> useCounts(Function f) {
        Map<Integer, Integer> uses = new HashMap<>();
        for (Block b : f.blocks()) {
            for (Instruction in : b.instructions()) {
                in.operands().forEach(o -> count(uses, o));
                in.incoming().forEach(p -> count(uses, p.value()));
            }
            if (b.terminator() instanceof Branch br) {
                count(uses, br.condition());
            } else if (b.terminator() instanceof Return r && r.value() != null) {
                count(uses, r.value());
            }
        }
        return Map.copyOf(uses);
    }

    private static void count(Map<Integer, Integer> uses, Operand operand) {
        if (operand instanceof ValueRef ref) {
            uses.merge(ref.id(), 1, Integer::sum);
        }
    }

    // ---- constfold ------------------------------------------------------------------------------------------

    private static Function foldConstants(Function f) {
        Map<Integer, Operand> replaced = new HashMap<>();
        boolean changed = true;
        while (changed) {
            changed = false;
            for (Block b : f.blocks()) {
                for (Instruction in : b.instructions()) {
                    if (replaced.containsKey(in.result())) {
                        continue;
                    }
                    Operand value = in.opcode() == Opcode.PHI ? trivialPhi(in, replaced) : evaluate(in, replaced);
                    if (value != null) {
                        replaced.put(in.result(), value);
                        changed = true;
                    }
                }
            }
        }
        if (replaced.isEmpty()) {
            return f;
        }
        List<Block> blocks = new ArrayList<>();
        for (Block b : f.blocks()) {
            List<Instruction> body = new ArrayList<>();
            for (Instruction in : b.instructions()) {
                if (replaced.containsKey(in.result())) {
                    continue;
                }
                List<Operand> ops = in.operands().stream().map(o -> resolve(o, replaced)).toList();
                List<PhiInput> incoming = in.incoming().stream()
                        .map(p -> new PhiInput(p.block(), resolve(p.value(), replaced))).toList();
                body.add(new Instruction(in.result(), in.type(), in.opcode(), in.callee(), ops, incoming,
                        in.anchor()));
            }
            Terminator t = b.terminator();
            if (t instanceof Branch br) {
                t = new Branch(resolve(br.condition(), replaced), br.ifTrue(), br.ifFalse(), br.anchor());
            } else if (t instanceof Return r && r.value() != null) {
                t = new Return(resolve(r.value(), replaced), r.anchor());
            }
            blocks.add(new Block(b.id(), b.predecessors(), body, t));
        }
        return new Function(f.name(), f.params(), f.returnType(), f.anchor(), blocks);
    }

    private static Operand resolve(Operand o, Map<Integer, Operand> replaced) {
        Operand current = o;
        while (current instanceof ValueRef ref && replaced.containsKey(ref.id())) {
            current = replaced.get(ref.id());
        }
        return current;
    }

    private static Operand trivialPhi(Instruction phi, Map<Integer, Operand> replaced) {
        Operand only = null;
        for (PhiInput input : phi.incoming()) {
            Operand value = resolve(input.value(), replaced);
            if (value instanceof ValueRef ref && ref.id() == phi.result()) {
                continue;
            }
            if (only != null && !only.equals(value)) {
                return null;
            }
            only = value;
        }
        return only;
    }

    private static Operand evaluate(Instruction in, Map<Integer, Operand> replaced) {
        if (in.opcode().arity() < 1) {
            return null;
        }
        Operand a = resolve(in.operands().get(0), replaced);
        if (in.opcode().arity() == 1) {
            if (in.opcode() == Opcode.NOT && a instanceof BoolConst b) {
                return new BoolConst(!b.value());
            }
            if (in.opcode() == Opcode.NEG && a instanceof IntConst i) {
                return new IntConst(-i.value());
            }
            return in.opcode() == Opcode.NEG && a instanceof FloatConst d ? finite(-d.value()) : null;
        }
        Operand b = resolve(in.operands().get(1), replaced);
        if (a instanceof IntConst x && b instanceof IntConst y) {
            return evaluateInt(in.opcode(), x.value(), y.value());
        }
        if (a instanceof FloatConst x && b instanceof FloatConst y) {
            return evaluateFloat(in.opcode(), x.value(), y.value());
        }
        if (a instanceof BoolConst x && b instanceof BoolConst y) {
            return switch (in.opcode()) {
                case CMP_EQ -> new BoolConst(x.value() == y.value());
                case CMP_NE -> new BoolConst(x.value() != y.value());
                default -> null;
            };
        }
        return null;
    }

    private static Operand evaluateInt(Opcode op, long x, long y) {
        return switch (op) {
            case ADD -> new IntConst(x + y);
            case SUB -> new IntConst(x - y);
            case MUL -> new IntConst(x * y);
            // Division durch null bleibt stehen, damit der Laufzeitfehler erhalten bleibt.
            case DIV -> y == 0 ? null : new IntConst(x / y);
            case REM -> y == 0 ? null : new IntConst(x % y);
            case CMP_EQ -> new BoolConst(x == y);
            case CMP_NE -> new BoolConst(x != y);
            case CMP_LT -> new BoolConst(x < y);
            case CMP_LE -> new BoolConst(x <= y);
            case CMP_GT -> new BoolConst(x > y);
            case CMP_GE -> new BoolConst(x >= y);
            default -> null;
        };
    }

    private static Operand evaluateFloat(Opcode op, double x, double y) {
        return switch (op) {
            case ADD -> finite(x + y);
            case SUB -> finite(x - y);
            case MUL -> finite(x * y);
            case DIV -> finite(x / y);
            case REM -> finite(x % y);
            case CMP_EQ -> new BoolConst(x == y);
            case CMP_NE -> new BoolConst(x != y);
            case CMP_LT -> new BoolConst(x < y);
            case CMP_LE -> new BoolConst(x <= y);
            case CMP_GT -> new BoolConst(x > y);
            case CMP_GE -> new BoolConst(x >= y);
            default -> null;
        };
    }

    private static Operand finite(double value) {
        return Double.isFinite(value) ? new FloatConst(value) : null;
    }

    // ---- simplifycfg ----------------------------------------------------------------------------------------

    private static Function simplifyCfg(Function f, IrPassManager.Analyses analyses) {
        List<Block> folded = new ArrayList<>();
        boolean branchFolded = false;
        for (Block b : f.blocks()) {
            if (b.terminator() instanceof Branch br && br.condition() instanceof BoolConst c) {
                branchFolded = true;
                folded.add(new Block(b.id(), b.predecessors(), b.instructions(),
                        new Jump(c.value() ? br.ifTrue() : br.ifFalse(), br.anchor())));
            } else {
                folded.add(b);
            }
        }
        if (!branchFolded && analyses.get(f, REACHABLE_BLOCKS).size() == f.blocks().size()) {
            return f;
        }
        Set<Integer> live = reachable(new Function(f.name(), f.params(), f.returnType(), f.anchor(), folded));
        Map<Integer, List<Integer>> edges = new HashMap<>();
        for (Block b : folded) {
            if (live.contains(b.id())) {
                for (int target : b.terminator().successors()) {
                    edges.computeIfAbsent(target, k -> new ArrayList<>()).add(b.id());
                }
            }
        }
        List<Block> blocks = new ArrayList<>();
        for (Block b : folded) {
            if (!live.contains(b.id())) {
                continue;
            }
            List<Integer> preds = keepEdges(b.predecessors(), edges.getOrDefault(b.id(), List.of()),
                    java.util.function.Function.identity());
            List<Instruction> body = new ArrayList<>();
            for (Instruction in : b.instructions()) {
                body.add(in.opcode() != Opcode.PHI ? in
                        : new Instruction(in.result(), in.type(), in.opcode(), in.callee(), in.operands(),
                                keepEdges(in.incoming(), edges.getOrDefault(b.id(), List.of()), PhiInput::block),
                                in.anchor()));
            }
            blocks.add(new Block(b.id(), preds, body, b.terminator()));
        }
        return new Function(f.name(), f.params(), f.returnType(), f.anchor(), blocks);
    }

    private static <T> List<T> keepEdges(List<T> items, List<Integer> actual,
            java.util.function.Function<T, Integer> block) {
        List<Integer> remaining = new ArrayList<>(actual);
        return items.stream().filter(item -> remaining.remove(block.apply(item))).toList();
    }

    // ---- dce ------------------------------------------------------------------------------------------------

    private static Function eliminateDeadCode(Function f, IrPassManager.Analyses analyses) {
        Map<Integer, Integer> uses = new HashMap<>(analyses.get(f, USE_COUNTS));
        Map<Integer, Instruction> definitions = new HashMap<>();
        f.blocks().forEach(b -> b.instructions().forEach(in -> definitions.put(in.result(), in)));
        Deque<Instruction> work = new ArrayDeque<>();
        definitions.values().stream().filter(in -> !uses.containsKey(in.result())).forEach(work::add);
        Set<Integer> dead = new HashSet<>();
        while (!work.isEmpty()) {
            Instruction in = work.poll();
            if (hasSideEffect(in) || !dead.add(in.result())) {
                continue;
            }
            List<Operand> operands = new ArrayList<>(in.operands());
            in.incoming().forEach(p -> operands.add(p.value()));
            for (Operand o : operands) {
                if (o instanceof ValueRef ref && uses.merge(ref.id(), -1, Integer::sum) == 0
                        && definitions.containsKey(ref.id())) {
                    work.add(definitions.get(ref.id()));
                }
            }
        }
        if (dead.isEmpty()) {
            return f;
        }
        List<Block> blocks = f.blocks().stream()
                .map(b -> new Block(b.id(), b.predecessors(),
                        b.instructions().stream().filter(in -> !dead.contains(in.result())).toList(),
                        b.terminator()))
                .toList();
        return new Function(f.name(), f.params(), f.returnType(), f.anchor(), blocks);
    }

    private static boolean hasSideEffect(Instruction in) {
        return switch (in.opcode()) {
            case CALL, BUILTIN -> true;
            // Ganzzahldivision kann abbrechen, außer der Divisor ist eine Konstante ungleich null.
            case DIV, REM -> in.type() == KagayakiIr.Type.INT
                    && !(in.operands().get(1) instanceof IntConst c && c.value() != 0);
            default -> false;
        };
    }
}
