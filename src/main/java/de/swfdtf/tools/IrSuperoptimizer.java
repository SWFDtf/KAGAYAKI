package de.swfdtf.tools;

import de.swfdtf.tools.KagayakiIr.Block;
import de.swfdtf.tools.KagayakiIr.Instruction;
import de.swfdtf.tools.KagayakiIr.IntConst;
import de.swfdtf.tools.KagayakiIr.Opcode;
import de.swfdtf.tools.KagayakiIr.Operand;
import de.swfdtf.tools.KagayakiIr.Return;
import de.swfdtf.tools.KagayakiIr.Type;
import de.swfdtf.tools.KagayakiIr.ValueRef;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.TreeMap;

/**
 * Superoptimierer für kleine KIR-Funktionen ({@code #5407}): sucht für geradlinige Ganzzahlfunktionen
 * ({@code add}, {@code sub}, {@code mul}, {@code neg}) die kürzeste äquivalente Instruktionsfolge.
 *
 * <p>Die Suche zählt Programme mit wachsender Länge auf (iterative Vertiefung), filtert Kandidaten über feste
 * Testvektoren und beweist jeden Treffer durch Vergleich der Polynom-Normalform im Ring {@code Z/2^64}. Gleiche
 * Normalform bedeutet für alle Eingaben gleiche Ergebnisse (auch bei Überlauf). Es wird <b>kein</b> SMT-Solver
 * eingesetzt; Funktionen mit Verzweigungen, Aufrufen, Division oder anderen Typen bleiben unverändert.</p>
 */
public final class IrSuperoptimizer {

    /** Größte gesuchte Programmlänge. */
    public static final int MAX_LENGTH = 4;
    private static final int MAX_PARAMS = 4;
    private static final int MAX_TERMS = 128;
    private static final int VECTORS = 4;
    private static final Opcode[] OPS = {Opcode.ADD, Opcode.SUB, Opcode.MUL};

    private final long nodeBudget;

    /** Erzeugt den Superoptimierer mit einem Budget von zwei Millionen Suchknoten je Funktion. */
    public IrSuperoptimizer() {
        this(2_000_000L);
    }

    /**
     * Erzeugt den Superoptimierer.
     *
     * @param nodeBudget maximale Zahl untersuchter Suchknoten je Funktion
     */
    public IrSuperoptimizer(long nodeBudget) {
        this.nodeBudget = nodeBudget;
    }

    /**
     * Ergebnis für eine Funktion.
     *
     * @param function optimierte (oder unveränderte) Funktion
     * @param before   Instruktionen vorher
     * @param after    Instruktionen nachher
     */
    public record Result(KagayakiIr.Function function, int before, int after) {
        /**
         * Liefert die relative Verkürzung.
         *
         * @return Anteil eingesparter Instruktionen (0 bis 1)
         */
        public double reduction() {
            return before == 0 ? 0.0 : (before - after) / (double) before;
        }
    }

    /**
     * Optimiert alle Funktionen eines Moduls.
     *
     * @param module KIR-Modul
     * @return neues Modul
     */
    public KagayakiIr.Module optimize(KagayakiIr.Module module) {
        Objects.requireNonNull(module, "module");
        List<KagayakiIr.Function> out = new ArrayList<>();
        for (KagayakiIr.Function f : module.functions()) {
            out.add(optimize(f).function());
        }
        return new KagayakiIr.Module(module.name(), module.sourceFile(), out);
    }

    /**
     * Optimiert eine Funktion.
     *
     * @param fn Funktion
     * @return Ergebnis; bei nicht unterstützten Funktionen die Eingabe selbst
     */
    public Result optimize(KagayakiIr.Function fn) {
        int size = fn.blocks().stream().mapToInt(b -> b.instructions().size()).sum();
        Result unchanged = new Result(fn, size, size);
        Poly target = polynomialOf(fn);
        if (target == null) {
            return unchanged;
        }
        Search search = new Search(fn, target);
        for (int length = 0; length < size && length <= MAX_LENGTH; length++) {
            KagayakiIr.Function found = search.run(length);
            if (found != null) {
                return new Result(found, size, length);
            }
        }
        return unchanged;
    }

    /** Polynom über Z/2^64: Exponentenvektor (als Liste) auf Koeffizient, Nullkoeffizienten entfallen. */
    private record Poly(Map<List<Integer>, Long> terms) {

        static Poly constant(long value, int params) {
            Map<List<Integer>, Long> t = new HashMap<>();
            if (value != 0) {
                t.put(exponents(params, -1), value);
            }
            return new Poly(t);
        }

        static Poly variable(int index, int params) {
            return new Poly(Map.of(exponents(params, index), 1L));
        }

        private static List<Integer> exponents(int params, int index) {
            Integer[] e = new Integer[params];
            Arrays.fill(e, 0);
            if (index >= 0) {
                e[index] = 1;
            }
            return List.of(e);
        }

        static Poly apply(Opcode op, Poly a, Poly b) {
            Map<List<Integer>, Long> t = new HashMap<>();
            if (op == Opcode.MUL) {
                for (Map.Entry<List<Integer>, Long> x : a.terms.entrySet()) {
                    for (Map.Entry<List<Integer>, Long> y : b.terms.entrySet()) {
                        List<Integer> e = new ArrayList<>(x.getKey());
                        for (int i = 0; i < e.size(); i++) {
                            e.set(i, e.get(i) + y.getKey().get(i));
                        }
                        t.merge(List.copyOf(e), x.getValue() * y.getValue(), Long::sum);
                        if (t.size() > MAX_TERMS) {
                            return null;
                        }
                    }
                }
            } else {
                t.putAll(a.terms);
                long sign = op == Opcode.SUB ? -1 : 1;
                b.terms.forEach((k, v) -> t.merge(k, sign * v, Long::sum));
            }
            t.values().removeIf(v -> v == 0);
            return t.size() > MAX_TERMS ? null : new Poly(t);
        }
    }

    private static Poly polynomialOf(KagayakiIr.Function fn) {
        if (fn.blocks().size() != 1 || fn.returnType() != Type.INT || fn.params().size() > MAX_PARAMS
                || fn.params().stream().anyMatch(p -> p.type() != Type.INT)) {
            return null;
        }
        Block block = fn.blocks().get(0);
        if (!(block.terminator() instanceof Return ret) || ret.value() == null) {
            return null;
        }
        int n = fn.params().size();
        Map<Integer, Poly> values = new HashMap<>();
        for (int i = 0; i < n; i++) {
            values.put(fn.params().get(i).id(), Poly.variable(i, n));
        }
        for (Instruction in : block.instructions()) {
            List<Poly> args = new ArrayList<>();
            for (Operand o : in.operands()) {
                args.add(operandPoly(o, values, n));
            }
            if (in.type() != Type.INT || args.contains(null)) {
                return null;
            }
            Poly r = switch (in.opcode()) {
                case ADD, SUB, MUL -> Poly.apply(in.opcode(), args.get(0), args.get(1));
                case NEG -> Poly.apply(Opcode.SUB, Poly.constant(0, n), args.get(0));
                default -> null;
            };
            if (r == null) {
                return null;
            }
            values.put(in.result(), r);
        }
        return operandPoly(ret.value(), values, n);
    }

    private static Poly operandPoly(Operand o, Map<Integer, Poly> values, int params) {
        if (o instanceof ValueRef ref) {
            return values.get(ref.id());
        }
        return o instanceof IntConst c ? Poly.constant(c.value(), params) : null;
    }

    /** Aufzählende Suche über Programme fester Länge. */
    private final class Search {
        private final KagayakiIr.Function source;
        private final Poly target;
        private final int params;
        private final List<Operand> operands = new ArrayList<>();
        private final List<long[]> samples = new ArrayList<>();
        private final List<Poly> polys = new ArrayList<>();
        private final Map<Long, List<Integer>> byHash = new HashMap<>();
        private final List<Instruction> program = new ArrayList<>();
        private final long[] wanted = new long[VECTORS];
        private final int firstFree;
        private long nodes;

        Search(KagayakiIr.Function source, Poly target) {
            this.source = source;
            this.target = target;
            this.params = source.params().size();
            this.firstFree = source.params().stream().mapToInt(KagayakiIr.Param::id).max().orElse(-1) + 1;
            SplittableRandom random = new SplittableRandom(0x5407);
            long[][] inputs = new long[params][VECTORS];
            for (long[] row : inputs) {
                Arrays.setAll(row, i -> random.nextLong());
            }
            for (int i = 0; i < params; i++) {
                add(new ValueRef(source.params().get(i).id()), inputs[i], Poly.variable(i, params));
            }
            Set<Long> constants = new LinkedHashSet<>(List.of(0L, 1L, 2L, -1L));
            new TreeMap<>(indexed(target)).values().forEach(constants::add);
            for (long c : constants) {
                long[] v = new long[VECTORS];
                Arrays.fill(v, c);
                add(new IntConst(c), v, Poly.constant(c, params));
            }
            for (Map.Entry<List<Integer>, Long> term : target.terms().entrySet()) {
                for (int k = 0; k < VECTORS; k++) {
                    long product = term.getValue();
                    for (int i = 0; i < params; i++) {
                        for (int e = 0; e < term.getKey().get(i); e++) {
                            product *= inputs[i][k];
                        }
                    }
                    wanted[k] += product;
                }
            }
        }

        private Map<String, Long> indexed(Poly p) {
            Map<String, Long> out = new HashMap<>();
            p.terms().forEach((k, v) -> out.put(k.toString(), v));
            return out;
        }

        private void add(Operand operand, long[] sample, Poly poly) {
            byHash.computeIfAbsent(Arrays.hashCode(sample) + 0L, k -> new ArrayList<>()).add(operands.size());
            operands.add(operand);
            samples.add(sample);
            polys.add(poly);
        }

        private void removeLast() {
            int last = operands.size() - 1;
            List<Integer> bucket = byHash.get(Arrays.hashCode(samples.get(last)) + 0L);
            bucket.remove(bucket.size() - 1);
            operands.remove(last);
            samples.remove(last);
            polys.remove(last);
        }

        KagayakiIr.Function run(int length) {
            nodes = 0;
            if (length == 0) {
                for (int i = 0; i < operands.size(); i++) {
                    if (polys.get(i).equals(target)) {
                        return build(operands.get(i));
                    }
                }
                return null;
            }
            return extend(length);
        }

        private KagayakiIr.Function extend(int remaining) {
            int count = operands.size();
            for (int a = 0; a < count; a++) {
                for (int b = 0; b < count; b++) {
                    for (Opcode op : OPS) {
                        if (op != Opcode.SUB && b < a) {
                            continue;
                        }
                        if (++nodes > nodeBudget) {
                            return null;
                        }
                        long[] value = combine(op, samples.get(a), samples.get(b));
                        boolean hit = remaining == 1 && Arrays.equals(value, wanted);
                        if (remaining == 1 && !hit || !hit && known(value)) {
                            continue;
                        }
                        Poly poly = Poly.apply(op, polys.get(a), polys.get(b));
                        if (poly == null || hit && !poly.equals(target)) {
                            continue;
                        }
                        int id = firstFree + program.size();
                        program.add(new Instruction(id, Type.INT, op, null,
                                List.of(operands.get(a), operands.get(b)), List.of(), null));
                        KagayakiIr.Function found;
                        if (hit) {
                            found = build(new ValueRef(id));
                        } else {
                            add(new ValueRef(id), value, poly);
                            found = extend(remaining - 1);
                            removeLast();
                        }
                        program.remove(program.size() - 1);
                        if (found != null) {
                            return found;
                        }
                    }
                }
            }
            return null;
        }

        private boolean known(long[] value) {
            for (int i : byHash.getOrDefault(Arrays.hashCode(value) + 0L, List.of())) {
                if (Arrays.equals(samples.get(i), value)) {
                    return true;
                }
            }
            return false;
        }

        private long[] combine(Opcode op, long[] x, long[] y) {
            long[] r = new long[VECTORS];
            for (int i = 0; i < VECTORS; i++) {
                r[i] = op == Opcode.ADD ? x[i] + y[i] : op == Opcode.SUB ? x[i] - y[i] : x[i] * y[i];
            }
            return r;
        }

        private KagayakiIr.Function build(Operand result) {
            Block old = source.blocks().get(0);
            Block block = new Block(old.id(), old.predecessors(), program,
                    new Return(result, old.terminator().anchor()));
            return new KagayakiIr.Function(source.name(), source.params(), source.returnType(), source.anchor(),
                    List.of(block));
        }
    }
}
