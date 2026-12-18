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
import de.swfdtf.tools.KagayakiIr.Terminator;
import de.swfdtf.tools.KagayakiIr.Type;
import de.swfdtf.tools.KagayakiIr.ValueRef;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Referenzinterpreter für KIR ({@code #5251}) zum Testen von Optimierungen und für die Konstanten-Auswertung in
 * Werkzeugen.
 *
 * <p>Semantik: {@code int} ist eine 64-Bit-Ganzzahl mit Überlauf (wie JVM-{@code long}), {@code float} ein
 * IEEE-754-double (Vergleiche wie {@code dcmp}, {@code toInt} wie {@code d2l}), Division und Rest durch null
 * werfen {@link IrExecutionException}. Der Aufrufstapel ist explizit (kein Java-Rekursionstiefenproblem); dadurch
 * können Coroutinen an {@code builtin frame()} (Ergebnis dt) und {@code builtin sleep(s)} anhalten und später
 * fortgesetzt werden. {@link #update(double)} hat dieselbe Tick-Semantik wie der {@code CoroutineScheduler}: die
 * erste Runde startet, {@code frame} setzt in der nächsten Runde mit dt fort, {@code sleep} zieht je Runde dt ab und
 * setzt bei {@code <= 0} fort; ein Aufruf einer Funktion, die (transitiv) anhalten kann, startet eine Kind-Coroutine,
 * die hinten in die Liste eingereiht und sofort bis zu ihrem ersten Anhalten ausgeführt wird, danach setzt der
 * Aufrufer sofort fort (gleiche Reihenfolge wie {@code await} im AST-Interpreter). Eingebaute Builtins:
 * {@code toFloat}, {@code toInt}, {@code sqrt}, {@code trace}, {@code frame}, {@code sleep}; alle anderen Builtins
 * gehen an den {@link Host}.</p>
 */
public final class IrInterpreter {

    /** Behandelt Builtins, die der Interpreter nicht selbst kennt (z. B. {@code say}, {@code menu}). */
    @FunctionalInterface
    public interface Host {
        /**
         * Führt ein Host-Builtin aus.
         *
         * @param name Builtin-Name
         * @param args Argumente ({@code Long}, {@code Double} oder {@code Boolean})
         * @return Ergebnis passend zum Ergebnistyp der Instruktion ({@code null} bei {@code void})
         */
        Object call(String name, Object[] args);
    }

    /** Laufzeitfehler bei der KIR-Ausführung. */
    public static final class IrExecutionException extends RuntimeException {

        private static final long serialVersionUID = 1L;

        /**
         * Erzeugt die Ausnahme.
         *
         * @param message Fehlerbeschreibung
         */
        public IrExecutionException(String message) {
            super(message);
        }
    }

    private enum State { NEW, RUNNING, WAIT_FRAME, WAIT_SLEEP, WAIT_CHILD, DONE }

    private static final int SUSPENDED = 1;
    private static final int FINISHED = 2;

    private static final class FnInfo {
        final KagayakiIr.Function fn;
        final Block[] blocks;
        final int slots;

        FnInfo(KagayakiIr.Function fn) {
            this.fn = fn;
            int maxBlock = 0;
            int maxValue = 0;
            for (KagayakiIr.Param p : fn.params()) {
                maxValue = Math.max(maxValue, p.id());
            }
            for (Block b : fn.blocks()) {
                maxBlock = Math.max(maxBlock, b.id());
                for (Instruction in : b.instructions()) {
                    maxValue = Math.max(maxValue, in.result());
                }
            }
            this.blocks = new Block[maxBlock + 1];
            for (Block b : fn.blocks()) {
                blocks[b.id()] = b;
            }
            this.slots = maxValue + 1;
        }
    }

    private static final class Frame {
        final FnInfo info;
        final Object[] vals;
        Block block;
        int ip;
        int prev = -1;
        int callResult = -1;

        Frame(FnInfo info) {
            this.info = info;
            this.vals = new Object[info.slots];
        }
    }

    private final Map<String, FnInfo> functions = new HashMap<>();
    private final Set<String> suspending = new HashSet<>();
    private Task[] active = new Task[16];
    private int count;
    private long tick;
    private final Host host;
    private final List<Long> trace = new ArrayList<>();
    private long stepLimit = 200_000_000L;
    private int maxDepth = 10_000;
    private long steps;

    /**
     * Erzeugt einen Interpreter ohne Host (unbekannte Builtins sind ein Fehler).
     *
     * @param module KIR-Modul
     */
    public IrInterpreter(KagayakiIr.Module module) {
        this(module, null);
    }

    /**
     * Erzeugt einen Interpreter.
     *
     * @param module KIR-Modul
     * @param host   Behandlung unbekannter Builtins oder {@code null}
     */
    public IrInterpreter(KagayakiIr.Module module, Host host) {
        for (KagayakiIr.Function f : module.functions()) {
            functions.put(f.name(), new FnInfo(f));
        }
        boolean changed = true;
        while (changed) {
            changed = false;
            for (KagayakiIr.Function f : module.functions()) {
                if (!suspending.contains(f.name()) && canSuspend(f)) {
                    suspending.add(f.name());
                    changed = true;
                }
            }
        }
        this.host = host;
    }

    private boolean canSuspend(KagayakiIr.Function f) {
        for (Block b : f.blocks()) {
            for (Instruction in : b.instructions()) {
                if (in.opcode() == KagayakiIr.Opcode.BUILTIN
                        && ("frame".equals(in.callee()) || "sleep".equals(in.callee()))) {
                    return true;
                }
                if (in.opcode() == KagayakiIr.Opcode.CALL && suspending.contains(in.callee())) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Wertet eine Funktion einmalig aus (Konstanten-Auswertung in Werkzeugen).
     *
     * @param module   KIR-Modul
     * @param function Funktionsname
     * @param args     Argumente
     * @return Ergebnis ({@code Long}, {@code Double}, {@code Boolean} oder {@code null} bei {@code void})
     */
    public static Object evaluate(KagayakiIr.Module module, String function, Object... args) {
        return new IrInterpreter(module).call(function, args);
    }

    /**
     * Setzt das Instruktionslimit (Schutz vor Endlosschleifen).
     *
     * @param limit maximale Zahl ausgeführter Instruktionen und Terminatoren
     * @return dieser Interpreter
     */
    public IrInterpreter setStepLimit(long limit) {
        this.stepLimit = limit;
        return this;
    }

    /**
     * Setzt die maximale Aufruftiefe.
     *
     * @param depth Frames
     * @return dieser Interpreter
     */
    public IrInterpreter setMaxDepth(int depth) {
        this.maxDepth = depth;
        return this;
    }

    /**
     * Liefert die bisher aufgezeichneten {@code trace}-Werte.
     *
     * @return unveränderliche Kopie
     */
    public List<Long> trace() {
        return List.copyOf(trace);
    }

    /**
     * Liefert die Zahl bisher ausgeführter Instruktionen und Terminatoren.
     *
     * @return Schrittzähler
     */
    public long steps() {
        return steps;
    }

    /**
     * Ruft eine Funktion synchron auf.
     *
     * @param function Funktionsname
     * @param args     Argumente
     * @return Ergebnis ({@code null} bei {@code void})
     * @throws IrExecutionException  bei Laufzeitfehlern
     * @throws IllegalStateException wenn die Funktion an {@code frame}/{@code sleep} anhält (dann {@link #spawn})
     */
    public Object call(String function, Object... args) {
        Task t = spawn(function, args);
        tick++;
        drive(t, null);
        compact();
        if (!t.isDone()) {
            throw new IllegalStateException("Funktion '" + function + "' hat angehalten; spawn/update verwenden");
        }
        return t.result();
    }

    /**
     * Erzeugt und reiht eine Coroutine ein; sie läuft beim nächsten {@link #update(double)} an.
     *
     * @param function Funktionsname
     * @param args     Argumente
     * @return Handle
     */
    public Task spawn(String function, Object... args) {
        FnInfo info = functions.get(function);
        if (info == null) {
            throw new IrExecutionException("Unbekannte Funktion '" + function + "'");
        }
        Task t = new Task(frameFor(info, args));
        register(t);
        return t;
    }

    /**
     * Setzt alle lebenden Coroutinen einmal fort (Semantik wie {@code CoroutineScheduler.update}).
     *
     * @param dt vergangene Zeit in Sekunden
     */
    public void update(double dt) {
        tick++;
        for (int i = 0; i < count; i++) {
            Task c = active[i];
            if (c.lastTick == tick) {
                continue;
            }
            switch (c.state) {
                case NEW -> drive(c, null);
                case WAIT_FRAME -> drive(c, dt);
                case WAIT_SLEEP -> {
                    c.sleepRemaining -= dt;
                    if (c.sleepRemaining <= 0.0) {
                        drive(c, null);
                    }
                }
                default -> {
                }
            }
        }
        compact();
    }

    /**
     * Liefert die Zahl lebender Coroutinen.
     *
     * @return Anzahl nicht beendeter Coroutinen
     */
    public int activeCount() {
        return count;
    }

    private void register(Task t) {
        if (count == active.length) {
            active = Arrays.copyOf(active, count * 2);
        }
        active[count++] = t;
    }

    private void compact() {
        int w = 0;
        for (int i = 0; i < count; i++) {
            if (active[i].state != State.DONE) {
                active[w++] = active[i];
            }
        }
        Arrays.fill(active, w, count, null);
        count = w;
    }

    /** Treibt eine Coroutine und – bei Kindern und fertigen Kindern – deren Aufrufer (wie der Scheduler). */
    private void drive(Task start, Object value) {
        Task cur = start;
        Object v = value;
        while (cur != null) {
            cur.lastTick = tick;
            if (cur.resumeSlot >= 0) {
                cur.resumeFrame.vals[cur.resumeSlot] = v;
                cur.resumeSlot = -1;
            }
            cur.state = State.RUNNING;
            if (run(cur) == SUSPENDED) {
                if (cur.state == State.WAIT_CHILD && cur.child.state == State.NEW) {
                    Task ch = cur.child;
                    register(ch);
                    cur = ch;
                    v = null;
                    continue;
                }
                return;
            }
            Task waiter = cur.waiter;
            if (waiter == null) {
                return;
            }
            waiter.child = null;
            v = cur.result;
            cur = waiter;
        }
    }

    private Frame frameFor(FnInfo info, Object[] args) {
        List<KagayakiIr.Param> params = info.fn.params();
        if (params.size() != args.length) {
            throw new IrExecutionException("'" + info.fn.name() + "' erwartet " + params.size() + " Argumente");
        }
        Frame f = new Frame(info);
        for (int i = 0; i < args.length; i++) {
            f.vals[params.get(i).id()] = coerce(args[i], params.get(i).type());
        }
        f.block = info.blocks[info.fn.blocks().get(0).id()];
        return f;
    }

    /** Coroutine mit explizitem Aufrufstapel. */
    public final class Task {
        private final List<Frame> stack = new ArrayList<>();
        private State state = State.NEW;
        private double sleepRemaining;
        private Frame resumeFrame;
        private int resumeSlot = -1;
        private Task waiter;
        private Task child;
        private Object result;
        private long lastTick = -1;

        private Task(Frame root) {
            stack.add(root);
        }

        /**
         * Prüft, ob die Coroutine beendet ist.
         *
         * @return {@code true} nach dem Rücksprung der Wurzelfunktion
         */
        public boolean isDone() {
            return state == State.DONE;
        }

        /**
         * Liefert das Ergebnis.
         *
         * @return Rückgabewert ({@code null} bei {@code void} oder solange nicht beendet)
         */
        public Object result() {
            return result;
        }
    }

    private void tick() {
        if (++steps > stepLimit) {
            throw new IrExecutionException("Schrittlimit " + stepLimit + " überschritten");
        }
    }

    private int run(Task t) {
        while (true) {
            Frame f = t.stack.get(t.stack.size() - 1);
            List<Instruction> instrs = f.block.instructions();
            boolean pushed = false;
            while (f.ip < instrs.size()) {
                Instruction in = instrs.get(f.ip++);
                tick();
                switch (in.opcode()) {
                    case PHI -> {
                    }
                    case CALL -> {
                        FnInfo callee = functions.get(in.callee());
                        if (callee == null) {
                            throw new IrExecutionException("Aufruf unbekannter Funktion '" + in.callee() + "'");
                        }
                        if (t.stack.size() >= maxDepth) {
                            throw new IrExecutionException("Aufruftiefe " + maxDepth + " überschritten");
                        }
                        Object[] args = new Object[in.operands().size()];
                        for (int i = 0; i < args.length; i++) {
                            args[i] = value(f, in.operands().get(i));
                        }
                        Frame nf = frameFor(callee, args);
                        if (suspending.contains(in.callee())) {
                            Task child = new Task(nf);
                            child.waiter = t;
                            t.child = child;
                            t.state = State.WAIT_CHILD;
                            t.resumeFrame = f;
                            t.resumeSlot = in.type() == Type.VOID ? -1 : in.result();
                            return SUSPENDED;
                        }
                        nf.callResult = in.type() == Type.VOID ? -1 : in.result();
                        t.stack.add(nf);
                        pushed = true;
                    }
                    case BUILTIN -> {
                        if (builtin(t, f, in)) {
                            return SUSPENDED;
                        }
                    }
                    default -> f.vals[in.result()] = compute(f, in);
                }
                if (pushed) {
                    break;
                }
            }
            if (pushed) {
                continue;
            }
            tick();
            Terminator term = f.block.terminator();
            if (term instanceof Jump j) {
                enter(f, j.target());
            } else if (term instanceof Branch b) {
                Object c = value(f, b.condition());
                enter(f, Boolean.TRUE.equals(c) ? b.ifTrue() : b.ifFalse());
            } else if (term instanceof Return r) {
                Object v = r.value() == null ? null : value(f, r.value());
                t.stack.remove(t.stack.size() - 1);
                if (t.stack.isEmpty()) {
                    t.result = v;
                    t.state = State.DONE;
                    return FINISHED;
                }
                Frame caller = t.stack.get(t.stack.size() - 1);
                if (f.callResult >= 0) {
                    caller.vals[f.callResult] = v;
                }
            } else {
                throw new IrExecutionException("Block b" + f.block.id() + " ohne Terminator");
            }
        }
    }

    private void enter(Frame f, int target) {
        if (target < 0 || target >= f.info.blocks.length || f.info.blocks[target] == null) {
            throw new IrExecutionException("Sprung zu unbekanntem Block b" + target);
        }
        f.prev = f.block.id();
        f.block = f.info.blocks[target];
        List<Instruction> instrs = f.block.instructions();
        int n = 0;
        while (n < instrs.size() && instrs.get(n).opcode() == KagayakiIr.Opcode.PHI) {
            n++;
        }
        Object[] tmp = new Object[n];
        for (int i = 0; i < n; i++) {
            Operand chosen = null;
            for (PhiInput pi : instrs.get(i).incoming()) {
                if (pi.block() == f.prev) {
                    chosen = pi.value();
                    break;
                }
            }
            if (chosen == null) {
                throw new IrExecutionException("Phi %" + instrs.get(i).result() + " in b" + target
                        + " hat keinen Eingang für b" + f.prev);
            }
            tmp[i] = value(f, chosen);
        }
        for (int i = 0; i < n; i++) {
            f.vals[instrs.get(i).result()] = tmp[i];
        }
        f.ip = n;
    }

    private static Object value(Frame f, Operand o) {
        if (o instanceof ValueRef v) {
            Object x = v.id() < f.vals.length ? f.vals[v.id()] : null;
            if (x == null) {
                throw new IrExecutionException("Wert %" + v.id() + " in " + f.info.fn.name() + " ist nicht definiert");
            }
            return x;
        }
        if (o instanceof IntConst c) {
            return c.value();
        }
        if (o instanceof FloatConst c) {
            return c.value();
        }
        return ((BoolConst) o).value();
    }

    private static Object coerce(Object v, Type type) {
        return switch (type) {
            case INT -> v instanceof Number n && !(v instanceof Double) ? (Object) n.longValue() : v;
            case FLOAT -> v instanceof Number n ? (Object) n.doubleValue() : v;
            default -> v;
        };
    }

    /** Führt ein Builtin aus; liefert {@code true}, wenn die Coroutine anhält. */
    private boolean builtin(Task t, Frame f, Instruction in) {
        Object[] args = new Object[in.operands().size()];
        for (int i = 0; i < args.length; i++) {
            args[i] = value(f, in.operands().get(i));
        }
        switch (in.callee()) {
            case "toFloat" -> f.vals[in.result()] = (double) (Long) args[0];
            case "toInt" -> f.vals[in.result()] = (long) (double) (Double) args[0];
            case "sqrt" -> f.vals[in.result()] = Math.sqrt((Double) args[0]);
            case "trace" -> trace.add((Long) args[0]);
            case "frame" -> {
                t.state = State.WAIT_FRAME;
                t.resumeFrame = f;
                t.resumeSlot = in.result();
                return true;
            }
            case "sleep" -> {
                t.state = State.WAIT_SLEEP;
                t.sleepRemaining = (Double) args[0];
                t.resumeSlot = -1;
                return true;
            }
            default -> {
                if (host == null) {
                    throw new IrExecutionException("Unbekanntes Builtin '" + in.callee() + "'");
                }
                Object r = host.call(in.callee(), args);
                if (in.type() != Type.VOID) {
                    f.vals[in.result()] = coerce(r, in.type());
                }
            }
        }
        return false;
    }

    private static Object compute(Frame f, Instruction in) {
        List<Operand> ops = in.operands();
        Object a = value(f, ops.get(0));
        switch (in.opcode()) {
            case NEG -> {
                return a instanceof Long x ? (Object) (-x) : (Object) (-(Double) a);
            }
            case NOT -> {
                return !(Boolean) a;
            }
            default -> {
            }
        }
        Object b = value(f, ops.get(1));
        if (a instanceof Long x && b instanceof Long y) {
            return switch (in.opcode()) {
                case ADD -> x + y;
                case SUB -> x - y;
                case MUL -> x * y;
                case DIV -> {
                    if (y == 0L) {
                        throw new IrExecutionException("Division durch null");
                    }
                    yield x / y;
                }
                case REM -> {
                    if (y == 0L) {
                        throw new IrExecutionException("Rest durch null");
                    }
                    yield x % y;
                }
                case CMP_EQ -> x.longValue() == y.longValue();
                case CMP_NE -> x.longValue() != y.longValue();
                case CMP_LT -> x < y;
                case CMP_LE -> x <= y;
                case CMP_GT -> x > y;
                case CMP_GE -> x >= y;
                default -> throw new IrExecutionException("Opcode " + in.opcode().mnemonic() + " auf int");
            };
        }
        if (a instanceof Double x && b instanceof Double y) {
            double p = x;
            double q = y;
            return switch (in.opcode()) {
                case ADD -> p + q;
                case SUB -> p - q;
                case MUL -> p * q;
                case DIV -> p / q;
                case REM -> p % q;
                case CMP_EQ -> p == q;
                case CMP_NE -> p != q;
                case CMP_LT -> p < q;
                case CMP_LE -> p <= q;
                case CMP_GT -> p > q;
                case CMP_GE -> p >= q;
                default -> throw new IrExecutionException("Opcode " + in.opcode().mnemonic() + " auf float");
            };
        }
        if (a instanceof Boolean x && b instanceof Boolean y) {
            return switch (in.opcode()) {
                case CMP_EQ -> x.booleanValue() == y.booleanValue();
                case CMP_NE -> x.booleanValue() != y.booleanValue();
                default -> throw new IrExecutionException("Opcode " + in.opcode().mnemonic() + " auf bool");
            };
        }
        throw new IrExecutionException("Operandentypen passen nicht zu " + in.opcode().mnemonic() + " (%"
                + in.result() + ")");
    }
}
