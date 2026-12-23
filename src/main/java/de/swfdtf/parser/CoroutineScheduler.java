package de.swfdtf.parser;

import de.swfdtf.parser.VJavaConcurrency.Failure;
import de.swfdtf.parser.VJavaConcurrency.GroupAwait;
import de.swfdtf.parser.VJavaConcurrency.SelectWait;
import de.swfdtf.parser.VJavaConcurrency.TaskScope;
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
 *
 * <p>Kanäle, {@code select} und strukturierte Nebenläufigkeit ({@code #1032}, {@code #1033}): Eine auf einen Kanal
 * oder eine Task-Gruppe wartende Coroutine wird von der Gegenseite geweckt ({@code READY}) und im selben oder
 * nächsten {@link #update(double)} in Spawn-Reihenfolge fortgesetzt. {@link Coroutine#cancel()} wirkt sofort und
 * kaskadierend: der Task und alle Kinder seiner offenen {@code task_scope}-Blöcke sind danach im selben Tick
 * {@link Coroutine#isCancelled() abgebrochen}.</p>
 */
public final class CoroutineScheduler {

    private Coroutine[] active = new Coroutine[16];
    private int count;
    private long tick;
    /** Unterbrechungsprüfung an Schleifenkanten ({@code #1120}), {@code null} ohne Zeitbudget. */
    java.util.function.BooleanSupplier preempt;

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
        static final int READY = 6;
        static final int WAIT_CHANNEL = 7;
        static final int WAIT_GROUP = 8;
        static final int CANCELLED = 9;
        static final int FAILED = 10;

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
        Object wakeValue;
        SelectWait waitSelect;
        GroupAwait group;
        TaskScope scope;
        CoroutineScheduler scheduler;
        ScriptExecutionException failure;
        private List<TaskScope> openScopes;
        private List<Coroutine> groupWaiters;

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
         * Prüft, ob die Coroutine abgebrochen wurde ({@link #cancel()}, Abbruch ihres {@code task_scope} oder
         * Verlieren eines {@code await_race}).
         *
         * @return {@code true} nach dem Abbruch
         */
        public boolean isCancelled() {
            return state == CANCELLED;
        }

        /**
         * Prüft, ob die Coroutine mit einem Laufzeitfehler beendet wurde.
         *
         * @return {@code true} nach einem Fehler
         */
        public boolean isFailed() {
            return state == FAILED;
        }

        /**
         * Prüft, ob die Coroutine nicht mehr läuft (fertig, abgebrochen oder fehlgeschlagen).
         *
         * @return {@code true}, wenn terminiert
         */
        public boolean isTerminated() {
            return state == DONE || state == CANCELLED || state == FAILED;
        }

        /**
         * Bricht die Coroutine ab. Wirkt sofort und kaskadierend: auch alle offenen Kinder ihrer
         * {@code task_scope}-Blöcke werden abgebrochen, wartende Kanaleinträge entfernt. Bereits terminierte
         * Coroutines bleiben unverändert.
         */
        public void cancel() {
            if (isTerminated()) {
                return;
            }
            detachWaits();
            state = CANCELLED;
            pending = null;
            cancelOpenScopes();
            notifyTerminated();
        }

        boolean isRegistered() {
            return registered;
        }

        boolean isWaiting() {
            return state == WAIT_FRAME || state == WAIT_SLEEP || state == WAIT_CHILD || state == WAIT_CHANNEL
                    || state == WAIT_GROUP || state == READY;
        }

        CoroutineScheduler scheduler() {
            if (scheduler == null) {
                throw new ScriptExecutionException("Coroutine " + fn.name + " ist keinem Scheduler zugeordnet");
            }
            return scheduler;
        }

        List<TaskScope> openScopes() {
            if (openScopes == null) {
                openScopes = new ArrayList<>(2);
            }
            return openScopes;
        }

        void addGroupWaiter(Coroutine waiter) {
            if (groupWaiters == null) {
                groupWaiters = new ArrayList<>(2);
            }
            if (!groupWaiters.contains(waiter)) {
                groupWaiters.add(waiter);
            }
        }

        /** Grund, aus dem ein Warten auf diese Coroutine fehlschlägt. */
        ScriptExecutionException terminationError() {
            if (state == FAILED && failure != null) {
                return failure;
            }
            return new ScriptExecutionException("Task '" + fn.name + "' wurde abgebrochen");
        }

        /** Weckt die wartende Coroutine mit einem Ergebnis; sie läuft beim nächsten Besuch des Schedulers weiter. */
        void wake(Object value) {
            if (isTerminated()) {
                return;
            }
            waitSelect = null;
            group = null;
            wakeValue = value;
            state = READY;
        }

        /** Unterbricht eine wartende Coroutine: Sie bricht an der Suspensionsstelle mit dem Fehler ab. */
        void interrupt(ScriptExecutionException error) {
            detachWaits();
            pending = null;
            wake(new Failure(error));
        }

        /** Löst alle Wartebeziehungen (Kanäle, Kindwartung, Gruppen). */
        private void detachWaits() {
            if (waitSelect != null) {
                waitSelect.cancel();
                waitSelect = null;
            }
            if (child != null) {
                if (child.waiter == this) {
                    child.waiter = null;
                }
                child = null;
            }
            if (group != null) {
                for (Coroutine m : group.members()) {
                    if (m.groupWaiters != null) {
                        m.groupWaiters.remove(this);
                    }
                }
                group = null;
            }
        }

        private void cancelOpenScopes() {
            if (openScopes != null) {
                for (TaskScope s : new ArrayList<>(openScopes)) {
                    s.cancelAll();
                }
                openScopes.clear();
            }
        }

        /** Benachrichtigt Gruppen-Wartende und (bei Abbruch/Fehler) den direkten Erwarter. */
        void notifyTerminated() {
            if (state != DONE && waiter != null) {
                Coroutine w = waiter;
                waiter = null;
                if (w.state == WAIT_CHILD) {
                    w.child = null;
                    w.wake(new Failure(terminationError()));
                }
            }
            notifyGroupWaiters();
        }

        void notifyGroupWaiters() {
            if (groupWaiters == null || groupWaiters.isEmpty()) {
                return;
            }
            for (Coroutine w : new ArrayList<>(groupWaiters)) {
                if (w.state != WAIT_GROUP || w.group == null) {
                    groupWaiters.remove(w);
                    continue;
                }
                Object r = w.group.check();
                if (r != VJavaConcurrency.NOT_READY) {
                    w.detachWaits();
                    w.wake(r);
                }
            }
        }

        /** Behandelt einen Laufzeitfehler; {@code true}, wenn ein Scope bzw. Gruppen-Erwarter ihn übernimmt. */
        boolean handleFailure(ScriptExecutionException error) {
            detachWaits();
            state = FAILED;
            failure = error;
            pending = null;
            cancelOpenScopes();
            boolean handled = scope != null || (groupWaiters != null && !groupWaiters.isEmpty());
            if (scope != null) {
                scope.childFailed(this, error);
            }
            if (handled) {
                notifyTerminated();
            }
            return handled;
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

    /** Registriert eine Coroutine (auch aus laufenden Coroutines, z. B. {@code spawn}). */
    void register(Coroutine co) {
        co.registered = true;
        co.scheduler = this;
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
                case Coroutine.READY -> {
                    Object wv = c.wakeValue;
                    c.wakeValue = null;
                    drive(c, wv);
                }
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
            if (!c.isTerminated()) {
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
            cur.scheduler = this;
            int r;
            try {
                r = cur.interpreter.resume(cur, v);
            } catch (RuntimeException ex) {
                ScriptExecutionException failure = ex instanceof ScriptExecutionException se ? se
                        : new ScriptExecutionException(ex.toString(), ex);
                if (cur.handleFailure(failure)) {
                    return;
                }
                throw ex;
            }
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
            cur.notifyGroupWaiters();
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
            if (c.frame.upvals != null) {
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
