package de.swfdtf.ai;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.IntFunction;

/**
 * Deterministische, allokationsfreie Behavior-Tree-Laufzeit für viele Agenten ({@code #4422}, {@code #4429},
 * {@code #4430}). Pro Agent und
 * Sequenz/Selektor wird der Index des laufenden Kindes in einem flachen {@code int[]} gehalten, sodass
 * {@code RUNNING}-Knoten im nächsten Tick dort fortgesetzt werden. Ein Tick allokiert keine Objekte.
 */
public final class BehaviorTreeRuntime {

    private static final BtStatus[] STATUS = BtStatus.values();
    private static final BtAbortPolicy[] POLICIES = BtAbortPolicy.values();
    private static final int SUCCESS = 0;
    private static final int FAILURE = 1;
    private static final int RUNNING = 2;
    private static final long NANOS_PER_MILLI = 1_000_000L;

    private final int[] code;
    private final BtBlackboardCondition<?>[] conditions;
    private final int slotCount;
    private final int nodeCount;
    private final int agentCount;
    private final int[] resume;
    private final boolean[] running;
    private final boolean[] lastCondition;
    private final byte[] done;
    private final int[] repeats;
    private final long[] time;
    private final BtLeafHandler handler;
    private final List<String> slotNames;
    private final Map<Integer, BehaviorTreeRuntime> injected = new HashMap<>();
    private final Map<Integer, BehaviorTreeRuntime> pending = new HashMap<>();
    private IntFunction<Blackboard> blackboards;
    private BtTracer tracer;
    private long now;
    private long nodeEvaluations;

    /**
     * Erzeugt eine Laufzeit.
     *
     * @param program    kompiliertes Programm
     * @param agentCount Anzahl der Agenten
     * @param handler    Blatt-Ausführung
     */
    public BehaviorTreeRuntime(BehaviorTreeProgram program, int agentCount, BtLeafHandler handler) {
        this.code = program.rawCode();
        this.conditions = program.rawConditions();
        this.slotCount = program.slotCount();
        this.nodeCount = program.nodeCount();
        this.agentCount = agentCount;
        this.resume = new int[Math.max(1, slotCount * agentCount)];
        int cells = nodeCount * agentCount;
        this.running = new boolean[cells];
        this.lastCondition = new boolean[cells];
        this.done = new byte[cells];
        this.repeats = new int[cells];
        this.time = new long[cells];
        Arrays.fill(time, Long.MIN_VALUE);
        this.handler = handler;
        this.slotNames = program.slotNames();
    }

    /**
     * Verbindet die Blackboards der Agenten (nötig für Blackboard-Bedingungen).
     *
     * @param source Blackboard je Agentenindex
     */
    public void bindBlackboards(IntFunction<Blackboard> source) {
        this.blackboards = Objects.requireNonNull(source, "source");
    }

    /**
     * Setzt oder entfernt den Beobachter ({@code #4431}).
     *
     * @param observer Beobachter oder {@code null}
     */
    public void setTracer(BtTracer observer) {
        this.tracer = observer;
    }

    /**
     * Setzt die Simulationszeit für {@code Cooldown} und {@code Timeout}.
     *
     * @param nowNanos monotone Zeit in Nanosekunden
     */
    public void setTime(long nowNanos) {
        this.now = nowNanos;
    }

    /**
     * Wertet den Baum für einen Agenten einmal aus.
     *
     * @param agent Agentenindex
     * @return Ergebnis des Wurzelknotens
     */
    public BtStatus tick(int agent) {
        applyInjections(agent);
        return STATUS[run(agent)];
    }

    /**
     * Setzt die Simulationszeit und wertet den Baum für einen Agenten aus.
     *
     * @param agent    Agentenindex
     * @param nowNanos monotone Zeit in Nanosekunden
     * @return Ergebnis des Wurzelknotens
     */
    public BtStatus tick(int agent, long nowNanos) {
        setTime(nowNanos);
        return tick(agent);
    }

    /**
     * Wertet den Baum für alle Agenten in aufsteigender Reihenfolge aus.
     *
     * @return Anzahl der Agenten mit Ergebnis {@code RUNNING}
     */
    public int tickAll() {
        int count = 0;
        for (int a = 0; a < agentCount; a++) {
            applyInjections(a);
            if (run(a) == RUNNING) {
                count++;
            }
        }
        return count;
    }

    /**
     * Setzt den Zustand eines Agenten zurück (ohne Abbruch-Rückrufe).
     *
     * @param agent Agentenindex
     */
    public void reset(int agent) {
        int base = agent * slotCount;
        for (int i = 0; i < slotCount; i++) {
            resume[base + i] = 0;
        }
        int from = agent * nodeCount;
        int to = from + nodeCount;
        Arrays.fill(running, from, to, false);
        Arrays.fill(lastCondition, from, to, false);
        Arrays.fill(done, from, to, (byte) 0);
        Arrays.fill(repeats, from, to, 0);
        Arrays.fill(time, from, to, Long.MIN_VALUE);
        for (int i = 0; i < slotNames.size(); i++) {
            BehaviorTreeRuntime sub = injected.get(agent * slotNames.size() + i);
            if (sub != null) {
                sub.reset(0);
            }
        }
    }

    /**
     * Belegt einen dynamischen Platz eines Agenten ({@code #4453}). Der Wechsel geschieht zu Beginn seines nächsten
     * Ticks: Der alte Teilbaum wird abgebrochen, der übergeordnete Baum behält seinen Zustand.
     *
     * @param agent   Agent
     * @param slot    Name des Platzes
     * @param subtree neuer Teilbaum oder {@code null} zum Leeren (der Platz liefert dann {@code FAILURE})
     * @param leaves  Blätter des Teilbaums; sie erhalten den Index dieses Agenten
     */
    public void inject(int agent, String slot, BehaviorTreeProgram subtree, BtLeafHandler leaves) {
        Objects.checkIndex(agent, agentCount);
        int index = slotNames.indexOf(slot);
        if (index < 0) {
            throw new IllegalArgumentException("unknown dynamic slot " + slot);
        }
        pending.put(agent * slotNames.size() + index, subtree == null ? null : subRuntime(agent, subtree, leaves));
    }

    private BehaviorTreeRuntime subRuntime(int agent, BehaviorTreeProgram subtree, BtLeafHandler leaves) {
        Objects.requireNonNull(leaves, "leaves");
        BehaviorTreeRuntime sub = new BehaviorTreeRuntime(subtree, 1, new BtLeafHandler() {
            @Override
            public BtStatus execute(int ignored, int leafId, boolean action) {
                return leaves.execute(agent, leafId, action);
            }

            @Override
            public void abort(int ignored, int leafId) {
                leaves.abort(agent, leafId);
            }
        });
        if (blackboards != null) {
            IntFunction<Blackboard> source = blackboards;
            sub.bindBlackboards(ignored -> source.apply(agent));
        }
        return sub;
    }

    private void applyInjections(int agent) {
        if (pending.isEmpty()) {
            return;
        }
        for (int i = 0; i < slotNames.size(); i++) {
            int key = agent * slotNames.size() + i;
            if (!pending.containsKey(key)) {
                continue;
            }
            BehaviorTreeRuntime old = injected.get(key);
            if (old != null) {
                old.setTime(now);
                old.abort(0, 0);
            }
            BehaviorTreeRuntime next = pending.remove(key);
            if (next == null) {
                injected.remove(key);
            } else {
                injected.put(key, next);
            }
        }
    }

    /**
     * Gesamtzahl ausgewerteter Knoten seit Erzeugung.
     *
     * @return Zähler
     */
    public long nodeEvaluations() {
        return nodeEvaluations;
    }

    /**
     * Anzahl der Agenten.
     *
     * @return Agentenanzahl
     */
    public int agentCount() {
        return agentCount;
    }

    private int run(int agent) {
        BtTracer t = tracer;
        if (t == null) {
            return eval(0, agent);
        }
        long start = System.nanoTime();
        int result = eval(0, agent);
        t.tickFinished(agent, System.nanoTime() - start);
        return result;
    }

    private int eval(int pc, int agent) {
        nodeEvaluations++;
        int node = pc / BehaviorTreeProgram.HEADER;
        int cell = agent * nodeCount + node;
        if (tracer != null) {
            tracer.beforeNode(agent, node);
        }
        int result = evalNode(pc, agent, cell);
        running[cell] = result == RUNNING;
        if (tracer != null) {
            tracer.afterNode(agent, node, STATUS[result]);
        }
        return result;
    }

    private int evalNode(int pc, int agent, int cell) {
        int[] c = code;
        int child = pc + BehaviorTreeProgram.HEADER;
        switch (c[pc]) {
            case BehaviorTreeProgram.OP_SEQUENCE:
                return composite(pc, agent, SUCCESS);
            case BehaviorTreeProgram.OP_SELECTOR:
                return composite(pc, agent, FAILURE);
            case BehaviorTreeProgram.OP_REACTIVE_SEQUENCE:
                return reactive(pc, agent, SUCCESS);
            case BehaviorTreeProgram.OP_REACTIVE_SELECTOR:
                return reactive(pc, agent, FAILURE);
            case BehaviorTreeProgram.OP_PARALLEL:
                return parallel(pc, agent);
            case BehaviorTreeProgram.OP_INVERTER: {
                int s = eval(child, agent);
                return s == RUNNING ? RUNNING : (s == SUCCESS ? FAILURE : SUCCESS);
            }
            case BehaviorTreeProgram.OP_SUCCEEDER: {
                int s = eval(child, agent);
                return s == RUNNING ? RUNNING : SUCCESS;
            }
            case BehaviorTreeProgram.OP_REPEATER: {
                int s = eval(child, agent);
                if (s == SUCCESS && (c[pc + 1] == 0 || ++repeats[cell] < c[pc + 1])) {
                    return RUNNING;
                }
                if (s != RUNNING) {
                    repeats[cell] = 0;
                }
                return s;
            }
            case BehaviorTreeProgram.OP_COOLDOWN: {
                if (!running[cell] && now < time[cell]) {
                    return FAILURE;
                }
                int s = eval(child, agent);
                if (s != RUNNING) {
                    time[cell] = now + c[pc + 1] * NANOS_PER_MILLI;
                }
                return s;
            }
            case BehaviorTreeProgram.OP_TIMEOUT: {
                if (!running[cell]) {
                    time[cell] = now;
                } else if (now - time[cell] >= c[pc + 1] * NANOS_PER_MILLI) {
                    abort(child, agent);
                    return FAILURE;
                }
                return eval(child, agent);
            }
            case BehaviorTreeProgram.OP_BLACKBOARD_CONDITION: {
                boolean holds = test(c[pc + 1], agent);
                lastCondition[cell] = holds;
                if (!holds) {
                    if (!running[cell]) {
                        return FAILURE;
                    }
                    if (POLICIES[c[pc + 1] & 3].abortsSelf()) {
                        abort(child, agent);
                        return FAILURE;
                    }
                }
                return eval(child, agent);
            }
            case BehaviorTreeProgram.OP_CONDITION:
                return handler.execute(agent, c[pc + 1], false) == BtStatus.SUCCESS ? SUCCESS : FAILURE;
            case BehaviorTreeProgram.OP_DYNAMIC_SLOT: {
                BehaviorTreeRuntime sub = injected.get(agent * slotNames.size() + c[pc + 1]);
                if (sub == null) {
                    return FAILURE;
                }
                sub.setTime(now);
                return sub.run(0);
            }
            case BehaviorTreeProgram.OP_ACTION:
                return handler.execute(agent, c[pc + 1], true).ordinal();
            default:
                throw new IllegalStateException("invalid opcode " + c[pc] + " at " + pc);
        }
    }

    private int composite(int pc, int agent, int continueOn) {
        int[] c = code;
        int slot = agent * slotCount + c[pc + 3];
        int start = resume[slot];
        int child = pc + BehaviorTreeProgram.HEADER;
        for (int i = 0; i < start; i++) {
            child += c[child + 2];
        }
        if (start > 0 && continueOn == FAILURE) {
            int higher = pc + BehaviorTreeProgram.HEADER;
            for (int i = 0; i < start; i++, higher += c[higher + 2]) {
                if (becameTrue(higher, agent)) {
                    abort(child, agent);
                    start = i;
                    child = higher;
                    break;
                }
            }
        }
        int count = c[pc + 1];
        for (int i = start; i < count; i++) {
            int s = eval(child, agent);
            if (s == RUNNING) {
                resume[slot] = i;
                return RUNNING;
            }
            if (s != continueOn) {
                resume[slot] = 0;
                return s;
            }
            child += c[child + 2];
        }
        resume[slot] = 0;
        return continueOn;
    }

    private boolean becameTrue(int pc, int agent) {
        int[] c = code;
        if (c[pc] != BehaviorTreeProgram.OP_BLACKBOARD_CONDITION || !POLICIES[c[pc + 1] & 3].abortsLowerPriority()) {
            return false;
        }
        int cell = agent * nodeCount + pc / BehaviorTreeProgram.HEADER;
        boolean before = lastCondition[cell];
        boolean holds = test(c[pc + 1], agent);
        lastCondition[cell] = holds;
        return holds && !before;
    }

    private boolean test(int argument, int agent) {
        if (blackboards == null) {
            throw new IllegalStateException("bindBlackboards() required for blackboard conditions");
        }
        return conditions[argument >>> 2].test(blackboards.apply(agent));
    }

    private int reactive(int pc, int agent, int continueOn) {
        int[] c = code;
        int end = pc + c[pc + 2];
        for (int child = pc + BehaviorTreeProgram.HEADER; child < end; child += c[child + 2]) {
            int s = eval(child, agent);
            if (s != continueOn) {
                for (int later = child + c[child + 2]; later < end; later += c[later + 2]) {
                    if (running[agent * nodeCount + later / BehaviorTreeProgram.HEADER]) {
                        abort(later, agent);
                    }
                }
                return s;
            }
        }
        return continueOn;
    }

    private int parallel(int pc, int agent) {
        int[] c = code;
        int end = pc + c[pc + 2];
        int success = 0;
        int failure = 0;
        int total = 0;
        for (int child = pc + BehaviorTreeProgram.HEADER; child < end; child += c[child + 2]) {
            int cell = agent * nodeCount + child / BehaviorTreeProgram.HEADER;
            int s = done[cell] != 0 ? done[cell] - 1 : eval(child, agent);
            if (s != RUNNING) {
                done[cell] = (byte) (s + 1);
            }
            total++;
            if (s == SUCCESS) {
                success++;
            } else if (s == FAILURE) {
                failure++;
            }
        }
        int result = success >= c[pc + 1] ? SUCCESS : (failure > total - c[pc + 1] ? FAILURE : RUNNING);
        if (result != RUNNING) {
            for (int child = pc + BehaviorTreeProgram.HEADER; child < end; child += c[child + 2]) {
                int cell = agent * nodeCount + child / BehaviorTreeProgram.HEADER;
                if (running[cell]) {
                    abort(child, agent);
                }
                done[cell] = 0;
            }
        }
        return result;
    }

    private void abort(int pc, int agent) {
        int[] c = code;
        int end = pc + c[pc + 2];
        for (int p = pc; p < end; p += BehaviorTreeProgram.HEADER) {
            int node = p / BehaviorTreeProgram.HEADER;
            int cell = agent * nodeCount + node;
            done[cell] = 0;
            repeats[cell] = 0;
            if (c[p] == BehaviorTreeProgram.OP_SEQUENCE || c[p] == BehaviorTreeProgram.OP_SELECTOR) {
                resume[agent * slotCount + c[p + 3]] = 0;
            }
            if (!running[cell]) {
                continue;
            }
            running[cell] = false;
            if (c[p] == BehaviorTreeProgram.OP_ACTION) {
                handler.abort(agent, c[p + 1]);
            } else if (c[p] == BehaviorTreeProgram.OP_DYNAMIC_SLOT) {
                BehaviorTreeRuntime sub = injected.get(agent * slotNames.size() + c[p + 1]);
                if (sub != null) {
                    sub.setTime(now);
                    sub.abort(0, 0);
                }
            } else if (c[p] == BehaviorTreeProgram.OP_COOLDOWN) {
                time[cell] = now + c[p + 1] * NANOS_PER_MILLI;
            }
            if (tracer != null) {
                tracer.aborted(agent, node);
            }
        }
    }
}
