package de.swfdtf.ai;

/**
 * Deterministische, allokationsfreie Behavior-Tree-Laufzeit für viele Agenten ({@code #4422}). Pro Agent und
 * Sequenz/Selektor wird der Index des laufenden Kindes in einem flachen {@code int[]} gehalten, sodass
 * {@code RUNNING}-Knoten im nächsten Tick dort fortgesetzt werden. Ein Tick allokiert keine Objekte.
 */
public final class BehaviorTreeRuntime {

    private static final BtStatus[] STATUS = BtStatus.values();
    private static final int SUCCESS = 0;
    private static final int FAILURE = 1;
    private static final int RUNNING = 2;

    private final int[] code;
    private final int slotCount;
    private final int agentCount;
    private final int[] resume;
    private final BtLeafHandler handler;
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
        this.slotCount = program.slotCount();
        this.agentCount = agentCount;
        this.resume = new int[Math.max(1, slotCount * agentCount)];
        this.handler = handler;
    }

    /**
     * Wertet den Baum für einen Agenten einmal aus.
     *
     * @param agent Agentenindex
     * @return Ergebnis des Wurzelknotens
     */
    public BtStatus tick(int agent) {
        return STATUS[eval(0, agent)];
    }

    /**
     * Wertet den Baum für alle Agenten in aufsteigender Reihenfolge aus.
     *
     * @return Anzahl der Agenten mit Ergebnis {@code RUNNING}
     */
    public int tickAll() {
        int running = 0;
        for (int a = 0; a < agentCount; a++) {
            if (eval(0, a) == RUNNING) {
                running++;
            }
        }
        return running;
    }

    /**
     * Setzt den Fortsetzungszustand eines Agenten zurück.
     *
     * @param agent Agentenindex
     */
    public void reset(int agent) {
        int base = agent * slotCount;
        for (int i = 0; i < slotCount; i++) {
            resume[base + i] = 0;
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

    private int eval(int pc, int agent) {
        nodeEvaluations++;
        int[] c = code;
        switch (c[pc]) {
            case BehaviorTreeProgram.OP_SEQUENCE:
                return composite(pc, agent, SUCCESS);
            case BehaviorTreeProgram.OP_SELECTOR:
                return composite(pc, agent, FAILURE);
            case BehaviorTreeProgram.OP_PARALLEL: {
                int end = pc + c[pc + 2];
                int success = 0;
                int failure = 0;
                int total = 0;
                for (int child = pc + BehaviorTreeProgram.HEADER; child < end; child += c[child + 2]) {
                    int s = eval(child, agent);
                    total++;
                    if (s == SUCCESS) {
                        success++;
                    } else if (s == FAILURE) {
                        failure++;
                    }
                }
                if (success >= c[pc + 1]) {
                    return SUCCESS;
                }
                return failure > total - c[pc + 1] ? FAILURE : RUNNING;
            }
            case BehaviorTreeProgram.OP_INVERTER: {
                int s = eval(pc + BehaviorTreeProgram.HEADER, agent);
                return s == RUNNING ? RUNNING : (s == SUCCESS ? FAILURE : SUCCESS);
            }
            case BehaviorTreeProgram.OP_SUCCEEDER: {
                int s = eval(pc + BehaviorTreeProgram.HEADER, agent);
                return s == RUNNING ? RUNNING : SUCCESS;
            }
            case BehaviorTreeProgram.OP_CONDITION:
                return handler.execute(agent, c[pc + 1], false) == BtStatus.SUCCESS ? SUCCESS : FAILURE;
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
}
