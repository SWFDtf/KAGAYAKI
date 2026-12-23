package de.swfdtf.state;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für die CRDT-basierte Multi-User-Synchronisation ({@code #1221}).
 */
class CrdtConvergenceTest {

    @Test
    void concurrentLwwEditsConvergeInAnyDeliveryOrder() {
        LwwElementSet<String, Object> a = new LwwElementSet<>("A");
        LwwElementSet<String, Object> b = new LwwElementSet<>("B");
        a.put("$gold", 10);
        a.put("$key", true);
        b.put("$gold", 20);
        b.remove("$key");
        b.put("$flag", "x");

        List<LwwElementSet.Change<String, Object>> fromA = a.drainChanges();
        List<LwwElementSet.Change<String, Object>> fromB = b.drainChanges();

        a.apply(fromB);
        b.apply(fromA);
        assertEquals(a.view(), b.view());
        assertEquals(20, a.view().get("$gold"));
        assertFalse(a.view().containsKey("$key"));

        List<LwwElementSet.Change<String, Object>> all = new ArrayList<>(fromA);
        all.addAll(fromB);
        LwwElementSet<String, Object> reversed = new LwwElementSet<>("C");
        List<LwwElementSet.Change<String, Object>> backwards = new ArrayList<>(all);
        Collections.reverse(backwards);
        reversed.apply(backwards);
        assertEquals(a.view(), reversed.view());
    }

    @Test
    void concurrentSequenceEditsConvergeForAllDeliveryOrders() {
        RgaSequence<String> a = new RgaSequence<>("A");
        RgaSequence<String> b = new RgaSequence<>("B");
        RgaSequence.Op<String> w1 = a.insertAfter(RgaSequence.head(), "w1");
        RgaSequence.Op<String> w2 = a.insertAfter(w1.id(), "w2");
        RgaSequence.Op<String> w3 = a.insertAfter(w2.id(), "w3");
        b.apply(w1);
        b.apply(w2);
        b.apply(w3);

        RgaSequence.Op<String> opA1 = a.insertAfter(w1.id(), "A-x");
        RgaSequence.Op<String> opA2 = a.delete(w2.id());
        RgaSequence.Op<String> opB1 = b.insertAfter(w1.id(), "B-y");
        RgaSequence.Op<String> opB2 = b.insertAfter(w3.id(), "B-z");
        List<RgaSequence.Op<String>> concurrent = List.of(opA1, opA2, opB1, opB2);

        List<String> expected = List.of("w1", "B-y", "A-x", "w3", "B-z");
        a.apply(opB1);
        a.apply(opB2);
        b.apply(opA1);
        b.apply(opA2);
        assertEquals(expected, a.values());
        assertEquals(expected, b.values());

        for (List<RgaSequence.Op<String>> order : permutations(concurrent)) {
            RgaSequence<String> replica = new RgaSequence<>("C");
            replica.apply(w1);
            replica.apply(w2);
            replica.apply(w3);
            for (RgaSequence.Op<String> op : order) {
                replica.apply(op);
            }
            assertEquals(expected, replica.values(), "Reihenfolge " + order);
            assertEquals(0, replica.pendingCount());
        }
    }

    @Test
    void operationsWaitForTheirDependenciesBeforeTakingEffect() {
        RgaSequence<String> origin = new RgaSequence<>("A");
        RgaSequence.Op<String> first = origin.insertAfter(RgaSequence.head(), "p1");
        RgaSequence.Op<String> second = origin.insertAfter(first.id(), "p2");

        RgaSequence<String> late = new RgaSequence<>("L");
        late.apply(second);
        assertTrue(late.values().isEmpty());
        assertEquals(1, late.pendingCount());
        late.apply(first);
        assertEquals(List.of("p1", "p2"), late.values());
        assertEquals(0, late.pendingCount());
    }

    private static <E> List<List<E>> permutations(List<E> items) {
        if (items.size() <= 1) {
            return List.of(items);
        }
        List<List<E>> result = new ArrayList<>();
        for (int i = 0; i < items.size(); i++) {
            List<E> rest = new ArrayList<>(items);
            E head = rest.remove(i);
            for (List<E> tail : permutations(rest)) {
                List<E> order = new ArrayList<>();
                order.add(head);
                order.addAll(tail);
                result.add(order);
            }
        }
        return result;
    }
}
