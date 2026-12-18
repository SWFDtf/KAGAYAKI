package de.swfdtf.tools;

import de.swfdtf.tools.KagayakiIr.Anchor;
import de.swfdtf.tools.KagayakiIr.Block;
import de.swfdtf.tools.KagayakiIr.Branch;
import de.swfdtf.tools.KagayakiIr.Instruction;
import de.swfdtf.tools.KagayakiIr.Jump;
import de.swfdtf.tools.KagayakiIr.Opcode;
import de.swfdtf.tools.KagayakiIr.Operand;
import de.swfdtf.tools.KagayakiIr.PhiInput;
import de.swfdtf.tools.KagayakiIr.Return;
import de.swfdtf.tools.KagayakiIr.Terminator;
import de.swfdtf.tools.KagayakiIr.Type;
import de.swfdtf.tools.KagayakiIr.ValueRef;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * KIR-Verifier ({@code #5250}): prüft Typkonsistenz, Dominanzbeziehungen, Terminatoren und Positionsanker in
 * KIR-Funktionen und meldet jeden Verstoß als {@link Diagnostic} mit Funktion, Block-ID und (falls zutreffend)
 * Wertnummer.
 *
 * <p>Geprüfte Regeln:</p>
 * <ul>
 *   <li>{@link Code#STRUCTURE}: Eintrittsblock ohne Vorgänger, eindeutige Block-IDs, Vorgängerlisten passen zu den
 *   Kanten, keine unerreichbaren Blöcke, Phis stehen am Blockanfang und haben genau einen Eingang je Vorgänger;</li>
 *   <li>{@link Code#DEFINITION}: jeder Wert wird genau einmal definiert, jeder Operand ist definiert;</li>
 *   <li>{@link Code#TYPE}: Operanden-, Ergebnis-, Aufruf-, Phi-, Bedingungs- und Rückgabetypen stimmen;</li>
 *   <li>{@link Code#DOMINANCE}: jede Definition dominiert alle ihre Verwendungen (bei Phis: das Ende des
 *   jeweiligen Vorgängerblocks; im selben Block muss die Definition vor der Verwendung stehen);</li>
 *   <li>{@link Code#TERMINATOR}: jeder Block endet in genau einem Terminator mit gültigen Zielen;</li>
 *   <li>{@link Code#ANCHOR}: jede Instruktion (außer Phi), jeder Terminator und jede Funktion trägt einen Anker
 *   mit Zeile und Spalte {@code >= 1} (abschaltbar über {@link Options#requireAnchors()}).</li>
 * </ul>
 */
public final class IrVerifier {

    /** Regelgruppe eines Verstoßes. */
    public enum Code {
        /** Graphstruktur (Blöcke, Kanten, Vorgänger, Erreichbarkeit, Phi-Platzierung). */
        STRUCTURE,
        /** Fehlende oder mehrfache Definition. */
        DEFINITION,
        /** Typverstoß. */
        TYPE,
        /** Verstoß gegen die Dominanzbeziehung. */
        DOMINANCE,
        /** Fehlender oder ungültiger Terminator. */
        TERMINATOR,
        /** Fehlender oder ungültiger Positionsanker. */
        ANCHOR
    }

    /**
     * Prüfoptionen.
     *
     * @param requireAnchors verlangt Positionsanker an Funktionen, Instruktionen (außer Phi) und Terminatoren
     */
    public record Options(boolean requireAnchors) {

        /** Standard: Anker sind Pflicht. */
        public static final Options DEFAULT = new Options(true);
    }

    /**
     * Ein Verstoß.
     *
     * @param code     Regelgruppe
     * @param function Funktionsname
     * @param block    Block-ID oder {@code -1} bei Verstößen auf Funktionsebene
     * @param value    Wertnummer oder {@code -1}
     * @param message  Beschreibung (enthält bei Blockbezug die Block-ID als {@code bN})
     */
    public record Diagnostic(Code code, String function, int block, int value, String message) {

        /**
         * Formatiert den Verstoß als {@code [CODE] fn bN %v: Text}.
         *
         * @return Meldungstext
         */
        @Override
        public String toString() {
            return "[" + code + "] " + function + (block >= 0 ? " b" + block : "") + (value >= 0 ? " %" + value : "")
                    + ": " + message;
        }
    }

    /** Wird von {@link #verifyOrThrow(KagayakiIr.Module)} bei Verstößen geworfen. */
    public static final class IrVerificationException extends RuntimeException {

        private static final long serialVersionUID = 1L;

        private final transient List<Diagnostic> diagnostics;

        /**
         * Erzeugt die Ausnahme.
         *
         * @param diagnostics Verstöße (nicht leer)
         */
        public IrVerificationException(List<Diagnostic> diagnostics) {
            super("KIR ungültig: " + diagnostics.get(0) + (diagnostics.size() > 1
                    ? " (+" + (diagnostics.size() - 1) + " weitere)" : ""));
            this.diagnostics = List.copyOf(diagnostics);
        }

        /**
         * Liefert alle Verstöße.
         *
         * @return Verstöße
         */
        public List<Diagnostic> diagnostics() {
            return diagnostics;
        }
    }

    private IrVerifier() {
    }

    /**
     * Prüft ein Modul mit den Standardoptionen.
     *
     * @param module KIR-Modul
     * @return gefundene Verstöße (leer = gültig)
     */
    public static List<Diagnostic> verify(KagayakiIr.Module module) {
        return verify(module, Options.DEFAULT);
    }

    /**
     * Prüft ein Modul.
     *
     * @param module  KIR-Modul
     * @param options Optionen
     * @return gefundene Verstöße (leer = gültig)
     */
    public static List<Diagnostic> verify(KagayakiIr.Module module, Options options) {
        List<Diagnostic> out = new ArrayList<>();
        Map<String, KagayakiIr.Function> byName = new HashMap<>();
        for (KagayakiIr.Function f : module.functions()) {
            if (byName.put(f.name(), f) != null) {
                out.add(new Diagnostic(Code.STRUCTURE, f.name(), -1, -1, "Funktion mehrfach definiert"));
            }
        }
        for (KagayakiIr.Function f : module.functions()) {
            new FunctionCheck(f, byName, options, out).run();
        }
        return out;
    }

    /**
     * Prüft ein Modul und wirft bei Verstößen.
     *
     * @param module KIR-Modul
     * @throws IrVerificationException bei mindestens einem Verstoß
     */
    public static void verifyOrThrow(KagayakiIr.Module module) {
        List<Diagnostic> d = verify(module);
        if (!d.isEmpty()) {
            throw new IrVerificationException(d);
        }
    }

    private static final class FunctionCheck {
        private final KagayakiIr.Function fn;
        private final Map<String, KagayakiIr.Function> functions;
        private final Options options;
        private final List<Diagnostic> out;
        private final Map<Integer, Block> blocks = new LinkedHashMap<>();
        private final Map<Integer, Type> types = new HashMap<>();
        /** Definitionsort: Block-ID ({@code -1} = Parameter) und Index im Block. */
        private final Map<Integer, int[]> defSite = new HashMap<>();
        private Map<Integer, Integer> idom = new HashMap<>();

        FunctionCheck(KagayakiIr.Function fn, Map<String, KagayakiIr.Function> functions, Options options,
                      List<Diagnostic> out) {
            this.fn = fn;
            this.functions = functions;
            this.options = options;
            this.out = out;
        }

        private void report(Code code, int block, int value, String message) {
            out.add(new Diagnostic(code, fn.name(), block, value, message));
        }

        void run() {
            if (options.requireAnchors() && !validAnchor(fn.anchor())) {
                report(Code.ANCHOR, -1, -1, "Funktion ohne gültigen Positionsanker");
            }
            if (fn.blocks().isEmpty()) {
                report(Code.STRUCTURE, -1, -1, "Funktion ohne Blöcke");
                return;
            }
            collectDefinitions();
            Map<Integer, List<Integer>> actualPreds = checkEdges();
            checkPredecessors(actualPreds);
            Set<Integer> reachable = reachable();
            for (Block b : fn.blocks()) {
                if (!reachable.contains(b.id())) {
                    report(Code.STRUCTURE, b.id(), -1, "Block b" + b.id() + " ist vom Eintritt aus nicht erreichbar");
                }
            }
            idom = dominators(reachable, actualPreds);
            for (Block b : fn.blocks()) {
                checkBlock(b, reachable.contains(b.id()));
            }
        }

        private void collectDefinitions() {
            for (KagayakiIr.Param p : fn.params()) {
                if (p.type() == Type.VOID) {
                    report(Code.TYPE, -1, p.id(), "Parameter %" + p.id() + " hat Typ void");
                }
                define(-1, p.id(), -1, p.type());
            }
            for (Block b : fn.blocks()) {
                if (blocks.put(b.id(), b) != null) {
                    report(Code.STRUCTURE, b.id(), -1, "Block b" + b.id() + " mehrfach definiert");
                }
                int i = 0;
                for (Instruction in : b.instructions()) {
                    define(b.id(), in.result(), i++, in.type());
                }
            }
        }

        private void define(int block, int value, int index, Type type) {
            if (defSite.putIfAbsent(value, new int[] {block, index}) != null) {
                report(Code.DEFINITION, block, value, "Wert %" + value + " mehrfach definiert"
                        + (block >= 0 ? " (erneut in b" + block + ")" : ""));
            } else {
                types.put(value, type);
            }
        }

        private Map<Integer, List<Integer>> checkEdges() {
            Map<Integer, List<Integer>> preds = new HashMap<>();
            for (Block b : fn.blocks()) {
                Terminator t = b.terminator();
                if (t == null) {
                    report(Code.TERMINATOR, b.id(), -1, "Block b" + b.id() + " hat keinen Terminator");
                    continue;
                }
                for (int s : t.successors()) {
                    if (!blocks.containsKey(s)) {
                        report(Code.TERMINATOR, b.id(), -1, "b" + b.id() + " springt zu unbekanntem Block b" + s);
                    }
                    preds.computeIfAbsent(s, k -> new ArrayList<>()).add(b.id());
                }
            }
            return preds;
        }

        private void checkPredecessors(Map<Integer, List<Integer>> actual) {
            int entry = fn.blocks().get(0).id();
            if (!fn.blocks().get(0).predecessors().isEmpty() || actual.containsKey(entry)) {
                report(Code.STRUCTURE, entry, -1, "Eintrittsblock b" + entry + " hat Vorgänger");
            }
            for (Block b : fn.blocks()) {
                List<Integer> a = new ArrayList<>(actual.getOrDefault(b.id(), List.of()));
                List<Integer> d = new ArrayList<>(b.predecessors());
                a.sort(null);
                d.sort(null);
                if (!a.equals(d)) {
                    report(Code.STRUCTURE, b.id(), -1, "b" + b.id() + ": Vorgängerliste " + b.predecessors()
                            + " passt nicht zu den Kanten " + actual.getOrDefault(b.id(), List.of()));
                }
            }
        }

        private Set<Integer> reachable() {
            Set<Integer> seen = new HashSet<>();
            Deque<Integer> work = new ArrayDeque<>();
            int entry = fn.blocks().get(0).id();
            seen.add(entry);
            work.add(entry);
            while (!work.isEmpty()) {
                Block b = blocks.get(work.poll());
                if (b == null || b.terminator() == null) {
                    continue;
                }
                for (int s : b.terminator().successors()) {
                    if (blocks.containsKey(s) && seen.add(s)) {
                        work.add(s);
                    }
                }
            }
            return seen;
        }

        /** Iterativer Dominatorenalgorithmus nach Cooper, Harvey und Kennedy. */
        private Map<Integer, Integer> dominators(Set<Integer> reachable, Map<Integer, List<Integer>> preds) {
            List<Integer> rpo = new ArrayList<>();
            Set<Integer> seen = new HashSet<>();
            int entry = fn.blocks().get(0).id();
            postOrder(entry, seen, rpo);
            Collections.reverse(rpo);
            Map<Integer, Integer> order = new HashMap<>();
            for (int i = 0; i < rpo.size(); i++) {
                order.put(rpo.get(i), i);
            }
            Map<Integer, Integer> dom = new HashMap<>();
            dom.put(entry, entry);
            boolean changed = true;
            while (changed) {
                changed = false;
                for (int b : rpo) {
                    if (b == entry) {
                        continue;
                    }
                    Integer nd = null;
                    for (int p : preds.getOrDefault(b, List.of())) {
                        if (!dom.containsKey(p)) {
                            continue;
                        }
                        nd = nd == null ? p : intersect(nd, p, dom, order);
                    }
                    if (nd != null && !nd.equals(dom.get(b))) {
                        dom.put(b, nd);
                        changed = true;
                    }
                }
            }
            return dom;
        }

        private void postOrder(int start, Set<Integer> seen, List<Integer> post) {
            Deque<Integer> stack = new ArrayDeque<>();
            Deque<Integer> idx = new ArrayDeque<>();
            stack.push(start);
            idx.push(0);
            seen.add(start);
            while (!stack.isEmpty()) {
                int b = stack.peek();
                int i = idx.pop();
                Block blk = blocks.get(b);
                List<Integer> succ = blk == null || blk.terminator() == null ? List.of()
                        : blk.terminator().successors();
                if (i < succ.size()) {
                    idx.push(i + 1);
                    int s = succ.get(i);
                    if (blocks.containsKey(s) && seen.add(s)) {
                        stack.push(s);
                        idx.push(0);
                    }
                } else {
                    stack.pop();
                    post.add(b);
                }
            }
        }

        private static int intersect(int a, int b, Map<Integer, Integer> dom, Map<Integer, Integer> order) {
            int x = a;
            int y = b;
            while (x != y) {
                while (order.get(x) > order.get(y)) {
                    x = dom.get(x);
                }
                while (order.get(y) > order.get(x)) {
                    y = dom.get(y);
                }
            }
            return x;
        }

        private boolean dominates(int a, int b) {
            int x = b;
            while (true) {
                if (x == a) {
                    return true;
                }
                Integer next = idom.get(x);
                if (next == null || next == x) {
                    return false;
                }
                x = next;
            }
        }

        // ---------------------------------------------------------------------------------------------------------

        private void checkBlock(Block b, boolean reachable) {
            boolean phiRegion = true;
            for (int i = 0; i < b.instructions().size(); i++) {
                Instruction in = b.instructions().get(i);
                if (in.opcode() == Opcode.PHI) {
                    if (!phiRegion) {
                        report(Code.STRUCTURE, b.id(), in.result(), "Phi %" + in.result() + " steht in b" + b.id()
                                + " nicht am Blockanfang");
                    }
                    checkPhi(b, in, reachable);
                } else {
                    phiRegion = false;
                    checkInstruction(b, i, in, reachable);
                }
                if (options.requireAnchors() && in.opcode() != Opcode.PHI && !validAnchor(in.anchor())) {
                    report(Code.ANCHOR, b.id(), in.result(), "Instruktion %" + in.result() + " in b" + b.id()
                            + " ohne gültigen Positionsanker");
                }
            }
            Terminator t = b.terminator();
            if (t == null) {
                return;
            }
            if (options.requireAnchors() && !validAnchor(t.anchor())) {
                report(Code.ANCHOR, b.id(), -1, "Terminator von b" + b.id() + " ohne gültigen Positionsanker");
            }
            checkTerminator(b, t, reachable);
        }

        private static boolean validAnchor(Anchor a) {
            return a != null && a.line() >= 1 && a.column() >= 1 && a.file() != null;
        }

        private Type operandType(int block, Operand o, String what) {
            if (o instanceof ValueRef v) {
                Type t = types.get(v.id());
                if (t == null) {
                    report(Code.DEFINITION, block, v.id(), what + ": Operand %" + v.id() + " ist nicht definiert");
                }
                return t;
            }
            return o.constantType();
        }

        /** Prüft, dass die Definition von {@code o} die Verwendung in {@code (block, index)} dominiert. */
        private void checkDominates(Block use, int index, Operand o, String what, boolean reachable) {
            if (!(o instanceof ValueRef v) || !reachable) {
                return;
            }
            int[] site = defSite.get(v.id());
            if (site == null || site[0] < 0) {
                return;
            }
            boolean ok = site[0] == use.id() ? site[1] < index : dominates(site[0], use.id());
            if (!ok) {
                report(Code.DOMINANCE, use.id(), v.id(), what + ": Definition von %" + v.id() + " in b" + site[0]
                        + " dominiert die Verwendung in b" + use.id() + " nicht");
            }
        }

        private void checkPhi(Block b, Instruction in, boolean reachable) {
            String what = "Phi %" + in.result() + " in b" + b.id();
            if (in.type() == Type.VOID) {
                report(Code.TYPE, b.id(), in.result(), what + " hat Typ void");
            }
            List<Integer> blocksIn = new ArrayList<>();
            for (PhiInput pi : in.incoming()) {
                blocksIn.add(pi.block());
                Type t = operandType(b.id(), pi.value(), what);
                if (t != null && t != in.type()) {
                    report(Code.TYPE, b.id(), in.result(), what + ": Eingang aus b" + pi.block() + " hat Typ "
                            + t.keyword() + " statt " + in.type().keyword());
                }
                if (blocks.containsKey(pi.block())) {
                    checkPhiDominance(b, pi, what, reachable);
                }
            }
            List<Integer> a = new ArrayList<>(blocksIn);
            List<Integer> d = new ArrayList<>(b.predecessors());
            a.sort(null);
            d.sort(null);
            if (!a.equals(d)) {
                report(Code.STRUCTURE, b.id(), in.result(), what + ": Eingänge " + blocksIn
                        + " passen nicht zu den Vorgängern " + b.predecessors());
            }
        }

        private void checkPhiDominance(Block b, PhiInput pi, String what, boolean reachable) {
            if (!(pi.value() instanceof ValueRef v) || !reachable) {
                return;
            }
            int[] site = defSite.get(v.id());
            if (site == null || site[0] < 0) {
                return;
            }
            if (!dominates(site[0], pi.block())) {
                report(Code.DOMINANCE, b.id(), v.id(), what + ": Definition von %" + v.id() + " in b" + site[0]
                        + " dominiert das Ende des Vorgängers b" + pi.block() + " nicht");
            }
        }

        private void checkInstruction(Block b, int index, Instruction in, boolean reachable) {
            String what = "%" + in.result() + " in b" + b.id();
            List<Type> ot = new ArrayList<>();
            for (Operand o : in.operands()) {
                ot.add(operandType(b.id(), o, what));
                checkDominates(b, index, o, what, reachable);
            }
            if (ot.contains(null)) {
                return;
            }
            Opcode op = in.opcode();
            if (op.arity() >= 0 && in.operands().size() != op.arity()) {
                report(Code.TYPE, b.id(), in.result(), what + ": " + op.mnemonic() + " erwartet " + op.arity()
                        + " Operanden, hat " + in.operands().size());
                return;
            }
            switch (op) {
                case ADD, SUB, MUL, DIV, REM -> {
                    if (in.type() != Type.INT && in.type() != Type.FLOAT) {
                        typeError(b, in, what + ": " + op.mnemonic() + " liefert " + in.type().keyword());
                    } else if (ot.get(0) != in.type() || ot.get(1) != in.type()) {
                        typeError(b, in, what + ": " + op.mnemonic() + " auf " + ot.get(0).keyword() + ", "
                                + ot.get(1).keyword() + " statt " + in.type().keyword());
                    }
                }
                case CMP_EQ, CMP_NE, CMP_LT, CMP_LE, CMP_GT, CMP_GE -> {
                    boolean equality = op == Opcode.CMP_EQ || op == Opcode.CMP_NE;
                    if (in.type() != Type.BOOL) {
                        typeError(b, in, what + ": " + op.mnemonic() + " liefert " + in.type().keyword()
                                + " statt bool");
                    }
                    if (ot.get(0) != ot.get(1) || ot.get(0) == Type.VOID) {
                        typeError(b, in, what + ": Vergleich zwischen " + ot.get(0).keyword() + " und "
                                + ot.get(1).keyword());
                    } else if (ot.get(0) == Type.BOOL && !equality) {
                        typeError(b, in, what + ": Ordnungsvergleich auf bool");
                    }
                }
                case NEG -> {
                    if ((ot.get(0) != Type.INT && ot.get(0) != Type.FLOAT) || in.type() != ot.get(0)) {
                        typeError(b, in, what + ": neg auf " + ot.get(0).keyword() + " liefert "
                                + in.type().keyword());
                    }
                }
                case NOT -> {
                    if (ot.get(0) != Type.BOOL || in.type() != Type.BOOL) {
                        typeError(b, in, what + ": not auf " + ot.get(0).keyword() + " liefert "
                                + in.type().keyword());
                    }
                }
                case CALL -> checkCall(b, in, ot, what);
                case BUILTIN -> checkBuiltin(b, in, ot, what);
                default -> {
                }
            }
        }

        private static String keywords(List<Type> types) {
            List<String> out = new ArrayList<>();
            for (Type t : types) {
                out.add(t.keyword());
            }
            return out.toString();
        }

        private void typeError(Block b, Instruction in, String message) {
            report(Code.TYPE, b.id(), in.result(), message);
        }

        private void checkCall(Block b, Instruction in, List<Type> ot, String what) {
            KagayakiIr.Function callee = functions.get(in.callee());
            if (callee == null) {
                typeError(b, in, what + ": Aufruf unbekannter Funktion '" + in.callee() + "'");
                return;
            }
            if (callee.params().size() != ot.size()) {
                typeError(b, in, what + ": '" + callee.name() + "' erwartet " + callee.params().size()
                        + " Argumente, übergeben " + ot.size());
                return;
            }
            for (int i = 0; i < ot.size(); i++) {
                if (callee.params().get(i).type() != ot.get(i)) {
                    typeError(b, in, what + ": Argument " + (i + 1) + " von '" + callee.name() + "' ist "
                            + ot.get(i).keyword() + " statt " + callee.params().get(i).type().keyword());
                }
            }
            if (callee.returnType() != in.type()) {
                typeError(b, in, what + ": '" + callee.name() + "' liefert " + callee.returnType().keyword()
                        + ", Instruktion deklariert " + in.type().keyword());
            }
        }

        private void checkBuiltin(Block b, Instruction in, List<Type> ot, String what) {
            Type[] params;
            Type ret;
            switch (in.callee()) {
                case "toFloat" -> {
                    params = new Type[] {Type.INT};
                    ret = Type.FLOAT;
                }
                case "toInt" -> {
                    params = new Type[] {Type.FLOAT};
                    ret = Type.INT;
                }
                case "sqrt" -> {
                    params = new Type[] {Type.FLOAT};
                    ret = Type.FLOAT;
                }
                case "trace" -> {
                    params = new Type[] {Type.INT};
                    ret = Type.VOID;
                }
                case "frame" -> {
                    params = new Type[0];
                    ret = Type.FLOAT;
                }
                case "sleep" -> {
                    params = new Type[] {Type.FLOAT};
                    ret = Type.VOID;
                }
                default -> {
                    return;
                }
            }
            if (!Arrays.asList(params).equals(ot)) {
                typeError(b, in, what + ": builtin " + in.callee() + " erwartet " + keywords(Arrays.asList(params))
                        + ", übergeben " + keywords(ot));
            }
            if (in.type() != ret) {
                typeError(b, in, what + ": builtin " + in.callee() + " liefert " + ret.keyword()
                        + ", Instruktion deklariert " + in.type().keyword());
            }
        }

        private void checkTerminator(Block b, Terminator t, boolean reachable) {
            int end = b.instructions().size();
            if (t instanceof Branch br) {
                Type ct = operandType(b.id(), br.condition(), "Verzweigung in b" + b.id());
                checkDominates(b, end, br.condition(), "Verzweigung in b" + b.id(), reachable);
                if (ct != null && ct != Type.BOOL) {
                    report(Code.TYPE, b.id(), -1, "Verzweigung in b" + b.id() + " auf " + ct.keyword()
                            + " statt bool");
                }
                if (br.ifTrue() == br.ifFalse()) {
                    report(Code.TERMINATOR, b.id(), -1, "Verzweigung in b" + b.id() + " hat zweimal dasselbe Ziel b"
                            + br.ifTrue());
                }
            } else if (t instanceof Return r) {
                if (r.value() == null) {
                    if (fn.returnType() != Type.VOID) {
                        report(Code.TYPE, b.id(), -1, "ret in b" + b.id() + " ohne Wert, Funktion liefert "
                                + fn.returnType().keyword());
                    }
                } else {
                    Type rt = operandType(b.id(), r.value(), "ret in b" + b.id());
                    checkDominates(b, end, r.value(), "ret in b" + b.id(), reachable);
                    if (fn.returnType() == Type.VOID) {
                        report(Code.TYPE, b.id(), -1, "ret in b" + b.id() + " mit Wert in void-Funktion");
                    } else if (rt != null && rt != fn.returnType()) {
                        report(Code.TYPE, b.id(), -1, "ret in b" + b.id() + " liefert " + rt.keyword() + " statt "
                                + fn.returnType().keyword());
                    }
                }
            } else if (!(t instanceof Jump)) {
                report(Code.TERMINATOR, b.id(), -1, "Unbekannter Terminator in b" + b.id());
            }
        }
    }
}
