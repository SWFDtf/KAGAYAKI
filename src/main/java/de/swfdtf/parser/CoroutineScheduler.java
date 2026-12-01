package de.swfdtf.parser;

import de.swfdtf.state.ScriptContinuation;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Deterministischer, einthreadiger Scheduler für stackless vJava-Coroutines ({@code async def}, {@code #1025}).
 *
 * <p>{@link #update(double)} setzt alle lebenden Coroutines in Spawn-Reihenfolge genau einmal fort. Wartet eine
 * Coroutine auf eine andere ({@code await child()}), startet das Kind sofort an Ort und Stelle; ist es fertig,
 * läuft der Wartende im selben Schritt weiter. Unterstützte Suspensionen: {@code await frame()} (nächstes
 * {@code update}, liefert {@code dt}), {@code await sleep(s)} (simulierte Zeit) und {@code await task}.
 * Der Scheduler hält Coroutines in einem wachsenden Array und allokiert pro {@code update} nur einen geboxten
 * {@code dt}-Wert; Iteratoren, Lambdas oder Threads werden nicht verwendet.</p>
 *
 * <p>Save/Load &amp; Rollback ({@code #1038}): {@link #capture()} schreibt alle laufenden Coroutines samt
 * Warte-Kette, Programmzähler, nächster Quellzeile und lokalen Slots in eine {@link ScriptContinuation};
 * {@link #restore(VJavaCoreInterpreter, ScriptContinuation)} baut daraus einen Scheduler, der exakt dort
 * fortsetzt.</p>
 */
public final class CoroutineScheduler {

    private Coroutine[] active = new Coroutine[16];
    private int count;
    private long tick;

    /** Erzeugt einen leeren Scheduler. */
    public CoroutineScheduler() {
    }

    /** Zustandsbehaftete, stackless Coroutine (Programmzähler + Slot-Frame). */
    public static final class Coroutine {
        static final int NEW = 0;
        static final int RUNNING = 1;
        static final int WAIT_FRAME = 2;
        static final int WAIT_SLEEP = 3;
        static final int WAIT_CHILD = 4;
        static final int DONE = 5;

        final VJavaCoreInterpreter interpreter;
        final VJavaCoreInterpreter.FunctionCode fn;
        final VJavaCoreInterpreter.Frame frame;
        int state = NEW;
        double sleepRemaining;
        Object pending;
        Coroutine waiter;
        Coroutine child;
        Object result;
        long lastTick = -1;
        boolean registered;

        Coroutine(VJavaCoreInterpreter interpreter, VJavaCoreInterpreter.FunctionCode fn,
                  VJavaCoreInterpreter.Frame frame) {
            this.interpreter = interpreter;
            this.fn = fn;
            this.frame = frame;
        }

        /**
         * Liefert den Funktionsnamen ({@code modul::name}).
         *
         * @return Name
         */
        public String name() {
            return fn.name;
        }

        /**
         * Prüft, ob die Coroutine beendet ist.
         *
         * @return {@code true} nach {@code return}
         */
        public boolean isDone() {
            return state == DONE;
        }

        /**
         * Liefert das Ergebnis.
         *
         * @return Rückgabewert
         * @throws IllegalStateException wenn die Coroutine noch läuft
         */
        public Object result() {
            if (state != DONE) {
                throw new IllegalStateException("Coroutine " + fn.name + " ist noch nicht beendet");
            }
            return result;
        }

        /**
         * Liefert den aktuellen Programmzähler der State-Machine (Index des nächsten Ops).
         *
         * @return Programmzähler
         */
        public int programCounter() {
            return frame.pc;
        }

        /**
         * Liefert die Quellzeile, an der die Coroutine fortgesetzt wird ({@code #1038}).
         *
         * @return Zeile des nächsten Ops ({@code 0} = implizites Funktionsende)
         */
        public int line() {
            return VJavaCoreInterpreter.lineOf(fn, frame.pc);
        }

        /**
         * Liefert eine Kopie der lokalen Slots (Parameter, Variablen, Temporäre) ({@code #1038}).
         *
         * @return Slot-Werte in Slot-Reihenfolge
         */
        public List<Object> locals() {
            return Arrays.asList(frame.slots.clone());
        }

        @Override
        public String toString() {
            return "Coroutine[" + fn.name + ", state=" + state + "]";
        }
    }

    /**
     * Startet eine {@code async def} als neue Coroutine; sie läuft ab dem nächsten {@link #update(double)}.
     *
     * @param interpreter Interpreter
     * @param module      Modulname
     * @param function    Funktionsname
     * @param args        Argumente
     * @return Coroutine-Handle
     * @throws ScriptExecutionException wenn die Funktion keine {@code async def} ist
     */
    public Coroutine spawn(VJavaCoreInterpreter interpreter, String module, String function, Object... args) {
        Coroutine co = interpreter.newCoroutine(module, function, args);
        register(co);
        return co;
    }

    /**
     * Registriert eine bereits erzeugte, noch nicht gestartete Coroutine (z. B. Ergebnis von
     * {@link VJavaCoreInterpreter#call(String, String, Object...)}).
     *
     * @param co Coroutine
     * @throws IllegalStateException wenn sie schon registriert ist
     */
    public void spawn(Coroutine co) {
        if (co.registered) {
            throw new IllegalStateException("Coroutine ist bereits registriert");
        }
        register(co);
    }

    private void register(Coroutine co) {
        co.registered = true;
        if (count == active.length) {
            active = Arrays.copyOf(active, count * 2);
        }
        active[count++] = co;
    }

    /**
     * Setzt alle lebenden Coroutines einmal fort.
     *
     * @param dt vergangene Zeit in Sekunden
     */
    public void update(double dt) {
        tick++;
        Object boxedDt = dt;
        for (int i = 0; i < count; i++) {
            Coroutine c = active[i];
            if (c.lastTick == tick) {
                continue;
            }
            switch (c.state) {
                case Coroutine.NEW -> drive(c, null);
                case Coroutine.WAIT_FRAME -> drive(c, boxedDt);
                case Coroutine.WAIT_SLEEP -> {
                    c.sleepRemaining -= dt;
                    if (c.sleepRemaining <= 0.0) {
                        drive(c, VJavaCoreInterpreter.UNIT);
                    }
                }
                default -> {
                }
            }
        }
        int w = 0;
        for (int i = 0; i < count; i++) {
            Coroutine c = active[i];
            if (c.state != Coroutine.DONE) {
                active[w++] = c;
            }
        }
        for (int i = w; i < count; i++) {
            active[i] = null;
        }
        count = w;
    }

    private void drive(Coroutine start, Object value) {
        Coroutine cur = start;
        Object v = value;
        while (cur != null) {
            cur.lastTick = tick;
            int r = cur.interpreter.resume(cur, v);
            if (r == VJavaCoreInterpreter.SUSPENDED) {
                if (cur.state == Coroutine.WAIT_CHILD && cur.child.state == Coroutine.NEW) {
                    Coroutine ch = cur.child;
                    if (!ch.registered) {
                        register(ch);
                    }
                    cur = ch;
                    v = null;
                    continue;
                }
                return;
            }
            Coroutine waiter = cur.waiter;
            if (waiter == null) {
                return;
            }
            waiter.child = null;
            v = cur.result;
            cur = waiter;
        }
    }

    /**
     * Schreibt alle laufenden Coroutines (inklusive erwarteter und in Slots gehaltener) in einen serialisierbaren
     * Schnappschuss ({@code #1038}). Darf nur zwischen zwei {@link #update(double)}-Aufrufen erfolgen.
     *
     * @return Schnappschuss
     * @throws IllegalStateException wenn ein Slot einen nicht serialisierbaren Wert (z. B. Lambda) enthält
     */
    public ScriptContinuation capture() {
        Map<Coroutine, Integer> ids = new IdentityHashMap<>();
        List<Coroutine> order = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            discover(active[i], ids, order);
        }
        for (int k = 0; k < order.size(); k++) {
            Coroutine c = order.get(k);
            discover(c.child, ids, order);
            discover(c.waiter, ids, order);
            discover(c.result, ids, order);
            for (Object slot : c.frame.slots) {
                discover(slot, ids, order);
            }
        }
        List<ScriptContinuation.CoroutineState> states = new ArrayList<>(order.size());
        for (Coroutine c : order) {
            if (c.frame.parent != null) {
                throw new IllegalStateException("Coroutine " + c.name() + " hat einen Closure-Frame");
            }
            List<Object> slots = new ArrayList<>(c.frame.slots.length);
            for (Object slot : c.frame.slots) {
                slots.add(export(slot, ids));
            }
            states.add(new ScriptContinuation.CoroutineState(c.fn.name, c.state, c.frame.pc, c.line(),
                    c.sleepRemaining, c.pending != null, c.waiter == null ? -1 : ids.get(c.waiter),
                    c.child == null ? -1 : ids.get(c.child), c.registered, export(c.result, ids), slots));
        }
        List<Integer> activeIds = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            activeIds.add(ids.get(active[i]));
        }
        return new ScriptContinuation(tick, states, activeIds);
    }

    /**
     * Baut aus einem Schnappschuss einen Scheduler, dessen Coroutines exakt am gespeicherten Programmzähler mit
     * identischen Slots fortsetzen ({@code #1038}).
     *
     * @param interpreter Interpreter desselben Programms
     * @param snapshot    Schnappschuss aus {@link #capture()}
     * @return wiederhergestellter Scheduler
     * @throws ScriptExecutionException wenn Funktionen oder Frame-Layouts nicht zum Programm passen
     */
    public static CoroutineScheduler restore(VJavaCoreInterpreter interpreter, ScriptContinuation snapshot) {
        List<ScriptContinuation.CoroutineState> states = snapshot.coroutines();
        Coroutine[] cos = new Coroutine[states.size()];
        for (int i = 0; i < cos.length; i++) {
            ScriptContinuation.CoroutineState st = states.get(i);
            VJavaCoreInterpreter.FunctionCode fn = interpreter.functionCode(st.function());
            if (!fn.async || st.slots().size() != fn.frameSize || st.programCounter() < 0
                    || st.programCounter() > VJavaCoreInterpreter.opCount(fn)) {
                throw new ScriptExecutionException("Schnappschuss passt nicht zu " + st.function());
            }
            VJavaCoreInterpreter.Frame frame = new VJavaCoreInterpreter.Frame(fn.frameSize, null);
            frame.pc = st.programCounter();
            cos[i] = new Coroutine(interpreter, fn, frame);
        }
        for (int i = 0; i < cos.length; i++) {
            ScriptContinuation.CoroutineState st = states.get(i);
            Coroutine c = cos[i];
            for (int s = 0; s < st.slots().size(); s++) {
                c.frame.slots[s] = importValue(st.slots().get(s), cos, interpreter);
            }
            c.state = st.state();
            c.sleepRemaining = st.sleepRemaining();
            c.pending = st.awaitPending() ? VJavaCoreInterpreter.awaitOpBefore(c.fn, c.frame.pc) : null;
            c.waiter = st.waiterId() < 0 ? null : cos[st.waiterId()];
            c.child = st.childId() < 0 ? null : cos[st.childId()];
            c.result = importValue(st.result(), cos, interpreter);
            c.registered = st.registered();
        }
        CoroutineScheduler scheduler = new CoroutineScheduler();
        scheduler.tick = snapshot.tick();
        for (int id : snapshot.active()) {
            Coroutine c = cos[id];
            if (scheduler.count == scheduler.active.length) {
                scheduler.active = Arrays.copyOf(scheduler.active, scheduler.count * 2);
            }
            c.registered = true;
            scheduler.active[scheduler.count++] = c;
        }
        return scheduler;
    }

    private static void discover(Object value, Map<Coroutine, Integer> ids, List<Coroutine> order) {
        if (value instanceof Coroutine c) {
            if (!ids.containsKey(c)) {
                ids.put(c, order.size());
                order.add(c);
            }
        } else if (value instanceof VJavaAdtValue adt) {
            for (int i = 0; i < adt.arity(); i++) {
                discover(adt.get(i), ids, order);
            }
        }
    }

    private static Object export(Object value, Map<Coroutine, Integer> ids) {
        if (value == null || value instanceof Long || value instanceof Double || value instanceof Boolean
                || value instanceof String) {
            return value;
        }
        if (value == VJavaCoreInterpreter.UNIT) {
            return ScriptContinuation.UNIT;
        }
        if (value instanceof Coroutine c) {
            return new ScriptContinuation.CoroutineRef(ids.get(c));
        }
        if (value instanceof VJavaAdtValue adt) {
            List<Object> fields = new ArrayList<>(adt.arity());
            for (int i = 0; i < adt.arity(); i++) {
                fields.add(export(adt.get(i), ids));
            }
            VJavaAdtValue.Descriptor d = adt.descriptor();
            return new ScriptContinuation.AdtValue(d.kind().name(), d.typeName(), d.ctorName(), d.fieldNames(),
                    fields);
        }
        throw new IllegalStateException("Nicht serialisierbarer Coroutine-Wert: " + value);
    }

    private static Object importValue(Object value, Coroutine[] cos, VJavaCoreInterpreter interpreter) {
        if (value == ScriptContinuation.UNIT) {
            return VJavaCoreInterpreter.UNIT;
        }
        if (value instanceof ScriptContinuation.CoroutineRef ref) {
            return cos[ref.id()];
        }
        if (value instanceof ScriptContinuation.AdtValue adt) {
            Object[] fields = new Object[adt.values().size()];
            for (int i = 0; i < fields.length; i++) {
                fields[i] = importValue(adt.values().get(i), cos, interpreter);
            }
            VJavaAdtValue.Descriptor d = interpreter.canonicalDescriptor(new VJavaAdtValue.Descriptor(
                    VJavaAdtValue.Kind.valueOf(adt.kind()), adt.typeName(), adt.ctorName(), adt.fieldNames()));
            return new VJavaAdtValue(d, fields);
        }
        return value;
    }

    /**
     * Liefert die registrierten, lebenden Coroutines in Scheduler-Reihenfolge.
     *
     * @return unveränderliche Kopie
     */
    public List<Coroutine> activeCoroutines() {
        return List.of(Arrays.copyOf(active, count));
    }

    /**
     * Liefert die Anzahl lebender Coroutines.
     *
     * @return Anzahl
     */
    public int activeCount() {
        return count;
    }

    /**
     * Liefert die Anzahl bisheriger {@link #update(double)}-Aufrufe.
     *
     * @return Tick-Zähler
     */
    public long tick() {
        return tick;
    }
}
