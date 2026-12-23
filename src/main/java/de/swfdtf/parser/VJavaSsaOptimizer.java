package de.swfdtf.parser;

import de.swfdtf.parser.VJavaSsaIr.Block;
import de.swfdtf.parser.VJavaSsaIr.Function;
import de.swfdtf.parser.VJavaSsaIr.TerminatorKind;
import de.swfdtf.parser.VJavaSsaIr.Value;
import de.swfdtf.parser.VJavaSsaIr.ValueKind;
import de.swfdtf.parser.VJavaSsaIr.ValueType;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Optimierungspipeline auf der SSA-IR ({@code #1034}): Constant Folding, Copy Propagation, Branch Folding,
 * Entfernen unerreichbarer Blöcke, Verschmelzen von Geradeausblöcken und Dead-Code-Elimination.
 *
 * <p>Alle Transformationen laufen in-place auf einer {@link Function} bis zum Fixpunkt und erhalten die SSA-Eigenschaft
 * ({@link Function#verifySingleAssignment()}) sowie die Semantik: Operationen mit möglichem Laufzeitfehler (Ganzzahl-
 * division durch einen nicht konstanten oder verschwindenden Divisor) und Funktionsaufrufe gelten als
 * Nebenwirkung und werden weder gefaltet noch entfernt. Phi-Knoten, die nur noch einen Wert zusammenführen, sind
 * Kopien und werden durch ihren Ursprung ersetzt (Copy Propagation).</p>
 */
public final class VJavaSsaOptimizer {

    private VJavaSsaOptimizer() {
    }

    /**
     * Ergebnisstatistik eines Optimierungslaufs.
     *
     * @param foldedValues     zu Konstanten gefaltete oder durch einen Operanden ersetzte Instruktionen
     * @param propagatedPhis   als Kopie ersetzte (triviale) Phi-Knoten
     * @param foldedBranches   in unbedingte Sprünge umgewandelte konstante Verzweigungen
     * @param removedBlocks    entfernte (unerreichbare oder verschmolzene) Blöcke
     * @param removedValues    von der Dead-Code-Elimination entfernte Werte
     */
    public record Report(int foldedValues, int propagatedPhis, int foldedBranches, int removedBlocks,
                         int removedValues) {

        /**
         * Prüft, ob der Lauf etwas verändert hat.
         *
         * @return {@code true}, wenn mindestens eine Transformation griff
         */
        public boolean changed() {
            return foldedValues + propagatedPhis + foldedBranches + removedBlocks + removedValues > 0;
        }
    }

    /**
     * Optimiert eine Funktion in-place bis zum Fixpunkt.
     *
     * @param fn Funktion in SSA-Form
     * @return Statistik
     */
    public static Report optimize(Function fn) {
        State st = new State(fn);
        boolean changed = true;
        while (changed) {
            canonicalize(fn);
            changed = foldConstants(fn, st);
            changed |= propagatePhis(fn, st);
            changed |= foldBranches(fn, st);
            changed |= removeUnreachable(fn, st);
            changed |= mergeBlocks(fn, st);
            changed |= eliminateDeadCode(fn, st);
        }
        canonicalize(fn);
        return new Report(st.folded, st.phis, st.branches, st.blocks, st.dead);
    }

    private static final class State {
        int folded;
        int phis;
        int branches;
        int blocks;
        int dead;
        int nextId;

        State(Function fn) {
            int max = 0;
            for (Block b : fn.blocks) {
                for (Value p : b.phis) {
                    max = Math.max(max, p.id());
                }
                for (Value v : b.instructions) {
                    max = Math.max(max, v.id());
                    for (Value o : v.operands) {
                        max = Math.max(max, o.id());
                    }
                }
                for (Value p : b.phis) {
                    for (Value o : p.operands) {
                        max = Math.max(max, o.id());
                    }
                }
            }
            nextId = max + 1;
        }
    }

    // ---- Hilfen ----

    private static void canonicalize(Function fn) {
        for (Block b : fn.blocks) {
            for (Value p : b.phis) {
                p.operands.replaceAll(fn::resolve);
            }
            for (Value v : b.instructions) {
                v.operands.replaceAll(fn::resolve);
            }
            if (b.terminatorValue != null) {
                b.terminatorValue = fn.resolve(b.terminatorValue);
            }
        }
    }

    private static boolean isConst(Value v) {
        return v.kind() == ValueKind.CONST;
    }

    private static boolean sameValue(Value a, Value b) {
        if (a == b) {
            return true;
        }
        return isConst(a) && isConst(b) && a.type() == b.type() && Objects.equals(a.constant(), b.constant());
    }

    private static Value constant(Function fn, State st, ValueType type, Object value, VJavaCoreAst.Pos pos) {
        return new Value(st.nextId++, ValueKind.CONST, type, null, value, -1, fn.entry, pos);
    }

    private static void replace(Function fn, Block b, Value old, Value with, boolean phi) {
        fn.replacements.put(old, with);
        (phi ? b.phis : b.instructions).remove(old);
    }

    // ---- Constant Folding ----

    private static boolean foldConstants(Function fn, State st) {
        boolean changed = false;
        for (Block b : fn.reversePostOrder()) {
            for (Value v : new ArrayList<>(b.instructions)) {
                Value folded = fold(fn, st, v);
                if (folded != null) {
                    replace(fn, b, v, folded, false);
                    st.folded++;
                    changed = true;
                }
            }
        }
        return changed;
    }

    private static Value fold(Function fn, State st, Value v) {
        List<Value> ops = v.operands;
        switch (v.kind()) {
            case BINARY -> {
                Value l = ops.get(0);
                Value r = ops.get(1);
                if (isConst(l) && isConst(r)) {
                    Object c = binary(v.type(), v.op(), l.constant(), r.constant());
                    return c == null ? null : constant(fn, st, v.type(), c, v.pos());
                }
                return v.type() == ValueType.INT ? identity(fn, st, v, l, r) : null;
            }
            case COMPARE -> {
                if (isConst(ops.get(0)) && isConst(ops.get(1))) {
                    boolean c = compare(ops.get(0), ops.get(1), v.op());
                    return constant(fn, st, ValueType.BOOL, c ? 1 : 0, v.pos());
                }
                return null;
            }
            case NEGATE -> {
                if (isConst(ops.get(0))) {
                    Object c = ops.get(0).constant();
                    Object negated;
                    if (v.type() == ValueType.INT) {
                        negated = Long.valueOf(-((Long) c).longValue());
                    } else {
                        negated = Double.valueOf(-((Double) c).doubleValue());
                    }
                    return constant(fn, st, v.type(), negated, v.pos());
                }
                return null;
            }
            case NOT -> {
                if (isConst(ops.get(0))) {
                    return constant(fn, st, ValueType.BOOL, (Integer) ops.get(0).constant() == 0 ? 1 : 0, v.pos());
                }
                return null;
            }
            case BUILTIN -> {
                if (!isConst(ops.get(0))) {
                    return null;
                }
                Object c = ops.get(0).constant();
                return switch (v.op()) {
                    case "toFloat" -> constant(fn, st, ValueType.FLOAT, (double) (Long) c, v.pos());
                    case "toInt" -> constant(fn, st, ValueType.INT, (long) (double) (Double) c, v.pos());
                    case "sqrt" -> constant(fn, st, ValueType.FLOAT, Math.sqrt((Double) c), v.pos());
                    default -> null;
                };
            }
            default -> {
                return null;
            }
        }
    }

    /** Algebraische Identitäten für {@code Int} ({@code x+0}, {@code x*1}, {@code x*0}, ...). */
    private static Value identity(Function fn, State st, Value v, Value l, Value r) {
        String op = v.op();
        boolean lc = isConst(l);
        boolean rc = isConst(r);
        long lv = lc ? (Long) l.constant() : 0L;
        long rv = rc ? (Long) r.constant() : 0L;
        switch (op) {
            case "+" -> {
                if (rc && rv == 0L) {
                    return l;
                }
                if (lc && lv == 0L) {
                    return r;
                }
            }
            case "-" -> {
                if (rc && rv == 0L) {
                    return l;
                }
                if (l == r) {
                    return constant(fn, st, ValueType.INT, 0L, v.pos());
                }
            }
            case "*" -> {
                if ((rc && rv == 1L)) {
                    return l;
                }
                if (lc && lv == 1L) {
                    return r;
                }
                if ((rc && rv == 0L) || (lc && lv == 0L)) {
                    return constant(fn, st, ValueType.INT, 0L, v.pos());
                }
            }
            case "/" -> {
                if (rc && rv == 1L) {
                    return l;
                }
            }
            default -> {
                // keine Identität
            }
        }
        return null;
    }

    private static Object binary(ValueType type, String op, Object l, Object r) {
        if (type == ValueType.INT) {
            long a = (Long) l;
            long b = (Long) r;
            if ((op.equals("/") || op.equals("%")) && b == 0L) {
                return null;
            }
            return switch (op) {
                case "+" -> Long.valueOf(a + b);
                case "-" -> Long.valueOf(a - b);
                case "*" -> Long.valueOf(a * b);
                case "/" -> Long.valueOf(a / b);
                default -> Long.valueOf(a % b);
            };
        }
        double a = (Double) l;
        double b = (Double) r;
        return switch (op) {
            case "+" -> Double.valueOf(a + b);
            case "-" -> Double.valueOf(a - b);
            case "*" -> Double.valueOf(a * b);
            case "/" -> Double.valueOf(a / b);
            default -> Double.valueOf(a % b);
        };
    }

    private static boolean compare(Value l, Value r, String op) {
        int c;
        if (l.type() == ValueType.FLOAT) {
            double a = (Double) l.constant();
            double b = (Double) r.constant();
            return switch (op) {
                case "==" -> a == b;
                case "!=" -> a != b;
                case "<" -> a < b;
                case "<=" -> a <= b;
                case ">" -> a > b;
                default -> a >= b;
            };
        }
        if (l.type() == ValueType.INT) {
            c = Long.compare((Long) l.constant(), (Long) r.constant());
        } else {
            c = Integer.compare((Integer) l.constant(), (Integer) r.constant());
        }
        return switch (op) {
            case "==" -> c == 0;
            case "!=" -> c != 0;
            case "<" -> c < 0;
            case "<=" -> c <= 0;
            case ">" -> c > 0;
            default -> c >= 0;
        };
    }

    // ---- Copy Propagation (triviale Phis) ----

    private static boolean propagatePhis(Function fn, State st) {
        boolean any = false;
        boolean changed = true;
        while (changed) {
            changed = false;
            for (Block b : fn.blocks) {
                for (Value phi : new ArrayList<>(b.phis)) {
                    Value same = null;
                    boolean trivial = true;
                    for (Value o : phi.operands) {
                        Value r = fn.resolve(o);
                        if (r == phi || (same != null && sameValue(r, same))) {
                            continue;
                        }
                        if (same != null) {
                            trivial = false;
                            break;
                        }
                        same = r;
                    }
                    if (trivial && same != null) {
                        replace(fn, b, phi, same, true);
                        st.phis++;
                        changed = true;
                        any = true;
                    }
                }
            }
            if (changed) {
                canonicalize(fn);
            }
        }
        return any;
    }

    // ---- Branch Folding ----

    private static boolean foldBranches(Function fn, State st) {
        boolean changed = false;
        for (Block b : fn.reversePostOrder()) {
            if (b.terminator != TerminatorKind.BRANCH || !isConst(fn.resolve(b.terminatorValue))) {
                continue;
            }
            boolean cond = (Integer) fn.resolve(b.terminatorValue).constant() != 0;
            Block taken = cond ? b.trueTarget : b.falseTarget;
            Block dropped = cond ? b.falseTarget : b.trueTarget;
            removePredecessor(dropped, b);
            b.terminator = TerminatorKind.JUMP;
            b.terminatorValue = null;
            b.trueTarget = taken;
            b.falseTarget = null;
            st.branches++;
            changed = true;
        }
        return changed;
    }

    private static void removePredecessor(Block target, Block pred) {
        int idx = indexOfIdentity(target.preds, pred);
        if (idx < 0) {
            return;
        }
        target.preds.remove(idx);
        for (Value phi : target.phis) {
            if (idx < phi.operands.size()) {
                phi.operands.remove(idx);
            }
        }
    }

    private static int indexOfIdentity(List<Block> list, Block b) {
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i) == b) {
                return i;
            }
        }
        return -1;
    }

    // ---- Unerreichbare Blöcke ----

    private static boolean removeUnreachable(Function fn, State st) {
        Set<Block> reachable = Collections.newSetFromMap(new IdentityHashMap<>());
        reachable.addAll(fn.reversePostOrder());
        List<Block> dead = new ArrayList<>();
        for (Block b : fn.blocks) {
            if (!reachable.contains(b)) {
                dead.add(b);
            }
        }
        if (dead.isEmpty()) {
            return false;
        }
        for (Block d : dead) {
            for (Block s : d.successors()) {
                if (reachable.contains(s)) {
                    removePredecessor(s, d);
                }
            }
        }
        fn.blocks.removeAll(dead);
        st.blocks += dead.size();
        return true;
    }

    // ---- Verschmelzen von Geradeausblöcken ----

    private static boolean mergeBlocks(Function fn, State st) {
        boolean changed = false;
        boolean progress = true;
        while (progress) {
            progress = false;
            for (Block a : new ArrayList<>(fn.blocks)) {
                if (a.terminator != TerminatorKind.JUMP) {
                    continue;
                }
                Block b = a.trueTarget;
                if (b == a || b == fn.entry || b.preds.size() != 1 || !b.phis.isEmpty()) {
                    continue;
                }
                for (Value v : b.instructions) {
                    v.block = a;
                }
                a.instructions.addAll(b.instructions);
                a.terminator = b.terminator;
                a.terminatorValue = b.terminatorValue;
                a.trueTarget = b.trueTarget;
                a.falseTarget = b.falseTarget;
                a.terminatorPos = b.terminatorPos;
                for (Block s : b.successors()) {
                    for (int i = 0; i < s.preds.size(); i++) {
                        if (s.preds.get(i) == b) {
                            s.preds.set(i, a);
                        }
                    }
                }
                fn.blocks.remove(b);
                st.blocks++;
                progress = true;
                changed = true;
                break;
            }
        }
        return changed;
    }

    // ---- Dead-Code-Elimination ----

    private static boolean hasSideEffect(Function fn, Value v) {
        if (v.kind() == ValueKind.CALL) {
            return true;
        }
        if (v.kind() == ValueKind.BINARY && v.type() == ValueType.INT
                && (v.op().equals("/") || v.op().equals("%"))) {
            Value d = fn.resolve(v.operands().get(1));
            return !(isConst(d) && (Long) d.constant() != 0L);
        }
        return false;
    }

    private static boolean eliminateDeadCode(Function fn, State st) {
        Set<Value> live = Collections.newSetFromMap(new IdentityHashMap<>());
        Deque<Value> work = new ArrayDeque<>();
        for (Block b : fn.blocks) {
            if (b.terminatorValue != null) {
                markLive(fn, b.terminatorValue, live, work);
            }
            for (Value v : b.instructions) {
                if (hasSideEffect(fn, v)) {
                    markLive(fn, v, live, work);
                }
            }
        }
        while (!work.isEmpty()) {
            for (Value o : work.pop().operands) {
                markLive(fn, o, live, work);
            }
        }
        int removed = 0;
        for (Block b : fn.blocks) {
            removed += removeDead(b.instructions, live);
            removed += removeDead(b.phis, live);
        }
        st.dead += removed;
        return removed > 0;
    }

    private static void markLive(Function fn, Value v, Set<Value> live, Deque<Value> work) {
        Value r = fn.resolve(v);
        if (r.kind() != ValueKind.CONST && r.kind() != ValueKind.PARAM && live.add(r)) {
            work.push(r);
        }
    }

    private static int removeDead(List<Value> values, Set<Value> live) {
        int before = values.size();
        values.removeIf(v -> !live.contains(v));
        return before - values.size();
    }
}
