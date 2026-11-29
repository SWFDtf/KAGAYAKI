package de.swfdtf.parser;

import java.util.Arrays;

/**
 * Deterministischer, einthreadiger Scheduler für stackless vJava-Coroutines ({@code async def}, {@code #1025}).
 *
 * <p>{@link #update(double)} setzt alle lebenden Coroutines in Spawn-Reihenfolge genau einmal fort. Wartet eine
 * Coroutine auf eine andere ({@code await child()}), startet das Kind sofort an Ort und Stelle; ist es fertig,
 * läuft der Wartende im selben Schritt weiter. Unterstützte Suspensionen: {@code await frame()} (nächstes
 * {@code update}, liefert {@code dt}), {@code await sleep(s)} (simulierte Zeit) und {@code await task}.
 * Der Scheduler hält Coroutines in einem wachsenden Array und allokiert pro {@code update} nur einen geboxten
 * {@code dt}-Wert; Iteratoren, Lambdas oder Threads werden nicht verwendet.</p>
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
