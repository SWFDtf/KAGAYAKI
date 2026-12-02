package de.swfdtf.parser;

import de.swfdtf.parser.VJavaCoreAst.AssignStmt;
import de.swfdtf.parser.VJavaCoreAst.Await;
import de.swfdtf.parser.VJavaCoreAst.Binary;
import de.swfdtf.parser.VJavaCoreAst.BindPattern;
import de.swfdtf.parser.VJavaCoreAst.BoolLit;
import de.swfdtf.parser.VJavaCoreAst.Call;
import de.swfdtf.parser.VJavaCoreAst.CondBranch;
import de.swfdtf.parser.VJavaCoreAst.CtorPattern;
import de.swfdtf.parser.VJavaCoreAst.Decl;
import de.swfdtf.parser.VJavaCoreAst.Elvis;
import de.swfdtf.parser.VJavaCoreAst.EnumDecl;
import de.swfdtf.parser.VJavaCoreAst.Expr;
import de.swfdtf.parser.VJavaCoreAst.ExprStmt;
import de.swfdtf.parser.VJavaCoreAst.FieldAccess;
import de.swfdtf.parser.VJavaCoreAst.FieldAssignStmt;
import de.swfdtf.parser.VJavaCoreAst.FieldDecl;
import de.swfdtf.parser.VJavaCoreAst.FloatLit;
import de.swfdtf.parser.VJavaCoreAst.FunctionDecl;
import de.swfdtf.parser.VJavaCoreAst.IfExpr;
import de.swfdtf.parser.VJavaCoreAst.IfStmt;
import de.swfdtf.parser.VJavaCoreAst.IntLit;
import de.swfdtf.parser.VJavaCoreAst.Lambda;
import de.swfdtf.parser.VJavaCoreAst.LetDecl;
import de.swfdtf.parser.VJavaCoreAst.LetStmt;
import de.swfdtf.parser.VJavaCoreAst.ListLit;
import de.swfdtf.parser.VJavaCoreAst.ListPattern;
import de.swfdtf.parser.VJavaCoreAst.LiteralPattern;
import de.swfdtf.parser.VJavaCoreAst.Match;
import de.swfdtf.parser.VJavaCoreAst.MatchArm;
import de.swfdtf.parser.VJavaCoreAst.ModuleUnit;
import de.swfdtf.parser.VJavaCoreAst.Name;
import de.swfdtf.parser.VJavaCoreAst.NullLit;
import de.swfdtf.parser.VJavaCoreAst.Param;
import de.swfdtf.parser.VJavaCoreAst.Pattern;
import de.swfdtf.parser.VJavaCoreAst.RecordDecl;
import de.swfdtf.parser.VJavaCoreAst.RecordKind;
import de.swfdtf.parser.VJavaCoreAst.ReturnStmt;
import de.swfdtf.parser.VJavaCoreAst.SafeFieldAccess;
import de.swfdtf.parser.VJavaCoreAst.Stmt;
import de.swfdtf.parser.VJavaCoreAst.StringLit;
import de.swfdtf.parser.VJavaCoreAst.TupleLit;
import de.swfdtf.parser.VJavaCoreAst.TuplePattern;
import de.swfdtf.parser.VJavaCoreAst.Unary;
import de.swfdtf.parser.VJavaCoreAst.UnitLit;
import de.swfdtf.parser.VJavaCoreAst.VariantDecl;
import de.swfdtf.parser.VJavaCoreAst.WhileStmt;
import de.swfdtf.parser.VJavaCoreAst.WildcardPattern;
import de.swfdtf.parser.VJavaModuleSystem.LinkedModule;
import de.swfdtf.parser.VJavaModuleSystem.Lookup;
import de.swfdtf.parser.VJavaModuleSystem.SymbolRef;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Ausführungsschicht der vJava-Kernsprache: übersetzt typgeprüfte Module in slot-adressierte Ausdrucksbäume und
 * flache Op-Arrays und führt sie aus ({@code #1023}, {@code #1025}).
 *
 * <p><b>Stackless-Coroutine-Compiler:</b> Jeder Funktionsrumpf wird in ein flaches Op-Array mit Sprungzielen
 * übersetzt (strukturierte Kontrollflüsse werden zu {@code JUMP}/{@code JUMP_FALSE}). Ein {@code await} ist ein
 * eigener {@code AWAIT}-Op und damit ein Zustand der State-Machine: Beim Suspendieren werden nur Programmzähler und
 * Slot-Array im {@link CoroutineScheduler.Coroutine}-Frame gehalten, nicht der Java-Stack. Fortgesetzt wird durch
 * {@link CoroutineScheduler#update(double)} auf dem aufrufenden Thread, ohne OS-Threads.</p>
 */
public final class VJavaCoreInterpreter {

    /** Laufzeitwert des Typs {@code Unit}. */
    public static final Object UNIT = new Object() {
        @Override
        public String toString() {
            return "()";
        }
    };

    static final Object FRAME_AWAIT = new Object();
    private static final Object[] NO_ARGS = new Object[0];

    static final int SUSPENDED = 1;
    static final int DONE = 2;

    private static final int OP_EVAL = 0;
    private static final int OP_STORE = 1;
    private static final int OP_STORE_GLOBAL = 2;
    private static final int OP_STORE_FIELD = 3;
    private static final int OP_JUMP_FALSE = 4;
    private static final int OP_JUMP = 5;
    private static final int OP_RETURN = 6;
    private static final int OP_AWAIT = 7;

    private final Map<String, GlobalCell> cells = new HashMap<>();
    private final Map<String, Object> builtins = new HashMap<>();
    private final List<String> output = new ArrayList<>();
    private long[] trace = new long[1024];
    private int traceLength;

    private VJavaCoreInterpreter() {
        builtins.put("print", new Builtin("print", a -> {
            output.add(String.valueOf(a[0]));
            return UNIT;
        }));
        builtins.put("str", new Builtin("str", a -> String.valueOf(a[0])));
        builtins.put("toFloat", new Builtin("toFloat", a -> (double) (Long) a[0]));
        builtins.put("toInt", new Builtin("toInt", a -> (long) (double) (Double) a[0]));
        builtins.put("sqrt", new Builtin("sqrt", a -> Math.sqrt((Double) a[0])));
        builtins.put("frame", new Builtin("frame", a -> FRAME_AWAIT));
        builtins.put("sleep", new Builtin("sleep", a -> new SleepAwait((Double) a[0])));
        builtins.put("trace", new Builtin("trace", a -> {
            appendTrace((Long) a[0]);
            return UNIT;
        }));
    }

    // ---- Fabriken ----

    /**
     * Parst, linkt, prüft und übersetzt eine einzelne Quelle.
     *
     * @param sourceFile Quelldatei
     * @param source     Quelltext
     * @return Interpreter
     * @throws VJavaDiagnostic.CompilationFailure bei Typ- oder Linkfehlern
     */
    public static VJavaCoreInterpreter fromSource(String sourceFile, String source) {
        return fromUnits(List.of(VJavaCoreParser.parse(sourceFile, source)));
    }

    /**
     * Linkt, prüft und übersetzt mehrere Moduleinheiten.
     *
     * @param units Moduleinheiten
     * @return Interpreter
     * @throws VJavaDiagnostic.CompilationFailure bei Typ- oder Linkfehlern
     */
    public static VJavaCoreInterpreter fromUnits(List<ModuleUnit> units) {
        return fromChecked(VJavaTypeChecker.checkUnits(units));
    }

    /**
     * Übersetzt ein fehlerfrei typgeprüftes Programm.
     *
     * @param checked Prüfergebnis
     * @return Interpreter (Modulkonstanten sind initialisiert)
     * @throws VJavaDiagnostic.CompilationFailure wenn das Prüfergebnis Fehler enthält
     */
    public static VJavaCoreInterpreter fromChecked(VJavaTypeChecker.Result checked) {
        if (checked.hasErrors()) {
            throw new VJavaDiagnostic.CompilationFailure(checked.diagnostics());
        }
        VJavaCoreInterpreter in = new VJavaCoreInterpreter();
        in.load(checked.link().modules());
        return in;
    }

    // ---- Öffentliche Laufzeit-API ----

    /**
     * Ruft eine Top-Level-Funktion synchron auf. {@code async def}-Funktionen liefern eine noch nicht gestartete
     * {@link CoroutineScheduler.Coroutine}.
     *
     * @param module   Modulname
     * @param function Funktionsname
     * @param args     Argumente ({@link Long} für Int, {@link Double} für Float, …)
     * @return Rückgabewert
     * @throws ScriptExecutionException bei unbekannter Funktion oder Laufzeitfehlern
     */
    public Object call(String module, String function, Object... args) {
        Object callee = global(module, function);
        return invoke(callee, args);
    }

    /**
     * Liefert den aktuellen Wert eines Top-Level-Symbols.
     *
     * @param module Modulname
     * @param name   Symbolname
     * @return Wert
     * @throws ScriptExecutionException bei unbekanntem Symbol
     */
    public Object global(String module, String name) {
        GlobalCell cell = cells.get(module + "::" + name);
        if (cell == null) {
            throw new ScriptExecutionException("Unbekanntes Symbol " + module + "::" + name);
        }
        return cell.value;
    }

    /**
     * Ruft einen aufrufbaren Laufzeitwert (Funktion, Lambda, Konstruktor, Builtin) auf.
     *
     * @param callee aufrufbarer Wert
     * @param args   Argumente
     * @return Ergebnis
     * @throws ScriptExecutionException wenn {@code callee} nicht aufrufbar ist
     */
    public Object invoke(Object callee, Object... args) {
        if (callee instanceof Closure cl) {
            if (cl.fn.paramCount != args.length) {
                throw new ScriptExecutionException(cl.fn.name + " erwartet " + cl.fn.paramCount + " Argumente");
            }
            Frame nf = new Frame(cl.fn.frameSize, cl.env);
            System.arraycopy(args, 0, nf.slots, 0, args.length);
            return cl.fn.async ? new CoroutineScheduler.Coroutine(this, cl.fn, nf) : run(cl.fn, nf);
        }
        if (callee instanceof Builtin b) {
            return b.fn.apply(args);
        }
        if (callee instanceof Ctor k) {
            return new VJavaAdtValue(k.descriptor, args);
        }
        throw new ScriptExecutionException("Wert ist nicht aufrufbar: " + callee);
    }

    /**
     * Liefert die Ausgaben von {@code print}.
     *
     * @return unveränderliche Kopie
     */
    public List<String> output() {
        return List.copyOf(output);
    }

    /**
     * Liefert die von {@code trace(Int)} protokollierten Werte in Aufrufreihenfolge.
     *
     * @return Kopie des Protokolls
     */
    public long[] traceSnapshot() {
        return Arrays.copyOf(trace, traceLength);
    }

    /** Leert das {@code trace}-Protokoll, ohne den Puffer freizugeben. */
    public void clearTrace() {
        traceLength = 0;
    }

    private void appendTrace(long v) {
        if (traceLength == trace.length) {
            trace = Arrays.copyOf(trace, trace.length * 2);
        }
        trace[traceLength++] = v;
    }

    // ---- Laufzeitstrukturen ----

    /** Slot-Frame eines Funktions- oder Lambda-Aufrufs. */
    static final class Frame {
        final Object[] slots;
        final Frame parent;
        int pc;

        Frame(int size, Frame parent) {
            this.slots = new Object[size];
            this.parent = parent;
        }
    }

    /** Übersetzte Funktion: Op-Array (State-Machine) plus Frame-Größe. */
    static final class FunctionCode {
        final String name;
        final int paramCount;
        final boolean async;
        Op[] ops;
        int frameSize;

        FunctionCode(String name, int paramCount, boolean async) {
            this.name = name;
            this.paramCount = paramCount;
            this.async = async;
        }
    }

    private static final class GlobalCell {
        private Object value;
    }

    private record Closure(FunctionCode fn, Frame env) {
        @Override
        public String toString() {
            return "<fn " + fn.name + ">";
        }
    }

    @FunctionalInterface
    private interface BuiltinFn {
        Object apply(Object[] args);
    }

    private record Builtin(String name, BuiltinFn fn) {
    }

    private record Ctor(VJavaAdtValue.Descriptor descriptor) {
    }

    record SleepAwait(double seconds) {
    }

    private static final class Op {
        private final int kind;
        private final Code expr;
        private final int slot;
        private final GlobalCell cell;
        private final Code target;
        private final String field;
        private int jump;
        /** Quellzeile der Anweisung, aus der der Op stammt ({@code 0} = implizit, {@code #1038}). */
        private int line;

        Op(int kind, Code expr, int slot, GlobalCell cell, Code target, String field) {
            this.kind = kind;
            this.expr = expr;
            this.slot = slot;
            this.cell = cell;
            this.target = target;
            this.field = field;
        }
    }

    // ---- Ausführung ----

    private Object run(FunctionCode fn, Frame f) {
        Op[] ops = fn.ops;
        int pc = 0;
        while (true) {
            Op op = ops[pc++];
            switch (op.kind) {
                case OP_EVAL -> op.expr.eval(f);
                case OP_STORE -> f.slots[op.slot] = op.expr.eval(f);
                case OP_STORE_GLOBAL -> op.cell.value = op.expr.eval(f);
                case OP_STORE_FIELD -> ((VJavaAdtValue) op.target.eval(f)).set(op.field, op.expr.eval(f));
                case OP_JUMP_FALSE -> {
                    if (!(Boolean) op.expr.eval(f)) {
                        pc = op.jump;
                    }
                }
                case OP_JUMP -> pc = op.jump;
                case OP_RETURN -> {
                    return op.expr == null ? UNIT : op.expr.eval(f);
                }
                default -> throw new ScriptExecutionException("'await' außerhalb einer Coroutine in " + fn.name);
            }
        }
    }

    /**
     * Setzt eine Coroutine bis zum nächsten Suspensionspunkt oder Ende fort (State-Machine-Schritt).
     *
     * @param co    Coroutine
     * @param value Ergebnis des zuletzt erwarteten Werts
     * @return {@link #SUSPENDED} oder {@link #DONE}
     */
    int resume(CoroutineScheduler.Coroutine co, Object value) {
        Frame f = co.frame;
        Op[] ops = co.fn.ops;
        if (co.pending != null) {
            storeAwaitResult(co.pending, f, value);
            co.pending = null;
        }
        co.state = CoroutineScheduler.Coroutine.RUNNING;
        int pc = f.pc;
        while (true) {
            Op op = ops[pc++];
            switch (op.kind) {
                case OP_EVAL -> op.expr.eval(f);
                case OP_STORE -> f.slots[op.slot] = op.expr.eval(f);
                case OP_STORE_GLOBAL -> op.cell.value = op.expr.eval(f);
                case OP_STORE_FIELD -> ((VJavaAdtValue) op.target.eval(f)).set(op.field, op.expr.eval(f));
                case OP_JUMP_FALSE -> {
                    if (!(Boolean) op.expr.eval(f)) {
                        pc = op.jump;
                    }
                }
                case OP_JUMP -> pc = op.jump;
                case OP_RETURN -> {
                    co.result = op.expr == null ? UNIT : op.expr.eval(f);
                    co.state = CoroutineScheduler.Coroutine.DONE;
                    f.pc = pc;
                    return DONE;
                }
                default -> {
                    Object awaited = op.expr.eval(f);
                    if (awaited == FRAME_AWAIT) {
                        co.state = CoroutineScheduler.Coroutine.WAIT_FRAME;
                    } else if (awaited instanceof SleepAwait s) {
                        co.state = CoroutineScheduler.Coroutine.WAIT_SLEEP;
                        co.sleepRemaining = s.seconds();
                    } else if (awaited instanceof CoroutineScheduler.Coroutine child) {
                        if (child.state == CoroutineScheduler.Coroutine.DONE) {
                            storeAwaitResult(op, f, child.result);
                            continue;
                        }
                        if (child.waiter != null || child == co) {
                            throw new ScriptExecutionException("Coroutine " + child.name()
                                    + " wird bereits erwartet");
                        }
                        child.waiter = co;
                        co.child = child;
                        co.state = CoroutineScheduler.Coroutine.WAIT_CHILD;
                    } else {
                        throw new ScriptExecutionException("Wert ist nicht erwartbar: " + awaited);
                    }
                    co.pending = op;
                    f.pc = pc;
                    return SUSPENDED;
                }
            }
        }
    }

    private static void storeAwaitResult(Object pendingOp, Frame f, Object value) {
        Op op = (Op) pendingOp;
        if (op.slot >= 0) {
            f.slots[op.slot] = value;
        } else if (op.cell != null) {
            op.cell.value = value;
        }
    }

    /**
     * Liefert die übersetzte Funktion zu einem qualifizierten Namen ({@code modul::name}, {@code #1038}).
     *
     * @param qualifiedName qualifizierter Name
     * @return Funktion
     * @throws ScriptExecutionException wenn der Name keine Top-Level-Funktion bezeichnet
     */
    FunctionCode functionCode(String qualifiedName) {
        GlobalCell cell = cells.get(qualifiedName);
        if (cell == null || !(cell.value instanceof Closure cl) || cl.env != null) {
            throw new ScriptExecutionException("Keine Top-Level-Funktion: " + qualifiedName);
        }
        return cl.fn;
    }

    /**
     * Liefert die kanonische Konstruktor-Beschreibung dieses Programms zu einer strukturell gleichen Beschreibung.
     *
     * @param descriptor Beschreibung (z. B. aus einem Schnappschuss)
     * @return registrierte Instanz oder {@code descriptor}, falls unbekannt
     */
    VJavaAdtValue.Descriptor canonicalDescriptor(VJavaAdtValue.Descriptor descriptor) {
        for (VJavaAdtValue.Descriptor known : descriptors.values()) {
            if (known.equals(descriptor)) {
                return known;
            }
        }
        return descriptor;
    }

    /**
     * Liefert die Quellzeile eines Ops ({@code 0} = unbekannt/implizit, {@code #1038}).
     *
     * @param fn Funktion
     * @param pc Op-Index
     * @return Zeile
     */
    static int lineOf(FunctionCode fn, int pc) {
        return pc >= 0 && pc < fn.ops.length ? fn.ops[pc].line : 0;
    }

    /**
     * Liefert die Anzahl der Ops einer Funktion.
     *
     * @param fn Funktion
     * @return Op-Anzahl
     */
    static int opCount(FunctionCode fn) {
        return fn.ops.length;
    }

    /**
     * Liefert den Await-Op vor {@code pc} (das beim Fortsetzen zu bedienende Await, {@code #1038}).
     *
     * @param fn Funktion
     * @param pc Programmzähler nach dem Await
     * @return Op
     * @throws ScriptExecutionException wenn vor {@code pc} kein Await liegt
     */
    static Object awaitOpBefore(FunctionCode fn, int pc) {
        if (pc < 1 || pc > fn.ops.length || fn.ops[pc - 1].kind != OP_AWAIT) {
            throw new ScriptExecutionException("Kein Await vor Op " + pc + " in " + fn.name);
        }
        return fn.ops[pc - 1];
    }

    CoroutineScheduler.Coroutine newCoroutine(String module, String function, Object... args) {
        Object result = call(module, function, args);
        if (!(result instanceof CoroutineScheduler.Coroutine co)) {
            throw new ScriptExecutionException(module + "::" + function + " ist keine 'async def'");
        }
        return co;
    }

    // ---- Ausdrucksknoten ----

    private abstract static class Code {
        abstract Object eval(Frame f);
    }

    private static final class ConstCode extends Code {
        private final Object value;

        ConstCode(Object value) {
            this.value = value;
        }

        @Override
        Object eval(Frame f) {
            return value;
        }
    }

    private static final class LocalCode extends Code {
        private final int depth;
        private final int slot;

        LocalCode(int depth, int slot) {
            this.depth = depth;
            this.slot = slot;
        }

        @Override
        Object eval(Frame f) {
            Frame fr = f;
            for (int i = 0; i < depth; i++) {
                fr = fr.parent;
            }
            return fr.slots[slot];
        }
    }

    private static final class GlobalCode extends Code {
        private final GlobalCell cell;
        private final String name;

        GlobalCode(GlobalCell cell, String name) {
            this.cell = cell;
            this.name = name;
        }

        @Override
        Object eval(Frame f) {
            Object v = cell.value;
            if (v == null) {
                throw new ScriptExecutionException("'" + name + "' ist noch nicht initialisiert");
            }
            return v;
        }
    }

    private final class CallCode extends Code {
        private final Code callee;
        private final Code[] args;

        CallCode(Code callee, Code[] args) {
            this.callee = callee;
            this.args = args;
        }

        @Override
        Object eval(Frame f) {
            Object c = callee.eval(f);
            if (c instanceof Closure cl) {
                FunctionCode fn = cl.fn;
                Frame nf = new Frame(fn.frameSize, cl.env);
                Object[] slots = nf.slots;
                for (int i = 0; i < args.length; i++) {
                    slots[i] = args[i].eval(f);
                }
                return fn.async ? new CoroutineScheduler.Coroutine(VJavaCoreInterpreter.this, fn, nf) : run(fn, nf);
            }
            Object[] vals = args.length == 0 ? NO_ARGS : new Object[args.length];
            for (int i = 0; i < args.length; i++) {
                vals[i] = args[i].eval(f);
            }
            if (c instanceof Builtin b) {
                return b.fn.apply(vals);
            }
            if (c instanceof Ctor k) {
                return new VJavaAdtValue(k.descriptor, vals);
            }
            throw new ScriptExecutionException("Wert ist nicht aufrufbar: " + c);
        }
    }

    private static final class LambdaCode extends Code {
        private final FunctionCode fn;

        LambdaCode(FunctionCode fn) {
            this.fn = fn;
        }

        @Override
        Object eval(Frame f) {
            return new Closure(fn, f);
        }
    }

    private static final class FieldCode extends Code {
        private final Code target;
        private final String field;

        FieldCode(Code target, String field) {
            this.target = target;
            this.field = field;
        }

        @Override
        Object eval(Frame f) {
            return ((VJavaAdtValue) target.eval(f)).get(field);
        }
    }

    private static final class LogicCode extends Code {
        private final boolean and;
        private final Code left;
        private final Code right;

        LogicCode(boolean and, Code left, Code right) {
            this.and = and;
            this.left = left;
            this.right = right;
        }

        @Override
        Object eval(Frame f) {
            boolean l = (Boolean) left.eval(f);
            if (and ? !l : l) {
                return l;
            }
            return right.eval(f);
        }
    }

    private static final class BinaryCode extends Code {
        private final String op;
        private final Code left;
        private final Code right;

        BinaryCode(String op, Code left, Code right) {
            this.op = op;
            this.left = left;
            this.right = right;
        }

        @Override
        Object eval(Frame f) {
            Object a = left.eval(f);
            Object b = right.eval(f);
            if (a instanceof Long x && b instanceof Long y) {
                long l = x;
                long r = y;
                return switch (op) {
                    case "+" -> l + r;
                    case "-" -> l - r;
                    case "*" -> l * r;
                    case "/" -> l / r;
                    case "%" -> l % r;
                    case "==" -> l == r;
                    case "!=" -> l != r;
                    case "<" -> l < r;
                    case "<=" -> l <= r;
                    case ">" -> l > r;
                    default -> l >= r;
                };
            }
            if (a instanceof Double x && b instanceof Double y) {
                double l = x;
                double r = y;
                return switch (op) {
                    case "+" -> l + r;
                    case "-" -> l - r;
                    case "*" -> l * r;
                    case "/" -> l / r;
                    case "%" -> l % r;
                    case "==" -> l == r;
                    case "!=" -> l != r;
                    case "<" -> l < r;
                    case "<=" -> l <= r;
                    case ">" -> l > r;
                    default -> l >= r;
                };
            }
            if (a instanceof String x && b instanceof String y) {
                return switch (op) {
                    case "+" -> x + y;
                    case "==" -> x.equals(y);
                    case "!=" -> !x.equals(y);
                    case "<" -> x.compareTo(y) < 0;
                    case "<=" -> x.compareTo(y) <= 0;
                    case ">" -> x.compareTo(y) > 0;
                    case ">=" -> x.compareTo(y) >= 0;
                    default -> throw new ScriptExecutionException("Operator " + op + " nicht für String definiert");
                };
            }
            return switch (op) {
                case "==" -> Objects.equals(a, b);
                case "!=" -> !Objects.equals(a, b);
                default -> throw new ScriptExecutionException("Operator " + op + " nicht anwendbar auf " + a
                        + ", " + b);
            };
        }
    }

    private static final class UnaryCode extends Code {
        private final boolean not;
        private final Code operand;

        UnaryCode(boolean not, Code operand) {
            this.not = not;
            this.operand = operand;
        }

        @Override
        Object eval(Frame f) {
            Object v = operand.eval(f);
            if (not) {
                return !(Boolean) v;
            }
            if (v instanceof Long l) {
                return -l;
            }
            return -(Double) v;
        }
    }

    private static final class IfCode extends Code {
        private final Code cond;
        private final Code then;
        private final Code otherwise;

        IfCode(Code cond, Code then, Code otherwise) {
            this.cond = cond;
            this.then = then;
            this.otherwise = otherwise;
        }

        @Override
        Object eval(Frame f) {
            return (Boolean) cond.eval(f) ? then.eval(f) : otherwise.eval(f);
        }
    }

    private static final class MatchCode extends Code {
        private final Code scrutinee;
        private final Pat[] patterns;
        private final Code[] guards;
        private final Code[] bodies;

        MatchCode(Code scrutinee, Pat[] patterns, Code[] guards, Code[] bodies) {
            this.scrutinee = scrutinee;
            this.patterns = patterns;
            this.guards = guards;
            this.bodies = bodies;
        }

        @Override
        Object eval(Frame f) {
            Object v = scrutinee.eval(f);
            for (int i = 0; i < patterns.length; i++) {
                // Zweige in Deklarationsreihenfolge: Muster, dann (nur bei Treffer) der when-Guard
                if (patterns[i].match(v, f) && (guards[i] == null || (Boolean) guards[i].eval(f))) {
                    return bodies[i].eval(f);
                }
            }
            throw new ScriptExecutionException("Kein passender match-Zweig für " + v);
        }
    }

    private static final class SafeFieldCode extends Code {
        private final Code target;
        private final String field;

        SafeFieldCode(Code target, String field) {
            this.target = target;
            this.field = field;
        }

        @Override
        Object eval(Frame f) {
            Object t = target.eval(f);
            return t == null ? null : ((VJavaAdtValue) t).get(field);
        }
    }

    private static final class ElvisCode extends Code {
        private final Code left;
        private final Code right;

        ElvisCode(Code left, Code right) {
            this.left = left;
            this.right = right;
        }

        @Override
        Object eval(Frame f) {
            Object v = left.eval(f);
            return v != null ? v : right.eval(f);
        }
    }

    /** Laufzeitwert eines Tupels {@code (a, b, ...)}. */
    private record TupleValue(List<Object> items) {
        @Override
        public String toString() {
            StringBuilder sb = new StringBuilder("(");
            for (int i = 0; i < items.size(); i++) {
                sb.append(i > 0 ? ", " : "").append(items.get(i));
            }
            return sb.append(')').toString();
        }
    }

    private static final class CollectionCode extends Code {
        private final Code[] items;
        private final boolean tuple;

        CollectionCode(Code[] items, boolean tuple) {
            this.items = items;
            this.tuple = tuple;
        }

        @Override
        Object eval(Frame f) {
            List<Object> out = new ArrayList<>(items.length);
            for (Code c : items) {
                out.add(c.eval(f));
            }
            List<Object> view = Collections.unmodifiableList(out);
            return tuple ? new TupleValue(view) : view;
        }
    }

    private abstract static class Pat {
        abstract boolean match(Object v, Frame f);
    }

    private static final class WildPat extends Pat {
        @Override
        boolean match(Object v, Frame f) {
            return true;
        }
    }

    private static final class BindPat extends Pat {
        private final int slot;

        BindPat(int slot) {
            this.slot = slot;
        }

        @Override
        boolean match(Object v, Frame f) {
            f.slots[slot] = v;
            return true;
        }
    }

    private static final class LitPat extends Pat {
        private final Object value;

        LitPat(Object value) {
            this.value = value;
        }

        @Override
        boolean match(Object v, Frame f) {
            return value.equals(v);
        }
    }

    private static final class TuplePat extends Pat {
        private final Pat[] items;

        TuplePat(Pat[] items) {
            this.items = items;
        }

        @Override
        boolean match(Object v, Frame f) {
            if (!(v instanceof TupleValue t) || t.items().size() != items.length) {
                return false;
            }
            for (int i = 0; i < items.length; i++) {
                if (!items[i].match(t.items().get(i), f)) {
                    return false;
                }
            }
            return true;
        }
    }

    private static final class ListPat extends Pat {
        private final Pat[] items;
        private final boolean hasRest;
        private final int restSlot;

        ListPat(Pat[] items, boolean hasRest, int restSlot) {
            this.items = items;
            this.hasRest = hasRest;
            this.restSlot = restSlot;
        }

        @Override
        boolean match(Object v, Frame f) {
            if (!(v instanceof List<?> list) || (hasRest ? list.size() < items.length : list.size() != items.length)) {
                return false;
            }
            for (int i = 0; i < items.length; i++) {
                if (!items[i].match(list.get(i), f)) {
                    return false;
                }
            }
            if (restSlot >= 0) {
                List<Object> rest = new ArrayList<>(list.subList(items.length, list.size()));
                f.slots[restSlot] = Collections.unmodifiableList(rest);
            }
            return true;
        }
    }

    private static final class CtorPat extends Pat {
        private final String typeName;
        private final String ctorName;
        private final Pat[] args;

        CtorPat(String typeName, String ctorName, Pat[] args) {
            this.typeName = typeName;
            this.ctorName = ctorName;
            this.args = args;
        }

        @Override
        boolean match(Object v, Frame f) {
            if (!(v instanceof VJavaAdtValue adt) || !adt.ctorName().equals(ctorName)
                    || !adt.descriptor().typeName().equals(typeName)) {
                return false;
            }
            for (int i = 0; i < args.length; i++) {
                if (!args[i].match(adt.get(i), f)) {
                    return false;
                }
            }
            return true;
        }
    }

    // ---- Übersetzung ----

    private final Map<String, VJavaAdtValue.Descriptor> descriptors = new HashMap<>();

    private void load(List<LinkedModule> modules) {
        List<Runnable> bodies = new ArrayList<>();
        List<Object[]> lets = new ArrayList<>();
        for (LinkedModule m : modules) {
            String mod = m.name();
            for (Decl d : m.unit().decls()) {
                switch (d) {
                    case RecordDecl r -> {
                        VJavaAdtValue.Kind kind = r.kind() == RecordKind.STRUCT
                                ? VJavaAdtValue.Kind.STRUCT : VJavaAdtValue.Kind.RECORD;
                        VJavaAdtValue.Descriptor desc = new VJavaAdtValue.Descriptor(kind, mod + "." + r.name(),
                                r.name(), fieldNames(r.fields()));
                        descriptors.put(mod + "::" + r.name(), desc);
                        cell(mod, r.name()).value = new Ctor(desc);
                    }
                    case EnumDecl e -> {
                        for (VariantDecl v : e.variants()) {
                            VJavaAdtValue.Descriptor desc = new VJavaAdtValue.Descriptor(
                                    VJavaAdtValue.Kind.ENUM_VARIANT, mod + "." + e.name(), v.name(),
                                    fieldNames(v.fields()));
                            descriptors.put(mod + "::" + v.name(), desc);
                            cell(mod, v.name()).value = v.fields().isEmpty() ? new VJavaAdtValue(desc) : new Ctor(desc);
                        }
                    }
                    case FunctionDecl fd -> {
                        FunctionCode fn = new FunctionCode(mod + "::" + fd.name(), fd.params().size(), fd.async());
                        cell(mod, fd.name()).value = new Closure(fn, null);
                        bodies.add(() -> compileFunction(m, fn, fd));
                    }
                    case LetDecl l -> lets.add(new Object[]{m, l});
                    default -> {
                    }
                }
            }
        }
        for (Runnable r : bodies) {
            r.run();
        }
        for (Object[] entry : lets) {
            LinkedModule m = (LinkedModule) entry[0];
            LetDecl l = (LetDecl) entry[1];
            FunctionCode init = new FunctionCode(m.name() + "::<init " + l.name() + ">", 0, false);
            FnCompiler c = new FnCompiler(m, null);
            c.ops.add(new Op(OP_RETURN, c.expr(l.value()), -1, null, null, null));
            init.ops = c.ops.toArray(new Op[0]);
            init.frameSize = c.scope.max;
            cell(m.name(), l.name()).value = run(init, new Frame(init.frameSize, null));
        }
    }

    private static List<String> fieldNames(List<FieldDecl> fields) {
        List<String> names = new ArrayList<>();
        for (FieldDecl f : fields) {
            names.add(f.name());
        }
        return names;
    }

    private GlobalCell cell(String module, String name) {
        return cells.computeIfAbsent(module + "::" + name, k -> new GlobalCell());
    }

    private void compileFunction(LinkedModule m, FunctionCode fn, FunctionDecl fd) {
        FnCompiler c = new FnCompiler(m, null);
        for (Param p : fd.params()) {
            c.scope.declare(p.name());
        }
        c.block(fd.body());
        c.ops.add(new Op(OP_RETURN, null, -1, null, null, null));
        fn.ops = c.ops.toArray(new Op[0]);
        fn.frameSize = c.scope.max;
    }

    private static final class Scope {
        private final Scope parent;
        private final List<Map<String, Integer>> blocks = new ArrayList<>();
        private int max;

        Scope(Scope parent) {
            this.parent = parent;
            blocks.add(new HashMap<>());
        }

        int declare(String name) {
            int slot = max++;
            blocks.get(blocks.size() - 1).put(name, slot);
            return slot;
        }

        int temp() {
            return max++;
        }

        void push() {
            blocks.add(new HashMap<>());
        }

        void pop() {
            blocks.remove(blocks.size() - 1);
        }

        Integer find(String name) {
            for (int i = blocks.size() - 1; i >= 0; i--) {
                Integer s = blocks.get(i).get(name);
                if (s != null) {
                    return s;
                }
            }
            return null;
        }
    }

    private final class FnCompiler {
        private final LinkedModule module;
        private final Scope scope;
        private final List<Op> ops = new ArrayList<>();

        FnCompiler(LinkedModule module, Scope parent) {
            this.module = module;
            this.scope = new Scope(parent);
        }

        void block(List<Stmt> stmts) {
            scope.push();
            for (Stmt s : stmts) {
                stmt(s);
            }
            scope.pop();
        }

        void stmt(Stmt s) {
            int first = ops.size();
            stmtOps(s);
            int line = s.pos() == null ? 0 : s.pos().line();
            for (int i = first; i < ops.size(); i++) {
                if (ops.get(i).line == 0) {
                    ops.get(i).line = line;
                }
            }
        }

        private void stmtOps(Stmt s) {
            switch (s) {
                case LetStmt l -> {
                    if (l.value() instanceof Await a) {
                        Code aw = expr(a.operand());
                        int slot = scope.declare(l.name());
                        ops.add(new Op(OP_AWAIT, aw, slot, null, null, null));
                    } else {
                        Code v = expr(l.value());
                        int slot = scope.declare(l.name());
                        ops.add(new Op(OP_STORE, v, slot, null, null, null));
                    }
                }
                case AssignStmt a -> {
                    Integer slot = scope.find(a.name());
                    GlobalCell gc = slot == null ? globalCell(a.name()) : null;
                    if (a.value() instanceof Await aw) {
                        ops.add(new Op(OP_AWAIT, expr(aw.operand()), slot != null ? slot : -1, gc, null, null));
                    } else if (slot != null) {
                        ops.add(new Op(OP_STORE, expr(a.value()), slot, null, null, null));
                    } else {
                        ops.add(new Op(OP_STORE_GLOBAL, expr(a.value()), -1, gc, null, null));
                    }
                }
                case FieldAssignStmt fa -> ops.add(new Op(OP_STORE_FIELD, expr(fa.value()), -1, null,
                        expr(fa.target()), fa.field()));
                case ExprStmt es -> {
                    if (es.expr() instanceof Await a) {
                        ops.add(new Op(OP_AWAIT, expr(a.operand()), -1, null, null, null));
                    } else {
                        ops.add(new Op(OP_EVAL, expr(es.expr()), -1, null, null, null));
                    }
                }
                case ReturnStmt r -> ops.add(new Op(OP_RETURN, r.value() == null ? null : expr(r.value()), -1,
                        null, null, null));
                case IfStmt i -> {
                    List<Op> ends = new ArrayList<>();
                    for (CondBranch b : i.branches()) {
                        Op jf = new Op(OP_JUMP_FALSE, expr(b.condition()), -1, null, null, null);
                        ops.add(jf);
                        block(b.body());
                        Op end = new Op(OP_JUMP, null, -1, null, null, null);
                        ops.add(end);
                        ends.add(end);
                        jf.jump = ops.size();
                    }
                    block(i.elseBody());
                    for (Op end : ends) {
                        end.jump = ops.size();
                    }
                }
                case WhileStmt w -> {
                    int start = ops.size();
                    Op jf = new Op(OP_JUMP_FALSE, expr(w.condition()), -1, null, null, null);
                    ops.add(jf);
                    block(w.body());
                    Op back = new Op(OP_JUMP, null, -1, null, null, null);
                    back.jump = start;
                    ops.add(back);
                    jf.jump = ops.size();
                }
            }
        }

        private GlobalCell globalCell(String name) {
            Lookup lk = module.lookupValue(name);
            if (!lk.found()) {
                throw new ScriptExecutionException("Unbekannte Variable '" + name + "'");
            }
            return cell(lk.symbol().module(), lk.symbol().name());
        }

        Code expr(Expr e) {
            return switch (e) {
                case IntLit i -> new ConstCode(i.value());
                case FloatLit fl -> new ConstCode(fl.value());
                case StringLit s -> new ConstCode(s.value());
                case BoolLit b -> new ConstCode(b.value());
                case UnitLit ignored -> new ConstCode(UNIT);
                case Name n -> name(n.name());
                case FieldAccess fa -> {
                    if (fa.target() instanceof Name n && resolveLocal(n.name()) == null
                            && module.isNamespace(n.name())) {
                        Lookup lk = module.lookupQualifiedValue(n.name(), fa.field());
                        if (!lk.found()) {
                            throw new ScriptExecutionException("Unzugängliches Symbol " + n.name() + "."
                                    + fa.field() + " (" + lk.error() + ")");
                        }
                        yield globalRef(lk.symbol());
                    }
                    yield new FieldCode(expr(fa.target()), fa.field());
                }
                case Call c -> {
                    Code[] args = new Code[c.args().size()];
                    for (int i = 0; i < args.length; i++) {
                        args[i] = expr(c.args().get(i));
                    }
                    yield new CallCode(expr(c.callee()), args);
                }
                case Lambda lam -> {
                    FunctionCode fn = new FunctionCode("<lambda>", lam.params().size(), false);
                    FnCompiler inner = new FnCompiler(module, scope);
                    for (Param p : lam.params()) {
                        inner.scope.declare(p.name());
                    }
                    inner.ops.add(new Op(OP_RETURN, inner.expr(lam.body()), -1, null, null, null));
                    fn.ops = inner.ops.toArray(new Op[0]);
                    fn.frameSize = inner.scope.max;
                    yield new LambdaCode(fn);
                }
                case Binary b -> {
                    if (b.op().equals("&&") || b.op().equals("||")) {
                        yield new LogicCode(b.op().equals("&&"), expr(b.left()), expr(b.right()));
                    }
                    yield new BinaryCode(b.op(), expr(b.left()), expr(b.right()));
                }
                case Unary u -> new UnaryCode(u.op().equals("!"), expr(u.operand()));
                case IfExpr i -> new IfCode(expr(i.condition()), expr(i.then()), expr(i.otherwise()));
                case Match m -> {
                    Code scrut = expr(m.scrutinee());
                    Pat[] pats = new Pat[m.arms().size()];
                    Code[] guards = new Code[m.arms().size()];
                    Code[] bodies = new Code[m.arms().size()];
                    for (int i = 0; i < pats.length; i++) {
                        MatchArm arm = m.arms().get(i);
                        scope.push();
                        pats[i] = pattern(arm.pattern());
                        guards[i] = arm.guard() != null ? expr(arm.guard()) : null;
                        bodies[i] = expr(arm.body());
                        scope.pop();
                    }
                    yield new MatchCode(scrut, pats, guards, bodies);
                }
                case Await a -> throw new ScriptExecutionException("'await' an unzulässiger Position");
                case NullLit ignored -> new ConstCode(null);
                case SafeFieldAccess sa -> new SafeFieldCode(expr(sa.target()), sa.field());
                case Elvis el -> new ElvisCode(expr(el.left()), expr(el.right()));
                case TupleLit tl -> new CollectionCode(exprs(tl.items()), true);
                case ListLit ll -> new CollectionCode(exprs(ll.items()), false);
            };
        }

        private Code[] exprs(List<Expr> items) {
            Code[] out = new Code[items.size()];
            for (int i = 0; i < out.length; i++) {
                out[i] = expr(items.get(i));
            }
            return out;
        }

        private Pat pattern(Pattern p) {
            return switch (p) {
                case WildcardPattern ignored -> new WildPat();
                case BindPattern b -> new BindPat(scope.declare(b.name()));
                case LiteralPattern l -> new LitPat(((ConstCode) literal(l.literal())).value);
                case TuplePattern tp -> {
                    Pat[] items = new Pat[tp.items().size()];
                    for (int i = 0; i < items.length; i++) {
                        items[i] = pattern(tp.items().get(i));
                    }
                    yield new TuplePat(items);
                }
                case ListPattern lp -> {
                    Pat[] items = new Pat[lp.items().size()];
                    for (int i = 0; i < items.length; i++) {
                        items[i] = pattern(lp.items().get(i));
                    }
                    yield new ListPat(items, lp.hasRest(), lp.rest() != null ? scope.declare(lp.rest()) : -1);
                }
                case CtorPattern c -> {
                    Lookup lk = module.lookupValue(c.name());
                    if (!lk.found()) {
                        throw new ScriptExecutionException("Unbekannter Konstruktor " + c.name());
                    }
                    VJavaAdtValue.Descriptor desc = descriptors.get(lk.symbol().key());
                    Pat[] args = new Pat[c.args().size()];
                    for (int i = 0; i < args.length; i++) {
                        args[i] = pattern(c.args().get(i));
                    }
                    yield new CtorPat(desc.typeName(), desc.ctorName(), args);
                }
            };
        }

        private Code literal(Expr e) {
            if (e instanceof Unary u && u.operand() instanceof IntLit i) {
                return new ConstCode(-i.value());
            }
            if (e instanceof Unary u && u.operand() instanceof FloatLit fl) {
                return new ConstCode(-fl.value());
            }
            return expr(e);
        }

        private int[] resolveLocal(String name) {
            int depth = 0;
            for (Scope s = scope; s != null; s = s.parent, depth++) {
                Integer slot = s.find(name);
                if (slot != null) {
                    return new int[]{depth, slot};
                }
            }
            return null;
        }

        private Code name(String name) {
            int[] local = resolveLocal(name);
            if (local != null) {
                return new LocalCode(local[0], local[1]);
            }
            Lookup lk = module.lookupValue(name);
            if (lk.found()) {
                return globalRef(lk.symbol());
            }
            Object builtin = builtins.get(name);
            if (builtin != null) {
                return new ConstCode(builtin);
            }
            throw new ScriptExecutionException("Unbekannter Bezeichner '" + name + "'");
        }

        private Code globalRef(SymbolRef ref) {
            GlobalCell gc = cell(ref.module(), ref.name());
            return new GlobalCode(gc, ref.key());
        }
    }

    @Override
    public String toString() {
        return "VJavaCoreInterpreter" + cells.keySet();
    }
}
