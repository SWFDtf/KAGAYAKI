package de.swfdtf.ai;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Weckliste für schlafende Behavior-Trees ({@code #4454}): Statt jeden Agenten in jedem Tick abzufragen, wertet
 * {@link #tick(long)} nur die Geweckten aus. Wer nicht mehr läuft, schläft wieder ein.
 */
public final class BtWakeupQueue {

    private final BehaviorTreeRuntime runtime;
    private final BitSet awake = new BitSet();
    private final Map<String, List<Integer>> subscribers = new HashMap<>();

    /**
     * Alle Agenten schlafen zunächst.
     *
     * @param runtime Laufzeit der Bäume
     */
    public BtWakeupQueue(BehaviorTreeRuntime runtime) {
        this.runtime = Objects.requireNonNull(runtime, "runtime");
    }

    /**
     * Weckt einen Agenten für den nächsten Tick.
     *
     * @param agent Agent
     */
    public void wake(int agent) {
        Objects.checkIndex(agent, runtime.agentCount());
        awake.set(agent);
    }

    /**
     * Weckt den Agenten, sobald sich einer der Schlüssel auf der Tafel ändert.
     *
     * @param agent Agent
     * @param board Tafel, deren Scope die Schlüssel haben
     * @param keys  beobachtete Schlüssel
     */
    public void watch(int agent, Blackboard board, BlackboardKey<?>... keys) {
        for (BlackboardKey<?> key : keys) {
            if (key.scope() != board.scope()) {
                throw new IllegalArgumentException("key " + key.name() + " does not live on a " + board.scope()
                        + " board");
            }
        }
        board.addListener((b, k) -> wake(agent), keys);
    }

    /**
     * Meldet den Agenten für ein benanntes Ereignis an.
     *
     * @param agent  Agent
     * @param signal Ereignisname
     */
    public void subscribe(int agent, String signal) {
        Objects.checkIndex(agent, runtime.agentCount());
        subscribers.computeIfAbsent(signal, s -> new ArrayList<>()).add(agent);
    }

    /**
     * Weckt alle, die auf das Ereignis warten.
     *
     * @param signal Ereignisname
     */
    public void emit(String signal) {
        subscribers.getOrDefault(signal, List.of()).forEach(this::wake);
    }

    /**
     * Wertet die geweckten Agenten aus. Während des Ticks Geweckte kommen im nächsten an die Reihe.
     *
     * @param nowNanos Zeit
     * @return Anzahl ausgewerteter Agenten
     */
    public int tick(long nowNanos) {
        if (awake.isEmpty()) {
            return 0;
        }
        BitSet batch = (BitSet) awake.clone();
        awake.clear();
        int ticked = 0;
        for (int a = batch.nextSetBit(0); a >= 0; a = batch.nextSetBit(a + 1)) {
            ticked++;
            if (runtime.tick(a, nowNanos) == BtStatus.RUNNING) {
                awake.set(a);
            }
        }
        return ticked;
    }
}
