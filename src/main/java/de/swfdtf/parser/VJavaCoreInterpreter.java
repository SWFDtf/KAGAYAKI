package de.swfdtf.parser;

import de.swfdtf.parser.VJavaConcurrency.Channel;
import de.swfdtf.parser.VJavaConcurrency.ChannelOp;
import de.swfdtf.parser.VJavaConcurrency.GroupAwait;
import de.swfdtf.parser.VJavaConcurrency.GroupKind;
import de.swfdtf.parser.VJavaConcurrency.SelectResult;
import de.swfdtf.parser.VJavaConcurrency.SelectWait;
import de.swfdtf.parser.VJavaConcurrency.TaskScope;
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
import de.swfdtf.parser.VJavaCoreAst.ImplDecl;
import de.swfdtf.parser.VJavaCoreAst.IntLit;
import de.swfdtf.parser.VJavaCoreAst.Lambda;
import de.swfdtf.parser.VJavaCoreAst.LetDecl;
import de.swfdtf.parser.VJavaCoreAst.LetStmt;
import de.swfdtf.parser.VJavaCoreAst.ListLit;
import de.swfdtf.parser.VJavaCoreAst.ListPattern;
import de.swfdtf.parser.VJavaCoreAst.LiteralPattern;
import de.swfdtf.parser.VJavaCoreAst.LocalFunStmt;
import de.swfdtf.parser.VJavaCoreAst.Match;
import de.swfdtf.parser.VJavaCoreAst.MatchArm;
import de.swfdtf.parser.VJavaCoreAst.MethodSig;
import de.swfdtf.parser.VJavaCoreAst.ModuleUnit;
import de.swfdtf.parser.VJavaCoreAst.Name;
import de.swfdtf.parser.VJavaCoreAst.NullLit;
import de.swfdtf.parser.VJavaCoreAst.Param;
import de.swfdtf.parser.VJavaCoreAst.Pattern;
import de.swfdtf.parser.VJavaCoreAst.RecordDecl;
import de.swfdtf.parser.VJavaCoreAst.RecordKind;
import de.swfdtf.parser.VJavaCoreAst.ReturnStmt;
import de.swfdtf.parser.VJavaCoreAst.SafeFieldAccess;
import de.swfdtf.parser.VJavaCoreAst.SelectArm;
import de.swfdtf.parser.VJavaCoreAst.SelectKind;
import de.swfdtf.parser.VJavaCoreAst.SelectStmt;
import de.swfdtf.parser.VJavaCoreAst.Stmt;
import de.swfdtf.parser.VJavaCoreAst.StringLit;
import de.swfdtf.parser.VJavaCoreAst.TaskScopeStmt;
import de.swfdtf.parser.VJavaCoreAst.TraitDecl;
import de.swfdtf.parser.VJavaCoreAst.TupleLit;
import de.swfdtf.parser.VJavaCoreAst.TuplePattern;
import de.swfdtf.parser.VJavaCoreAst.TypePattern;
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
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Ausführungsschicht der vJava-Kernsprache: übersetzt typgeprüfte Module in slot-adressierte Ausdrucksbäume und
 * flache Op-Arrays und führt sie aus ({@code #1023}, {@code #1025}).
 *
 * <p><b>Stackless-Coroutine-Compiler:</b> Jeder Funktionsrumpf wird in ein flaches Op-Array mit Sprungzielen
 * übersetzt (strukturierte Kontrollflüsse werden zu {@code JUMP}/{@code JUMP_FALSE}). Ein {@code await} ist ein
 * eigener {@code AWAIT}-Op und damit ein Zustand der State-Machine: Beim Suspendieren werden nur Programmzähler und
 * Slot-Array im {@link CoroutineScheduler.Coroutine}-Frame gehalten, nicht der Java-Stack. Fortgesetzt wird durch
 * {@link CoroutineScheduler#update(double)} auf dem aufrufenden Thread, ohne OS-Threads.</p>
 *
 * <p><b>Closures ({@code #1031}):</b> Eine Variable, die eine verschachtelte Funktion oder ein Lambda einfängt,
 * liegt in einer {@link Cell} statt direkt im Slot. Jede Ausführung ihrer Deklaration erzeugt eine neue Cell (so
 * bekommt jede Schleifeniteration eigene Upvalues); beim Erzeugen der Closure werden die Cells (nicht die Werte)
 * in deren Upvalue-Array kopiert. Alle Closures desselben Aufrufs teilen sich daher denselben Capture-Cell-Zustand,
 * und der Zustand überlebt das Verlassen des erzeugenden Scopes oder Aufrufs.</p>
 *
 * <p><b>Endrekursion ({@code #1035}):</b> Aufrufe in Endposition einer {@code @tailrec}-Funktion liefern einen
 * Marker mit den neuen Argumenten; {@code RETURN} kopiert sie in die Parameter-Slots und springt auf den Anfang.</p>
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
    private static final Object TAIL = new Object();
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
    private static final int OP_BOX_PARAM = 8;
    private static final int OP_SELECT = 9;
    private static final int OP_SCOPE_ENTER = 10;
    private static final int OP_SCOPE_JOIN = 11;
    private static final int OP_SCOPE_CLOSE = 12;
    private static final int OP_YIELD = 13;
    /** Marker: ein Generator hat bei {@code yield} angehalten ({@code #1061}). */
    private static final Object YIELDED = new Object();

    /** Speichermodi eines Variablenzugriffs. */
    private static final int M_PLAIN = 0;
    private static final int M_DECL_BOX = 1;
    private static final int M_BOX = 2;
    private static final int M_UP = 3;

    private final Map<String, GlobalCell> cells = new HashMap<>();
    private final Map<String, Object> builtins = new HashMap<>();
    private final List<String> output = new ArrayList<>();
    private final Set<Object> boxedDecls = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Map<String, Map<String, Object>> methods = new HashMap<>();
    private final Map<String, Map<String, Closure>> traitDefaults = new HashMap<>();
    private VJavaTypeChecker.Result checked;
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
        builtins.put("atan2", new Builtin("atan2", a -> Math.atan2((Double) a[0], (Double) a[1])));
        builtins.put(VJavaContracts.CONTRACT, new Builtin(VJavaContracts.CONTRACT, a -> {
            if (!(Boolean) a[0]) {
                throw new ContractViolationException((String) a[1], (String) a[2], (int) (long) (Long) a[3]);
            }
            return UNIT;
        }));
        builtins.put(VJavaLowering.REFINE, new Builtin(VJavaLowering.REFINE, a -> {
            long v = (Long) a[0];
            if (v < (Long) a[1] || v >= (Long) a[2]) {
                throw new ContractViolationException("refinement", (String) a[3], (int) (long) (Long) a[4]);
            }
            return a[0];
        }));
        builtins.put(VJavaLowering.NON_EMPTY, new Builtin(VJavaLowering.NON_EMPTY, a -> {
            if (a[0] instanceof java.util.List<?> list && list.isEmpty()) {
                throw new ContractViolationException("NonEmptyList", "<core>", 0);
            }
            return a[0];
        }));
        builtins.put("frame", new Builtin("frame", a -> FRAME_AWAIT));
        builtins.put("take", new Builtin("take", a -> ((Generator) a[0]).take((Long) a[1])));
        builtins.put("sleep", new Builtin("sleep", a -> new SleepAwait((Double) a[0])));
        builtins.put("trace", new Builtin("trace", a -> {
            appendTrace((Long) a[0]);
            return UNIT;
        }));
        registerHigherOrderBuiltins();
        registerConcurrencyBuiltins();
        registerPreludeMethods();
    }

    /** {@code map}, {@code filter}, {@code fold} über Listen ({@code #1031}). */
    private void registerHigherOrderBuiltins() {
        builtins.put("map", new Builtin("map", a -> {
            List<?> xs = (List<?>) a[0];
            List<Object> out = new ArrayList<>(xs.size());
            for (Object x : xs) {
                out.add(invoke(a[1], x));
            }
            return Collections.unmodifiableList(out);
        }));
        builtins.put("filter", new Builtin("filter", a -> {
            List<?> xs = (List<?>) a[0];
            List<Object> out = new ArrayList<>();
            for (Object x : xs) {
                if ((Boolean) invoke(a[1], x)) {
                    out.add(x);
                }
            }
            return Collections.unmodifiableList(out);
        }));
        builtins.put("$map", builtins.get("map"));
        builtins.put("$filter", builtins.get("filter"));
        builtins.put("fold", new Builtin("fold", a -> {
            Object acc = a[1];
            for (Object x : (List<?>) a[0]) {
                acc = invoke(a[2], acc, x);
            }
            return acc;
        }));
    }

    /** Kanäle, Tasks und strukturierte Nebenläufigkeit ({@code #1032}, {@code #1033}). */
    private void registerConcurrencyBuiltins() {
        builtins.put("channel", new Builtin("channel", a -> new Channel((int) (long) (Long) a[0])));
        builtins.put("send", new Builtin("send", a -> new ChannelOp((Channel) a[0], true, a[1])));
        builtins.put("recv", new Builtin("recv", a -> new ChannelOp((Channel) a[0], false, null)));
        builtins.put("close", new Builtin("close", a -> {
            ((Channel) a[0]).close();
            return UNIT;
        }));
        builtins.put("spawn", new Builtin("spawn", a -> {
            ((TaskScope) a[0]).spawn((CoroutineScheduler.Coroutine) a[1]);
            return a[1];
        }));
        builtins.put("cancel", new Builtin("cancel", a -> {
            ((TaskScope) a[0]).cancelAll();
            return UNIT;
        }));
        builtins.put("cancel_task", new Builtin("cancel_task", a -> {
            ((CoroutineScheduler.Coroutine) a[0]).cancel();
            return UNIT;
        }));
        builtins.put("is_cancelled", new Builtin("is_cancelled",
                a -> ((CoroutineScheduler.Coroutine) a[0]).isCancelled()));
        builtins.put("await_all", new Builtin("await_all",
                a -> new GroupAwait(GroupKind.ALL, coroutines((List<?>) a[0]), null)));
        builtins.put("await_race", new Builtin("await_race",
                a -> new GroupAwait(GroupKind.RACE, coroutines((List<?>) a[0]), null)));
    }

    private static List<CoroutineScheduler.Coroutine> coroutines(List<?> items) {
        List<CoroutineScheduler.Coroutine> out = new ArrayList<>(items.size());
        for (Object o : items) {
            out.add((CoroutineScheduler.Coroutine) o);
        }
        return out;
    }

    /** Laufzeit der eingebauten {@code impl}s des Preludes ({@code Comparable}, {@code Clone}). */
    private void registerPreludeMethods() {
        Builtin identity = new Builtin("clone", a -> a[0]);
        for (String t : List.of("Int", "Float", "Bool", "String")) {
            methods.computeIfAbsent(t, k -> new HashMap<>()).put("clone", identity);
        }
        methods.get("Int").put("compare", new Builtin("compare", a -> (long) Long.compare((Long) a[0], (Long) a[1])));
        methods.get("Float").put("compare",
                new Builtin("compare", a -> (long) Double.compare((Double) a[0], (Double) a[1])));
        methods.get("String").put("compare",
                new Builtin("compare", a -> (long) Integer.signum(((String) a[0]).compareTo((String) a[1]))));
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
        in.checked = checked;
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
            Frame nf = new Frame(cl.fn.frameSize, cl.upvals);
            System.arraycopy(args, 0, nf.slots, 0, args.length);
            return cl.fn.async ? new CoroutineScheduler.Coroutine(this, cl.fn, nf) : run(cl.fn, nf);
        }
        if (callee instanceof Builtin b) {
            return b.fn.apply(args);
        }
        if (callee instanceof Ctor k) {
            return k.newtype ? args[0] : new VJavaAdtValue(k.descriptor, args);
        }
        if (callee instanceof Bound b) {
            Object[] all = new Object[args.length + 1];
            all[0] = b.receiver;
            System.arraycopy(args, 0, all, 1, args.length);
            return invoke(b.method, all);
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

    /** Capture-Cell: gemeinsamer veränderlicher Speicher einer eingefangenen Variablen ({@code #1031}). */
    static final class Cell {
        Object value;

        Cell(Object value) {
            this.value = value;
        }

        @Override
        public String toString() {
            return "<cell " + value + ">";
        }
    }

    /** Slot-Frame eines Funktions- oder Lambda-Aufrufs. */
    static final class Frame {
        final Object[] slots;
        final Cell[] upvals;
        int pc;
        Object[] tailArgs;
        Object yielded;
        boolean resumed;

        Frame(int size, Cell[] upvals) {
            this.slots = new Object[size];
            this.upvals = upvals;
        }
    }

    /** Übersetzte Funktion: Op-Array (State-Machine) plus Frame-Größe. */
    static final class FunctionCode {
        final String name;
        final int paramCount;
        final boolean async;
        boolean generator;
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

    private record Closure(FunctionCode fn, Cell[] upvals) {
        @Override
        public String toString() {
            return "<fn " + fn.name + ">";
        }
    }

    /** Methode samt gebundenem Empfänger ({@code x.m} ohne Aufruf). */
    private record Bound(Object receiver, Object method) {
    }

    @FunctionalInterface
    private interface BuiltinFn {
        Object apply(Object[] args);
    }

    private record Builtin(String name, BuiltinFn fn) {
    }

    private record Ctor(VJavaAdtValue.Descriptor descriptor, boolean newtype) {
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
        private int mode;
        private int jump;
        private SelectPlan select;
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

    /** Übersetzter {@code select}: Kanal-/Wertausdrücke, Zweigziele und Bindungen. */
    private static final class SelectPlan {
        private final boolean[] send;
        private final Code[] channels;
        private final Code[] values;
        private final int[] targets;
        private final int[] bindSlot;
        private final int[] bindMode;
        private int elseTarget = -1;

        SelectPlan(int arms) {
            send = new boolean[arms];
            channels = new Code[arms];
            values = new Code[arms];
            targets = new int[arms];
            bindSlot = new int[arms];
            bindMode = new int[arms];
        }
    }

    private static void storeInto(Frame f, int slot, int mode, Object value) {
        switch (mode) {
            case M_PLAIN -> f.slots[slot] = value;
            case M_DECL_BOX -> f.slots[slot] = new Cell(value);
            case M_BOX -> ((Cell) f.slots[slot]).value = value;
            default -> f.upvals[slot].value = value;
        }
    }

    // ---- Ausführung ----

    /** Verzögerte Folge einer {@code gen fn}: eigener Frame, der je Element bis zum nächsten {@code yield} läuft. */
    private final class Generator {
        private final FunctionCode fn;
        private final Frame frame;
        private boolean done;

        Generator(FunctionCode fn, Frame frame) {
            this.fn = fn;
            this.frame = frame;
        }

        /** Zieht höchstens {@code count} Elemente; nach dem letzten läuft der Rumpf nicht weiter. */
        List<Object> take(long count) {
            List<Object> out = new ArrayList<>();
            while (!done && out.size() < count) {
                frame.resumed = true;
                if (run(fn, frame) == YIELDED) {
                    out.add(frame.yielded);
                } else {
                    done = true;
                }
            }
            return Collections.unmodifiableList(out);
        }

        @Override
        public String toString() {
            return "<generator " + fn.name + ">";
        }
    }

    private Object run(FunctionCode fn, Frame f) {
        if (fn.generator && !f.resumed) {
            return new Generator(fn, f);
        }
        Op[] ops = fn.ops;
        int pc = f.pc;
        while (true) {
            Op op = ops[pc++];
            switch (op.kind) {
                case OP_EVAL -> op.expr.eval(f);
                case OP_STORE -> {
                    Object v = op.expr.eval(f);
                    if (op.mode == M_PLAIN) {
                        f.slots[op.slot] = v;
                    } else {
                        storeInto(f, op.slot, op.mode, v);
                    }
                }
                case OP_STORE_GLOBAL -> op.cell.value = op.expr.eval(f);
                case OP_STORE_FIELD -> ((VJavaAdtValue) op.target.eval(f)).set(op.field, op.expr.eval(f));
                case OP_JUMP_FALSE -> {
                    if (!(Boolean) op.expr.eval(f)) {
                        pc = op.jump;
                    }
                }
                case OP_JUMP -> pc = op.jump;
                case OP_BOX_PARAM -> f.slots[op.slot] = new Cell(f.slots[op.slot]);
                case OP_YIELD -> {
                    f.yielded = op.expr.eval(f);
                    f.pc = pc;
                    return YIELDED;
                }
                case OP_RETURN -> {
                    Object r = op.expr == null ? UNIT : op.expr.eval(f);
                    if (r != TAIL) {
                        return r;
                    }
                    Object[] next = f.tailArgs;
                    f.tailArgs = null;
                    System.arraycopy(next, 0, f.slots, 0, next.length);
                    pc = 0;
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
        int pc = f.pc;
        if (value instanceof VJavaConcurrency.Failure failure) {
            co.pending = null;
            throw failure.error();
        }
        if (co.pending != null) {
            Op p = (Op) co.pending;
            co.pending = null;
            if (p.kind == OP_SELECT) {
                SelectResult sr = (SelectResult) value;
                bindSelected(f, p.select, sr.arm(), sr.value());
                pc = p.select.targets[sr.arm()];
            } else {
                storeAwaitResult(p, f, value);
            }
        }
        co.state = CoroutineScheduler.Coroutine.RUNNING;
        while (true) {
            Op op = ops[pc++];
            switch (op.kind) {
                case OP_EVAL -> op.expr.eval(f);
                case OP_STORE -> storeInto(f, op.slot, op.mode, op.expr.eval(f));
                case OP_STORE_GLOBAL -> op.cell.value = op.expr.eval(f);
                case OP_STORE_FIELD -> ((VJavaAdtValue) op.target.eval(f)).set(op.field, op.expr.eval(f));
                case OP_JUMP_FALSE -> {
                    if (!(Boolean) op.expr.eval(f)) {
                        pc = op.jump;
                    }
                }
                case OP_JUMP -> {
                    boolean backEdge = op.jump < pc;
                    pc = op.jump;
                    if (backEdge && co.scheduler.preempt != null && co.scheduler.preempt.getAsBoolean()) {
                        // Zeitbudget erschöpft (#1120): an der Schleifenkante unterbrechen, später dort weiter.
                        co.state = CoroutineScheduler.Coroutine.READY;
                        f.pc = pc;
                        return SUSPENDED;
                    }
                }
                case OP_BOX_PARAM -> f.slots[op.slot] = new Cell(f.slots[op.slot]);
                case OP_SCOPE_ENTER -> {
                    TaskScope ts = new TaskScope(co);
                    co.openScopes().add(ts);
                    f.slots[op.slot] = ts;
                }
                case OP_SCOPE_CLOSE -> {
                    TaskScope ts = (TaskScope) f.slots[op.slot];
                    ts.cancelAll();
                    co.openScopes().remove(ts);
                }
                case OP_SCOPE_JOIN -> {
                    TaskScope ts = (TaskScope) f.slots[op.slot];
                    GroupAwait join = new GroupAwait(GroupKind.JOIN, null, ts);
                    if (join.check() == VJavaConcurrency.NOT_READY) {
                        ts.joinWaiter = co;
                        parkOnGroup(co, join);
                        f.pc = pc - 1;
                        return SUSPENDED;
                    }
                    ts.joinWaiter = null;
                    co.openScopes().remove(ts);
                    if (ts.failure() != null) {
                        throw ts.failure();
                    }
                }
                case OP_SELECT -> {
                    SelectPlan sp = op.select;
                    int n = sp.send.length;
                    Channel[] chans = new Channel[n];
                    Object[] vals = new Object[n];
                    for (int i = 0; i < n; i++) {
                        chans[i] = (Channel) sp.channels[i].eval(f);
                        if (sp.send[i]) {
                            vals[i] = sp.values[i].eval(f);
                        }
                    }
                    int chosen = -1;
                    for (int i = 0; i < n && chosen < 0; i++) {
                        if (sp.send[i]) {
                            if (chans[i].trySend(vals[i])) {
                                chosen = i;
                            }
                        } else {
                            Object r = chans[i].tryRecv();
                            if (r != VJavaConcurrency.NOT_READY) {
                                bindSelected(f, sp, i, r == VJavaConcurrency.CLOSED ? null : r);
                                chosen = i;
                            }
                        }
                    }
                    if (chosen >= 0) {
                        pc = sp.targets[chosen];
                        continue;
                    }
                    if (sp.elseTarget >= 0) {
                        pc = sp.elseTarget;
                        continue;
                    }
                    SelectWait w = new SelectWait(co, false);
                    for (int i = 0; i < n; i++) {
                        if (sp.send[i]) {
                            chans[i].enqueueSend(w, i, vals[i]);
                        } else {
                            chans[i].enqueueRecv(w, i);
                        }
                    }
                    co.waitSelect = w;
                    co.state = CoroutineScheduler.Coroutine.WAIT_CHANNEL;
                    co.pending = op;
                    f.pc = pc;
                    return SUSPENDED;
                }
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
                        if (child.isCancelled() || child.isFailed()) {
                            throw child.terminationError();
                        }
                        if (child.waiter != null || child == co) {
                            throw new ScriptExecutionException("Coroutine " + child.name()
                                    + " wird bereits erwartet");
                        }
                        child.waiter = co;
                        co.child = child;
                        co.state = CoroutineScheduler.Coroutine.WAIT_CHILD;
                    } else if (awaited instanceof ChannelOp cop) {
                        Object r = cop.tryNow();
                        if (r != VJavaConcurrency.NOT_READY) {
                            storeAwaitResult(op, f, r);
                            continue;
                        }
                        cop.park(co);
                        co.state = CoroutineScheduler.Coroutine.WAIT_CHANNEL;
                    } else if (awaited instanceof GroupAwait g) {
                        Object r = g.check();
                        if (r instanceof VJavaConcurrency.Failure fl) {
                            throw fl.error();
                        }
                        if (r != VJavaConcurrency.NOT_READY) {
                            storeAwaitResult(op, f, r);
                            continue;
                        }
                        parkOnGroup(co, g);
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

    /** Parkt die Coroutine, bis die Gruppe erfüllt ist; noch nicht gestartete Mitglieder werden gestartet. */
    private static void parkOnGroup(CoroutineScheduler.Coroutine co, GroupAwait g) {
        co.state = CoroutineScheduler.Coroutine.WAIT_GROUP;
        co.group = g;
        for (CoroutineScheduler.Coroutine m : g.members()) {
            if (!m.isTerminated()) {
                m.addGroupWaiter(co);
                if (!m.isRegistered()) {
                    co.scheduler().register(m);
                }
            }
        }
    }

    private static void bindSelected(Frame f, SelectPlan sp, int arm, Object value) {
        if (sp.bindSlot[arm] >= 0) {
            storeInto(f, sp.bindSlot[arm], sp.bindMode[arm], value);
        }
    }

    private static void storeAwaitResult(Object pendingOp, Frame f, Object value) {
        Op op = (Op) pendingOp;
        if (op.slot >= 0) {
            storeInto(f, op.slot, op.mode, value);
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
        if (cell == null || !(cell.value instanceof Closure cl) || cl.upvals != null) {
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

    /** Lesen einer lokalen, nicht eingefangenen Variablen. */
    private static final class LocalCode extends Code {
        private final int slot;

        LocalCode(int slot) {
            this.slot = slot;
        }

        @Override
        Object eval(Frame f) {
            return f.slots[slot];
        }
    }

    /** Lesen einer lokalen Variablen, die in einer Capture-Cell liegt. */
    private static final class BoxCode extends Code {
        private final int slot;

        BoxCode(int slot) {
            this.slot = slot;
        }

        @Override
        Object eval(Frame f) {
            return ((Cell) f.slots[slot]).value;
        }
    }

    /** Lesen einer eingefangenen Variablen der umgebenden Funktion. */
    private static final class UpvalCode extends Code {
        private final int index;

        UpvalCode(int index) {
            this.index = index;
        }

        @Override
        Object eval(Frame f) {
            return f.upvals[index].value;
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
                Frame nf = new Frame(fn.frameSize, cl.upvals);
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
                return k.newtype ? vals[0] : new VJavaAdtValue(k.descriptor, vals);
            }
            if (c instanceof Bound b) {
                return invoke(b, vals);
            }
            throw new ScriptExecutionException("Wert ist nicht aufrufbar: " + c);
        }
    }

    /** Aufruf in Endposition einer {@code @tailrec}-Funktion: liefert den Marker {@link #TAIL}. */
    private static final class TailCallCode extends Code {
        private final Code[] args;

        TailCallCode(Code[] args) {
            this.args = args;
        }

        @Override
        Object eval(Frame f) {
            Object[] vals = new Object[args.length];
            for (int i = 0; i < args.length; i++) {
                vals[i] = args[i].eval(f);
            }
            f.tailArgs = vals;
            return TAIL;
        }
    }

    private final class LambdaCode extends Code {
        private final FunctionCode fn;
        private final boolean[] fromLocal;
        private final int[] index;

        LambdaCode(FunctionCode fn, List<int[]> upvals) {
            this.fn = fn;
            this.fromLocal = new boolean[upvals.size()];
            this.index = new int[upvals.size()];
            for (int i = 0; i < index.length; i++) {
                fromLocal[i] = upvals.get(i)[0] == 1;
                index[i] = upvals.get(i)[1];
            }
        }

        @Override
        Object eval(Frame f) {
            Cell[] cs = new Cell[index.length];
            for (int i = 0; i < cs.length; i++) {
                cs[i] = fromLocal[i] ? (Cell) f.slots[index[i]] : f.upvals[index[i]];
            }
            return new Closure(fn, cs);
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

    /** Typschlüssel eines Laufzeitwerts für den {@code impl}-Dispatch ({@code #1037}). */
    private static String typeKeyOf(Object v) {
        if (v instanceof Long) {
            return "Int";
        }
        if (v instanceof Double) {
            return "Float";
        }
        if (v instanceof Boolean) {
            return "Bool";
        }
        if (v instanceof String) {
            return "String";
        }
        if (v instanceof VJavaAdtValue adt) {
            return adt.descriptor().typeName();
        }
        if (v == UNIT) {
            return "Unit";
        }
        if (v instanceof List<?>) {
            return VJavaType.LIST;
        }
        return null;
    }

    private Object findMethod(Object receiver, String name, String staticKey) {
        String key = staticKey != null ? staticKey : typeKeyOf(receiver);
        Map<String, Object> table = key == null ? null : methods.get(key);
        Object m = table == null ? null : table.get(name);
        if (m == null) {
            throw new ScriptExecutionException("Methode '" + name + "' ist für '" + key
                    + "' nicht implementiert (im impl nur als Signatur vorhanden)");
        }
        return m;
    }

    /** {@code x.m} ohne Aufruf: Methode mit gebundenem Empfänger. */
    private final class MethodRefCode extends Code {
        private final Code target;
        private final String name;
        private final String staticKey;

        MethodRefCode(Code target, String name, String staticKey) {
            this.target = target;
            this.name = name;
            this.staticKey = staticKey;
        }

        @Override
        Object eval(Frame f) {
            Object recv = target.eval(f);
            return new Bound(recv, findMethod(recv, name, staticKey));
        }
    }

    /** {@code x.m(args)}: Methodenaufruf über {@code impl}/Trait ({@code #1037}), Dispatch nach Laufzeittyp. */
    private final class MethodCallCode extends Code {
        private final Code target;
        private final String name;
        private final String staticKey;
        private final Code[] args;

        MethodCallCode(Code target, String name, String staticKey, Code[] args) {
            this.target = target;
            this.name = name;
            this.staticKey = staticKey;
            this.args = args;
        }

        @Override
        Object eval(Frame f) {
            Object recv = target.eval(f);
            Object m = findMethod(recv, name, staticKey);
            if (m instanceof Closure cl) {
                FunctionCode fn = cl.fn;
                Frame nf = new Frame(fn.frameSize, cl.upvals);
                nf.slots[0] = recv;
                for (int i = 0; i < args.length; i++) {
                    nf.slots[i + 1] = args[i].eval(f);
                }
                return fn.async ? new CoroutineScheduler.Coroutine(VJavaCoreInterpreter.this, fn, nf) : run(fn, nf);
            }
            Object[] vals = new Object[args.length + 1];
            vals[0] = recv;
            for (int i = 0; i < args.length; i++) {
                vals[i + 1] = args[i].eval(f);
            }
            return invoke(m, vals);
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
    record TupleValue(List<Object> items) {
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
        private final boolean boxed;

        BindPat(int slot, boolean boxed) {
            this.slot = slot;
            this.boxed = boxed;
        }

        @Override
        boolean match(Object v, Frame f) {
            f.slots[slot] = boxed ? new Cell(v) : v;
            return true;
        }
    }

    /** Typmuster {@code x: T}: prüft den Laufzeittyp und bindet optional ({@code #1036}). */
    private static final class TypePat extends Pat {
        private final Predicate<Object> test;
        private final int slot;
        private final boolean boxed;

        TypePat(Predicate<Object> test, int slot, boolean boxed) {
            this.test = test;
            this.slot = slot;
            this.boxed = boxed;
        }

        @Override
        boolean match(Object v, Frame f) {
            if (!test.test(v)) {
                return false;
            }
            if (slot >= 0) {
                f.slots[slot] = boxed ? new Cell(v) : v;
            }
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
        private final boolean restBoxed;

        ListPat(Pat[] items, boolean hasRest, int restSlot, boolean restBoxed) {
            this.items = items;
            this.hasRest = hasRest;
            this.restSlot = restSlot;
            this.restBoxed = restBoxed;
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
                Object restValue = Collections.unmodifiableList(rest);
                f.slots[restSlot] = restBoxed ? new Cell(restValue) : restValue;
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

    /** Laufzeittest zu einem Typ (für Typmuster auf Union-Typen). */
    private Predicate<Object> typeTest(VJavaType type) {
        VJavaType t = VJavaType.prune(type);
        if (t instanceof VJavaType.Con c) {
            String id = c.id();
            if (id.equals(VJavaType.UNION)) {
                List<Predicate<Object>> parts = new ArrayList<>();
                for (VJavaType m : c.args()) {
                    parts.add(typeTest(m));
                }
                return v -> {
                    for (Predicate<Object> p : parts) {
                        if (p.test(v)) {
                            return true;
                        }
                    }
                    return false;
                };
            }
            if (id.equals(VJavaType.NULLABLE)) {
                Predicate<Object> inner = typeTest(c.args().get(0));
                return v -> v == null || inner.test(v);
            }
            return switch (id) {
                case "Int" -> v -> v instanceof Long;
                case "Float" -> v -> v instanceof Double;
                case "Bool" -> v -> v instanceof Boolean;
                case "String" -> v -> v instanceof String;
                case "Unit" -> v -> v == UNIT;
                case VJavaType.LIST -> v -> v instanceof List<?>;
                case VJavaType.CHANNEL -> v -> v instanceof Channel;
                case VJavaType.ASYNC -> v -> v instanceof CoroutineScheduler.Coroutine;
                default -> {
                    if (id.startsWith(VJavaType.TUPLE)) {
                        int arity = c.args().size();
                        yield v -> v instanceof TupleValue tv && tv.items().size() == arity;
                    }
                    yield v -> v instanceof VJavaAdtValue adt && adt.descriptor().typeName().equals(id);
                }
            };
        }
        if (t instanceof VJavaType.Fun) {
            return v -> v instanceof Closure || v instanceof Builtin || v instanceof Ctor || v instanceof Bound;
        }
        return v -> true;
    }

    // ---- Übersetzung ----

    private final Map<String, VJavaAdtValue.Descriptor> descriptors = new HashMap<>();

    private void load(List<LinkedModule> modules) {
        List<Runnable> bodies = new ArrayList<>();
        List<Object[]> lets = new ArrayList<>();
        List<Object[]> impls = new ArrayList<>();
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
                        cell(mod, r.name()).value = new Ctor(desc, false);
                    }
                    case VJavaCoreAst.NewtypeDecl nt -> {
                        // Newtype: Konstruktor ist die Identität, die Laufzeitdarstellung bleibt unverändert
                        cell(mod, nt.name()).value = new Ctor(null, true);
                    }
                    case EnumDecl e -> {
                        for (VariantDecl v : e.variants()) {
                            VJavaAdtValue.Descriptor desc = new VJavaAdtValue.Descriptor(
                                    VJavaAdtValue.Kind.ENUM_VARIANT, mod + "." + e.name(), v.name(),
                                    fieldNames(v.fields()));
                            descriptors.put(mod + "::" + v.name(), desc);
                            cell(mod, v.name()).value = v.fields().isEmpty() ? new VJavaAdtValue(desc)
                                    : new Ctor(desc, false);
                        }
                    }
                    case FunctionDecl fd -> {
                        FunctionCode fn = new FunctionCode(mod + "::" + fd.name(), fd.params().size(), fd.async());
                        fn.generator = fd.hasAnnotation("gen");
                        cell(mod, fd.name()).value = new Closure(fn, null);
                        bodies.add(() -> compileFunction(m, fn, fd));
                    }
                    case LetDecl l -> lets.add(new Object[]{m, l});
                    case TraitDecl t -> {
                        for (MethodSig sig : t.methods()) {
                            if (sig.hasBody()) {
                                FunctionCode fn = methodCode(mod + "::" + t.name(), sig);
                                traitDefaults.computeIfAbsent(mod + "." + t.name(), k -> new LinkedHashMap<>())
                                        .put(sig.name(), new Closure(fn, null));
                                bodies.add(() -> compileMethod(m, fn, sig));
                            }
                        }
                    }
                    case ImplDecl impl -> impls.add(new Object[]{m, impl});
                    default -> {
                    }
                }
            }
        }
        for (Object[] entry : impls) {
            registerImpl((LinkedModule) entry[0], (ImplDecl) entry[1], bodies);
        }
        for (Runnable r : bodies) {
            r.run();
        }
        for (Object[] entry : lets) {
            LinkedModule m = (LinkedModule) entry[0];
            LetDecl l = (LetDecl) entry[1];
            FunctionCode init = new FunctionCode(m.name() + "::<init " + l.name() + ">", 0, false);
            scanner().scanExpr(l.value());
            FnCompiler c = new FnCompiler(m, null);
            c.ops.add(new Op(OP_RETURN, c.expr(l.value()), -1, null, null, null));
            init.ops = c.ops.toArray(new Op[0]);
            init.frameSize = c.scope.max;
            cell(m.name(), l.name()).value = run(init, new Frame(init.frameSize, null));
        }
    }

    /** Registriert die Methoden eines {@code impl}: eigene Rümpfe und übernommene Default-Methoden. */
    private void registerImpl(LinkedModule m, ImplDecl impl, List<Runnable> bodies) {
        String key = checked.implTarget(impl);
        if (key == null) {
            return;
        }
        Map<String, Object> table = methods.computeIfAbsent(key, k -> new HashMap<>());
        for (MethodSig sig : impl.methods()) {
            if (sig.hasBody()) {
                FunctionCode fn = methodCode(m.name() + "::" + key, sig);
                table.put(sig.name(), new Closure(fn, null));
                bodies.add(() -> compileMethod(m, fn, sig));
            }
        }
        Map<String, Closure> defaults = traitDefaults.get(m.name() + "." + impl.traitName());
        if (defaults == null) {
            for (Map.Entry<String, Map<String, Closure>> e : traitDefaults.entrySet()) {
                if (e.getKey().endsWith("." + impl.traitName())) {
                    defaults = e.getValue();
                    break;
                }
            }
        }
        if (defaults != null) {
            for (Map.Entry<String, Closure> e : defaults.entrySet()) {
                table.putIfAbsent(e.getKey(), e.getValue());
            }
        }
    }

    private static FunctionCode methodCode(String owner, MethodSig sig) {
        return new FunctionCode(owner + "." + sig.name(), sig.params().size() + 1, false);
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

    private CaptureScan scanner() {
        return new CaptureScan(boxedDecls);
    }

    private void compileFunction(LinkedModule m, FunctionCode fn, FunctionDecl fd) {
        scanner().scanFunction(fd.params(), fd.body());
        FnCompiler c = new FnCompiler(m, null);
        if (fd.hasAnnotation("tailrec")) {
            c.selfKey = m.name() + "::" + fd.name();
            c.selfName = fd.name();
        }
        c.declareParams(fd.params());
        c.boxParams(fd.params());
        c.block(fd.body());
        c.ops.add(new Op(OP_RETURN, null, -1, null, null, null));
        fn.ops = c.ops.toArray(new Op[0]);
        fn.frameSize = c.scope.max;
    }

    /** Methodenrumpf: {@code self} ist der erste Parameter. */
    private void compileMethod(LinkedModule m, FunctionCode fn, MethodSig sig) {
        List<Param> params = new ArrayList<>();
        params.add(new Param("self", null, sig.pos()));
        params.addAll(sig.params());
        scanner().scanFunction(params, sig.body());
        FnCompiler c = new FnCompiler(m, null);
        c.declareParams(params);
        c.boxParams(params);
        c.block(sig.body());
        c.ops.add(new Op(OP_RETURN, null, -1, null, null, null));
        fn.ops = c.ops.toArray(new Op[0]);
        fn.frameSize = c.scope.max;
    }

    // ---- Analyse eingefangener Variablen ----

    /**
     * Ermittelt, welche Deklarationen von einer verschachtelten Funktion oder einem Lambda eingefangen werden.
     * Diese Variablen liegen zur Laufzeit in {@link Cell}s. Deklarationsschlüssel sind die AST-Knoten selbst
     * ({@code Param}, {@code LetStmt}, {@code LocalFunStmt}, Muster, {@code SelectArm}, {@code TaskScopeStmt}).
     */
    private static final class CaptureScan {
        private final Set<Object> boxed;
        private final java.util.ArrayDeque<java.util.ArrayDeque<Map<String, Object>>> fns =
                new java.util.ArrayDeque<>();

        CaptureScan(Set<Object> boxed) {
            this.boxed = boxed;
        }

        void scanFunction(List<Param> params, List<Stmt> body) {
            function(params, () -> block(body));
        }

        void scanExpr(Expr e) {
            function(List.of(), () -> expr(e));
        }

        private void function(List<Param> params, Runnable body) {
            fns.push(new java.util.ArrayDeque<>());
            pushScope();
            for (Param p : params) {
                declare(p.name(), p);
            }
            body.run();
            popScope();
            fns.pop();
        }

        private void pushScope() {
            fns.peek().push(new HashMap<>());
        }

        private void popScope() {
            fns.peek().pop();
        }

        private void declare(String name, Object key) {
            fns.peek().peek().put(name, key);
        }

        private void ref(String name) {
            boolean innermost = true;
            for (java.util.ArrayDeque<Map<String, Object>> fn : fns) {
                for (Map<String, Object> sc : fn) {
                    Object k = sc.get(name);
                    if (k != null) {
                        if (!innermost) {
                            boxed.add(k);
                        }
                        return;
                    }
                }
                innermost = false;
            }
        }

        private void block(List<Stmt> stmts) {
            pushScope();
            for (Stmt s : stmts) {
                stmt(s);
            }
            popScope();
        }

        private void stmt(Stmt s) {
            switch (s) {
                case LetStmt l -> {
                    expr(l.value());
                    declare(l.name(), l);
                }
                case AssignStmt a -> {
                    ref(a.name());
                    expr(a.value());
                }
                case FieldAssignStmt fa -> {
                    expr(fa.target());
                    expr(fa.value());
                }
                case ExprStmt es -> expr(es.expr());
                case ReturnStmt r -> {
                    if (r.value() != null) {
                        expr(r.value());
                    }
                }
                case IfStmt i -> {
                    for (CondBranch b : i.branches()) {
                        expr(b.condition());
                        block(b.body());
                    }
                    block(i.elseBody());
                }
                case WhileStmt w -> {
                    expr(w.condition());
                    block(w.body());
                }
                case LocalFunStmt lf -> {
                    declare(lf.decl().name(), lf);
                    function(lf.decl().params(), () -> block(lf.decl().body()));
                }
                case SelectStmt sel -> {
                    for (SelectArm arm : sel.arms()) {
                        expr(arm.channel());
                        if (arm.value() != null) {
                            expr(arm.value());
                        }
                    }
                    for (SelectArm arm : sel.arms()) {
                        pushScope();
                        if (arm.bind() != null) {
                            declare(arm.bind(), arm);
                        }
                        block(arm.body());
                        popScope();
                    }
                    if (sel.elseBody() != null) {
                        block(sel.elseBody());
                    }
                }
                case TaskScopeStmt ts -> {
                    pushScope();
                    declare(ts.name(), ts);
                    block(ts.body());
                    popScope();
                }
            }
        }

        private void exprs(List<Expr> list) {
            for (Expr e : list) {
                expr(e);
            }
        }

        private void expr(Expr e) {
            switch (e) {
                case Name n -> ref(n.name());
                case FieldAccess fa -> expr(fa.target());
                case Call c -> {
                    expr(c.callee());
                    exprs(c.args());
                }
                case Lambda lam -> function(lam.params(), () -> expr(lam.body()));
                case Binary b -> {
                    expr(b.left());
                    expr(b.right());
                }
                case Unary u -> expr(u.operand());
                case IfExpr i -> {
                    expr(i.condition());
                    expr(i.then());
                    expr(i.otherwise());
                }
                case Match m -> {
                    expr(m.scrutinee());
                    for (MatchArm arm : m.arms()) {
                        pushScope();
                        pattern(arm.pattern());
                        if (arm.guard() != null) {
                            expr(arm.guard());
                        }
                        expr(arm.body());
                        popScope();
                    }
                }
                case Await a -> expr(a.operand());
                case SafeFieldAccess sa -> expr(sa.target());
                case Elvis el -> {
                    expr(el.left());
                    expr(el.right());
                }
                case TupleLit tl -> exprs(tl.items());
                case ListLit ll -> exprs(ll.items());
                default -> {
                }
            }
        }

        private void pattern(Pattern p) {
            switch (p) {
                case BindPattern b -> declare(b.name(), b);
                case TypePattern tp -> {
                    if (tp.name() != null) {
                        declare(tp.name(), tp);
                    }
                }
                case TuplePattern tp -> tp.items().forEach(this::pattern);
                case ListPattern lp -> {
                    lp.items().forEach(this::pattern);
                    if (lp.rest() != null) {
                        declare(lp.rest(), lp);
                    }
                }
                case CtorPattern c -> c.args().forEach(this::pattern);
                default -> {
                }
            }
        }
    }

    // ---- Funktionsübersetzer ----

    private record VarInfo(int slot, boolean boxed) {
    }

    private static final class Scope {
        private final List<Map<String, VarInfo>> blocks = new ArrayList<>();
        private int max;

        Scope() {
            blocks.add(new HashMap<>());
        }

        VarInfo declare(String name, boolean boxed) {
            VarInfo info = new VarInfo(max++, boxed);
            blocks.get(blocks.size() - 1).put(name, info);
            return info;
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

        VarInfo find(String name) {
            for (int i = blocks.size() - 1; i >= 0; i--) {
                VarInfo s = blocks.get(i).get(name);
                if (s != null) {
                    return s;
                }
            }
            return null;
        }
    }

    /** Aufgelöste Variable: lokaler Slot, lokale Cell oder Upvalue. */
    private record Ref(int kind, int index) {
        static final int LOCAL = 0;
        static final int LOCAL_BOX = 1;
        static final int UPVAL = 2;
    }

    private final class FnCompiler {
        private final LinkedModule module;
        private final FnCompiler parent;
        private final Scope scope = new Scope();
        private final List<Op> ops = new ArrayList<>();
        /** Upvalue-Beschreibungen {@code {1 = aus lokaler Cell der Umgebung, 0 = aus Upvalue der Umgebung; Index}}. */
        private final List<int[]> upvals = new ArrayList<>();
        /** Temp-Slots der umgebenden {@code task_scope}-Blöcke (innerster zuletzt). */
        private final List<Integer> scopeSlots = new ArrayList<>();
        private String selfKey;
        private String selfName;

        FnCompiler(LinkedModule module, FnCompiler parent) {
            this.module = module;
            this.parent = parent;
        }

        void declareParams(List<Param> params) {
            for (Param p : params) {
                scope.declare(p.name(), boxedDecls.contains(p));
            }
        }

        /** Verpackt eingefangene Parameter in Cells (läuft zu Beginn jedes Aufrufs, auch bei Endrekursion). */
        void boxParams(List<Param> params) {
            for (int i = 0; i < params.size(); i++) {
                if (boxedDecls.contains(params.get(i))) {
                    ops.add(new Op(OP_BOX_PARAM, null, i, null, null, null));
                }
            }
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

        private Op storeOp(Code value, VarInfo v, int mode) {
            Op op = new Op(OP_STORE, value, v.slot(), null, null, null);
            op.mode = mode;
            return op;
        }

        private void stmtOps(Stmt s) {
            switch (s) {
                case LetStmt l -> {
                    boolean boxed = boxedDecls.contains(l);
                    int mode = boxed ? M_DECL_BOX : M_PLAIN;
                    if (l.value() instanceof Await a) {
                        Code aw = expr(a.operand());
                        VarInfo v = scope.declare(l.name(), boxed);
                        Op op = new Op(OP_AWAIT, aw, v.slot(), null, null, null);
                        op.mode = mode;
                        ops.add(op);
                    } else {
                        Code value = expr(l.value());
                        ops.add(storeOp(value, scope.declare(l.name(), boxed), mode));
                    }
                }
                case AssignStmt a -> {
                    Ref ref = resolve(a.name());
                    GlobalCell gc = ref == null ? globalCell(a.name()) : null;
                    int slot = ref == null ? -1 : ref.index();
                    int mode = ref == null ? M_PLAIN : switch (ref.kind()) {
                        case Ref.LOCAL -> M_PLAIN;
                        case Ref.LOCAL_BOX -> M_BOX;
                        default -> M_UP;
                    };
                    if (a.value() instanceof Await aw) {
                        Op op = new Op(OP_AWAIT, expr(aw.operand()), slot, gc, null, null);
                        op.mode = mode;
                        ops.add(op);
                    } else if (ref != null) {
                        Op op = new Op(OP_STORE, expr(a.value()), slot, null, null, null);
                        op.mode = mode;
                        ops.add(op);
                    } else {
                        ops.add(new Op(OP_STORE_GLOBAL, expr(a.value()), -1, gc, null, null));
                    }
                }
                case FieldAssignStmt fa -> ops.add(new Op(OP_STORE_FIELD, expr(fa.value()), -1, null,
                        expr(fa.target()), fa.field()));
                case ExprStmt es -> {
                    if (es.expr() instanceof Call c && c.callee() instanceof Name n && n.name().equals("$yield")) {
                        ops.add(new Op(OP_YIELD, expr(c.args().get(0)), -1, null, null, null));
                    } else if (es.expr() instanceof Await a) {
                        ops.add(new Op(OP_AWAIT, expr(a.operand()), -1, null, null, null));
                    } else {
                        ops.add(new Op(OP_EVAL, expr(es.expr()), -1, null, null, null));
                    }
                }
                case ReturnStmt r -> returnStmt(r);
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
                case LocalFunStmt lf -> localFunction(lf);
                case SelectStmt sel -> select(sel);
                case TaskScopeStmt ts -> taskScope(ts);
            }
        }

        private void returnStmt(ReturnStmt r) {
            boolean tail = selfKey != null && scopeSlots.isEmpty();
            Code value = r.value() == null ? null : tail ? tailExpr(r.value()) : expr(r.value());
            if (scopeSlots.isEmpty()) {
                ops.add(new Op(OP_RETURN, value, -1, null, null, null));
                return;
            }
            // Verlassen offener task_scope-Blöcke: Rückgabewert zuerst berechnen, dann Kinder abbrechen
            int tmp = scope.temp();
            if (value != null) {
                Op st = new Op(OP_STORE, value, tmp, null, null, null);
                ops.add(st);
            }
            for (int i = scopeSlots.size() - 1; i >= 0; i--) {
                ops.add(new Op(OP_SCOPE_CLOSE, null, scopeSlots.get(i), null, null, null));
            }
            ops.add(new Op(OP_RETURN, value == null ? null : new LocalCode(tmp), -1, null, null, null));
        }

        private void localFunction(LocalFunStmt lf) {
            FunctionDecl fd = lf.decl();
            boolean boxed = boxedDecls.contains(lf);
            VarInfo v = scope.declare(fd.name(), boxed);
            if (boxed) {
                ops.add(storeOp(new ConstCode(null), v, M_DECL_BOX));
            }
            FunctionCode fn = new FunctionCode(fd.name(), fd.params().size(), false);
            FnCompiler inner = new FnCompiler(module, this);
            inner.declareParams(fd.params());
            inner.boxParams(fd.params());
            inner.block(fd.body());
            inner.ops.add(new Op(OP_RETURN, null, -1, null, null, null));
            fn.ops = inner.ops.toArray(new Op[0]);
            fn.frameSize = inner.scope.max;
            ops.add(storeOp(new LambdaCode(fn, inner.upvals), v, boxed ? M_BOX : M_PLAIN));
        }

        private void select(SelectStmt sel) {
            int n = sel.arms().size();
            SelectPlan sp = new SelectPlan(n);
            for (int i = 0; i < n; i++) {
                SelectArm arm = sel.arms().get(i);
                sp.send[i] = arm.kind() == SelectKind.SEND;
                sp.channels[i] = expr(arm.channel());
                sp.values[i] = arm.value() == null ? null : expr(arm.value());
            }
            Op selOp = new Op(OP_SELECT, null, -1, null, null, null);
            selOp.select = sp;
            ops.add(selOp);
            List<Op> ends = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                SelectArm arm = sel.arms().get(i);
                sp.targets[i] = ops.size();
                scope.push();
                if (arm.bind() != null) {
                    boolean boxed = boxedDecls.contains(arm);
                    VarInfo v = scope.declare(arm.bind(), boxed);
                    sp.bindSlot[i] = v.slot();
                    sp.bindMode[i] = boxed ? M_DECL_BOX : M_PLAIN;
                } else {
                    sp.bindSlot[i] = -1;
                }
                block(arm.body());
                scope.pop();
                Op end = new Op(OP_JUMP, null, -1, null, null, null);
                ops.add(end);
                ends.add(end);
            }
            if (sel.elseBody() != null) {
                sp.elseTarget = ops.size();
                block(sel.elseBody());
            }
            for (Op end : ends) {
                end.jump = ops.size();
            }
        }

        private void taskScope(TaskScopeStmt ts) {
            int tmp = scope.temp();
            Op enter = new Op(OP_SCOPE_ENTER, null, tmp, null, null, null);
            ops.add(enter);
            scope.push();
            boolean boxed = boxedDecls.contains(ts);
            ops.add(storeOp(new LocalCode(tmp), scope.declare(ts.name(), boxed), boxed ? M_DECL_BOX : M_PLAIN));
            scopeSlots.add(tmp);
            block(ts.body());
            scopeSlots.remove(scopeSlots.size() - 1);
            scope.pop();
            ops.add(new Op(OP_SCOPE_JOIN, null, tmp, null, null, null));
        }

        private GlobalCell globalCell(String name) {
            Lookup lk = module.lookupValue(name);
            if (!lk.found()) {
                throw new ScriptExecutionException("Unbekannte Variable '" + name + "'");
            }
            return cell(lk.symbol().module(), lk.symbol().name());
        }

        /** Löst einen Namen in dieser oder (über Upvalues) einer umgebenden Funktion auf. */
        Ref resolve(String name) {
            VarInfo v = scope.find(name);
            if (v != null) {
                return new Ref(v.boxed() ? Ref.LOCAL_BOX : Ref.LOCAL, v.slot());
            }
            if (parent == null) {
                return null;
            }
            Ref pr = parent.resolve(name);
            if (pr == null) {
                return null;
            }
            if (pr.kind() == Ref.LOCAL) {
                throw new ScriptExecutionException("Variable '" + name
                        + "' wird eingefangen, liegt aber nicht in einer Cell (interner Fehler)");
            }
            int fromLocal = pr.kind() == Ref.LOCAL_BOX ? 1 : 0;
            for (int i = 0; i < upvals.size(); i++) {
                if (upvals.get(i)[0] == fromLocal && upvals.get(i)[1] == pr.index()) {
                    return new Ref(Ref.UPVAL, i);
                }
            }
            upvals.add(new int[]{fromLocal, pr.index()});
            return new Ref(Ref.UPVAL, upvals.size() - 1);
        }

        private Code refCode(Ref ref) {
            return switch (ref.kind()) {
                case Ref.LOCAL -> new LocalCode(ref.index());
                case Ref.LOCAL_BOX -> new BoxCode(ref.index());
                default -> new UpvalCode(ref.index());
            };
        }

        Code expr(Expr e) {
            return switch (e) {
                case IntLit i -> new ConstCode(i.value());
                case FloatLit fl -> new ConstCode(fl.value());
                case StringLit s -> new ConstCode(s.constant() == null ? s.value() : s.constant());
                case BoolLit b -> new ConstCode(b.value());
                case UnitLit ignored -> new ConstCode(UNIT);
                case Name n -> name(n.name());
                case FieldAccess fa -> fieldAccess(fa);
                case Call c -> call(c);
                case Lambda lam -> {
                    FunctionCode fn = new FunctionCode("<lambda>", lam.params().size(), false);
                    FnCompiler inner = new FnCompiler(module, this);
                    inner.declareParams(lam.params());
                    inner.boxParams(lam.params());
                    inner.ops.add(new Op(OP_RETURN, inner.expr(lam.body()), -1, null, null, null));
                    fn.ops = inner.ops.toArray(new Op[0]);
                    fn.frameSize = inner.scope.max;
                    yield new LambdaCode(fn, inner.upvals);
                }
                case Binary b -> {
                    if (b.op().equals("&&") || b.op().equals("||")) {
                        yield new LogicCode(b.op().equals("&&"), expr(b.left()), expr(b.right()));
                    }
                    yield new BinaryCode(b.op(), expr(b.left()), expr(b.right()));
                }
                case Unary u -> new UnaryCode(u.op().equals("!"), expr(u.operand()));
                case IfExpr i -> new IfCode(expr(i.condition()), expr(i.then()), expr(i.otherwise()));
                case Match m -> matchCode(m, false);
                case Await a -> throw new ScriptExecutionException("'await' an unzulässiger Position");
                case NullLit ignored -> new ConstCode(null);
                case SafeFieldAccess sa -> new SafeFieldCode(expr(sa.target()), sa.field());
                case Elvis el -> new ElvisCode(expr(el.left()), expr(el.right()));
                case TupleLit tl -> new CollectionCode(exprs(tl.items()), true);
                case ListLit ll -> new CollectionCode(exprs(ll.items()), false);
            };
        }

        /** Ausdruck in Endposition: Selbstaufrufe werden zu {@link TailCallCode}. */
        private Code tailExpr(Expr e) {
            return switch (e) {
                case Call c when isOwnSelfCall(c) -> new TailCallCode(exprs(c.args()));
                case IfExpr i -> new IfCode(expr(i.condition()), tailExpr(i.then()), tailExpr(i.otherwise()));
                case Match m -> matchCode(m, true);
                default -> expr(e);
            };
        }

        private boolean isOwnSelfCall(Call c) {
            if (!(c.callee() instanceof Name n) || !n.name().equals(selfName) || resolve(n.name()) != null) {
                return false;
            }
            Lookup lk = module.lookupValue(n.name());
            return lk.found() && lk.symbol().key().equals(selfKey);
        }

        private Code matchCode(Match m, boolean tail) {
            Code scrut = expr(m.scrutinee());
            Pat[] pats = new Pat[m.arms().size()];
            Code[] guards = new Code[m.arms().size()];
            Code[] bodies = new Code[m.arms().size()];
            for (int i = 0; i < pats.length; i++) {
                MatchArm arm = m.arms().get(i);
                scope.push();
                pats[i] = pattern(arm.pattern());
                guards[i] = arm.guard() != null ? expr(arm.guard()) : null;
                bodies[i] = tail ? tailExpr(arm.body()) : expr(arm.body());
                scope.pop();
            }
            return new MatchCode(scrut, pats, guards, bodies);
        }

        private Code fieldAccess(FieldAccess fa) {
            if (fa.target() instanceof Name n && resolve(n.name()) == null && module.isNamespace(n.name())) {
                Lookup lk = module.lookupQualifiedValue(n.name(), fa.field());
                if (!lk.found()) {
                    throw new ScriptExecutionException("Unzugängliches Symbol " + n.name() + "."
                            + fa.field() + " (" + lk.error() + ")");
                }
                return globalRef(lk.symbol());
            }
            VJavaType targetType = checked.exprType(fa.target());
            if (fa.field().equals("value") && targetType instanceof VJavaType.Con c && checked.isNewtype(c.id())) {
                return expr(fa.target());
            }
            if (checked.isMethodRef(fa)) {
                return new MethodRefCode(expr(fa.target()), fa.field(), staticKey(targetType));
            }
            return new FieldCode(expr(fa.target()), fa.field());
        }

        /** Newtype-Werte sind zur Laufzeit nicht von ihrem Grundtyp zu unterscheiden: Dispatch zur Übersetzungszeit. */
        private String staticKey(VJavaType targetType) {
            return targetType instanceof VJavaType.Con c && checked.isNewtype(c.id()) ? c.id() : null;
        }

        private Code call(Call c) {
            Code[] args = exprs(c.args());
            if (c.callee() instanceof FieldAccess fa && checked.isMethodRef(fa)) {
                return new MethodCallCode(expr(fa.target()), fa.field(), staticKey(checked.exprType(fa.target())),
                        args);
            }
            return new CallCode(expr(c.callee()), args);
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
                case BindPattern b -> {
                    boolean boxed = boxedDecls.contains(b);
                    yield new BindPat(scope.declare(b.name(), boxed).slot(), boxed);
                }
                case TypePattern tp -> {
                    VJavaType t = checked.typePatternType(tp);
                    boolean boxed = boxedDecls.contains(tp);
                    int slot = tp.name() == null ? -1 : scope.declare(tp.name(), boxed).slot();
                    yield new TypePat(typeTest(t), slot, boxed);
                }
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
                    boolean boxed = boxedDecls.contains(lp);
                    yield new ListPat(items, lp.hasRest(),
                            lp.rest() != null ? scope.declare(lp.rest(), boxed).slot() : -1, boxed);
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

        private Code name(String name) {
            Ref local = resolve(name);
            if (local != null) {
                return refCode(local);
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
