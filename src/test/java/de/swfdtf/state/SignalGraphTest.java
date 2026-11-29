package de.swfdtf.state;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** {@code #1824}: Semantik des reaktiven Signal-Graphen. */
class SignalGraphTest {

    @Test
    void diamondIsGlitchFreeAndEachNodeRecomputesOnce() {
        SignalGraph g = new SignalGraph();
        UiSignal a = g.signal("a", 1);
        ComputedSignal b = g.computed("b", in -> in[0] * 2, a);
        ComputedSignal c = g.computed("c", in -> in[0] + 10, a);
        ComputedSignal d = g.computed("d", in -> in[0] + in[1], b, c);
        List<Double> seen = new ArrayList<>();
        d.bind(n -> seen.add(n.getDouble()));
        a.setDouble(5);
        assertEquals(List.of(13.0, 25.0), seen, "kein Zwischenzustand (glitch) sichtbar");
        assertEquals(1, b.recomputeCount());
        assertEquals(1, c.recomputeCount());
        assertEquals(1, d.recomputeCount());
    }

    @Test
    void earlyCutoffStopsPropagationWhenDerivedValueIsUnchanged() {
        SignalGraph g = new SignalGraph();
        UiSignal hp = g.signal("hp", 80);
        ComputedSignal low = g.computed("low", in -> in[0] < 25 ? 1 : 0, hp);
        ComputedSignal label = g.computed("label", in -> in[0] * 100, low);
        SignalBinding binding = label.bind(n -> {
        });
        hp.setDouble(70);
        hp.setDouble(60);
        assertEquals(2, low.recomputeCount());
        assertEquals(0, label.recomputeCount(), "unverändertes 'low' darf 'label' nicht anstoßen");
        assertEquals(1, binding.invocations(), "nur der initiale Abgleich");
        hp.setDouble(10);
        assertEquals(1, label.recomputeCount());
        assertEquals(2, binding.invocations());
        hp.setDouble(10);
        assertEquals(3, low.recomputeCount(), "gleicher Wert ist ein No-Op");
    }

    @Test
    void batchPropagatesOnceAndDisposedBindingsStayQuiet() {
        SignalGraph g = new SignalGraph();
        UiSignal x = g.signal("x", 0);
        UiSignal y = g.signal("y", 0);
        ComputedSignal sum = g.computed("sum", in -> in[0] + in[1], x, y);
        SignalBinding binding = sum.bind(n -> {
        });
        g.batch(() -> {
            x.setDouble(1);
            y.setDouble(2);
        });
        assertEquals(3.0, sum.getDouble());
        assertEquals(1, sum.recomputeCount());
        binding.dispose();
        x.setDouble(5);
        assertEquals(2, binding.invocations());
        assertEquals(0, sum.bindingCount());
    }

    @Test
    void storePathsPublishSignalsAndRestoreRefreshesThem() {
        SignalStateStore store = new SignalStateStore(new SimpleStateStore());
        store.set("player.hp", 50);
        UiSignal hp = store.signal("player.hp");
        assertEquals(50.0, hp.getDouble());
        var snapshot = store.snapshotMap();
        store.set("player.hp", 7);
        assertEquals(7.0, hp.getDouble());
        store.set("player.name", "Aiko");
        assertEquals("Aiko", store.signal("player.name").getValue());
        store.restoreMap(snapshot);
        assertEquals(50.0, hp.getDouble());
        store.remove("player.hp");
        assertEquals(Double.NaN, hp.getDouble());
        assertThrows(IllegalArgumentException.class,
                () -> new SignalGraph().computed("foreign", in -> 0, hp));
    }
}
