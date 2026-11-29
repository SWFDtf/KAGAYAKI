package de.swfdtf.ui;

import de.swfdtf.state.ComputedSignal;
import de.swfdtf.state.SignalBinding;
import de.swfdtf.state.SignalGraph;
import de.swfdtf.state.SignalStateStore;
import de.swfdtf.state.SimpleStateStore;
import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code #1824}: Änderungen einer State-Variable aktualisieren ausschließlich die betroffenen {@link UiNode}-
 * Bindings – im Steady-State ohne Heap-Allokation.
 */
class UiSignalBindingsTest {

    private static long allocatedBytes() {
        return ((com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean()).getCurrentThreadAllocatedBytes();
    }

    @Test
    void stateChangeUpdatesOnlyAffectedBindingsWithoutAllocation() {
        SignalStateStore store = new SignalStateStore(new SimpleStateStore());
        store.set("player.hp", 100.0);
        store.set("player.maxHp", 100.0);
        store.set("enemy.hp", 50.0);
        store.set("ui.opacity", 1.0);
        SignalGraph g = store.graph();
        ComputedSignal ratio = g.computed("player.ratio", in -> in[0] / in[1],
                store.signal("player.hp"), store.signal("player.maxHp"));
        ComputedSignal lowHp = g.computed("player.low", in -> in[0] < 0.25 ? 1 : 0, ratio);
        ComputedSignal enemyRatio = g.computed("enemy.ratio", in -> in[0] / 50.0, store.signal("enemy.hp"));

        Bar playerBar = new Bar(1.0f, 1.0f);
        TextWidget warning = new TextWidget("LOW HP");
        Bar enemyBar = new Bar(1.0f, 1.0f);
        Frame hud = new Frame();
        SignalBinding playerBinding = UiSignalBindings.bindBarValue(playerBar, ratio);
        SignalBinding warningBinding = UiSignalBindings.bindVisible(warning, lowHp);
        SignalBinding enemyBinding = UiSignalBindings.bindBarValue(enemyBar, enemyRatio);
        SignalBinding hudBinding = UiSignalBindings.bindAlpha(hud, store.signal("ui.opacity"));
        assertFalse(warning.isVisible());

        store.set("player.hp", 60.0);
        assertEquals(0.6f, playerBar.getValue(), 1e-6f);
        assertEquals(2, playerBinding.invocations());
        assertEquals(1, warningBinding.invocations(), "low bleibt 0 → Warnung unberührt");
        assertEquals(1, enemyBinding.invocations(), "Gegner-Binding nicht betroffen");
        assertEquals(1, hudBinding.invocations());
        assertEquals(0, enemyRatio.recomputeCount());

        store.set("player.hp", 20.0);
        assertTrue(warning.isVisible());
        assertEquals(2, warningBinding.invocations());
        assertEquals(1, enemyBinding.invocations());

        // Steady-State: vorab geboxte Werte, Bindings auf Bar/Alpha/Sichtbarkeit.
        Double[] values = new Double[64];
        for (int i = 0; i < values.length; i++) {
            values[i] = (double) i;
        }
        for (int i = 0; i < 20_000; i++) {
            store.set("player.hp", values[i & 63]);
            store.set("ui.opacity", values[i & 1]);
        }
        long overheadBefore = allocatedBytes();
        long overhead = allocatedBytes() - overheadBefore;
        long enemyBefore = enemyBinding.invocations();
        long playerBefore = playerBinding.invocations();
        // Mehrere Messrunden: einmalige JIT-/OSR-Effekte der ersten Runde sollen nicht zählen.
        long minAllocated = Long.MAX_VALUE;
        for (int round = 0; round < 5; round++) {
            long before = allocatedBytes();
            for (int i = 0; i < 100_000; i++) {
                store.set("player.hp", values[i & 63]);
                store.set("ui.opacity", values[i & 1]);
            }
            minAllocated = Math.min(minAllocated, allocatedBytes() - before - overhead);
        }
        assertEquals(0L, Math.max(0L, minAllocated), "Heap-Allokation im Steady-State: " + minAllocated + " Bytes");
        assertEquals(enemyBefore, enemyBinding.invocations(), "Gegner-Binding darf nie feuern");
        assertEquals(playerBefore + 500_000, playerBinding.invocations());
        assertEquals(0, enemyRatio.recomputeCount());
    }
}
